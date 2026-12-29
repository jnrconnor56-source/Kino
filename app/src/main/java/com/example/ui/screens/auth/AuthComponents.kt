package com.example.ui.screens.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.auth.CountryCode
import com.example.data.auth.PasswordEvaluation
import com.example.data.auth.PasswordStrength
import com.example.data.auth.SUPPORTED_COUNTRY_CODES
import com.example.ui.components.KinoLogoMark
import com.example.ui.theme.KinoAmber
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import com.example.ui.theme.KinoEmerald
import com.example.ui.theme.KinoViolet
import com.example.ui.theme.ThemeMode

/**
 * Non-sensitive registration draft held briefly in memory during Google identity verification.
 * Passwords are NEVER placed in this object or stored anywhere on device or Firestore.
 */
data class PendingSignUpProfile(
    val displayName: String,
    val username: String,
    val phoneNumber: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val interests: List<String> = emptyList(),
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
)

enum class AuthSheetContent(
    val title: String,
    val subtitle: String,
    val sections: List<Pair<String, String>>,
) {
    TERMS(
        title = "KINO Terms of Service",
        subtitle = "Community rules for creating and connecting safely.",
        sections = listOf(
            "Eligibility & Age" to "You must meet KINO's minimum age requirement (13+ or higher where required by local law) to create an account.",
            "Creator Content" to "You keep ownership of original videos, captions, and sounds you publish. Only upload content you have rights to share.",
            "Respectful Community" to "Harassment, impersonation, hate speech, spam, and illegal content are removed through moderation reviews and reports.",
            "Account Security" to "Never share your account credentials or verification codes. KINO protects sessions with Firebase App Check.",
        ),
    ),
    PRIVACY(
        title = "Privacy Policy",
        subtitle = "How KINO protects your personal information.",
        sections = listOf(
            "Public vs. Private Data" to "Only your display name, @handle, bio, and avatar appear publicly. Your email address, phone number, date of birth, and gender remain strictly inside your owner-only private record.",
            "No Public Email Exposure" to "Username reservations store only a handle key and owner ID — never your email address or personal details.",
            "Local Storage & Sessions" to "Theme mode, remember-me preference, drafts, and watch history are stored locally in DataStore/Room and can be cleared anytime in Settings. Passwords and OTP codes are never stored in plain text.",
        ),
    ),
    OTHER_OPTIONS(
        title = "Authentication Providers",
        subtitle = "Active sign-in methods for your KINO project.",
        sections = listOf(
            "Active: Email & Password" to "Enabled in your Firebase Console. Supports account registration, email verification links, password recovery, and secure sign-in.",
            "Configured: Google Sign-In" to "Uses Android Credential Manager for fast, passwordless verification when Google Sign-In is enabled in Firebase Console.",
            "Optional: Phone / SMS OTP" to "Phone verification requires enabling the Phone provider (and SMS quota/Play Integrity setup) in Firebase Console. It is hidden from login until enabled.",
        ),
    ),
}

@Composable
fun isKinoDarkSurface(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun AuthBackdrop(modifier: Modifier = Modifier) {
    val isDark = isKinoDarkSurface()
    val transition = rememberInfiniteTransition(label = "auth_orb_transition")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb_drift",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (isDark) {
            Image(
                painter = painterResource(id = R.drawable.img_splash_bg),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xB8090A0F),
                                Color(0xDC090A0F),
                                Color(0xF7090A0F),
                            ),
                        ),
                    ),
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) KinoViolet else KinoCoral).copy(alpha = if (isDark) 0.24f else 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset(w * (0.14f + 0.14f * drift), h * (0.14f + 0.05f * drift)),
                    radius = w * 0.65f,
                ),
                center = Offset(w * (0.14f + 0.14f * drift), h * (0.14f + 0.05f * drift)),
                radius = w * 0.65f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        KinoCyan.copy(alpha = if (isDark) 0.18f else 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset(w * (0.86f - 0.12f * drift), h * (0.82f - 0.06f * drift)),
                    radius = w * 0.72f,
                ),
                center = Offset(w * (0.86f - 0.12f * drift), h * (0.82f - 0.06f * drift)),
                radius = w * 0.72f,
            )
        }
    }
}

