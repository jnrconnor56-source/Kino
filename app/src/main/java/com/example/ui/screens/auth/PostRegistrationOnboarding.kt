package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.auth.KINO_ONBOARDING_INTERESTS
import com.example.data.model.PrivateUserInfo
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.UserAvatar
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import com.example.ui.theme.KinoEmerald
import com.example.ui.theme.KinoViolet
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostRegistrationOnboardingScreen(
    viewModel: ProfileViewModel,
    themeMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    onFinish: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) } // 0..4 (5 steps)
    val selectedInterests = remember { mutableStateListOf<String>() }
    val allCreators by viewModel.allPublicCreators.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val followingIds = remember(following) { following.map { it.targetUid }.toSet() }
    val suggestedCreators = remember(allCreators, selectedInterests.size, viewModel.currentUserId) {
        val others = allCreators.filter { it.userId != viewModel.currentUserId }
        if (selectedInterests.isEmpty()) others
        else others.sortedByDescending { creator ->
            creator.interests.count { it in selectedInterests }
        }
    }
    val settings = privateSettings ?: PrivateUserInfo()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar with progress + skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    IconButton(onClick = { step-- }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step")
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
                Text(
                    text = "Step ${step + 1} of 5",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = {
                        if (selectedInterests.isNotEmpty()) viewModel.saveInterests(selectedInterests.toList())
                        onFinish()
                    },
                    modifier = Modifier.testTag("post_onboarding_skip_button"),
                ) {
                    Text("Skip")
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 5f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = KinoCoral,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (step) {
                    0 -> {
                        // Screen 1: Choose Interests (all 16 categories)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            AuthBadgePill(Icons.Rounded.AutoAwesome, "PERSONALIZE FEED", KinoCoral)
                            Text("What do you love watching?", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "Pick interests so KINO tailors your For You feed and creator recommendations.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                KINO_ONBOARDING_INTERESTS.forEach { topic ->
                                    val selected = topic in selectedInterests
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (selected) selectedInterests.remove(topic)
                                            else selectedInterests.add(topic)
                                        },
                                        label = { Text(topic) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = KinoCoral.copy(alpha = 0.2f),
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            selectedBorderColor = KinoCoral,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        // Screen 2: Discover Creators
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AuthBadgePill(Icons.Rounded.Explore, "DISCOVER CREATORS", KinoCyan)
                            Text("Discover KINO creators", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "Creators matched to your selected interests.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (suggestedCreators.isEmpty()) {
                                EmptyStatePanel(
                                    icon = Icons.Rounded.Explore,
                                    title = "New community growing",
                                    subtitle = "No other public creators are listed yet — you're among the first on KINO!",
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(suggestedCreators.take(12), key = { it.userId }) { creator ->
                                        CreatorOnboardingRow(
                                            creator = creator,
                                            isFollowing = creator.userId in followingIds,
                                            showFollowButton = false,
                                            onToggleFollow = {},
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Screen 3: Follow Creators
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AuthBadgePill(Icons.Rounded.GroupAdd, "FOLLOW CREATORS", KinoViolet)
                            Text("Follow creators to start", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "Build your Following feed now — or skip and explore first.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (suggestedCreators.isEmpty()) {
                                EmptyStatePanel(
                                    icon = Icons.Rounded.GroupAdd,
                                    title = "No suggestions yet",
                                    subtitle = "Tap Next to personalize your notifications and theme.",
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(suggestedCreators.take(15), key = { it.userId }) { creator ->
                                        CreatorOnboardingRow(
                                            creator = creator,
                                            isFollowing = creator.userId in followingIds,
                                            showFollowButton = true,
                                            onToggleFollow = {
                                                viewModel.toggleFollowCreator(creator, creator.userId in followingIds)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        // Screen 4: Personalize KINO (Theme & Notifications)
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            AuthBadgePill(Icons.Rounded.Palette, "PERSONALIZE KINO", KinoCyan)
                            Text("Make KINO yours", style = MaterialTheme.typography.headlineMedium)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Theme Preference", style = MaterialTheme.typography.titleSmall)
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
                                            )
                                        }
                                    }
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = KinoCoral)
                                        Text("Notifications", style = MaterialTheme.typography.titleSmall)
                                    }
                                    OnboardingSwitch("Likes on your videos", settings.notifyLikes) {
                                        viewModel.savePrivateSettings(settings.copy(notifyLikes = it))
                                    }
                                    OnboardingSwitch("Comments & replies", settings.notifyComments) {
                                        viewModel.savePrivateSettings(settings.copy(notifyComments = it))
                                    }
                                    OnboardingSwitch("New followers", settings.notifyFollows) {
                                        viewModel.savePrivateSettings(settings.copy(notifyFollows = it))
                                    }
                                    OnboardingSwitch("Direct messages", settings.notifyMessages) {
                                        viewModel.savePrivateSettings(settings.copy(notifyMessages = it))
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        // Screen 5: Enter the Home Feed
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(96.dp)
                                    .background(
                                        Brush.linearGradient(listOf(KinoCoral, KinoViolet, KinoCyan)),
                                        CircleShape,
                                    ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(52.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(22.dp))
                            Text(
                                text = "You're all set!",
                                style = MaterialTheme.typography.headlineLarge,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Dive into the KINO Home Feed, discover trending clips, and publish your first story.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            if (selectedInterests.isNotEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                AuthBadgePill(
                                    Icons.Rounded.CheckCircle,
                                    "${selectedInterests.size} interests saved",
                                    KinoEmerald,
                                )
                            }
                        }
                    }
                }
            }

            // Bottom primary CTA
            Button(
                onClick = {
                    if (step == 0 && selectedInterests.isNotEmpty()) {
                        viewModel.saveInterests(selectedInterests.toList())
                    }
                    if (step < 4) {
                        step++
                    } else {
                        onFinish()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KinoCoral, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("post_onboarding_next_button"),
            ) {
                Text(
                    text = if (step == 4) "Enter Home Feed" else "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun CreatorOnboardingRow(
    creator: UserProfile,
    isFollowing: Boolean,
    showFollowButton: Boolean,
    onToggleFollow: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            UserAvatar(url = creator.avatarUrl, name = creator.displayName, size = 44.dp, verified = creator.verified)
            Column(modifier = Modifier.weight(1f)) {
                Text(creator.displayName, style = MaterialTheme.typography.titleSmall)
                Text("@${creator.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (showFollowButton) {
                if (isFollowing) {
                    OutlinedButton(onClick = onToggleFollow, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                        Text("Following")
                    }
                } else {
                    Button(onClick = onToggleFollow, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                        Text("Follow")
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun AccountSuspendedScreen(
    status: String,
    onSignOut: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp),
                )
                Text(
                    text = if (status == "suspended") "Account Suspended" else "Account Disabled",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Your KINO account is currently $status. Contact KINO support if you believe this is a mistake.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text("Sign Out")
                }
            }
        }
    }
}
