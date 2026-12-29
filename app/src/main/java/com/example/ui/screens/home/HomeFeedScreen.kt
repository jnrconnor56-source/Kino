package com.example.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FeedCategory
import com.example.data.model.KinoPost
import com.example.data.model.PostComment
import com.example.data.model.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.KinoLoadingSpinner
import com.example.ui.components.KinoMediaSurface
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.KinoAmber
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: FeedViewModel,
    defaultMuted: Boolean,
    onCreateClick: () -> Unit,
    onOpenLiveClick: () -> Unit,
    onOpenUserProfile: (String) -> Unit = {},
    onShowMessage: (String) -> Unit,
) {
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val bookmarkedIds by viewModel.bookmarkedPostIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val commentsState by viewModel.comments.collectAsStateWithLifecycle()
    val modBanner by viewModel.moderationBanner.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()

    var muted by remember(defaultMuted) { mutableStateOf(defaultMuted) }
    var commentsPost by remember { mutableStateOf<KinoPost?>(null) }
    var reportPost by remember { mutableStateOf<KinoPost?>(null) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(toast) {
        toast?.let {
            onShowMessage(it)
            viewModel.consumeToast()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07080D)),
    ) {
        when (val state = feedState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    KinoLoadingSpinner()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Videocam,
                        title = "Couldn't load feed",
                        subtitle = state.message,
                    )
                }
            }
            is UiState.Success -> {
                val posts = state.data
                if (posts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Videocam,
                            title = if (selectedCategory == FeedCategory.FOLLOWING || selectedCategory == FeedCategory.FRIENDS) {
                                "No posts from this circle yet"
                            } else {
                                "Be the first to post on KINO"
                            },
                            subtitle = "Shoot with CameraX or pick a video from your device and publish it live to Firestore.",
                            actionLabel = "Create First Clip",
                            onAction = onCreateClick,
                        )
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { posts.size })
                    LaunchedEffect(pagerState.currentPage, posts) {
                        posts.getOrNull(pagerState.currentPage)?.let { viewModel.recordPostViewed(it) }
                    }

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { index ->
                        val post = posts[index]
                        var isPlaying by remember(post.id) { mutableStateOf(true) }
                        var showHeartBurst by remember { mutableStateOf(false) }
                        var playbackProgress by remember(post.id) { mutableStateOf(0f) }

                        LaunchedEffect(showHeartBurst) {
                            if (showHeartBurst) {
                                delay(650L)
                                showHeartBurst = false
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(post.id) {
                                    detectTapGestures(
                                        onTap = { isPlaying = !isPlaying },
                                        onDoubleTap = {
                                            if (post.id !in likedIds) viewModel.toggleLike(post)
                                            showHeartBurst = true
                                        },
                                    )
                                },
                        ) {
                            KinoMediaSurface(
                                mediaUrl = post.mediaUrl,
                                mediaType = post.mediaType,
                                thumbnailUrl = post.thumbnailUrl,
                                isPlaying = isPlaying && pagerState.currentPage == index,
                                muted = muted,
                                filterName = post.filterName,
                                onProgressChanged = { playbackProgress = it },
                            )

                            // Overlay caption text applied in editor
                            if (post.overlayText.isNotBlank()) {
                                Surface(
                                    color = Color(0xAA000000),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 24.dp),
                                ) {
                                    Text(
                                        text = post.overlayText,
                                        color = Color.White,
                                        style = MaterialTheme.typography.headlineMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }

                            // Bottom readability scrim
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(290.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xCC06070B)),
                                        ),
                                    ),
                            )

                            // Pause indicator
                            if (!isPlaying) {
                                Surface(
                                    color = Color(0x88000000),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(72.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Paused",
                                            tint = Color.White,
                                            modifier = Modifier.size(44.dp),
                                        )
                                    }
                                }
                            }

                            // Double-tap heart burst
                            AnimatedVisibility(
                                visible = showHeartBurst,
                                enter = scaleIn(spring(dampingRatio = 0.45f)),
                                exit = fadeOut(),
                                modifier = Modifier.align(Alignment.Center),
                            ) {
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = "Liked",
                                    tint = KinoCoral,
                                    modifier = Modifier.size(104.dp),
                                )
                            }

                            // Right action rail
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 10.dp, bottom = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(contentAlignment = Alignment.BottomCenter) {
                                    UserAvatar(
                                        url = post.authorAvatarUrl,
                                        name = post.authorName,
                                        size = 46.dp,
                                        verified = post.authorVerified,
                                        modifier = Modifier.clickable { onOpenUserProfile(post.authorId) },
                                    )
                                    if (post.authorId != viewModel.currentUserId && post.authorId !in followingIds) {
                                        IconButton(
                                            onClick = { viewModel.toggleFollow(post.authorId, post.authorName, post.authorUsername, post.authorAvatarUrl) },
                                            modifier = Modifier.padding(top = 34.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(KinoCoral),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Follow creator", tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                                val liked = post.id in likedIds
                                FeedRailAction(
                                    icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    label = formatCompactCount(post.likesCount),
                                    tint = if (liked) KinoCoral else Color.White,
                                    contentDescription = "Like video",
                                    testTag = "feed_like_button",
                                    onClick = { viewModel.toggleLike(post) },
                                )
                                FeedRailAction(
                                    icon = Icons.Rounded.ChatBubbleOutline,
                                    label = formatCompactCount(post.commentsCount),
                                    contentDescription = "Open comments",
                                    testTag = "feed_comment_button",
                                    onClick = {
                                        commentsPost = post
                                        viewModel.loadComments(post)
                                    },
                                )
                                val saved = post.id in bookmarkedIds
                                FeedRailAction(
                                    icon = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    label = formatCompactCount(post.bookmarksCount),
                                    tint = if (saved) KinoCyan else Color.White,
                                    contentDescription = "Bookmark video",
                                    onClick = { viewModel.toggleBookmark(post) },
                                )
                                FeedRailAction(
                                    icon = Icons.Rounded.Repeat,
                                    label = "Repost",
                                    contentDescription = "Repost video",
                                    onClick = { viewModel.repost(post) },
                                )
                                FeedRailAction(
                                    icon = Icons.Rounded.Share,
                                    label = formatCompactCount(post.sharesCount),
                                    contentDescription = "Share video",
                                    onClick = {
                                        clipboard.setText(AnnotatedString("https://kino.app/post/${post.id}"))
                                        viewModel.sharePost(post)
                                    },
                                )
                                FeedRailAction(
                                    icon = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    label = if (muted) "Muted" else "Sound",
                                    contentDescription = "Toggle sound",
                                    onClick = { muted = !muted },
                                )
                            }

                            // Bottom-left metadata
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 16.dp, end = 84.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (post.repostAuthorName.isNotBlank()) {
                                    Text(
                                        text = "Reposted from ${post.repostAuthorName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KinoCyan,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "@${post.authorUsername}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.clickable { onOpenUserProfile(post.authorId) },
                                    )
                                    if (post.aiGeneratedCaption) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = KinoCyan.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KinoCyan, modifier = Modifier.size(11.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("AI Caption", style = MaterialTheme.typography.labelSmall, color = KinoCyan)
                                            }
                                        }
                                    }
                                }
                                if (post.caption.isNotBlank()) {
                                    Text(
                                        text = post.caption,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFEDF0F8),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (post.hashtags.isNotEmpty()) {
                                    Text(
                                        text = post.hashtags.joinToString(" ") { "#$it" },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = KinoCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (post.soundTitle.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${post.soundTitle} • ${post.soundArtist}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFFDDE2F0),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.markNotInterested(post.id) }) {
                                        Icon(Icons.Rounded.VisibilityOff, contentDescription = "Not interested", tint = Color(0xCCFFFFFF), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { reportPost = post }) {
                                        Icon(Icons.Rounded.Flag, contentDescription = "Report video", tint = Color(0xCCFFFFFF), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            // Real ExoPlayer playback progress rail
                            LinearProgressIndicator(
                                progress = { playbackProgress },
                                color = KinoCoral,
                                trackColor = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
        }

        // Top overlay category bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onOpenLiveClick,
                color = KinoCoral.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("home_live_button"),
            ) {
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FeedCategory.entries.forEach { category ->
                    val selected = category == selectedCategory
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { viewModel.selectCategory(category) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) Color.White else Color(0xAAFFFFFF),
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(KinoCoral),
                            )
                        }
                    }
                }
            }
        }
    }

    commentsPost?.let { post ->
        ModalBottomSheet(
            onDismissRequest = { commentsPost = null },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            CommentsSheetContent(
                post = post,
                currentUserId = viewModel.currentUserId,
                state = commentsState,
                moderationWarning = modBanner?.let { "${it.reason} (${it.recommendation})" },
                onDismissWarning = viewModel::clearModerationBanner,
                onSend = { text, replyId ->
                    viewModel.postComment(post, text, replyId) {}
                },
                onPin = { viewModel.pinComment(post.id, it) },
                onDelete = { viewModel.deleteComment(post, it.id) },
            )
        }
    }

    reportPost?.let { post ->
        AlertDialog(
            onDismissRequest = { reportPost = null },
            title = { Text("Report Video") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose a reason for human moderation review:")
                    listOf("Spam or misleading", "Harassment or hate", "Copyright concern", "Unsafe content").forEach { reason ->
                        Surface(
                            onClick = {
                                viewModel.reportPost(post, reason)
                                reportPost = null
                            },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(reason, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { reportPost = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun FeedRailAction(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    tint: Color = Color.White,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}

@Composable
private fun CommentsSheetContent(
    post: KinoPost,
    currentUserId: String,
    state: UiState<List<PostComment>>,
    moderationWarning: String?,
    onDismissWarning: () -> Unit,
    onSend: (String, String) -> Unit,
    onPin: (PostComment) -> Unit,
    onDelete: (PostComment) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<PostComment?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = "Comments (${post.commentsCount})",
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (moderationWarning != null) {
            InfoBannerCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "Advisory AI Safety Check",
                description = moderationWarning,
                accent = KinoAmber,
            )
            TextButton(onClick = onDismissWarning) { Text("Dismiss & Edit") }
        }

        when (state) {
            is UiState.Loading -> Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                KinoLoadingSpinner(size = 30.dp)
            }
            is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 24.dp))
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    Text(
                        "No comments yet. Start the conversation!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 28.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.data, key = { it.id }) { comment ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    UserAvatar(url = comment.authorAvatarUrl, name = comment.authorName, size = 34.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(comment.authorName, style = MaterialTheme.typography.titleSmall)
                                            if (comment.pinned) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Pinned", style = MaterialTheme.typography.labelSmall, color = KinoCyan)
                                            }
                                        }
                                        Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                        TextButton(onClick = { replyTarget = comment }) { Text("Reply") }
                                    }
                                    if (post.authorId == currentUserId) {
                                        IconButton(onClick = { onPin(comment) }) {
                                            Icon(Icons.Rounded.PushPin, contentDescription = "Pin comment", tint = if (comment.pinned) KinoCyan else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (comment.authorId == currentUserId || post.authorId == currentUserId) {
                                        IconButton(onClick = { onDelete(comment) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete comment", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (replyTarget != null) {
            Text(
                text = "Replying to ${replyTarget?.authorName}",
                style = MaterialTheme.typography.labelSmall,
                color = KinoCyan,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(if (post.allowComments) "Add a comment..." else "Comments disabled") },
                enabled = post.allowComments,
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSend(draft, replyTarget?.id.orEmpty())
                        draft = ""
                        replyTarget = null
                    }
                },
                enabled = post.allowComments && draft.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send comment")
            }
        }
    }
}
