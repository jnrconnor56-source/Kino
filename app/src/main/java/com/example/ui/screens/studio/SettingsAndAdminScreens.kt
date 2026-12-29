package com.example.ui.screens.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.auth.auth
import com.example.data.model.PrivateUserInfo
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.MetricPill
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    dataSaver: Boolean,
    defaultMuted: Boolean,
    videoQuality: String,
    onSelectTheme: (ThemeMode) -> Unit,
    onSetDataSaver: (Boolean) -> Unit,
    onSetDefaultMuted: (Boolean) -> Unit,
    onSetVideoQuality: (String) -> Unit,
    onResetRecommendations: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenHelp: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Settings", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = KinoCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Appearance (Persisted)", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.DARK to "Dark",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.SYSTEM to "System",
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}_chip"),
                            )
                        }
                    }
                }
            }

            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Playback & Data", style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Data Saver Mode")
                        Switch(checked = dataSaver, onCheckedChange = onSetDataSaver)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mute Feed by Default")
                        Switch(checked = defaultMuted, onCheckedChange = onSetDefaultMuted)
                    }
                    Text("Quality: $videoQuality", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Auto (Adaptive)", "HD 1080p", "Data Saver 480p").forEach { q ->
                            FilterChip(selected = videoQuality == q, onClick = { onSetVideoQuality(q) }, label = { Text(q.substringBefore(" ")) })
                        }
                    }
                    OutlinedButton(onClick = onResetRecommendations, modifier = Modifier.fillMaxWidth()) {
                        Text("Reset Recommendation & Watch History")
                    }
                }
            }

            SettingsNavRow(Icons.Rounded.Lock, "Privacy Controls", "Comments, duets, stitches, and messaging", onOpenPrivacy)
            SettingsNavRow(Icons.Rounded.Security, "Security & Auth", "Google Sign-In, App Check, account info", onOpenSecurity)
            SettingsNavRow(Icons.Rounded.Help, "Help & Integrations", "External services & setup checklist", onOpenHelp)

            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("settings_sign_out_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PrivacySettingsScreen(viewModel: ProfileViewModel, onBack: () -> Unit) {
    val settings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val s = settings ?: PrivateUserInfo()
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.statusBars).navigationBarsPadding(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Privacy Settings", style = MaterialTheme.typography.titleLarge)
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrivacyToggle("Allow Direct Messages", s.allowMessages) { viewModel.savePrivateSettings(s.copy(allowMessages = it)) }
            PrivacyToggle("Allow Comments", s.allowComments) { viewModel.savePrivateSettings(s.copy(allowComments = it)) }
            PrivacyToggle("Allow Duets", s.allowDuets) { viewModel.savePrivateSettings(s.copy(allowDuets = it)) }
            PrivacyToggle("Allow Stitches", s.allowStitches) { viewModel.savePrivateSettings(s.copy(allowStitches = it)) }
            PrivacyToggle("Personalized Feed", s.personalizedFeed) { viewModel.savePrivateSettings(s.copy(personalizedFeed = it)) }
            PrivacyToggle("Like Notifications", s.notifyLikes) { viewModel.savePrivateSettings(s.copy(notifyLikes = it)) }
            PrivacyToggle("Comment Notifications", s.notifyComments) { viewModel.savePrivateSettings(s.copy(notifyComments = it)) }
            PrivacyToggle("Message Notifications", s.notifyMessages) { viewModel.savePrivateSettings(s.copy(notifyMessages = it)) }
        }
    }
}

