package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.VoiceCoachHelper
import com.example.model.ChatMessageRecord
import com.example.model.EmojiCharacter
import com.example.model.ModalCurriculum

@Composable
fun AiChatScreen(
    selectedCharacterId: String,
    allMessages: List<ChatMessageRecord>,
    streamingReply: String?,
    isSending: Boolean,
    chatError: String?,
    voiceCoach: VoiceCoachHelper,
    onSelectCharacter: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onResetConversation: (String) -> Unit,
    onDismissError: () -> Unit,
) {
    val context = LocalContext.current
    val character = remember(selectedCharacterId) { ModalCurriculum.characterFor(selectedCharacterId) }
    val accent = Color(character.accentHex)
    val charMessages = remember(allMessages, selectedCharacterId) {
        allMessages.filter { it.characterId == selectedCharacterId }
    }

    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var speechHint by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val startVoiceInput = {
        speechHint = null
        isListening = true
        voiceCoach.startListening(
            onPartialResult = { partial -> inputText = partial },
            onRmsChanged = {},
            onFinalResult = { finalTranscript ->
                isListening = false
                inputText = finalTranscript
            },
            onError = { err ->
                isListening = false
                speechHint = err
            }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceInput()
        } else {
            speechHint = "Permiso de micrófono denegado."
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceCoach.stopListening() }
    }

    LaunchedEffect(charMessages.size, streamingReply) {
        val total = charMessages.size + (if (streamingReply != null) 1 else 0) + 2
        if (total > 2) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val quickSuggestions = remember(character.id) {
        when (character.id) {
            "maya" -> listOf(
                "I can play guitar and cook pasta!",
                "Could I ask you a question?",
                "I might study abroad next year."
            )
            "coach_should" -> listOf(
                "I feel tired in the morning. What should I do?",
                "Should I practice English for 15 minutes daily?",
                "I shouldn't drink coffee late at night."
            )
            "cap_must" -> listOf(
                "Crew members must check oxygen levels!",
                "We mustn't open the hatch in space.",
                "Do we have to wear space boots inside?"
            )
            else -> listOf(
                "Would you bring me a cup of Earl Grey tea?",
                "Could you recommend a pastry, please?",
                "Shall we sit near the window?"
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Character selector strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(ModalCurriculum.characters, key = { it.id }) { item ->
                val isSelected = item.id == character.id
                val itemAccent = Color(item.accentHex)
                Surface(
                    color = if (isSelected) itemAccent else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(50.dp),
                    tonalElevation = if (isSelected) 4.dp else 1.dp,
                    modifier = Modifier
                        .border(
                            1.5.dp,
                            if (isSelected) itemAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            RoundedCornerShape(50.dp)
                        )
                        .clickable { onSelectCharacter(item.id) }
                        .testTag("chat_character_pill_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = item.emoji, fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // AI Scenario Hero Header
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(132.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_chat_banner),
                            contentDescription = "Escenario de chat con IA",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xE0131538), Color(0x99131538))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(character.containerHex))
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = character.emoji, fontSize = 30.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${character.name} • ${character.scenarioTitle}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = character.scenarioPrompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 3
                                )
                            }
                            if (charMessages.isNotEmpty()) {
                                IconButton(
                                    onClick = { onResetConversation(character.id) },
                                    modifier = Modifier.testTag("reset_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Reiniciar conversación",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Character opening greeting
            item {
                AiBubble(
                    character = character,
                    text = character.openingLine,
                    isStreaming = false,
                    onSpeak = { voiceCoach.speak(character.openingLine, slow = false) }
                )
            }

            // Persisted messages
            items(charMessages, key = { it.id.ifBlank { "${it.sender}_${it.text.hashCode()}" } }) { msg ->
                if (msg.sender == "user") {
                    UserBubble(text = msg.text, accent = accent)
                } else {
                    AiBubble(
                        character = character,
                        text = msg.text,
                        isStreaming = false,
                        onSpeak = { voiceCoach.speak(msg.text, slow = false) }
                    )
                }
            }

            // Live streaming bubble
            if (streamingReply != null) {
                item {
                    AiBubble(
                        character = character,
                        text = streamingReply.ifBlank { "Pensando..." },
                        isStreaming = true,
                        onSpeak = {}
                    )
                }
            }
        }

        if (chatError != null || speechHint != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = chatError ?: speechHint.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        onDismissError()
                        speechHint = null
                    }) {
                        Text("Cerrar")
                    }
                }
            }
        }

        // Quick-start prompt chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickSuggestions) { suggestion ->
                Surface(
                    color = accent.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.clickable(enabled = !isSending) {
                        onSendMessage(suggestion)
                    }
                ) {
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Composer Row
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isListening) {
                            voiceCoach.stopListening()
                            isListening = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) startVoiceInput()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isListening) "Detener voz" else "Dictar mensaje",
                        tint = if (isListening) Color.White else accent
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Escribe en inglés con modal verbs...") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field")
                )

                FilledIconButton(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty()) {
                            inputText = ""
                            onSendMessage(toSend)
                        }
                    },
                    enabled = inputText.isNotBlank() && !isSending,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar mensaje"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiBubble(
    character: EmojiCharacter,
    text: String,
    isStreaming: Boolean,
    onSpeak: () -> Unit,
) {
    val accent = Color(character.accentHex)
    val mainPart = text.substringBefore("💡 Tip:").trim()
    val tipPart = if ("💡 Tip:" in text) "💡 Tip:" + text.substringAfter("💡 Tip:") else null

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(character.containerHex))
                .border(1.5.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = character.emoji, fontSize = 20.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Card(
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = mainPart,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (tipPart != null) {
                    Surface(
                        color = accent.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tipPart,
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                if (!isStreaming) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.clickable(onClick = onSpeak)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Escuchar respuesta",
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Escuchar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserBubble(text: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            color = accent,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}