@Composable
fun AuthTopHeader(
    themeMode: ThemeMode,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KinoLogoMark(size = 40.dp)
            Column {
                Text(
                    text = "KINO",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        brush = Brush.linearGradient(listOf(KinoCoral, KinoViolet, KinoCyan)),
                    ),
                )
                Text(
                    text = "CREATE. CONNECT. GO VIRAL.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier.testTag("auth_theme_toggle_button"),
            ) {
                Icon(
                    imageVector = when (themeMode) {
                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                        ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                    },
                    contentDescription = "Switch theme (${themeMode.name.lowercase()})",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun AuthModeSwitcher(
    isLoginSelected: Boolean,
    onSelectSignUp: () -> Unit,
    onSelectLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
        ) {
            val halfWidth = maxWidth / 2
            val indicatorOffset by animateDpAsState(
                targetValue = if (isLoginSelected) halfWidth else 0.dp,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                label = "auth_tab_slide",
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(halfWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isLoginSelected) listOf(KinoViolet, KinoCyan)
                            else listOf(KinoCoral, KinoViolet),
                        ),
                    ),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                val signUpColor by animateColorAsState(
                    targetValue = if (!isLoginSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "signup_text_color",
                )
                val loginColor by animateColorAsState(
                    targetValue = if (isLoginSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "login_text_color",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSelectSignUp)
                        .testTag("auth_mode_signup_tab"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Sign Up",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = signUpColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSelectLogin)
                        .testTag("auth_mode_login_tab"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Log In",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = loginColor,
                    )
                }
            }
        }
    }
}

@Composable
fun authFieldColors(accent: Color = MaterialTheme.colorScheme.primary) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    focusedBorderColor = accent,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    focusedLabelColor = accent,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorLabelColor = MaterialTheme.colorScheme.error,
    cursorColor = accent,
)

@Composable
fun PasswordStrengthBar(
    evaluation: PasswordEvaluation,
    modifier: Modifier = Modifier,
) {
    val activeColor = when (evaluation.strength) {
        PasswordStrength.WEAK -> MaterialTheme.colorScheme.error
        PasswordStrength.FAIR -> KinoAmber
        PasswordStrength.STRONG -> KinoCyan
        PasswordStrength.VERY_STRONG -> KinoEmerald
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(4) { index ->
                val filled = index < evaluation.strength.score
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) activeColor
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = evaluation.strength.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = activeColor,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RuleDot("8+ chars", evaluation.hasMinLength)
            RuleDot("A-Z", evaluation.hasUpper)
            RuleDot("a-z", evaluation.hasLower)
            RuleDot("0-9", evaluation.hasDigit)
            RuleDot("!@#", evaluation.hasSpecial)
        }
    }
}

@Composable
private fun RuleDot(label: String, met: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(
            imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) KinoEmerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (met) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun CountryCodePickerButton(
    selected: CountryCode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(56.dp)
            .clickable(onClick = onClick)
            .testTag("auth_country_code_button"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${selected.iso} ${selected.dialCode}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Choose country code",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun CountryCodePickerDialog(
    onSelect: (CountryCode) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) SUPPORTED_COUNTRY_CODES
        else SUPPORTED_COUNTRY_CODES.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.dialCode.contains(query) ||
                it.iso.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Country Code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Ghana, +233, UK…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(filtered, key = { "${it.iso}_${it.dialCode}" }) { country ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(country)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${country.iso}  ${country.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = country.dialCode,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun GoogleLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val strokeWidth = size.minDimension * 0.2f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        drawArc(Color(0xFF4285F4), -45f, 90f, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Butt))
        drawArc(Color(0xFF34A853), 45f, 100f, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Butt))
        drawArc(Color(0xFFFBBC05), 145f, 70f, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Butt))
        drawArc(Color(0xFFEA4335), 215f, 100f, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Butt))
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.5f, size.height * 0.5f),
            end = Offset(size.width * 0.94f, size.height * 0.5f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Square,
        )
    }
}

@Composable
fun GoogleContinueButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isKinoDarkSurface()
    val container = if (isDark) Color.White else MaterialTheme.colorScheme.surfaceContainerLowest
    val content = Color(0xFF10121A)
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = 0.5f),
            disabledContentColor = content.copy(alpha = 0.6f),
        ),
        border = if (!isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag(testTag),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
                color = content,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("Verifying…", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        } else {
            GoogleLogoMark()
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AuthErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss error",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun AuthNoticeBanner(
    icon: ImageVector,
    message: String,
    accent: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun AuthBadgePill(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = CircleShape,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
    }
}

@Composable
fun AuthTrustStrip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrustItem(Icons.Rounded.VerifiedUser, "App Check", KinoCyan)
        TrustItem(Icons.Rounded.Lock, "Encrypted", KinoEmerald)
        TrustItem(Icons.Rounded.AutoAwesome, "Dark & Light", KinoViolet)
    }
}

@Composable
private fun TrustItem(icon: ImageVector, label: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthInfoBottomSheet(
    content: AuthSheetContent,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (content) {
                                AuthSheetContent.TERMS -> Icons.Rounded.CheckCircle
                                AuthSheetContent.PRIVACY -> Icons.Rounded.Security
                                AuthSheetContent.OTHER_OPTIONS -> Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(content.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        content.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            content.sections.forEach { (heading, body) ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Got it")
            }
        }
    }
}
