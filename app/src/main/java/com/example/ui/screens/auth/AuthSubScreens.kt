package com.example.ui.screens.auth

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.auth.AuthRateLimiter
import com.example.data.auth.AuthValidators
import com.example.data.auth.CountryCode
import com.example.data.auth.SUPPORTED_COUNTRY_CODES
import com.example.data.firebase.findActivity
import com.example.data.firebase.reloadEmailVerificationStatus
import com.example.data.firebase.sendEmailVerificationSafe
import com.example.data.firebase.sendPasswordResetEmailSafe
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import com.example.ui.theme.KinoEmerald
import com.example.ui.theme.KinoViolet
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

@Composable
fun ForgotPasswordCard(
    initialEmail: String,
    onBackToLogin: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val rateLimiter = remember { AuthRateLimiter() }
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }
    var showErrors by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var confirmationMessage by remember { mutableStateOf<String?>(null) }
    var cooldown by remember { mutableIntStateOf(0) }

    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1000L)
            cooldown = (cooldown - 1).coerceAtLeast(0)
        }
    }

    val emailError = AuthValidators.validateEmail(email)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isKinoDarkSurface()) 0.92f else 0.98f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(KinoViolet.copy(alpha = 0.6f), KinoCyan.copy(alpha = 0.4f))),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AuthBadgePill(Icons.Rounded.LockReset, "ACCOUNT RECOVERY", KinoViolet)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Forgot your password?",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Enter your registered email address and we'll help you reset your password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it.take(160) },
                label = { Text("Registered Email Address") },
                placeholder = { Text("you@example.com") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = KinoCyan) },
                isError = showErrors && emailError != null,
                supportingText = if (showErrors && emailError != null) {
                    { Text(emailError) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(14.dp),
                colors = authFieldColors(KinoCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("forgot_email_input"),
            )

            if (confirmationMessage != null) {
                AuthNoticeBanner(
                    icon = Icons.Rounded.MarkEmailRead,
                    message = confirmationMessage.orEmpty(),
                    accent = KinoEmerald,
                )
            }

            if (errorMessage != null) {
                AuthErrorBanner(message = errorMessage.orEmpty(), onDismiss = { errorMessage = null })
            }

            Button(
                onClick = {
                    showErrors = true
                    errorMessage = null
                    confirmationMessage = null
                    if (emailError != null) return@Button
                    val remaining = rateLimiter.remainingCooldownSeconds()
                    if (remaining > 0) {
                        cooldown = remaining
                        return@Button
                    }
                    isLoading = true
                    val normalized = AuthValidators.normalizeEmail(email)
                    scope.launch {
                        val result = sendPasswordResetEmailSafe(normalized)
                        isLoading = false
                        val failure = result.exceptionOrNull()
                        when {
                            failure is FirebaseNetworkException || failure is FirebaseTooManyRequestsException -> {
                                errorMessage = AuthValidators.mapAuthErrorMessage(failure)
                                cooldown = rateLimiter.recordFailure().coerceAtLeast(15)
                            }
                            else -> {
                                // Non-enumerating generic response regardless of whether the account exists.
                                confirmationMessage =
                                    "If an account is registered for $normalized, we've sent a password reset link. Check your inbox and spam folder."
                                cooldown = 30
                            }
                        }
                    }
                },
                enabled = !isLoading && cooldown == 0,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KinoViolet, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("forgot_send_reset_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (cooldown > 0) "Resend in ${cooldown}s" else "Send Reset Link",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }

            TextButton(
                onClick = onBackToLogin,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("forgot_back_to_login_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Back to Log in")
            }
        }
    }
}

@Composable
fun VerifyEmailGateScreen(
    themeMode: com.example.ui.theme.ThemeMode,
    onCycleTheme: () -> Unit,
    registeredEmail: String,
    onVerified: () -> Unit,
    onSignOutToAuth: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AuthBackdrop()
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .widthIn(max = 500.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            AuthTopHeader(themeMode = themeMode, onCycleTheme = onCycleTheme)
            EmailVerificationCard(
                registeredEmail = registeredEmail,
                onVerified = onVerified,
                onChangeEmail = onSignOutToAuth,
                onBackToLogin = onSignOutToAuth,
            )
            AuthTrustStrip()
        }
    }
}

