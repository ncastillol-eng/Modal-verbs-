package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.VoiceCoachHelper
import com.example.model.ModalCurriculum
import com.example.model.PronunciationPhrase
import com.example.ui.PronunciationEvalState

@Composable
fun PronunciationScreen(
    voiceCoach: VoiceCoachHelper,
    evalState: PronunciationEvalState,
    onEvaluate: (modalVerb: String, targetPhrase: String, spokenTranscript: String) -> Unit,
    onResetEval: () -> Unit,
) {
    val context = LocalContext.current
    var selectedPhrase by remember { mutableStateOf(ModalCurriculum.pronunciationPhrases.first()) }
    var customPhraseMode by remember { mutableStateOf(false) }
    var customTargetPhrase by remember { mutableStateOf("I could help you with your project.") }
    var customModalVerb by remember { mutableStateOf("could") }

    var isListening by remember { mutableStateOf(false) }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var spokenText by remember { mutableStateOf("") }
    var speechStatusMessage by remember { mutableStateOf<String?>(null) }

    val activeTargetPhrase = if (customPhraseMode) customTargetPhrase.trim() else selectedPhrase.english
    val activeModalVerb = if (customPhraseMode) customModalVerb.trim().ifBlank { "modal" } else selectedPhrase.modalVerb

    val pulseScale by animateFloatAsState(
        targetValue = if (isListening) 1f + (rmsLevel * 0.25f) else 1f,
        label = "micPulse"
    )

    val startVoiceCapture = {
        speechStatusMessage = null
        spokenText = ""
        isListening = true
        voiceCoach.startListening(
            onPartialResult = { partial -> spokenText = partial },
            onRmsChanged = { level -> rmsLevel = level },
            onFinalResult = { finalTranscript ->
                isListening = false
                rmsLevel = 0f
                spokenText = finalTranscript
                if (activeTargetPhrase.isNotBlank()) {
                    onEvaluate(activeModalVerb, activeTargetPhrase, finalTranscript)
                }
            },
            onError = { err ->
                isListening = false
                rmsLevel = 0f
                speechStatusMessage = err
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            speechStatusMessage = "Permiso de micrófono denegado. Puedes activarlo en Ajustes o escribir abajo tu frase."
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceCoach.stopListening() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Studio Banner
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.height(150.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_pronunciation_studio),
                        contentDescription = "Estudio de pronunciación",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x330F172A), Color(0xDF0F172A))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Estudio de Pronunciación IA",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Escucha, graba tu voz y recibe puntuación fonética inmediata",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }
        }

        // Phrase selector pills
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Elige una frase con Modal Verb",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(
                        color = if (customPhraseMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .clickable {
                                customPhraseMode = !customPhraseMode
                                onResetEval()
                            }
                            .testTag("toggle_custom_phrase")
                    ) {
                        Text(
                            text = if (customPhraseMode) "Usar lista" else "Frase libre",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (customPhraseMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (!customPhraseMode) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ModalCurriculum.pronunciationPhrases, key = { it.id }) { phrase ->
                            PhraseChip(
                                phrase = phrase,
                                isSelected = phrase.id == selectedPhrase.id,
                                onClick = {
                                    selectedPhrase = phrase
                                    spokenText = ""
                                    speechStatusMessage = null
                                    onResetEval()
                                }
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customTargetPhrase,
                            onValueChange = { customTargetPhrase = it },
                            label = { Text("Frase objetivo en inglés") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customModalVerb,
                            onValueChange = { customModalVerb = it },
                            label = { Text("Verbo modal clave (ej. could, should)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Active Practice Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "${if (customPhraseMode) "🎯" else selectedPhrase.characterEmoji}  Modal: $activeModalVerb",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        if (!customPhraseMode) {
                            Text(
                                text = selectedPhrase.level,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Text(
                        text = activeTargetPhrase.ifBlank { "Escribe una frase en inglés arriba" },
                        style = MaterialTheme.typography.headlineSmall
                    )

                    if (!customPhraseMode) {
                        Text(
                            text = selectedPhrase.spanishMeaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "💡 ${selectedPhrase.phoneticTip}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { voiceCoach.speak(activeTargetPhrase, slow = false) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("listen_normal_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Escuchar")
                        }
                        OutlinedButton(
                            onClick = { voiceCoach.speak(activeTargetPhrase, slow = true) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("listen_slow_button")
                        ) {
                            Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lento")
                        }
                    }
                }
            }
        }

        // Microphone Capture Section
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (isListening) "Escuchando en inglés... habla ahora" else "Toca el micrófono y pronuncia la frase",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(110.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(
                                    if (isListening) MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                )
                        )
                        Surface(
                            color = if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(76.dp)
                                .clickable {
                                    if (isListening) {
                                        voiceCoach.stopListening()
                                        isListening = false
                                    } else {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            startVoiceCapture()
                                        } else {
                                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                }
                                .testTag("pronunciation_mic_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = if (isListening) "Detener grabación" else "Grabar pronunciación",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    if (speechStatusMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = speechStatusMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Transcript preview or manual fallback input
                    OutlinedTextField(
                        value = spokenText,
                        onValueChange = { spokenText = it },
                        label = { Text("Lo que dijiste (transcripción o texto manual)") },
                        placeholder = { Text("Se llenará al hablar, o escribe aquí...") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pronunciation_transcript_input")
                    )

                    Button(
                        onClick = {
                            if (activeTargetPhrase.isNotBlank()) {
                                onEvaluate(activeModalVerb, activeTargetPhrase, spokenText)
                            }
                        },
                        enabled = spokenText.isNotBlank() && evalState !is PronunciationEvalState.Evaluating,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("evaluate_pronunciation_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Evaluar Pronunciación con IA")
                    }
                }
            }
        }

        // AI Evaluation Result
        item {
            AnimatedVisibility(visible = evalState !is PronunciationEvalState.Idle) {
                when (evalState) {
                    PronunciationEvalState.Idle -> Unit
                    PronunciationEvalState.Evaluating -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = "Analizando tu pronunciación y fonética...",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }
                    is PronunciationEvalState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = evalState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is PronunciationEvalState.Success -> {
                        val fb = evalState.feedback
                        val scoreColor = when {
                            fb.score >= 85 -> Color(0xFF059669)
                            fb.score >= 65 -> Color(0xFFD97706)
                            else -> Color(0xFFE11D48)
                        }
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(2.dp, scoreColor.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                                .testTag("pronunciation_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(scoreColor.copy(alpha = 0.14f))
                                                .border(3.dp, scoreColor, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${fb.score}%",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = scoreColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column {
                                            Text(
                                                text = fb.accuracyLabel,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = scoreColor
                                            )
                                            Text(
                                                text = "Guía: ${fb.phoneticGuide}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = scoreColor
                                    )
                                }

                                Text(
                                    text = fb.feedbackSummary,
                                    style = MaterialTheme.typography.bodyLarge
                                )

                                Surface(
                                    color = scoreColor.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "🗣️ Consejo Fonético: ${fb.phoneticTip}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PhraseChip(
    phrase: PronunciationPhrase,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = if (isSelected) 4.dp else 1.dp,
        modifier = Modifier
            .border(
                width = 1.5.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .testTag("phrase_chip_${phrase.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = phrase.characterEmoji, fontSize = 20.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = phrase.modalVerb,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = phrase.level,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
