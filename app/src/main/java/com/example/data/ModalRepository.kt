package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ChatMessageRecord
import com.example.model.PronunciationAttempt
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ModalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para sincronizar tu progreso.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión activa cambió." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "Estudiante" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "avatarEmoji" to "🦊",
                    "xp" to 0L,
                    "completedUnitIds" to emptyList<String>(),
                    "completedChallengeCount" to 0L,
                    "bestPronunciationAvg" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAvatarEmoji(avatarEmoji: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeEmoji = avatarEmoji.trim().take(16).ifBlank { "🦊" }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "avatarEmoji" to safeEmoji,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordChallengeProgress(
        unitId: String?,
        xpEarned: Long,
        challengesCompleted: Long,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val current = snapshot.toObject(UserProfile::class.java)
                ?: UserProfile(userId = uid, displayName = auth.currentUser?.displayName ?: "Estudiante")
            val updatedUnits = if (!unitId.isNullOrBlank() && unitId !in current.completedUnitIds && current.completedUnitIds.size < 20) {
                current.completedUnitIds + unitId
            } else {
                current.completedUnitIds
            }
            val newXp = (current.xp + xpEarned).coerceIn(0L, 1_000_000L)
            val newChallenges = (current.completedChallengeCount + challengesCompleted).coerceIn(0L, 100_000L)
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "xp" to newXp,
                        "completedUnitIds" to updatedUnits,
                        "completedChallengeCount" to newChallenges,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to (auth.currentUser?.displayName?.take(80)?.ifBlank { "Estudiante" } ?: "Estudiante"),
                        "avatarEmoji" to "🦊",
                        "xp" to newXp,
                        "completedUnitIds" to updatedUnits,
                        "completedChallengeCount" to newChallenges,
                        "bestPronunciationAvg" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observePronunciationAttempts(userId: String): Flow<List<PronunciationAttempt>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión activa cambió." }
        val path = "users/$uid/pronunciationAttempts"
        emitAll(
            db.collection("users").document(uid)
                .collection("pronunciationAttempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PronunciationAttempt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePronunciationAttempt(
        modalVerb: String,
        targetPhrase: String,
        spokenTranscript: String,
        score: Int,
        feedbackSummary: String,
        phoneticTip: String,
        currentAttempts: List<PronunciationAttempt>,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pronunciationAttempts"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("pronunciationAttempts")
            val docRef = colRef.document()
            docPath = docRef.path

            val safeScore = score.coerceIn(0, 100).toLong()
            val payload = mapOf(
                "userId" to uid,
                "modalVerb" to modalVerb.trim().take(30).ifBlank { "modal" },
                "targetPhrase" to targetPhrase.trim().take(200).ifBlank { "Phrase" },
                "spokenTranscript" to spokenTranscript.trim().take(200).ifBlank { "—" },
                "score" to safeScore,
                "feedbackSummary" to feedbackSummary.trim().take(800).ifBlank { "Evaluación completada." },
                "phoneticTip" to phoneticTip.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            val allScores = currentAttempts.map { it.score } + safeScore
            val avg = if (allScores.isNotEmpty()) (allScores.sum() / allScores.size).coerceIn(0L, 100L) else safeScore
            val xpBonus = if (safeScore >= 80L) 25L else 15L

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val existingXp = userSnap.getLong("xp") ?: 0L
                userRef.update(
                    mapOf(
                        "xp" to (existingXp + xpBonus).coerceIn(0L, 1_000_000L),
                        "bestPronunciationAvg" to avg,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeChatMessages(userId: String): Flow<List<ChatMessageRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión activa cambió." }
        val path = "users/$uid/chatMessages"
        emitAll(
            db.collection("users").document(uid)
                .collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveChatMessage(
        characterId: String,
        sender: String,
        text: String,
        awardXp: Long = 0L,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatMessages"
        return try {
            val uid = requireUserId()
            val safeChar = if (characterId in listOf("maya", "coach_should", "cap_must", "sir_would")) characterId else "maya"
            val safeSender = if (sender == "user") "user" else "ai"
            val safeText = text.trim().take(2500)
            if (safeText.isBlank()) return Result.success(Unit)

            val docRef = db.collection("users").document(uid).collection("chatMessages").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "characterId" to safeChar,
                    "sender" to safeSender,
                    "text" to safeText,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            if (awardXp > 0L) {
                val userRef = db.collection("users").document(uid)
                val userSnap = userRef.get().await()
                if (userSnap.exists()) {
                    val existingXp = userSnap.getLong("xp") ?: 0L
                    userRef.update(
                        mapOf(
                            "xp" to (existingXp + awardXp).coerceIn(0L, 1_000_000L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearCharacterChat(characterId: String, messages: List<ChatMessageRecord>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatMessages"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("chatMessages")
            messages.filter { it.characterId == characterId && it.id.isNotBlank() }.forEach { msg ->
                val ref = colRef.document(msg.id)
                docPath = ref.path
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
