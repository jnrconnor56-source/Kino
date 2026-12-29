package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.auth.AuthValidators
import com.example.data.auth.CountryCode
import com.example.data.auth.KINO_GENDER_OPTIONS
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import com.example.ui.theme.KinoEmerald
import com.example.ui.theme.KinoViolet

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SignUpCardFace(
    fullName: String,
    onFullNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    selectedCountry: CountryCode,
    onSelectCountry: (CountryCode) -> Unit,
    phoneLocal: String,
    onPhoneLocalChange: (String) -> Unit,
    dobUtcMillis: Long?,
    onDobSelected: (Long) -> Unit,
    gender: String,
    onGenderChange: (String) -> Unit,
    customGender: String,
    onCustomGenderChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    acceptedTerms: Boolean,
    onAcceptedTermsChange: (Boolean) -> Unit,
    acceptedPrivacy: Boolean,
    onAcceptedPrivacyChange: (Boolean) -> Unit,
    showValidationErrors: Boolean,
    isLoading: Boolean,
    statusMessage: String?,
    onDismissStatus: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onGoogleSignUpClick: () -> Unit,
    onFlipToLogin: () -> Unit,
    sheenAlpha: Float,
) {
    val focusManager = LocalFocusManager.current
    var showCountryDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }

    val nameError = AuthValidators.validateFullName(fullName)
    val usernameError = AuthValidators.validateUsername(username)
    val emailError = AuthValidators.validateEmail(email)
    val phoneError = AuthValidators.validateOptionalPhone(selectedCountry, phoneLocal)
    val dobError = AuthValidators.validateDateOfBirth(dobUtcMillis)
    val passwordEval = AuthValidators.evaluatePassword(password)
    val confirmError = AuthValidators.validateConfirmPassword(password, confirmPassword)
    val formattedDob = remember(dobUtcMillis) { dobUtcMillis?.let { AuthValidators.formatDobIso(it) }.orEmpty() }
    val computedAge = remember(dobUtcMillis) { dobUtcMillis?.let { AuthValidators.calculateAgeYears(it) } }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isKinoDarkSurface()) 0.92f else 0.98f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(KinoCoral.copy(alpha = 0.55f), KinoViolet.copy(alpha = 0.35f), KinoCyan.copy(alpha = 0.35f)),
            ),
        ),
        shadowElevation = if (isKinoDarkSurface()) 0.dp else 10.dp,
    ) {
        Box {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                AuthBadgePill(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "CREATE ACCOUNT",
                    accent = KinoCoral,
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Join KINO",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Create your account and start sharing your world.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // 1. Full Name
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { onFullNameChange(it.take(60)) },
                    label = { Text("Full Name *") },
                    placeholder = { Text("e.g. Ama Mensah") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = KinoCoral) },
                    isError = showValidationErrors && nameError != null,
                    supportingText = if (showValidationErrors && nameError != null) {
                        { Text(nameError) }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(KinoCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_signup_fullname_input"),
                )

                // 2. Username with live format/reserved indicator
                OutlinedTextField(
                    value = username,
                    onValueChange = { onUsernameChange(AuthValidators.sanitizeUsernameInput(it)) },
                    label = { Text("Username *") },
                    placeholder = { Text("ama.creates") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null, tint = KinoViolet) },
                    trailingIcon = {
                        when {
                            username.isEmpty() -> Unit
                            usernameError == null -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Username format valid",
                                tint = KinoEmerald,
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Username unavailable or invalid",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                    isError = (username.isNotEmpty() || showValidationErrors) && usernameError != null,
                    supportingText = {
                        when {
                            (username.isNotEmpty() || showValidationErrors) && usernameError != null ->
                                Text(usernameError, color = MaterialTheme.colorScheme.error)
                            username.isNotEmpty() ->
                                Text("Format looks great — uniqueness verified on account creation.", color = KinoEmerald)
                            else ->
                                Text("3–20 chars: letters, numbers, _ and .")
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(KinoViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_signup_username_input"),
                )

                // 3. Email Address
                OutlinedTextField(
                    value = email,
                    onValueChange = { onEmailChange(it.take(160)) },
                    label = { Text("Email Address *") },
                    placeholder = { Text("you@example.com") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = KinoCyan) },
                    isError = (email.isNotEmpty() && showValidationErrors && emailError != null) || (showValidationErrors && emailError != null),
                    supportingText = if (showValidationErrors && emailError != null) {
                        { Text(emailError) }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(KinoCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_signup_email_input"),
                )

                // 4. Optional Phone Number with Ghana (+233) & international country code picker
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
                        onValueChange = { raw -> onPhoneLocalChange(raw.filter { it.isDigit() || it == ' ' }.take(14)) },
                        label = { Text("Phone (optional)") },
                        placeholder = { Text(if (selectedCountry.iso == "GH") "24 123 4567" else "Phone number") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        isError = phoneLocal.isNotBlank() && phoneError != null,
                        supportingText = if (phoneLocal.isNotBlank() && phoneError != null) {
                            { Text(phoneError) }
                        } else null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(KinoCyan),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_signup_phone_input"),
                    )
                }

                // 5. Date of Birth (Calendar Picker, no future dates, 13+ check)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = if (formattedDob.isNotEmpty() && computedAge != null) {
                            "$formattedDob  (Age $computedAge)"
                        } else {
                            formattedDob
                        },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Date of Birth *") },
                        placeholder = { Text("Tap to pick date") },
                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = KinoCoral) },
                        isError = showValidationErrors && dobError != null,
                        supportingText = if ((dobUtcMillis != null || showValidationErrors) && dobError != null) {
                            { Text(dobError, color = MaterialTheme.colorScheme.error) }
                        } else {
                            { Text("Minimum age 13+ required.") }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(KinoCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_signup_dob_input"),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(bottom = 18.dp)
                            .clickable { showDatePicker = true }
                            .testTag("auth_signup_dob_button"),
                    )
                }

                // 6. Optional Gender
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Gender (optional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        KINO_GENDER_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = gender == option,
                                onClick = { onGenderChange(if (gender == option) "" else option) },
                                label = { Text(option, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                    if (gender == "Custom") {
                        OutlinedTextField(
                            value = customGender,
                            onValueChange = { onCustomGenderChange(it.take(36)) },
                            label = { Text("Specify (optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = authFieldColors(KinoViolet),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // 7. Password + live strength evaluation
                OutlinedTextField(
                    value = password,
                    onValueChange = { onPasswordChange(it.take(128)) },
                    label = { Text("Password *") },
                    placeholder = { Text("Strong password") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = KinoViolet) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = showValidationErrors && passwordEval.error != null,
                    supportingText = if (showValidationErrors && passwordEval.error != null) {
                        { Text(passwordEval.error) }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(KinoViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_signup_password_input"),
                )
                if (password.isNotEmpty() || showValidationErrors) {
                    PasswordStrengthBar(evaluation = passwordEval)
                }

                // 8. Confirm Password
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { onConfirmPasswordChange(it.take(128)) },
                    label = { Text("Confirm Password *") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = KinoViolet) },
                    trailingIcon = {
                        IconButton(onClick = { confirmVisible = !confirmVisible }) {
                            Icon(
                                imageVector = if (confirmVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (confirmVisible) "Hide confirm password" else "Show confirm password",
                            )
                        }
                    },
                    visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = (confirmPassword.isNotEmpty() || showValidationErrors) && confirmError != null,
                    supportingText = if ((confirmPassword.isNotEmpty() || showValidationErrors) && confirmError != null) {
                        { Text(confirmError) }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(KinoViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_signup_confirm_password_input"),
                )

                // Required unchecked consent checkboxes
                ConsentCheckboxRow(
                    checked = acceptedTerms,
                    onCheckedChange = onAcceptedTermsChange,
                    prefix = "I agree to KINO's ",
                    linkLabel = "Terms of Service",
                    onLinkClick = onOpenTerms,
                    testTag = "auth_terms_checkbox",
                )
                ConsentCheckboxRow(
                    checked = acceptedPrivacy,
                    onCheckedChange = onAcceptedPrivacyChange,
                    prefix = "I have read and agree to KINO's ",
                    linkLabel = "Privacy Policy",
                    onLinkClick = onOpenPrivacy,
                    testTag = "auth_privacy_checkbox",
                )

                if (statusMessage != null) {
                    AuthErrorBanner(message = statusMessage, onDismiss = onDismissStatus)
                }

                // Prominent CREATE ACCOUNT button
                Button(
                    onClick = onCreateAccountClick,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KinoCoral, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("auth_create_account_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = Color.White,
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = "CREATE ACCOUNT",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Text("OR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }

                GoogleContinueButton(
                    text = "Continue with Google",
                    isLoading = isLoading,
                    testTag = "auth_signup_google_button",
                    onClick = onGoogleSignUpClick,
                )

                // Existing account flip link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Already have an account?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = onFlipToLogin,
                        modifier = Modifier.testTag("auth_flip_to_login_button"),
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Log in",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }

            if (sheenAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = sheenAlpha), Color.Transparent),
                            ),
                        ),
                )
            }
        }
    }

    if (showCountryDialog) {
        CountryCodePickerDialog(
            onSelect = onSelectCountry,
            onDismiss = { showCountryDialog = false },
        )
    }

    if (showDatePicker) {
        val nowMillis = remember { System.currentTimeMillis() }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dobUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= nowMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDobSelected)
                        showDatePicker = false
                    },
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun ConsentCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    prefix: String,
    linkLabel: String,
    onLinkClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = KinoCoral),
            modifier = Modifier.testTag(testTag),
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = prefix,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = linkLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .clickable(onClick = onLinkClick)
                    .padding(vertical = 12.dp),
            )
        }
    }
}
