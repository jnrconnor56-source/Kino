package com.example.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.KinoPost
import com.example.data.model.PostVisibility
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan

/**
 * Combined Video Management Menu & Video Privacy Settings modal bottom sheet for profile owners.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoManagementSheet(
    post: KinoPost,
    pinnedCount: Int,
    onDismiss: () -> Unit,
    onSaveDetails: (caption: String, hashtags: String, visibility: String, allowComments: Boolean, allowDownloads: Boolean) -> Unit,
    onTogglePin: () -> Unit,
    onDeleteConfirmed: () -> Unit,
) {
    var activeMode by remember { mutableStateOf("MENU") } // MENU, EDIT, PRIVACY, ANALYTICS
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        when (activeMode) {
            "MENU" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Manage Video", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = post.caption.ifBlank { "Untitled KINO clip" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(4.dp))

                    ManagementActionRow(
                        icon = Icons.Rounded.PushPin,
                        title = if (post.isPinned) "Unpin from profile" else "Pin to top of profile",
                        subtitle = if (post.isPinned) "Remove from pinned row" else "$pinnedCount / 3 pinned videos used",
                        enabled = post.isPinned || pinnedCount < 3,
                        testTag = "manage_pin_button",
                        onClick = {
                            onTogglePin()
                            onDismiss()
                        },
                    )
                    ManagementActionRow(
                        icon = Icons.Rounded.Edit,
                        title = "Edit caption & hashtags",
                        subtitle = "Update description and discovery tags",
                        testTag = "manage_edit_button",
                        onClick = { activeMode = "EDIT" },
                    )
                    ManagementActionRow(
                        icon = Icons.Rounded.Lock,
                        title = "Video Privacy Settings",
                        subtitle = "Currently: ${PostVisibility.fromRaw(post.visibility).label}",
                        testTag = "manage_privacy_button",
                        onClick = { activeMode = "PRIVACY" },
                    )
                    ManagementActionRow(
                        icon = Icons.Rounded.Analytics,
                        title = "View Video Analytics",
                        subtitle = "${formatCompactCount(post.viewsCount)} views • ${formatCompactCount(post.likesCount)} likes",
                        testTag = "manage_analytics_button",
                        onClick = { activeMode = "ANALYTICS" },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    ManagementActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "Delete video",
                        subtitle = "Removes video metadata and cloud media",
                        tint = KinoCoral,
                        testTag = "manage_delete_button",
                        onClick = { showDeleteConfirm = true },
                    )
                }
            }
            "EDIT" -> {
                var caption by remember(post.id) { mutableStateOf(post.caption) }
                var hashtags by remember(post.id) { mutableStateOf(post.hashtags.joinToString(" ")) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Edit Video Details", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("Caption") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = hashtags,
                        onValueChange = { hashtags = it },
                        label = { Text("Hashtags (space separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { activeMode = "MENU" },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("Back") }
                        Button(
                            onClick = {
                                onSaveDetails(caption, hashtags, post.visibility, post.allowComments, post.allowDownloads)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("Save Changes") }
                    }
                }
            }
            "PRIVACY" -> {
                var selectedVis by remember(post.id) { mutableStateOf(PostVisibility.fromRaw(post.visibility)) }
                var allowComments by remember(post.id) { mutableStateOf(post.allowComments) }
                var allowDownloads by remember(post.id) { mutableStateOf(post.allowDownloads) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Video Privacy Settings", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Enforced by backend Firestore security rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val options = listOf(
                        Triple(PostVisibility.PUBLIC, Icons.Rounded.Public, "Everyone on KINO can watch"),
                        Triple(PostVisibility.FOLLOWERS, Icons.Rounded.People, "Only your followers can watch"),
                        Triple(PostVisibility.FRIENDS, Icons.Rounded.Group, "Only mutual followers can watch"),
                        Triple(PostVisibility.PRIVATE, Icons.Rounded.Lock, "Only you can watch"),
                    )
                    options.forEach { (vis, icon, desc) ->
                        Surface(
                            onClick = { selectedVis = vis },
                            color = if (selectedVis == vis) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(vis.label, style = MaterialTheme.typography.titleSmall)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                RadioButton(selected = selectedVis == vis, onClick = { selectedVis = vis })
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Allow Comments", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = allowComments, onCheckedChange = { allowComments = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Allow Downloads", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = allowDownloads, onCheckedChange = { allowDownloads = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { activeMode = "MENU" },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("Back") }
                        Button(
                            onClick = {
                                onSaveDetails(
                                    post.caption,
                                    post.hashtags.joinToString(" "),
                                    selectedVis.name,
                                    allowComments,
                                    allowDownloads,
                                )
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("Save Privacy") }
                    }
                }
            }
            "ANALYTICS" -> {
                val engagements = post.likesCount + post.commentsCount + post.sharesCount + post.bookmarksCount
                val rate = if (post.viewsCount > 0L) (engagements.toDouble() / post.viewsCount.toDouble() * 100.0) else 0.0
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Video Analytics", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Live Firestore metrics for this video.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AnalyticsStatRow("Views", formatCompactCount(post.viewsCount))
                    AnalyticsStatRow("Likes", formatCompactCount(post.likesCount))
                    AnalyticsStatRow("Comments", formatCompactCount(post.commentsCount))
                    AnalyticsStatRow("Shares", formatCompactCount(post.sharesCount))
                    AnalyticsStatRow("Bookmarks", formatCompactCount(post.bookmarksCount))
                    AnalyticsStatRow("Engagement Rate", String.format("%.1f%%", rate))
                    AnalyticsStatRow("Visibility", PostVisibility.fromRaw(post.visibility).label)
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { activeMode = "MENU" },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("Back to Menu") }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this video?") },
            text = { Text("This permanently deletes the video post from KINO. Remove the underlying file from Cloudinary or a signed backend if needed.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = KinoCoral),
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteConfirmed()
                        onDismiss()
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ManagementActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) tint else tint.copy(alpha = 0.4f), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) tint else tint.copy(alpha = 0.4f),
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AnalyticsStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = KinoCyan)
    }
}
