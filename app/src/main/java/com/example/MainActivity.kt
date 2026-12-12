package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.VoiceCoachHelper
import com.example.data.AiTutorRepository
import com.example.data.ModalRepository
import com.example.firebase.configureAppCheck
import com.example.model.ModalCurriculum
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.AuthScreen
import com.example.ui.ModalQuestViewModel
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.LessonScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.PronunciationScreen
import com.example.ui.signOutUser
import com.example.ui.theme.ModalQuestTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val ROUTE_EXPLORE = "explore"
private const val ROUTE_PRONUNCIATION = "pronunciation"
private const val ROUTE_AI_CHAT = "ai_chat"
private const val ROUTE_PROGRESS = "progress"
private const val ROUTE_LESSON_PATTERN = "lesson/{unitId}"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val mainTabs = listOf(
    NavTab(ROUTE_EXPLORE, "Explorar", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    NavTab(ROUTE_PRONUNCIATION, "Pronunciar", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_pronunciation"),
    NavTab(ROUTE_AI_CHAT, "Chat IA", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_chat"),
    NavTab(ROUTE_PROGRESS, "Progreso", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_progress"),
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            ModalQuestTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            ModalQuestMainShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Estudiante"
            )
        }
    }
}

@Composable
fun ModalQuestMainShell(
    currentUserId: String,
    displayName: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ModalQuestViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ModalQuestViewModel(
                    repository = ModalRepository(db),
                    aiRepository = AiTutorRepository(),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val voiceCoach = remember(context) { VoiceCoachHelper(context) }
    DisposableEffect(voiceCoach) {
        onDispose { voiceCoach.release() }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val attemptsState by viewModel.pronunciationAttemptsState.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()
    val selectedCharacterId by viewModel.selectedCharacterId.collectAsStateWithLifecycle()
    val pronunciationEvalState by viewModel.pronunciationEvalState.collectAsStateWithLifecycle()
    val streamingAiReply by viewModel.streamingAiReply.collectAsStateWithLifecycle()
    val isSendingChat by viewModel.isSendingChat.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionBanner) {
        val msg = actionBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showNavigationChrome = currentRoute in mainTabs.map { it.route }

    val activeProfile = (profileState as? UiState.Success)?.data ?: UserProfile(
        userId = currentUserId,
        displayName = displayName
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showNavigationChrome && !useNavRail) {
                    NavigationBar {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showNavigationChrome && useNavRail) {
                    NavigationRail {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_EXPLORE
                    ) {
                        composable(ROUTE_EXPLORE) {
                            when (val state = profileState) {
                                UiState.Loading -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                                is UiState.Error -> {
                                    androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = "Sincronización en pausa: ${state.message}",
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                        ExploreScreen(
                                            profile = activeProfile,
                                            onOpenUnit = { unitId -> navController.navigate("lesson/$unitId") },
                                            onOpenCharacterChat = { charId ->
                                                viewModel.selectCharacter(charId)
                                                navController.navigate(ROUTE_AI_CHAT) {
                                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                    launchSingleTop = true
                                                }
                                            },
                                            onSpeakPhrase = { phrase -> voiceCoach.speak(phrase, slow = false) },
                                            onOpenPronunciation = {
                                                navController.navigate(ROUTE_PRONUNCIATION) {
                                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                    launchSingleTop = true
                                                }
                                            }
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    ExploreScreen(
                                        profile = state.data,
                                        onOpenUnit = { unitId -> navController.navigate("lesson/$unitId") },
                                        onOpenCharacterChat = { charId ->
                                            viewModel.selectCharacter(charId)
                                            navController.navigate(ROUTE_AI_CHAT) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                            }
                                        },
                                        onSpeakPhrase = { phrase -> voiceCoach.speak(phrase, slow = false) },
                                        onOpenPronunciation = {
                                            navController.navigate(ROUTE_PRONUNCIATION) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        composable(
                            route = ROUTE_LESSON_PATTERN,
                            arguments = listOf(navArgument("unitId") { type = NavType.StringType })
                        ) { entry ->
                            val unitId = entry.arguments?.getString("unitId").orEmpty()
                            val unit = ModalCurriculum.unitFor(unitId)
                            if (unit == null) {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            } else {
                                LessonScreen(
                                    unit = unit,
                                    onBack = { navController.popBackStack() },
                                    onSpeakPhrase = { text, slow -> voiceCoach.speak(text, slow = slow) },
                                    onCompleteUnit = { id, correctCount ->
                                        viewModel.completeUnit(id, correctCount)
                                    },
                                    onGoToChatWithCharacter = { charId ->
                                        viewModel.selectCharacter(charId)
                                        navController.navigate(ROUTE_AI_CHAT) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                        }

                        composable(ROUTE_PRONUNCIATION) {
                            PronunciationScreen(
                                voiceCoach = voiceCoach,
                                evalState = pronunciationEvalState,
                                onEvaluate = { modal, target, spoken ->
                                    viewModel.evaluatePronunciation(modal, target, spoken)
                                },
                                onResetEval = { viewModel.resetPronunciationEval() }
                            )
                        }

                        composable(ROUTE_AI_CHAT) {
                            val messages = (chatMessagesState as? UiState.Success)?.data.orEmpty()
                            AiChatScreen(
                                selectedCharacterId = selectedCharacterId,
                                allMessages = messages,
                                streamingReply = streamingAiReply,
                                isSending = isSendingChat,
                                chatError = chatError,
                                voiceCoach = voiceCoach,
                                onSelectCharacter = { charId -> viewModel.selectCharacter(charId) },
                                onSendMessage = { msg -> viewModel.sendChatMessage(msg) },
                                onResetConversation = { charId -> viewModel.resetConversation(charId) },
                                onDismissError = { viewModel.clearChatError() }
                            )
                        }

                        composable(ROUTE_PROGRESS) {
                            val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
                            ProgressScreen(
                                profile = activeProfile,
                                attempts = attempts,
                                onSelectAvatar = { emoji -> viewModel.updateAvatar(emoji) },
                                onSignOut = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
