package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarEmoji: String = "🦊",
    val xp: Long = 0L,
    val completedUnitIds: List<String> = emptyList(),
    val completedChallengeCount: Long = 0L,
    val bestPronunciationAvg: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PronunciationAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modalVerb: String = "",
    val targetPhrase: String = "",
    val spokenTranscript: String = "",
    val score: Long = 0L,
    val feedbackSummary: String = "",
    val phoneticTip: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val characterId: String = "maya",
    val sender: String = "ai",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class EmojiCharacter(
    val id: String,
    val name: String,
    val emoji: String,
    val roleTitle: String,
    val superpower: String,
    val featuredModals: List<String>,
    val accentHex: Long,
    val containerHex: Long,
    val samplePhrase: String,
    val sampleTranslation: String,
    val scenarioTitle: String,
    val scenarioPrompt: String,
    val openingLine: String,
    val systemInstruction: String,
)

data class ModalExample(
    val english: String,
    val spanish: String,
    val modalWord: String,
    val phoneticHint: String,
)

data class ModalChallenge(
    val id: String,
    val promptSpanish: String,
    val sentenceWithBlank: String,
    val options: List<String>,
    val correctOption: String,
    val explanationSpanish: String,
    val fullEnglish: String,
)

data class ModalUnit(
    val id: String,
    val title: String,
    val subtitle: String,
    val characterId: String,
    val modalTags: List<String>,
    val grammarRuleTitle: String,
    val grammarExplanation: String,
    val goldenFormula: String,
    val accentHex: Long,
    val examples: List<ModalExample>,
    val challenges: List<ModalChallenge>,
)

data class PronunciationPhrase(
    val id: String,
    val modalVerb: String,
    val level: String,
    val english: String,
    val spanishMeaning: String,
    val phoneticTip: String,
    val characterEmoji: String,
)

data class PronunciationFeedback(
    val score: Int,
    val accuracyLabel: String,
    val feedbackSummary: String,
    val phoneticTip: String,
    val phoneticGuide: String,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