@Composable
fun EmailVerificationCard(
    registeredEmail: String,
    onVerified: () -> Unit,
    onChangeEmail: () -> Unit,
    onBackToLogin: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var resendCooldown by remember { mutableIntStateOf(0) }
    var isVerified by remember { mutableStateOf(Firebase.auth.currentUser?.isEmailVerified == true) }

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown = (resendCooldown - 1).coerceAtLeast(0)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isKinoDarkSurface()) 0.92f else 0.98f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(KinoCyan.copy(alpha = 0.55f), KinoEmerald.copy(alpha = 0.45f))),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AuthBadgePill(
                icon = if (isVerified) Icons.Rounded.CheckCircle else Icons.Rounded.MarkEmailRead,
                label = if (isVerified) "VERIFIED" else "EMAIL VERIFICATION",
                accent = if (isVerified) KinoEmerald else KinoCyan,
            )

            Text(
                text = "Verify Your Email",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )

            Text(
                text = if (registeredEmail.isNotBlank()) {
                    "We sent a verification link to\n$registeredEmail\nOpen the link, then refresh your status below."
                } else {
                    "Sign in with Google or an email account to verify your email address and unlock all KINO creator features."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (statusNote != null) {
                AuthNoticeBanner(Icons.Rounded.CheckCircle, statusNote.orEmpty(), KinoEmerald)
            }
            if (errorMessage != null) {
                AuthErrorBanner(errorMessage.orEmpty(), onDismiss = { errorMessage = null })
            }

            Button(
                onClick = {
                    errorMessage = null
                    statusNote = null
                    if (Firebase.auth.currentUser == null) {
                        errorMessage = "Please sign in first to refresh verification status."
                        return@Button
                    }
                    isLoading = true
                    scope.launch {
                        val result = reloadEmailVerificationStatus()
                        isLoading = false
                        result.onSuccess { verified ->
                            isVerified = verified
                            if (verified) {
                                statusNote = "Your email is verified! Welcome to KINO."
                                onVerified()
                            } else {
                                statusNote = "Not verified yet. Please click the link in your inbox and try again."
                            }
                        }.onFailure { err ->
                            errorMessage = AuthValidators.mapAuthErrorMessage(err)
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("verify_refresh_status_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp, color = Color.White)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("Refresh Verification Status", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }

            OutlinedButton(
                onClick = {
                    errorMessage = null
                    statusNote = null
                    if (Firebase.auth.currentUser == null) {
                        errorMessage = "Please sign in first before requesting a verification link."
                        return@OutlinedButton
                    }
                    isLoading = true
                    scope.launch {
                        val result = sendEmailVerificationSafe()
                        isLoading = false
                        result.onSuccess {
                            statusNote = "A fresh verification link has been sent."
                            resendCooldown = 60
                        }.onFailure { err ->
                            errorMessage = AuthValidators.mapAuthErrorMessage(err)
                        }
                    }
                },
                enabled = !isLoading && resendCooldown == 0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("verify_resend_email_button"),
            ) {
                Text(if (resendCooldown > 0) "Resend in ${resendCooldown}s" else "Resend Verification Email")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(
                    onClick = onChangeEmail,
                    modifier = Modifier.testTag("verify_change_email_button"),
                ) {
                    Text("Change Email")
                }
                TextButton(
                    onClick = onBackToLogin,
                    modifier = Modifier.testTag("verify_back_to_login_button"),
                ) {
                    Text("Return to Log in")
                }
            }
        }
    }
}

@Composable
fun PhoneVerificationCard(
    onPhoneAuthSuccess: () -> Unit,
    onBackToLogin: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rateLimiter = remember { AuthRateLimiter() }
    var selectedCountry by remember { mutableStateOf<CountryCode>(SUPPORTED_COUNTRY_CODES.first()) } // Ghana +233 default
    var showCountryDialog by remember { mutableStateOf(false) }
    var phoneLocal by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var countdown by remember { mutableIntStateOf(0) }
    var verified by remember { mutableStateOf(false) }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000L)
            countdown = (countdown - 1).coerceAtLeast(0)
        }
    }

    val sendOtp: () -> Unit = {
        errorMessage = null
        statusMessage = null
        val phoneErr = AuthValidators.validateRequiredPhone(selectedCountry, phoneLocal)
        if (phoneErr != null) {
            errorMessage = phoneErr
        } else {
            val remaining = rateLimiter.remainingCooldownSeconds()
            if (remaining > 0) {
                countdown = remaining
                errorMessage = "Please wait ${remaining}s before requesting another code."
            } else {
                val activity: Activity? = context.findActivity()
                if (activity == null) {
                    errorMessage = "Unable to start phone verification on this screen."
                } else {
                    val e164 = AuthValidators.formatE164Phone(selectedCountry, phoneLocal)
                    isLoading = true
                    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                            scope.launch {
                                try {
                                    Firebase.auth.signInWithCredential(credential).await()
                                    isLoading = false
                                    verified = true
                                    statusMessage = "Phone number verified!"
                                    onPhoneAuthSuccess()
                                } catch (e: Exception) {
                                    isLoading = false
                                    errorMessage = AuthValidators.mapAuthErrorMessage(e)
                                }
                            }
                        }

                        override fun onVerificationFailed(e: FirebaseException) {
                            isLoading = false
                            rateLimiter.recordFailure()
                            errorMessage = AuthValidators.mapAuthErrorMessage(e)
                        }

                        override fun onCodeSent(
                            id: String,
                            token: PhoneAuthProvider.ForceResendingToken,
                        ) {
                            isLoading = false
                            verificationId = id
                            resendToken = token
                            countdown = 60
                            statusMessage = "A 6-digit verification code was sent to $e164."
                        }
                    }

                    val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
                        .setPhoneNumber(e164)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(activity)
                        .setCallbacks(callbacks)
                    resendToken?.let { optionsBuilder.setForceResendingToken(it) }
                    try {
                        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
                    } catch (e: Exception) {
                        isLoading = false
                        errorMessage = AuthValidators.mapAuthErrorMessage(e)
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isKinoDarkSurface()) 0.92f else 0.98f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(KinoCoral.copy(alpha = 0.55f), KinoCyan.copy(alpha = 0.5f))),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AuthBadgePill(Icons.Rounded.PhoneAndroid, "PHONE VERIFICATION", KinoCyan)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Verify your number", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Enter your mobile number (including Ghana +233 or any supported country) to receive a 6-digit OTP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                CountryCodePickerButton(
                    selected = selectedCountry,
                    onClick = { showCountryDialog = true },
                )
                OutlinedTextField(
                    value = phoneLocal,
                    onValueChange = { raw -> phoneLocal = raw.filter { it.isDigit() || it == ' ' }.take(14) },
                    label = { Text("Phone Number") },
                    placeholder = { Text(if (selectedCountry.iso == "GH") "24 123 4567" else "Mobile number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(KinoCyan),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("phone_verify_number_input"),
                )
            }

            if (verificationId != null) {
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = { raw -> otpCode = raw.filter { it.isDigit() }.take(6) },
                    label = { Text("6-Digit OTP Code") },
                    placeholder = { Text("••••••") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Sms, contentDescription = null, tint = KinoCoral) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(KinoCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_verify_otp_input"),
                )
            }

            AuthNoticeBanner(
                icon = Icons.Rounded.PhoneAndroid,
                message = if (verified) "Verified" else "OTP codes are never stored in plain text. SMS delivery requires Phone Auth enabled in Firebase Console.",
                accent = if (verified) KinoEmerald else KinoCyan,
            )

            if (statusMessage != null) {
                AuthNoticeBanner(Icons.Rounded.CheckCircle, statusMessage.orEmpty(), KinoEmerald)
            }
            if (errorMessage != null) {
                AuthErrorBanner(errorMessage.orEmpty(), onDismiss = { errorMessage = null })
            }

            if (verificationId == null) {
                Button(
                    onClick = sendOtp,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KinoCyan, contentColor = Color(0xFF06161C)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("phone_send_code_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp, color = Color(0xFF06161C))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Send Verification Code", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            } else {
                Button(
                    onClick = {
                        errorMessage = null
                        val id = verificationId
                        if (id.isNullOrBlank() || otpCode.length != 6) {
                            errorMessage = "Enter the 6-digit verification code sent to your phone."
                            return@Button
                        }
                        isLoading = true
                        scope.launch {
                            try {
                                val credential = PhoneAuthProvider.getCredential(id, otpCode)
                                Firebase.auth.signInWithCredential(credential).await()
                                isLoading = false
                                verified = true
                                otpCode = "" // Wipe OTP from memory immediately
                                onPhoneAuthSuccess()
                            } catch (e: Exception) {
                                isLoading = false
                                otpCode = ""
                                rateLimiter.recordFailure()
                                errorMessage = AuthValidators.mapAuthErrorMessage(e)
                            }
                        }
                    },
                    enabled = !isLoading && otpCode.length == 6,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KinoCoral, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("phone_confirm_otp_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Verify Code", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }

                OutlinedButton(
                    onClick = sendOtp,
                    enabled = !isLoading && countdown == 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("phone_resend_code_button"),
                ) {
                    Text(if (countdown > 0) "Resend code in ${countdown}s" else "Resend Code")
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(
                    onClick = {
                        otpCode = ""
                        onBackToLogin()
                    },
                    modifier = Modifier.testTag("phone_back_to_login_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Back to Log in")
                }
            }
        }
    }

    if (showCountryDialog) {
        CountryCodePickerDialog(
            onSelect = { selectedCountry = it },
            onDismiss = { showCountryDialog = false },
        )
    }
}
