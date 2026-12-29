package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.auth.AuthValidators
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import com.example.ui.theme.KinoViolet

@Composable
fun LoginCardFace(
    identifier: String,
    onIdentifierChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    rememberMe: Boolean,
    onRememberMeChange: (Boolean) -> Unit,
    showValidationErrors: Boolean,
    cooldownSeconds: Int,
    isLoading: Boolean,
    statusMessage: String?,
    onDismissStatus: () -> Unit,
    onLoginClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onPhoneSignInClick: () -> Unit,
    onOpenOtherOptions: () -> Unit,
    onFlipToSignUp: () -> Unit,
    sheenAlpha: Float,
) {
    val focusManager = LocalFocusManager.current
    var passwordVisible by remember { mutableStateOf(false) }

    val identifierError = AuthValidators.validateEmailOrUsername(identifier)
    val passwordError = if (password.isEmpty()) "Password is required." else null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isKinoDarkSurface()) 0.92f else 0.98f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(KinoCyan.copy(alpha = 0.6f), KinoViolet.copy(alpha = 0.4f), KinoCoral.copy(alpha = 0.3f)),
            ),
        ),
        shadowElevation = if (isKinoDarkSurface()) 0.dp else 10.dp,
    ) {
        Box {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AuthBadgePill(
                    icon = Icons.Rounded.LockOpen,
                    label = "SECURE LOG IN",
                    accent = KinoCyan,
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Welcome Back!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Log in to continue your KINO experience.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Email or Username field
                OutlinedTextField(
                    value = identifier,
                    onValueChange = { onIdentifierChange(it.take(160)) },
                    label = { Text("Email or Username") },
                    placeholder = { Text("you@example.com or @handle") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = KinoCyan) },
                    isError = showValidationErrors && identifierError != null,
                    supportingText = if (showValidationErrors && identifierError != null) {
                        { Text(identifierError) }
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
                        .testTag("auth_login_identifier_input"),
                )

                // Password field
                OutlinedTextField(
                    value = password,
                    onValueChange = { onPasswordChange(it.take(128)) },
                    label = { Text("Password") },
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
                    isError = showValidationErrors && passwordError != null,
                    supportingText = if (showValidationErrors && passwordError != null) {
                        { Text(passwordError) }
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
                        .testTag("auth_login_password_input"),
                )

                // Remember me + Forgot password?
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = onRememberMeChange,
                            colors = CheckboxDefaults.colors(checkedColor = KinoCyan),
                            modifier = Modifier.testTag("auth_remember_me_checkbox"),
                        )
                        Text(
                            text = "Remember me",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    TextButton(
                        onClick = onForgotPasswordClick,
                        modifier = Modifier.testTag("auth_forgot_password_button"),
                    ) {
                        Text(
                            text = "Forgot password?",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = KinoCyan,
                        )
                    }
                }

                if (cooldownSeconds > 0) {
                    AuthNoticeBanner(
                        icon = Icons.Rounded.Lock,
                        message = "Too many attempts. Please wait ${cooldownSeconds}s before trying again.",
                        accent = MaterialTheme.colorScheme.error,
                    )
                }

                if (statusMessage != null) {
                    AuthErrorBanner(message = statusMessage, onDismiss = onDismissStatus)
                }

                // LOG IN button
                Button(
                    onClick = onLoginClick,
                    enabled = !isLoading && cooldownSeconds == 0,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KinoViolet, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("auth_login_submit_button"),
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
                        text = if (cooldownSeconds > 0) "WAIT ${cooldownSeconds}s" else "LOG IN",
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
                    testTag = "auth_login_google_button",
                    onClick = onGoogleSignInClick,
                )

                TextButton(
                    onClick = onOpenOtherOptions,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("auth_provider_status_button"),
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(15.dp), tint = KinoCyan)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "View active sign-in providers",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                // Flip back to Sign Up
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "New to KINO?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = onFlipToSignUp,
                        modifier = Modifier.testTag("auth_flip_to_signup_button"),
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = KinoCoral)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Sign up",
                            color = KinoCoral,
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
}
