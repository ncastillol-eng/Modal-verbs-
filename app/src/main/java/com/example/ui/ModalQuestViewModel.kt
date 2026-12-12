package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTutorRepository
import com.example.data.ModalRepository
import com.example.model.ChatMessageRecord
import com.example.model.ModalCurriculum
import com.example.model.PronunciationAttempt
import com.example.model.PronunciationFeedback
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ModalQuestVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface PronunciationEvalState {
    data object Idle : PronunciationEvalState
    data object Evaluating : PronunciationEvalState
    data class Success(
        val spokenTranscript: String,
        val feedback: PronunciationFeedback,
    ) : PronunciationEvalState
    data class Error(val message: String) : PronunciationEvalState
}

class ModalQuestViewModel(
    private val repository: ModalRepository,
    private val aiRepository: AiTutorRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(
                profile ?: UserProfile(
                    userId = currentUserId,
                    displayName = initialDisplayName.ifBlank { "Estudiante" },
                    avatarEmoji = "🦊",
                )
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudo cargar tu perfil"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val pronunciationAttemptsState: StateFlow<UiState<List<PronunciationAttempt>>> =
        repository.observePronunciationAttempts(currentUserId)
            .map<List<PronunciationAttempt>, UiState<List<PronunciationAttempt>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing pronunciation attempts", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "No se pudo cargar el historial de pronunciación"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val chatMessagesState: StateFlow<UiState<List<ChatMessageRecord>>> =
        repository.observeChatMessages(currentUserId)
            .map<List<ChatMessageRecord>, UiState<List<ChatMessageRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing chat messages", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "No se pudieron cargar las conversaciones"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _selectedCharacterId = MutableStateFlow(ModalCurriculum.characters.first().id)
    val selectedCharacterId: StateFlow<String> = _selectedCharacterId.asStateFlow()

    private val _pronunciationEvalState = MutableStateFlow<PronunciationEvalState>(PronunciationEvalState.Idle)
    val pronunciationEvalState: StateFlow<PronunciationEvalState> = _pronunciationEvalState.asStateFlow()

    private val _streamingAiReply = MutableStateFlow<String?>(null)
    val streamingAiReply: StateFlow<String?> = _streamingAiReply.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName)
        }
    }

    fun selectCharacter(characterId: String) {
        _selectedCharacterId.value = characterId
        _chatError.value = null
    }

    fun clearBanner() {
        _actionBanner.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun resetPronunciationEval() {
        _pronunciationEvalState.value = PronunciationEvalState.Idle
    }

    fun updateAvatar(emoji: String) {
        viewModelScope.launch {
            val result = repository.updateAvatarEmoji(emoji)
            if (result.isFailure) {
                _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar el avatar"
            }
        }
    }

    fun completeUnit(unitId: String, correctCount: Int) {
        val unit = ModalCurriculum.unitFor(unitId) ?: return
        if (correctCount !in 0..unit.challenges.size) return
        val xpEarned = com.example.model.lessonXp(correctCount)
        viewModelScope.launch {
            val result = repository.recordChallengeProgress(
                unitId = unitId,
                xpEarned = xpEarned,
                challengesCompleted = correctCount.toLong()
            )
            if (result.isSuccess) {
                _actionBanner.value = "¡Unidad completada! +$xpEarned XP ganados"
            } else {
                _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Error al guardar tu progreso"
            }
        }
    }

    fun evaluatePronunciation(
        modalVerb: String,
        targetPhrase: String,
        spokenTranscript: String,
    ) {
        val cleanSpoken = spokenTranscript.trim()
        if (cleanSpoken.isBlank()) {
            _pronunciationEvalState.value = PronunciationEvalState.Error("Primero graba o escribe lo que pronunciaste.")
            return
        }

        viewModelScope.launch {
            _pronunciationEvalState.value = PronunciationEvalState.Evaluating
            try {
                val feedback = aiRepository.evaluatePronunciation(
                    targetPhrase = targetPhrase,
                    modalVerb = modalVerb,
                    spokenTranscript = cleanSpoken
                )
                _pronunciationEvalState.value = PronunciationEvalState.Success(
                    spokenTranscript = cleanSpoken,
                    feedback = feedback
                )
                val existingAttempts = (pronunciationAttemptsState.value as? UiState.Success)?.data.orEmpty()
                val saveResult = repository.savePronunciationAttempt(
                    modalVerb = modalVerb,
                    targetPhrase = targetPhrase,
                    spokenTranscript = cleanSpoken,
                    score = feedback.score,
                    feedbackSummary = feedback.feedbackSummary,
                    phoneticTip = feedback.phoneticTip,
                    currentAttempts = existingAttempts
                )
                if (saveResult.isFailure) {
                    _actionBanner.value = "Evaluación lista, pero no se pudo sincronizar en la nube."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Pronunciation evaluation timed out", e)
                _pronunciationEvalState.value = PronunciationEvalState.Error(
                    "La evaluación tardó demasiado. Intenta de nuevo en unos segundos."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pronunciation evaluation failed", e)
                _pronunciationEvalState.value = PronunciationEvalState.Error(
                    e.localizedMessage ?: "No se pudo evaluar la pronunciación con la IA."
                )
            }
        }
    }

    fun sendChatMessage(rawText: String) {
        val userText = rawText.trim()
        if (userText.isBlank() || _isSendingChat.value) return

        val charId = _selectedCharacterId.value
        val character = ModalCurriculum.characterFor(charId)
        val allMessages = (chatMessagesState.value as? UiState.Success)?.data.orEmpty()
        val charHistory = allMessages.filter { it.characterId == charId }

        viewModelScope.launch {
            _isSendingChat.value = true
            _chatError.value = null
            _streamingAiReply.value = ""

            val saveUserResult = repository.saveChatMessage(
                characterId = charId,
                sender = "user",
                text = userText,
                awardXp = 5L
            )
            if (saveUserResult.isFailure) {
                Log.w(TAG, "Failed saving user message to Firestore")
            }

            try {
                val reply = aiRepository.streamCharacterReply(
                    character = character,
                    historyRecords = charHistory,
                    userMessage = userText,
                    onStreamingChunk = { partial ->
                        _streamingAiReply.value = partial
                    }
                )
                _streamingAiReply.value = null
                if (reply.isNotBlank()) {
                    val saveAiResult = repository.saveChatMessage(
                        characterId = charId,
                        sender = "ai",
                        text = reply,
                        awardXp = 5L
                    )
                    if (saveAiResult.isFailure) {
                        _chatError.value = "Respuesta recibida, pero falló al guardarse en tu historial."
                    }
                } else {
                    _chatError.value = "El personaje devolvió una respuesta vacía. Intenta otra vez."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat streaming timed out", e)
                _streamingAiReply.value = null
                _chatError.value = "La respuesta tardó demasiado. Intenta enviar tu mensaje nuevamente."
            } catch (e: CancellationException) {
                _streamingAiReply.value = null
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat streaming failed", e)
                _streamingAiReply.value = null
                _chatError.value = e.localizedMessage ?: "No se pudo conectar con el tutor de IA."
            } finally {
                _isSendingChat.value = false
            }
        }
    }

    fun resetConversation(characterId: String) {
        val allMessages = (chatMessagesState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            val result = repository.clearCharacterChat(characterId, allMessages)
            if (result.isFailure) {
                _chatError.value = result.exceptionOrNull()?.localizedMessage ?: "No se pudo reiniciar el chat."
            }
        }
    }
}
