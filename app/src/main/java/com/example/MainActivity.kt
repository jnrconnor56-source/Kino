package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.FeedRepository
import com.example.data.firebase.KinoAiService
import com.example.data.firebase.KinoRepository
import com.example.data.firebase.MessagingRepository
import com.example.data.firebase.StorageRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.performSignOut
import com.example.data.local.KinoDatabase
import com.example.data.local.ThemePreferences
import com.example.ui.navigation.KinoBottomBar
import com.example.ui.navigation.KinoNavigationRail
import com.example.ui.navigation.KinoRoutes
import com.example.ui.screens.auth.AccountSuspendedScreen
import com.example.ui.screens.auth.FlipAuthScreen
import com.example.ui.screens.auth.PendingSignUpProfile
import com.example.ui.screens.auth.PostRegistrationOnboardingScreen
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.screens.auth.VerifyEmailGateScreen
import com.example.ui.screens.create.CreateStudioScreen
import com.example.ui.screens.create.CreateViewModel
import com.example.ui.screens.create.MusicLibraryScreen
import com.example.ui.screens.create.PublishScreen
import com.example.ui.screens.create.VideoEditorScreen
import com.example.ui.screens.discover.DiscoverScreen
import com.example.ui.screens.discover.DiscoverViewModel
import com.example.ui.screens.home.FeedViewModel
import com.example.ui.screens.home.HomeFeedScreen
import com.example.ui.screens.inbox.ChatScreen
import com.example.ui.screens.inbox.InboxScreen
import com.example.ui.screens.inbox.InboxViewModel
import com.example.ui.screens.profile.ConnectionsScreen
import com.example.ui.screens.profile.EditProfileScreen
import com.example.ui.screens.profile.GuestGatePromptScreen
import com.example.ui.screens.profile.GuestProfileScreen
import com.example.ui.screens.profile.OtherUserProfileScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.ProfileVideoViewerScreen
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.screens.profile.UserProfileViewModel
import com.example.ui.screens.studio.AdminDashboardScreen
import com.example.ui.screens.studio.CreatorStudioScreen
import com.example.ui.screens.studio.HelpScreen
import com.example.ui.screens.studio.LiveSessionsScreen
import com.example.ui.screens.studio.PrivacySettingsScreen
import com.example.ui.screens.studio.SecuritySettingsScreen
import com.example.ui.screens.studio.SettingsScreen
import com.example.ui.screens.studio.WalletScreen
import com.example.ui.theme.KinoTheme
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        val themePrefs = ThemePreferences(applicationContext)

        setContent {
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
            val dataSaver by themePrefs.dataSaver.collectAsStateWithLifecycle(initialValue = false)
            val defaultMuted by themePrefs.defaultMuted.collectAsStateWithLifecycle(initialValue = false)
            val videoQuality by themePrefs.videoQuality.collectAsStateWithLifecycle(initialValue = "Auto (Adaptive)")
            val autoSignInEnabled by themePrefs.autoSignInEnabled.collectAsStateWithLifecycle(initialValue = true)
            val postRegOnboardingComplete by themePrefs.postRegOnboardingComplete.collectAsStateWithLifecycle(initialValue = false)

            KinoTheme(themeMode = themeMode) {
                KinoRoot(
                    themePrefs = themePrefs,
                    themeMode = themeMode,
                    postRegOnboardingComplete = postRegOnboardingComplete,
                    dataSaver = dataSaver,
                    defaultMuted = defaultMuted,
                    videoQuality = videoQuality,
                    autoSignInEnabled = autoSignInEnabled,
                )
            }
        }
    }
}

private enum class GuestAuthMode {
    SIGN_IN,
    SIGN_UP,
}