@Composable
private fun PrivacyToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
fun SecuritySettingsScreen(
    viewModel: ProfileViewModel,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val privateInfo by viewModel.privateSettings.collectAsStateWithLifecycle()
    val currentUser = com.google.firebase.Firebase.auth.currentUser
    var showDeleteConfirm by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var actionNote by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var isDeleting by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.statusBars).navigationBarsPadding(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Security & Sessions", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val providers = currentUser?.providerData
                ?.mapNotNull {
                    when (it.providerId) {
                        "password" -> "Email & Password"
                        "google.com" -> "Google Sign-In"
                        "phone" -> "Phone SMS"
                        else -> null
                    }
                }
                ?.distinct()
                ?.joinToString(", ")
                ?.ifBlank { "Firebase Auth" }
                ?: "Firebase Auth"

            InfoBannerCard(
                Icons.Rounded.Security,
                "Active Sign-In: $providers",
                "Protected by Firebase Authentication & App Check. Email verified: ${if (currentUser?.isEmailVerified == true) "Yes" else "Pending"}.",
                KinoCyan,
            )
            InfoBannerCard(
                Icons.Rounded.Lock,
                "Zero-Trust Private Records",
                "Email (${privateInfo?.email?.ifBlank { currentUser?.email.orEmpty() }.orEmpty()}), phone (${privateInfo?.phoneNumber.orEmpty().ifBlank { "Not added" }}), date of birth, and preferences live strictly in owner-only /users/{uid}/private.",
                KinoCyan,
            )
            InfoBannerCard(
                Icons.Rounded.AdminPanelSettings,
                "App Check & Account Status",
                "Account type: ${profile?.accountType ?: "standard"} • Status: ${profile?.accountStatus ?: "active"}. Server-side AI calls are attested by Firebase App Check.",
                KinoCyan,
            )

            actionNote?.let { note ->
                InfoBannerCard(Icons.Rounded.Security, "Account Notice", note, KinoCoral)
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("security_logout_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Out From This Device")
            }

            Button(
                onClick = { showDeleteConfirm = true },
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("security_delete_account_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(if (isDeleting) "Deleting…" else "Delete Account Permanently")
            }
        }
    }

    if (showDeleteConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete KINO Account?") },
            text = {
                Text("This permanently removes your profile, private settings, username reservation, and Firebase sign-in account. You may need to sign in again first for security.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        isDeleting = true
                        viewModel.deleteAccountWithData(
                            onDeleted = {
                                isDeleting = false
                                onSignOut()
                            },
                            onError = { msg ->
                                isDeleting = false
                                actionNote = msg
                            },
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete Forever") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun HelpScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.statusBars).navigationBarsPadding(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Help & External Setup", style = MaterialTheme.typography.titleLarge)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoBannerCard(Icons.Rounded.Help, "Cloudinary Media Storage", "Set CLOUDINARY_CLOUD_NAME and an unsigned CLOUDINARY_UPLOAD_PRESET in AI Studio Secrets for cloud video and image uploads.")
            InfoBannerCard(Icons.Rounded.Help, "LiveKit / Agora (Live Video)", "Configure a WebRTC server & token endpoint for real-time multi-guest video broadcasts.")
            InfoBannerCard(Icons.Rounded.Help, "Paystack / Flutterwave (Ghana MoMo)", "Configure server-side verification webhooks for real payout settlements in GHS.")
            InfoBannerCard(Icons.Rounded.Help, "FCM Push Notifications", "Enable Firebase Cloud Messaging in Firebase Console for background push alerts.")
        }
    }
}

@Composable
fun AdminDashboardScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
) {
    val reports by viewModel.adminReports.collectAsStateWithLifecycle()
    val creators by viewModel.allPublicCreators.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.statusBars).navigationBarsPadding(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Admin Console", style = MaterialTheme.typography.titleLarge)
        }
        if (!viewModel.isAdmin) {
            Column(Modifier.padding(16.dp)) {
                InfoBannerCard(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Restricted Access",
                    description = "Administrator functions require server-side verified admin allowlist access.",
                    accent = KinoCoral,
                )
            }
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("Public Users", creators.size.toString(), KinoCyan, Modifier.weight(1f))
                    MetricPill("Open Reports", reports.count { it.status == "OPEN" }.toString(), KinoCoral, Modifier.weight(1f))
                }
            }
            item { Text("Moderation Queue", style = MaterialTheme.typography.titleMedium) }
            items(reports, key = { it.id }) { rep ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${rep.targetType} • ${rep.reason}", style = MaterialTheme.typography.titleSmall)
                        Text("Status: ${rep.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.updateReportStatus(rep.id, "RESOLVED") }) { Text("Resolve") }
                            OutlinedButton(onClick = { viewModel.updateReportStatus(rep.id, "DISMISSED") }) { Text("Dismiss") }
                        }
                    }
                }
            }
        }
    }
}
