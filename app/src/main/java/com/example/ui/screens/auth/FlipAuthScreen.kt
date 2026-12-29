package com.example.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.auth.AuthRateLimiter
import com.example.data.auth.AuthValidators
import com.example.data.auth.CountryCode
import com.example.data.auth.SUPPORTED_COUNTRY_CODES
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.loginWithEmailPassword
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.registerWithEmailPassword
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AuthScreenRoute {
    FLIP_CARD,
    FORGOT_PASSWORD,
    EMAIL_VERIFICATION,
    PHONE_VERIFICATION,
}

@Composable
fun FlipAuthScreen(
    themeMode: ThemeMode,
    onCycleTheme: () -> Unit,
    autoSignInEnabled: Boolean,
    onSetAutoSignIn: (Boolean) -> Unit,
    onPrepareSignUpProfile: (PendingSignUpProfile?) -> Unit,
    onAuthSuccess: () -> Unit,
    initialIsLogin: Boolean = false,
    enableAutoSignInOnLaunch: Boolean = false,
    onBackToApp: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val loginRateLimiter = remember { AuthRateLimiter() }

    var activeScreen by rememberSaveable { mutableStateOf(AuthScreenRoute.FLIP_CARD) }
    var isLoginFace by rememberSaveable(initialIsLogin) { mutableStateOf(initialIsLogin) }

    // Sign-Up form state (preserved across validation errors; password cleared after submit/exit)
    var fullName by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var signUpEmail by rememberSaveable { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf<CountryCode>(SUPPORTED_COUNTRY_CODES.first()) }
    var phoneLocal by rememberSaveable { mutableStateOf("") }
    var dobUtcMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var gender by rememberSaveable { mutableStateOf("") }
    var customGender by rememberSaveable { mutableStateOf("") }
    var signUpPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }
    var acceptedPrivacy by rememberSaveable { mutableStateOf(false) }
    var showSignUpErrors by remember { mutableStateOf(false) }

    // Login form state
    var loginIdentifier by rememberSaveable { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginErrors by remember { mutableStateOf(false) }
    var loginCooldown by remember { mutableIntStateOf(0) }

    // Shared UI state
    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var activeSheet by remember { mutableStateOf<AuthSheetContent?>(null) }

    LaunchedEffect(loginCooldown) {
        if (loginCooldown > 0) {
            delay(1000L)
            loginCooldown = (loginCooldown - 1).coerceAtLeast(0)
        }
    }

    BackHandler(enabled = activeScreen != AuthScreenRoute.FLIP_CARD || onBackToApp != null) {
        statusMessage = null
        if (activeScreen != AuthScreenRoute.FLIP_CARD) {
            activeScreen = AuthScreenRoute.FLIP_CARD
        } else {
            onBackToApp?.invoke()
        }
    }

    LaunchedEffect(autoSignInEnabled, enableAutoSignInOnLaunch) {
        if (enableAutoSignInOnLaunch && autoSignInEnabled) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    onPrepareSignUpProfile(null)
                    onAuthSuccess()
                },
                onUnauthenticated = {},
            )
        }
    }

    val buildPendingProfile: () -> PendingSignUpProfile = {
        val resolvedGender = when {
            gender == "Custom" && customGender.isNotBlank() -> customGender.trim()
            else -> gender
        }
        val formattedPhone = AuthValidators.formatE164Phone(selectedCountry, phoneLocal)
        PendingSignUpProfile(
            displayName = fullName.trim(),
            username = AuthValidators.normalizeUsername(username),
            phoneNumber = formattedPhone,
            dateOfBirth = dobUtcMillis?.let { AuthValidators.formatDobIso(it) }.orEmpty(),
            gender = resolvedGender,
            termsAccepted = acceptedTerms,
            privacyAccepted = acceptedPrivacy,
        )
    }

    val launchGoogleSignIn: (PendingSignUpProfile?) -> Unit = { pendingProfile ->
        statusMessage = null
        isLoading = true
        onPrepareSignUpProfile(pendingProfile)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                signUpPassword = ""
                confirmPassword = ""
                loginPassword = ""
                loginRateLimiter.reset()
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                onPrepareSignUpProfile(null)
                statusMessage = AuthValidators.mapAuthErrorMessage(Exception(msg)).let {
                    if (msg.contains("default_web_client_id", ignoreCase = true)) {
                        "Google Sign-In configuration is unavailable right now. Please try again later."
                    } else it
                }
            },
            onAuthCancelled = {
                isLoading = false
                onPrepareSignUpProfile(null)
            },
        )
    }

    val switchFlipFace: (Boolean) -> Unit = { toLogin ->
        statusMessage = null
        activeScreen = AuthScreenRoute.FLIP_CARD
        isLoginFace = toLogin
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuthBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 500.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (onBackToApp != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBackToApp) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to profile",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = if (isLoginFace) "Back to KINO" else "Back to KINO",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            AuthTopHeader(themeMode = themeMode, onCycleTheme = onCycleTheme)

            AnimatedContent(
                targetState = activeScreen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "auth_route_transition",
            ) { screen ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (screen) {
                        AuthScreenRoute.FLIP_CARD -> {
                            AuthModeSwitcher(
                                isLoginSelected = isLoginFace,
                                onSelectSignUp = { switchFlipFace(false) },
                                onSelectLogin = { switchFlipFace(true) },
                            )

                            AnimatedContent(
                                targetState = isLoginFace,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "auth_mode_crossfade",
                            ) { showingLogin ->
                                if (!showingLogin) {
                                    SignUpCardFace(
                                        fullName = fullName,
                                        onFullNameChange = { fullName = it },
                                        username = username,
                                        onUsernameChange = { username = it },
                                        email = signUpEmail,
                                        onEmailChange = { signUpEmail = it },
                                        selectedCountry = selectedCountry,
                                        onSelectCountry = { selectedCountry = it },
                                        phoneLocal = phoneLocal,
                                        onPhoneLocalChange = { phoneLocal = it },
                                        dobUtcMillis = dobUtcMillis,
                                        onDobSelected = { dobUtcMillis = it },
                                        gender = gender,
                                        onGenderChange = { gender = it },
                                        customGender = customGender,
                                        onCustomGenderChange = { customGender = it },
                                        password = signUpPassword,
                                        onPasswordChange = { signUpPassword = it },
                                        confirmPassword = confirmPassword,
                                        onConfirmPasswordChange = { confirmPassword = it },
                                        acceptedTerms = acceptedTerms,
                                        onAcceptedTermsChange = { acceptedTerms = it },
                                        acceptedPrivacy = acceptedPrivacy,
                                        onAcceptedPrivacyChange = { acceptedPrivacy = it },
                                        showValidationErrors = showSignUpErrors,
                                        isLoading = isLoading,
                                        statusMessage = statusMessage,
                                        onDismissStatus = { statusMessage = null },
                                        onOpenTerms = { activeSheet = AuthSheetContent.TERMS },
                                        onOpenPrivacy = { activeSheet = AuthSheetContent.PRIVACY },
                                        onCreateAccountClick = {
                                            showSignUpErrors = true
                                            statusMessage = null
                                            val errors = listOfNotNull(
                                                AuthValidators.validateFullName(fullName),
                                                AuthValidators.validateUsername(username),
                                                AuthValidators.validateEmail(signUpEmail),
                                                AuthValidators.validateOptionalPhone(selectedCountry, phoneLocal),
                                                AuthValidators.validateDateOfBirth(dobUtcMillis),
                                                AuthValidators.evaluatePassword(signUpPassword).error,
                                                AuthValidators.validateConfirmPassword(signUpPassword, confirmPassword),
                                            )
                                            when {
                                                errors.isNotEmpty() -> {
                                                    statusMessage = errors.first()
                                                }
                                                !acceptedTerms -> {
                                                    statusMessage = "You must agree to KINO's Terms of Service."
                                                }
                                                !acceptedPrivacy -> {
                                                    statusMessage = "You must read and agree to KINO's Privacy Policy."
                                                }
                                                else -> {
                                                    val normalizedEmail = AuthValidators.normalizeEmail(signUpEmail)
                                                    val passwordToSend = signUpPassword
                                                    isLoading = true
                                                    onPrepareSignUpProfile(buildPendingProfile())
                                                    scope.launch {
                                                        val result = registerWithEmailPassword(
                                                            normalizedEmail = normalizedEmail,
                                                            password = passwordToSend,
                                                            displayName = fullName.trim(),
                                                        )
                                                        isLoading = false
                                                        signUpPassword = ""
                                                        confirmPassword = ""
                                                        result.onSuccess {
                                                            // MainActivity gates unverified email users onto VerifyEmailGateScreen automatically.
                                                            onAuthSuccess()
                                                        }.onFailure { err ->
                                                            onPrepareSignUpProfile(null)
                                                            statusMessage = AuthValidators.mapAuthErrorMessage(err)
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onGoogleSignUpClick = {
                                            statusMessage = null
                                            val profile = if (fullName.isNotBlank() || username.isNotBlank() || dobUtcMillis != null) {
                                                buildPendingProfile()
                                            } else null
                                            launchGoogleSignIn(profile)
                                        },
                                        onFlipToLogin = { switchFlipFace(true) },
                                        sheenAlpha = 0f,
                                    )
                                } else {
                                    LoginCardFace(
                                            identifier = loginIdentifier,
                                            onIdentifierChange = { loginIdentifier = it },
                                            password = loginPassword,
                                            onPasswordChange = { loginPassword = it },
                                            rememberMe = autoSignInEnabled,
                                            onRememberMeChange = onSetAutoSignIn,
                                            showValidationErrors = showLoginErrors,
                                            cooldownSeconds = loginCooldown,
                                            isLoading = isLoading,
                                            statusMessage = statusMessage,
                                            onDismissStatus = { statusMessage = null },
                                            onLoginClick = {
                                                showLoginErrors = true
                                                statusMessage = null
                                                val remaining = loginRateLimiter.remainingCooldownSeconds()
                                                if (remaining > 0) {
                                                    loginCooldown = remaining
                                                    return@LoginCardFace
                                                }
                                                val idErr = AuthValidators.validateEmailOrUsername(loginIdentifier)
                                                when {
                                                    idErr != null -> statusMessage = idErr
                                                    !loginIdentifier.contains("@") -> {
                                                        statusMessage =
                                                            "Please log in with your registered email address (username lookup requires a backend Cloud Function)."
                                                    }
                                                    loginPassword.isEmpty() -> statusMessage = "Password is required."
                                                    else -> {
                                                        val normalizedEmail = AuthValidators.normalizeEmail(loginIdentifier)
                                                        val passwordToSend = loginPassword
                                                        isLoading = true
                                                        onPrepareSignUpProfile(null)
                                                        scope.launch {
                                                            val result = loginWithEmailPassword(normalizedEmail, passwordToSend)
                                                            isLoading = false
                                                            loginPassword = ""
                                                            result.onSuccess {
                                                                loginRateLimiter.reset()
                                                                onAuthSuccess()
                                                            }.onFailure { err ->
                                                                val cooldown = loginRateLimiter.recordFailure()
                                                                if (cooldown > 0) loginCooldown = cooldown
                                                                statusMessage = AuthValidators.mapAuthErrorMessage(err)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            onForgotPasswordClick = {
                                                statusMessage = null
                                                activeScreen = AuthScreenRoute.FORGOT_PASSWORD
                                            },
                                            onGoogleSignInClick = { launchGoogleSignIn(null) },
                                            onPhoneSignInClick = {
                                                statusMessage = null
                                                activeScreen = AuthScreenRoute.PHONE_VERIFICATION
                                            },
                                            onOpenOtherOptions = { activeSheet = AuthSheetContent.OTHER_OPTIONS },
                                            onFlipToSignUp = { switchFlipFace(false) },
                                            sheenAlpha = 0f,
                                        )
                                }
                            }
                        }

                        AuthScreenRoute.FORGOT_PASSWORD -> {
                            ForgotPasswordCard(
                                initialEmail = if (loginIdentifier.contains("@")) loginIdentifier else signUpEmail,
                                onBackToLogin = { switchFlipFace(true) },
                            )
                        }

                        AuthScreenRoute.EMAIL_VERIFICATION -> {
                            EmailVerificationCard(
                                registeredEmail = AuthValidators.normalizeEmail(signUpEmail),
                                onVerified = onAuthSuccess,
                                onChangeEmail = { switchFlipFace(false) },
                                onBackToLogin = { switchFlipFace(true) },
                            )
                        }

                        AuthScreenRoute.PHONE_VERIFICATION -> {
                            PhoneVerificationCard(
                                onPhoneAuthSuccess = {
                                    onPrepareSignUpProfile(null)
                                    onAuthSuccess()
                                },
                                onBackToLogin = { switchFlipFace(true) },
                            )
                        }
                    }
                }
            }
        }
    }

    activeSheet?.let { sheet ->
        AuthInfoBottomSheet(content = sheet, onDismiss = { activeSheet = null })
    }
}