@Composable
private fun KinoRoot(
    themePrefs: ThemePreferences,
    themeMode: ThemeMode,
    postRegOnboardingComplete: Boolean,
    dataSaver: Boolean,
    defaultMuted: Boolean,
    videoQuality: String,
    autoSignInEnabled: Boolean,
) {
    var splashDone by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingSignUpProfile by remember { mutableStateOf<PendingSignUpProfile?>(null) }
    var guestAuthMode by remember { mutableStateOf<GuestAuthMode?>(null) }
    val scope = rememberCoroutineScope()

    val cycleTheme: () -> Unit = {
        val next = when (themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        scope.launch { themePrefs.setThemeMode(next) }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser == null) {
                pendingSignUpProfile = null
            } else {
                guestAuthMode = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    var isEmailVerifiedState by remember(currentUser?.uid) {
        mutableStateOf(currentUser?.isEmailVerified == true)
    }
    val needsEmailVerification = remember(currentUser, isEmailVerifiedState) {
        val user = currentUser
        if (user == null) false
        else {
            val isPasswordUser = user.providerData.any { it.providerId == "password" }
            val isGoogleUser = user.providerData.any { it.providerId == "google.com" }
            isPasswordUser && !isGoogleUser && !user.isEmailVerified && !isEmailVerifiedState
        }
    }

    when {
        !splashDone -> SplashScreen(onFinished = { splashDone = true })
        currentUser == null && guestAuthMode != null -> FlipAuthScreen(
            themeMode = themeMode,
            onCycleTheme = cycleTheme,
            autoSignInEnabled = autoSignInEnabled,
            onSetAutoSignIn = { enabled -> scope.launch { themePrefs.setAutoSignInEnabled(enabled) } },
            initialIsLogin = guestAuthMode == GuestAuthMode.SIGN_IN,
            enableAutoSignInOnLaunch = false,
            onBackToApp = { guestAuthMode = null },
            onPrepareSignUpProfile = { profile -> pendingSignUpProfile = profile },
            onAuthSuccess = {
                val u = Firebase.auth.currentUser
                isEmailVerifiedState = u?.isEmailVerified == true
                guestAuthMode = null
                currentUser = u
            },
        )
        needsEmailVerification -> {
            val ctx = LocalContext.current
            val cm = remember(ctx) { CredentialManager.create(ctx) }
            VerifyEmailGateScreen(
                themeMode = themeMode,
                onCycleTheme = cycleTheme,
                registeredEmail = currentUser?.email.orEmpty(),
                onVerified = {
                    isEmailVerifiedState = true
                    currentUser = Firebase.auth.currentUser
                },
                onSignOutToAuth = {
                    isEmailVerifiedState = false
                    performSignOut(credentialManager = cm, scope = scope)
                },
            )
        }
        currentUser != null -> {
            val uid = currentUser!!.uid
            key(uid) {
                KinoAuthenticatedShell(
                    currentUserId = uid,
                    themePrefs = themePrefs,
                    themeMode = themeMode,
                    postRegOnboardingComplete = postRegOnboardingComplete,
                    dataSaver = dataSaver,
                    defaultMuted = defaultMuted,
                    videoQuality = videoQuality,
                    pendingSignUpProfile = pendingSignUpProfile,
                )
            }
        }
        else -> KinoGuestShell(
            themeMode = themeMode,
            defaultMuted = defaultMuted,
            onCycleTheme = cycleTheme,
            onOpenSignUp = { guestAuthMode = GuestAuthMode.SIGN_UP },
            onOpenSignIn = { guestAuthMode = GuestAuthMode.SIGN_IN },
        )
    }
}

@Composable
private fun KinoGuestShell(
    themeMode: ThemeMode,
    defaultMuted: Boolean,
    onCycleTheme: () -> Unit,
    onOpenSignUp: () -> Unit,
    onOpenSignIn: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val databaseId = remember(appContext) { appContext.getString(R.string.firestore_database_id) }
    val db = remember(databaseId) { FirebaseFirestore.getInstance(databaseId) }
    val localDb = remember(appContext) { KinoDatabase.getInstance(appContext) }
    val kinoRepo = remember(db) { KinoRepository(db) }
    val feedRepo = remember(db) { FeedRepository(db) }
    val messagingRepo = remember(db) { MessagingRepository(db) }
    val aiService = remember { KinoAiService() }

    val feedVm: FeedViewModel = viewModel(
        key = "feed_guest",
        factory = viewModelFactory {
            initializer { FeedViewModel(feedRepo, kinoRepo, messagingRepo, aiService, localDb, currentUserId = "") }
        },
    )
    val discoverVm: DiscoverViewModel = viewModel(
        key = "discover_guest",
        factory = viewModelFactory {
            initializer { DiscoverViewModel(feedRepo, kinoRepo, aiService, localDb, currentUserId = "") }
        },
    )

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: KinoRoutes.HOME
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val topLevelRoutes = setOf(KinoRoutes.HOME, KinoRoutes.DISCOVER, KinoRoutes.INBOX, KinoRoutes.PROFILE)
    val showChrome = currentRoute in topLevelRoutes

    val navigateTab: (String) -> Unit = { route ->
        if (route == KinoRoutes.CREATE) {
            scope.launch {
                val res = snackbarHostState.showSnackbar(
                    message = "Open Profile and sign in or sign up to post videos.",
                    actionLabel = "Profile",
                    duration = SnackbarDuration.Short,
                )
                if (res == SnackbarResult.ActionPerformed) {
                    navController.navigate(KinoRoutes.PROFILE) {
                        popUpTo(KinoRoutes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        } else {
            navController.navigate(route) {
                popUpTo(KinoRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val promptProfileAuth: (String) -> Unit = { msg ->
        scope.launch {
            val res = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = "Profile",
                duration = SnackbarDuration.Short,
            )
            if (res == SnackbarResult.ActionPerformed) {
                navigateTab(KinoRoutes.PROFILE)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !isExpanded) {
                    KinoBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = navigateTab,
                        darkOverlay = currentRoute == KinoRoutes.HOME,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (showChrome && !isExpanded && currentRoute != KinoRoutes.HOME) innerPadding.calculateBottomPadding() else 0.dp),
            ) {
                if (showChrome && isExpanded) {
                    KinoNavigationRail(currentRoute = currentRoute, onNavigate = navigateTab)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .padding(bottom = if (currentRoute == KinoRoutes.HOME && showChrome && !isExpanded) innerPadding.calculateBottomPadding() else 0.dp),
                ) {
                    NavHost(navController = navController, startDestination = KinoRoutes.HOME) {
                        composable(KinoRoutes.HOME) {
                            HomeFeedScreen(
                                viewModel = feedVm,
                                defaultMuted = defaultMuted,
                                onCreateClick = { promptProfileAuth("Open Profile and sign in or sign up to post videos.") },
                                onOpenLiveClick = { promptProfileAuth("Sign in from Profile to join or start Live streams.") },
                                onOpenUserProfile = { promptProfileAuth("Sign in from Profile to view creator profiles.") },
                                onShowMessage = { msg -> promptProfileAuth(msg) },
                            )
                        }
                        composable(KinoRoutes.DISCOVER) {
                            DiscoverScreen(
                                viewModel = discoverVm,
                                onOpenLive = { promptProfileAuth("Sign in from Profile to join Live streams.") },
                                onOpenMusicLibrary = { promptProfileAuth("Sign in from Profile to browse and attach sounds.") },
                                onOpenFeed = { navigateTab(KinoRoutes.HOME) },
                                onOpenUserProfile = { promptProfileAuth("Sign in from Profile to view creator profiles.") },
                            )
                        }
                        composable(KinoRoutes.INBOX) {
                            GuestGatePromptScreen(
                                topTitle = "Inbox",
                                icon = Icons.Rounded.Notifications,
                                heading = "Messages & activity",
                                description = "Open Profile to sign in or create an account to view activity and messages.",
                                onGoToProfile = { navigateTab(KinoRoutes.PROFILE) },
                            )
                        }
                        composable(KinoRoutes.PROFILE) {
                            GuestProfileScreen(
                                themeMode = themeMode,
                                onCycleTheme = onCycleTheme,
                                onOpenHelp = { navController.navigate(KinoRoutes.HELP) },
                                onSignUpClick = onOpenSignUp,
                                onSignInClick = onOpenSignIn,
                            )
                        }
                        composable(KinoRoutes.HELP) {
                            HelpScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KinoAuthenticatedShell(
    currentUserId: String,
    themePrefs: ThemePreferences,
    themeMode: ThemeMode,
    postRegOnboardingComplete: Boolean,
    dataSaver: Boolean,
    defaultMuted: Boolean,
    videoQuality: String,
    pendingSignUpProfile: PendingSignUpProfile?,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val databaseId = remember(appContext) { appContext.getString(R.string.firestore_database_id) }
    val db = remember(databaseId) { FirebaseFirestore.getInstance(databaseId) }
    val localDb = remember(appContext) { KinoDatabase.getInstance(appContext) }
    val kinoRepo = remember(db) { KinoRepository(db) }
    val feedRepo = remember(db) { FeedRepository(db) }
    val messagingRepo = remember(db) { MessagingRepository(db) }
    val storageRepo = remember { StorageRepository() }
    val aiService = remember { KinoAiService() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val feedVm: FeedViewModel = viewModel(
        key = "feed_$currentUserId",
        factory = viewModelFactory {
            initializer { FeedViewModel(feedRepo, kinoRepo, messagingRepo, aiService, localDb, currentUserId) }
        },
    )
    val discoverVm: DiscoverViewModel = viewModel(
        key = "discover_$currentUserId",
        factory = viewModelFactory {
            initializer { DiscoverViewModel(feedRepo, kinoRepo, aiService, localDb, currentUserId) }
        },
    )
    val createVm: CreateViewModel = viewModel(
        key = "create_$currentUserId",
        factory = viewModelFactory {
            initializer { CreateViewModel(feedRepo, kinoRepo, aiService, localDb, currentUserId, storageRepo) }
        },
    )
    val inboxVm: InboxViewModel = viewModel(
        key = "inbox_$currentUserId",
        factory = viewModelFactory {
            initializer { InboxViewModel(messagingRepo, kinoRepo, currentUserId) }
        },
    )
    val profileVm: ProfileViewModel = viewModel(
        key = "profile_$currentUserId",
        factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    kinoRepo = kinoRepo,
                    feedRepo = feedRepo,
                    aiService = aiService,
                    localDb = localDb,
                    currentUserId = currentUserId,
                    pendingSignUpProfile = pendingSignUpProfile,
                    storageRepo = storageRepo,
                )
            }
        },
    )

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: KinoRoutes.HOME
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val currentProfile by profileVm.profile.collectAsStateWithLifecycle()

    // Gate suspended or disabled accounts immediately.
    val status = currentProfile?.accountStatus ?: "active"
    if (status == "suspended" || status == "disabled") {
        AccountSuspendedScreen(
            status = status,
            onSignOut = { performSignOut(credentialManager = credentialManager, scope = scope) },
        )
        return
    }

    // 5-step post-registration onboarding after first verified sign-in.
    if (!postRegOnboardingComplete) {
        PostRegistrationOnboardingScreen(
            viewModel = profileVm,
            themeMode = themeMode,
            onSelectTheme = { m -> scope.launch { themePrefs.setThemeMode(m) } },
            onFinish = { scope.launch { themePrefs.setPostRegOnboardingComplete(true) } },
        )
        return
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val topLevelRoutes = setOf(KinoRoutes.HOME, KinoRoutes.DISCOVER, KinoRoutes.INBOX, KinoRoutes.PROFILE)
    val showChrome = currentRoute in topLevelRoutes

    val navigateTab: (String) -> Unit = { route ->
        if (route == KinoRoutes.CREATE) {
            navController.navigate(KinoRoutes.CREATE)
        } else {
            navController.navigate(route) {
                popUpTo(KinoRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !isExpanded) {
                    KinoBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = navigateTab,
                        darkOverlay = currentRoute == KinoRoutes.HOME,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (showChrome && !isExpanded && currentRoute != KinoRoutes.HOME) innerPadding.calculateBottomPadding() else 0.dp),
            ) {
                if (showChrome && isExpanded) {
                    KinoNavigationRail(currentRoute = currentRoute, onNavigate = navigateTab)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .padding(bottom = if (currentRoute == KinoRoutes.HOME && showChrome && !isExpanded) innerPadding.calculateBottomPadding() else 0.dp),
                ) {
                    NavHost(navController = navController, startDestination = KinoRoutes.HOME) {
                        composable(KinoRoutes.HOME) {
                            HomeFeedScreen(
                                viewModel = feedVm,
                                defaultMuted = defaultMuted,
                                onCreateClick = { navController.navigate(KinoRoutes.CREATE) },
                                onOpenLiveClick = { navController.navigate(KinoRoutes.LIVE) },
                                onOpenUserProfile = { targetId ->
                                    if (targetId == currentUserId) {
                                        navigateTab(KinoRoutes.PROFILE)
                                    } else {
                                        navController.navigate(KinoRoutes.userProfileRoute(targetId))
                                    }
                                },
                                onShowMessage = showMessage,
                            )
                        }
                        composable(KinoRoutes.DISCOVER) {
                            DiscoverScreen(
                                viewModel = discoverVm,
                                onOpenLive = { navController.navigate(KinoRoutes.LIVE) },
                                onOpenMusicLibrary = { navController.navigate(KinoRoutes.MUSIC_LIBRARY) },
                                onOpenFeed = { navigateTab(KinoRoutes.HOME) },
                                onOpenUserProfile = { targetId ->
                                    if (targetId == currentUserId) {
                                        navigateTab(KinoRoutes.PROFILE)
                                    } else {
                                        navController.navigate(KinoRoutes.userProfileRoute(targetId))
                                    }
                                },
                            )
                        }
                        composable(KinoRoutes.CREATE) {
                            CreateStudioScreen(
                                viewModel = createVm,
                                onClose = { navController.popBackStack() },
                                onOpenEditor = { navController.navigate(KinoRoutes.EDITOR) },
                                onOpenMusicLibrary = { navController.navigate(KinoRoutes.MUSIC_LIBRARY) },
                                onOpenPublish = { navController.navigate(KinoRoutes.PUBLISH) },
                            )
                        }
                        composable(KinoRoutes.EDITOR) {
                            VideoEditorScreen(
                                viewModel = createVm,
                                onBack = { navController.popBackStack() },
                                onNextPublish = { navController.navigate(KinoRoutes.PUBLISH) },
                            )
                        }
                        composable(KinoRoutes.MUSIC_LIBRARY) {
                            MusicLibraryScreen(
                                viewModel = createVm,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(KinoRoutes.PUBLISH) {
                            PublishScreen(
                                viewModel = createVm,
                                onBack = { navController.popBackStack() },
                                onPublished = {
                                    navController.navigate(KinoRoutes.HOME) {
                                        popUpTo(KinoRoutes.HOME) { inclusive = true }
                                    }
                                },
                                onShowMessage = showMessage,
                            )
                        }
                        composable(KinoRoutes.INBOX) {
                            InboxScreen(
                                viewModel = inboxVm,
                                onOpenChat = { convId -> navController.navigate(KinoRoutes.chatRoute(convId)) },
                            )
                        }
                        composable(
                            route = KinoRoutes.CHAT,
                            arguments = listOf(navArgument("convId") { type = NavType.StringType }),
                        ) { entry ->
                            val convId = entry.arguments?.getString("convId").orEmpty()
                            ChatScreen(
                                conversationId = convId,
                                viewModel = inboxVm,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(KinoRoutes.PROFILE) {
                            ProfileScreen(
                                viewModel = profileVm,
                                onEditProfile = { navController.navigate(KinoRoutes.EDIT_PROFILE) },
                                onOpenConnections = { uid, tab ->
                                    navController.navigate(KinoRoutes.connectionsRoute(uid, tab))
                                },
                                onOpenVideoViewer = { uid, tab, postId ->
                                    navController.navigate(KinoRoutes.profileVideoViewerRoute(uid, tab, postId))
                                },
                                onOpenCreatorStudio = { navController.navigate(KinoRoutes.CREATOR_STUDIO) },
                                onOpenWallet = { navController.navigate(KinoRoutes.WALLET) },
                                onOpenLive = { navController.navigate(KinoRoutes.LIVE) },
                                onOpenSettings = { navController.navigate(KinoRoutes.SETTINGS) },
                                onOpenAdmin = { navController.navigate(KinoRoutes.ADMIN) },
                                onLoadDraftToPublish = { draft ->
                                    createVm.loadDraft(draft)
                                    navController.navigate(KinoRoutes.EDITOR)
                                },
                            )
                        }
                        composable(
                            route = KinoRoutes.USER_PROFILE,
                            arguments = listOf(navArgument("userId") { type = NavType.StringType }),
                        ) { entry ->
                            val targetUid = entry.arguments?.getString("userId").orEmpty()
                            val userVm: UserProfileViewModel = viewModel(
                                key = "user_profile_${currentUserId}_$targetUid",
                                factory = viewModelFactory {
                                    initializer {
                                        UserProfileViewModel(
                                            targetUserId = targetUid,
                                            currentUserId = currentUserId,
                                            kinoRepo = kinoRepo,
                                            feedRepo = feedRepo,
                                            messagingRepo = messagingRepo,
                                        )
                                    }
                                },
                            )
                            OtherUserProfileScreen(
                                viewModel = userVm,
                                onBack = { navController.popBackStack() },
                                onOpenConnections = { uid, tab ->
                                    navController.navigate(KinoRoutes.connectionsRoute(uid, tab))
                                },
                                onOpenVideoViewer = { uid, tab, postId ->
                                    navController.navigate(KinoRoutes.profileVideoViewerRoute(uid, tab, postId))
                                },
                                onOpenChat = { convId ->
                                    navController.navigate(KinoRoutes.chatRoute(convId))
                                },
                            )
                        }
                        composable(
                            route = KinoRoutes.PROFILE_VIDEO_VIEWER,
                            arguments = listOf(
                                navArgument("userId") { type = NavType.StringType },
                                navArgument("sourceTab") { type = NavType.StringType },
                                navArgument("startPostId") { type = NavType.StringType },
                            ),
                        ) { entry ->
                            val ownerUid = entry.arguments?.getString("userId").orEmpty()
                            val sourceTab = entry.arguments?.getString("sourceTab").orEmpty()
                            val startPostId = entry.arguments?.getString("startPostId").orEmpty()
                            ProfileVideoViewerScreen(
                                ownerUserId = ownerUid,
                                sourceTab = sourceTab,
                                startPostId = startPostId,
                                currentUserId = currentUserId,
                                defaultMuted = defaultMuted,
                                feedRepo = feedRepo,
                                kinoRepo = kinoRepo,
                                storageRepo = storageRepo,
                                feedVm = feedVm,
                                profileVm = profileVm,
                                onOpenUserProfile = { targetId ->
                                    if (targetId == currentUserId) navigateTab(KinoRoutes.PROFILE)
                                    else navController.navigate(KinoRoutes.userProfileRoute(targetId))
                                },
                                onShowMessage = showMessage,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(KinoRoutes.EDIT_PROFILE) {
                            EditProfileScreen(viewModel = profileVm, onBack = { navController.popBackStack() })
                        }
                        composable(
                            route = KinoRoutes.CONNECTIONS,
                            arguments = listOf(
                                navArgument("userId") { type = NavType.StringType },
                                navArgument("initialTab") { type = NavType.IntType },
                            ),
                        ) { entry ->
                            val targetUid = entry.arguments?.getString("userId").orEmpty()
                            val initialTab = entry.arguments?.getInt("initialTab") ?: 0
                            if (targetUid == currentUserId || targetUid.isBlank()) {
                                val followers by profileVm.followers.collectAsStateWithLifecycle()
                                val following by profileVm.following.collectAsStateWithLifecycle()
                                ConnectionsScreen(
                                    followers = followers,
                                    following = following,
                                    title = "Connections",
                                    initialTab = initialTab,
                                    onOpenUserProfile = { uid ->
                                        if (uid == currentUserId) navigateTab(KinoRoutes.PROFILE)
                                        else navController.navigate(KinoRoutes.userProfileRoute(uid))
                                    },
                                    onBack = { navController.popBackStack() },
                                )
                            } else {
                                val otherVm: UserProfileViewModel = viewModel(
                                    key = "conn_${currentUserId}_$targetUid",
                                    factory = viewModelFactory {
                                        initializer {
                                            UserProfileViewModel(targetUid, currentUserId, kinoRepo, feedRepo, messagingRepo)
                                        }
                                    },
                                )
                                val followers by otherVm.followers.collectAsStateWithLifecycle()
                                val following by otherVm.following.collectAsStateWithLifecycle()
                                val otherProf by otherVm.profile.collectAsStateWithLifecycle()
                                ConnectionsScreen(
                                    followers = followers,
                                    following = following,
                                    title = "@${otherProf?.username?.ifBlank { "creator" } ?: "creator"}",
                                    initialTab = initialTab,
                                    onOpenUserProfile = { uid ->
                                        if (uid == currentUserId) navigateTab(KinoRoutes.PROFILE)
                                        else navController.navigate(KinoRoutes.userProfileRoute(uid))
                                    },
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                        composable(KinoRoutes.CREATOR_STUDIO) {
                            CreatorStudioScreen(viewModel = profileVm, onBack = { navController.popBackStack() })
                        }
                        composable(KinoRoutes.WALLET) {
                            WalletScreen(viewModel = profileVm, onBack = { navController.popBackStack() })
                        }
                        composable(KinoRoutes.LIVE) {
                            LiveSessionsScreen(viewModel = profileVm, onBack = { navController.popBackStack() })
                        }
                        composable(KinoRoutes.SETTINGS) {
                            SettingsScreen(
                                themeMode = themeMode,
                                dataSaver = dataSaver,
                                defaultMuted = defaultMuted,
                                videoQuality = videoQuality,
                                onSelectTheme = { m -> scope.launch { themePrefs.setThemeMode(m) } },
                                onSetDataSaver = { v -> scope.launch { themePrefs.setDataSaver(v) } },
                                onSetDefaultMuted = { v -> scope.launch { themePrefs.setDefaultMuted(v) } },
                                onSetVideoQuality = { q -> scope.launch { themePrefs.setVideoQuality(q) } },
                                onResetRecommendations = {
                                    profileVm.resetWatchHistory()
                                    showMessage("Watch & search history cleared")
                                },
                                onOpenPrivacy = { navController.navigate(KinoRoutes.PRIVACY) },
                                onOpenSecurity = { navController.navigate(KinoRoutes.SECURITY) },
                                onOpenHelp = { navController.navigate(KinoRoutes.HELP) },
                                onSignOut = {
                                    performSignOut(credentialManager = credentialManager, scope = scope)
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(KinoRoutes.PRIVACY) {
                            PrivacySettingsScreen(viewModel = profileVm, onBack = { navController.popBackStack() })
                        }
                        composable(KinoRoutes.SECURITY) {
                            SecuritySettingsScreen(
                                viewModel = profileVm,
                                onSignOut = {
                                    performSignOut(credentialManager = credentialManager, scope = scope)
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable(KinoRoutes.HELP) {
                            HelpScreen(onBack = { navController.popBackStack() })
                        }
                        composable(KinoRoutes.ADMIN) {
                            AdminDashboardScreen(viewModel = profileVm, onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
