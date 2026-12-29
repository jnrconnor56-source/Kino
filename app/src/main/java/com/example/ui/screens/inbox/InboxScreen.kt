package com.example.ui.screens.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.KinoNotification
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.UserAvatar
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan

private enum class ActivityFilter(val label: String) {
    ALL("All activity"),
    LIKES("Likes"),
    COMMENTS("Comments"),
    FOLLOWERS("New followers"),
    MESSAGES("Messages"),
}

@Composable
fun InboxScreen(
    viewModel: InboxViewModel,
    onOpenChat: (String) -> Unit,
) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val directory by viewModel.directory.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    var activeFilter by remember { mutableStateOf(ActivityFilter.ALL) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }

    val avatarByUid = remember(directory) { directory.associate { it.userId to it.avatarUrl } }

    val filteredNotifications = remember(notifications, activeFilter) {
        when (activeFilter) {
            ActivityFilter.ALL -> notifications
            ActivityFilter.LIKES -> notifications.filter { it.type.equals("LIKE", ignoreCase = true) }
            ActivityFilter.COMMENTS -> notifications.filter {
                it.type.equals("COMMENT", ignoreCase = true) || it.type.equals("MENTION", ignoreCase = true)
            }
            ActivityFilter.FOLLOWERS -> notifications.filter { it.type.equals("FOLLOW", ignoreCase = true) }
            ActivityFilter.MESSAGES -> emptyList()
        }
    }

    val nowMs = remember(notifications) { System.currentTimeMillis() }
    val todayItems = remember(filteredNotifications, nowMs) {
        filteredNotifications.filter { n ->
            val ts = n.createdAt?.toDate()?.time ?: nowMs
            (nowMs - ts) < 24L * 60L * 60L * 1000L
        }
    }
    val thisWeekItems = remember(filteredNotifications, nowMs) {
        filteredNotifications.filter { n ->
            val ts = n.createdAt?.toDate()?.time ?: nowMs
            val age = nowMs - ts
            age >= 24L * 60L * 60L * 1000L && age < 7L * 24L * 60L * 60L * 1000L
        }
    }
    val earlierItems = remember(filteredNotifications, nowMs) {
        filteredNotifications.filter { n ->
            val ts = n.createdAt?.toDate()?.time ?: nowMs
            (nowMs - ts) >= 7L * 24L * 60L * 60L * 1000L
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Minimal centered "All activity ▾" top bar with right Send / DM icon
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 8.dp),
        ) {
            Box(modifier = Modifier.align(Alignment.Center)) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showFilterMenu = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("inbox_filter_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activeFilter.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Filter activity",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(expanded = showFilterMenu, onDismissRequest = { showFilterMenu = false }) {
                    ActivityFilter.entries.forEach { filter ->
                        val label = if (filter == ActivityFilter.MESSAGES && conversations.isNotEmpty()) {
                            "${filter.label} (${conversations.size})"
                        } else {
                            filter.label
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    label,
                                    fontWeight = if (activeFilter == filter) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                activeFilter = filter
                                showFilterMenu = false
                            },
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    if (activeFilter == ActivityFilter.MESSAGES || conversations.isEmpty()) {
                        showNewChatDialog = true
                    } else {
                        activeFilter = ActivityFilter.MESSAGES
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .testTag("inbox_new_chat_button"),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Direct messages",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)

        if (error != null) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(onClick = viewModel::clearError) { Text("OK") }
                }
            }
        }

        if (activeFilter == ActivityFilter.MESSAGES) {
            if (conversations.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = "No messages yet",
                    subtitle = "Start a direct chat or group conversation with KINO creators.",
                    actionLabel = "New Message",
                    onAction = { showNewChatDialog = true },
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Direct messages",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { showNewChatDialog = true }) {
                                Text("New chat", color = KinoCoral)
                            }
                        }
                    }
                    items(conversations, key = { it.id }) { conv ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChat(conv.id) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (conv.groupChat) {
                                Surface(
                                    color = KinoCyan.copy(alpha = 0.16f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Groups, contentDescription = "Group chat", tint = KinoCyan)
                                    }
                                }
                            } else {
                                UserAvatar(url = "", name = conv.title, size = 48.dp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    conv.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = conv.lastMessage.ifBlank { "Tap to chat" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (conv.requestPending) {
                                Surface(color = KinoCoral.copy(alpha = 0.18f), shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        "Request",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KinoCoral,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredNotifications.isEmpty() && !(activeFilter == ActivityFilter.ALL && conversations.isNotEmpty())) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Notifications,
                    title = "You're all caught up",
                    subtitle = "Likes, comments, follows, reposts, and mentions appear here in real time.",
                    actionLabel = if (activeFilter == ActivityFilter.ALL) "Send a Message" else null,
                    onAction = if (activeFilter == ActivityFilter.ALL) ({ showNewChatDialog = true }) else null,
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    if (activeFilter == ActivityFilter.ALL && conversations.isNotEmpty()) {
                        item(key = "section_messages_shortcut") {
                            val latest = conversations.first()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeFilter = ActivityFilter.MESSAGES }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "Messages",
                                        tint = KinoCyan,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Direct messages (${conversations.size})",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Text(
                                        latest.lastMessage.ifBlank { latest.title },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    if (todayItems.isNotEmpty()) {
                        item(key = "header_today") { ActivitySectionHeader("Today") }
                        items(todayItems, key = { "t_${it.id}" }) { notif ->
                            ActivityRowItem(
                                notif = notif,
                                avatarUrl = avatarByUid[notif.actorId].orEmpty(),
                                isFollowing = notif.actorId in followingIds,
                                canFollow = notif.actorId.isNotBlank() && notif.actorId != viewModel.currentUserId &&
                                    notif.type.equals("FOLLOW", ignoreCase = true),
                                timeLabel = formatRelativeTime(notif.createdAt?.toDate()?.time, nowMs),
                                onClick = {
                                    if (!notif.read) viewModel.markRead(notif.id)
                                    if (notif.type.equals("MESSAGE", ignoreCase = true) && notif.targetId.isNotBlank()) {
                                        onOpenChat(notif.targetId)
                                    }
                                },
                                onFollowToggle = { viewModel.toggleFollowActor(notif.actorId, notif.actorName) },
                            )
                        }
                    }

                    if (thisWeekItems.isNotEmpty()) {
                        item(key = "header_week") { ActivitySectionHeader("This Week") }
                        items(thisWeekItems, key = { "w_${it.id}" }) { notif ->
                            ActivityRowItem(
                                notif = notif,
                                avatarUrl = avatarByUid[notif.actorId].orEmpty(),
                                isFollowing = notif.actorId in followingIds,
                                canFollow = notif.actorId.isNotBlank() && notif.actorId != viewModel.currentUserId &&
                                    notif.type.equals("FOLLOW", ignoreCase = true),
                                timeLabel = formatRelativeTime(notif.createdAt?.toDate()?.time, nowMs),
                                onClick = {
                                    if (!notif.read) viewModel.markRead(notif.id)
                                    if (notif.type.equals("MESSAGE", ignoreCase = true) && notif.targetId.isNotBlank()) {
                                        onOpenChat(notif.targetId)
                                    }
                                },
                                onFollowToggle = { viewModel.toggleFollowActor(notif.actorId, notif.actorName) },
                            )
                        }
                    }

                    if (earlierItems.isNotEmpty()) {
                        item(key = "header_earlier") { ActivitySectionHeader("Earlier") }
                        items(earlierItems, key = { "e_${it.id}" }) { notif ->
                            ActivityRowItem(
                                notif = notif,
                                avatarUrl = avatarByUid[notif.actorId].orEmpty(),
                                isFollowing = notif.actorId in followingIds,
                                canFollow = notif.actorId.isNotBlank() && notif.actorId != viewModel.currentUserId &&
                                    notif.type.equals("FOLLOW", ignoreCase = true),
                                timeLabel = formatRelativeTime(notif.createdAt?.toDate()?.time, nowMs),
                                onClick = {
                                    if (!notif.read) viewModel.markRead(notif.id)
                                    if (notif.type.equals("MESSAGE", ignoreCase = true) && notif.targetId.isNotBlank()) {
                                        onOpenChat(notif.targetId)
                                    }
                                },
                                onFollowToggle = { viewModel.toggleFollowActor(notif.actorId, notif.actorName) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        val candidates = remember(directory) { directory.filter { it.userId != viewModel.currentUserId } }
        var selectedUids by remember { mutableStateOf(setOf<String>()) }
        var groupTitle by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text("New Chat or Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        label = { Text("Conversation Title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (candidates.isEmpty()) {
                        Text(
                            "No other public KINO profiles found yet. Once another user signs in, they will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(180.dp)) {
                            items(candidates, key = { it.userId }) { user ->
                                val checked = user.userId in selectedUids
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            selectedUids = if (it) selectedUids + user.userId else selectedUids - user.userId
                                        },
                                    )
                                    Text("${user.displayName} (@${user.username})", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedUids.isNotEmpty(),
                    onClick = {
                        val isGroup = selectedUids.size > 1
                        val defaultTitle = if (isGroup) "KINO Group" else {
                            candidates.firstOrNull { it.userId in selectedUids }?.displayName ?: "Direct Message"
                        }
                        viewModel.startConversation(
                            targetUids = selectedUids.toList(),
                            title = groupTitle.ifBlank { defaultTitle },
                            isGroup = isGroup,
                        ) { convId ->
                            showNewChatDialog = false
                            activeFilter = ActivityFilter.MESSAGES
                            onOpenChat(convId)
                        }
                    },
                ) {
                    Text("Start")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ActivitySectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun ActivityRowItem(
    notif: KinoNotification,
    avatarUrl: String,
    isFollowing: Boolean,
    canFollow: Boolean,
    timeLabel: String,
    onClick: () -> Unit,
    onFollowToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(url = avatarUrl, name = notif.actorName.ifBlank { "K" }, size = 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = notif.actorName.ifBlank { "KINO" },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (notif.read) FontWeight.SemiBold else FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!notif.read) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(KinoCoral),
                    )
                }
            }
            Text(
                text = if (timeLabel.isNotBlank()) "${notif.message} $timeLabel" else notif.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        if (canFollow) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isFollowing) Color.Transparent else KinoCoral)
                    .then(
                        if (isFollowing) {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                        } else {
                            Modifier
                        },
                    )
                    .clickable(onClick = onFollowToggle)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isFollowing) "Friends" else "Follow",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isFollowing) MaterialTheme.colorScheme.onBackground else Color.White,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Activity post",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun formatRelativeTime(createdAtMs: Long?, nowMs: Long): String {
    if (createdAtMs == null || createdAtMs <= 0L) return ""
    val diffSec = ((nowMs - createdAtMs).coerceAtLeast(0L)) / 1000L
    return when {
        diffSec < 60L -> "now"
        diffSec < 3600L -> "${diffSec / 60L}m"
        diffSec < 86400L -> "${diffSec / 3600L}h"
        diffSec < 604800L -> "${diffSec / 86400L}d"
        else -> "${diffSec / 604800L}w"
    }
}
