package com.example.ui.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.FollowRecord
import com.example.data.model.FollowerRecord
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import kotlinx.coroutines.delay

@Composable
fun EditProfileScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val saving by viewModel.profileSaving.collectAsStateWithLifecycle()
    val uploadError by viewModel.uploadError.collectAsStateWithLifecycle()
    val usernameAvailable by viewModel.usernameAvailable.collectAsStateWithLifecycle()
    val usernameChecking by viewModel.usernameChecking.collectAsStateWithLifecycle()

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var username by remember(profile?.username) { mutableStateOf(profile?.username.orEmpty()) }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
    var website by remember(profile?.website) { mutableStateOf(profile?.website.orEmpty()) }
    var location by remember(profile?.location) { mutableStateOf(profile?.location.orEmpty()) }
    var avatarUrl by remember(profile?.avatarUrl) { mutableStateOf(profile?.avatarUrl.orEmpty()) }
    var coverUrl by remember(profile?.coverUrl) { mutableStateOf(profile?.coverUrl.orEmpty()) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }
    var accountPrivate by remember(profile?.accountPrivate) { mutableStateOf(profile?.accountPrivate == true) }
    var showLikedVideos by remember(profile?.showLikedVideos) { mutableStateOf(profile?.showLikedVideos == true) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedAvatarUri = uri
            viewModel.clearUploadError()
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedCoverUri = uri
            viewModel.clearUploadError()
        }
    }

    LaunchedEffect(username) {
        delay(350L)
        viewModel.checkUsernameAvailability(username)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Edit Profile", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!uploadError.isNullOrBlank()) {
                InfoBannerCard(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "Image Upload Notice",
                    description = uploadError.orEmpty(),
                    accent = KinoCoral,
                )
            }

            // Cover & Avatar Picker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable {
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("edit_cover_picker"),
                contentAlignment = Alignment.Center,
            ) {
                val previewCover = pickedCoverUri ?: coverUrl.takeIf { it.isNotBlank() }
                if (previewCover != null) {
                    AsyncImage(
                        model = previewCover,
                        contentDescription = "Selected cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Surface(color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f), shape = RoundedCornerShape(10.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Change Cover", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val previewAvatar = pickedAvatarUri?.toString() ?: avatarUrl
                UserAvatar(url = previewAvatar, name = displayName.ifBlank { "KINO" }, size = 72.dp)
                OutlinedButton(
                    onClick = {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("edit_avatar_picker"),
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Change Avatar")
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_display_name_input"),
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' } },
                label = { Text("Username") },
                singleLine = true,
                trailingIcon = {
                    when {
                        usernameChecking -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        usernameAvailable == true -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Available", tint = KinoCyan)
                        usernameAvailable == false -> Icon(Icons.Rounded.ErrorOutline, contentDescription = "Unavailable", tint = KinoCoral)
                    }
                },
                supportingText = {
                    when {
                        usernameChecking -> Text("Checking availability...")
                        usernameAvailable == true -> Text("Username available", color = KinoCyan)
                        usernameAvailable == false -> Text("Username taken or invalid (3–30 chars)", color = KinoCoral)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("edit_username_input"),
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(250) },
                label = { Text("Bio (${bio.length}/250)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = website,
                onValueChange = { website = it },
                label = { Text("Website") },
                placeholder = { Text("https://yoursite.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Private Account", style = MaterialTheme.typography.bodyLarge)
                    Text("Hide your profile from public discovery.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = accountPrivate, onCheckedChange = { accountPrivate = it })
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show Liked Videos", style = MaterialTheme.typography.bodyLarge)
                    Text("Allow visitors to browse your Liked tab.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = showLikedVideos, onCheckedChange = { showLikedVideos = it })
            }

            Button(
                onClick = {
                    viewModel.saveProfile(
                        context = context,
                        displayName = displayName,
                        username = username,
                        bio = bio,
                        website = website,
                        location = location,
                        avatarUrl = avatarUrl,
                        coverUrl = coverUrl,
                        pickedAvatarUri = pickedAvatarUri,
                        pickedCoverUri = pickedCoverUri,
                        accountPrivate = accountPrivate,
                        showLikedVideos = showLikedVideos,
                        onDone = onBack,
                    )
                },
                enabled = !saving && displayName.isNotBlank() && usernameAvailable != false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("edit_profile_save_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Save Profile")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ConnectionsScreen(
    followers: List<FollowerRecord>,
    following: List<FollowRecord>,
    title: String = "Connections",
    initialTab: Int = 0, // 0 = Followers, 1 = Following
    onOpenUserProfile: (String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Followers (${followers.size})") },
                modifier = Modifier.testTag("connections_followers_tab"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Following (${following.size})") },
                modifier = Modifier.testTag("connections_following_tab"),
            )
        }

        if (selectedTab == 0) {
            if (followers.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.People,
                    title = "No followers yet",
                    subtitle = "Accounts following this profile will appear here.",
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(followers, key = { it.followerUid.ifBlank { it.id } }) { f ->
                        Surface(
                            onClick = { onOpenUserProfile(f.followerUid.ifBlank { f.id }) },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                UserAvatar(url = f.followerAvatarUrl, name = f.followerDisplayName, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(f.followerDisplayName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${f.followerUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (following.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.People,
                    title = "Not following anyone yet",
                    subtitle = "Follow creators from the Home feed or Discover tab.",
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(following, key = { it.targetUid.ifBlank { it.id } }) { f ->
                        Surface(
                            onClick = { onOpenUserProfile(f.targetUid.ifBlank { f.id }) },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                UserAvatar(url = f.targetAvatarUrl, name = f.targetDisplayName, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(f.targetDisplayName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${f.targetUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
