const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write profiles, pronunciation attempts, or chat messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      avatarEmoji: "🦊",
      xp: 0,
      completedUnitIds: [],
      completedChallengeCount: 0,
      bestPronunciationAvg: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pronunciationAttempts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chatMessages").get());
});

test("Authenticated owner can create and partially update profile; ghost fields and immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      avatarEmoji: "🦊",
      xp: 50,
      completedUnitIds: ["ability_possibility"],
      completedChallengeCount: 3,
      bestPronunciationAvg: 88,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      completedChallengeCount: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId id field
  await assertFails(
    aliceDb.collection("users").doc("alice_other").set({
      id: "alice_other",
      userId: ALICE_UID,
      displayName: "Alice",
      avatarEmoji: "🦊",
      xp: 0,
      completedUnitIds: [],
      completedChallengeCount: 0,
      bestPronunciationAvg: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user access is strictly denied across all collections", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      avatarEmoji: "🚀",
      xp: 40,
      completedUnitIds: [],
      completedChallengeCount: 1,
      bestPronunciationAvg: 75,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ xp: 999, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("pronunciationAttempts").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("chatMessages").get());
});

test("Pronunciation attempts and chat messages enforce strict schema and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pronunciationAttempts").doc("att_1").set({
      userId: ALICE_UID,
      modalVerb: "should",
      targetPhrase: "You should drink more water.",
      spokenTranscript: "You should drink more water",
      score: 94,
      feedbackSummary: "¡Excelente claridad en 'should'!",
      phoneticTip: "La 'l' en should es silenciosa: /ʃʊd/.",
      createdAt: created,
    })
  );

  // Score out of bounds (>100) must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pronunciationAttempts").doc("att_bad").set({
      userId: ALICE_UID,
      modalVerb: "should",
      targetPhrase: "You should drink more water.",
      spokenTranscript: "You should drink more water",
      score: 150,
      feedbackSummary: "Too high",
      phoneticTip: "Tip",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").set({
      userId: ALICE_UID,
      characterId: "maya",
      sender: "user",
      text: "I can speak two languages!",
      createdAt: created,
    })
  );

  // Invalid characterId enum must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_bad").set({
      userId: ALICE_UID,
      characterId: "unknown_bot",
      sender: "user",
      text: "Hello",
      createdAt: created,
    })
  );

  // List queries on subcollections succeed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pronunciationAttempts").orderBy("createdAt", "desc").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").orderBy("createdAt", "asc").get()
  );
});
