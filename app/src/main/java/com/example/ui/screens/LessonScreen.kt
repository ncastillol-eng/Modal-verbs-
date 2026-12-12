package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ModalCurriculum
import com.example.model.ModalExample
import com.example.model.ModalUnit
import com.example.model.lessonXp
import androidx.compose.runtime.saveable.rememberSaveable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonScreen(
    unit: ModalUnit,
    onBack: () -> Unit,
    onSpeakPhrase: (String, Boolean) -> Unit,
    onCompleteUnit: (String, Int) -> Unit,
    onGoToChatWithCharacter: (String) -> Unit,
) {
    val character = remember(unit.characterId) { ModalCurriculum.characterFor(unit.characterId) }
    val accent = Color(unit.accentHex)

    var quizMode by rememberSaveable(unit.id) { mutableStateOf(false) }
    var currentIndex by rememberSaveable(unit.id) { mutableIntStateOf(0) }
    var selectedOption by rememberSaveable(unit.id) { mutableStateOf<String?>(null) }
    var correctCount by rememberSaveable(unit.id) { mutableIntStateOf(0) }
    var finished by rememberSaveable(unit.id) { mutableStateOf(false) }

    BackHandler {
        if (quizMode && !finished) {
            quizMode = false
        } else {
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = character.emoji, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = unit.title, style = MaterialTheme.typography.titleLarge)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!quizMode) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Rule card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = character.emoji, fontSize = 28.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = unit.grammarRuleTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = accent
                                )
                            }
                            Text(
                                text = unit.grammarExplanation,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✨ ${unit.goldenFormula}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = accent,
                                    modifier = Modifier.padding(12.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Ejemplos Interactivos (Toca para escuchar)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(unit.examples) { example ->
                    ExampleCard(
                        example = example,
                        accent = accent,
                        onSpeakNormal = { onSpeakPhrase(example.english, false) },
                        onSpeakSlow = { onSpeakPhrase(example.english, true) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            quizMode = true
                            currentIndex = 0
                            selectedOption = null
                            correctCount = 0
                            finished = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_quiz_button")
                    ) {
                        Text(
                            text = "Comenzar ${unit.challenges.size} Retos Interactivos",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        } else if (!finished) {
            val challenge = unit.challenges[currentIndex]
            val isAnswered = selectedOption != null
            val isCorrect = selectedOption == challenge.correctOption
            val progress = (currentIndex + 1).toFloat() / unit.challenges.size

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Reto ${currentIndex + 1} de ${unit.challenges.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                        Text(
                            text = "Aciertos: $correctCount",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF10B981)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50.dp))
                    )
                }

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
                        Text(
                            text = challenge.promptSpanish,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val displayedSentence = if (isAnswered) {
                            challenge.fullEnglish
                        } else {
                            challenge.sentenceWithBlank
                        }
                        Text(
                            text = displayedSentence,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isAnswered) {
                            OutlinedButton(
                                onClick = { onSpeakPhrase(challenge.fullEnglish, false) },
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Escuchar frase completa")
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    challenge.options.forEach { option ->
                        val bgColor = when {
                            !isAnswered -> MaterialTheme.colorScheme.surface
                            option == challenge.correctOption -> Color(0xFFD1FAE5)
                            option == selectedOption -> Color(0xFFFFE4E6)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                        val borderColor = when {
                            !isAnswered -> MaterialTheme.colorScheme.outline
                            option == challenge.correctOption -> Color(0xFF10B981)
                            option == selectedOption -> Color(0xFFE11D48)
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        }
                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(2.dp, borderColor, RoundedCornerShape(18.dp))
                                .clickable(enabled = !isAnswered) {
                                    selectedOption = option
                                    if (option == challenge.correctOption) {
                                        correctCount += 1
                                    }
                                    onSpeakPhrase(challenge.fullEnglish, false)
                                }
                                .testTag("quiz_option_$option")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF14162E)
                                )
                                if (isAnswered && option == challenge.correctOption) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Correcto",
                                        tint = Color(0xFF059669)
                                    )
                                } else if (isAnswered && option == selectedOption) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Incorrecto",
                                        tint = Color(0xFFE11D48)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isAnswered) {
                    Surface(
                        color = if (isCorrect) Color(0xFFECFDF5) else Color(0xFFFFF1F2),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (isCorrect) "¡Excelente! 🎉" else "Observa el detalle 💡",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCorrect) Color(0xFF065F46) else Color(0xFF9F1239)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isCorrect) challenge.explanationSpanish else "Respuesta correcta: ${challenge.correctOption}. ${challenge.explanationSpanish}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isAnswered) {
                    Button(
                        onClick = {
                            if (currentIndex + 1 < unit.challenges.size) {
                                currentIndex += 1
                                selectedOption = null
                            } else {
                                finished = true
                                onCompleteUnit(unit.id, correctCount)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("next_challenge_button")
                    ) {
                        Text(
                            text = if (currentIndex + 1 < unit.challenges.size) "Siguiente Reto" else "Finalizar Unidad",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        } else {
            val xpEarned = lessonXp(correctCount)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Unidad completada",
                        tint = accent,
                        modifier = Modifier.size(52.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "¡Unidad Completada! ${character.emoji}",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Lograste $correctCount de ${unit.challenges.size} respuestas correctas y obtuviste $xpEarned XP.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(26.dp))
                Button(
                    onClick = { onGoToChatWithCharacter(character.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("unit_complete_chat_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Practicar en Chat con ${character.name}")
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Volver al Mapa de Unidades")
                }
            }
        }
    }
}

@Composable
private fun ExampleCard(
    example: ModalExample,
    accent: Color,
    onSpeakNormal: () -> Unit,
    onSpeakSlow: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = example.modalWord,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Row {
                    IconButton(onClick = onSpeakNormal) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Escuchar velocidad normal",
                            tint = accent
                        )
                    }
                    IconButton(onClick = onSpeakSlow) {
                        Icon(
                            imageVector = Icons.Rounded.SlowMotionVideo,
                            contentDescription = "Escuchar despacio",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Text(
                text = example.english,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = example.spanish,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "🗣️ ${example.phoneticHint}",
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
    }
}
