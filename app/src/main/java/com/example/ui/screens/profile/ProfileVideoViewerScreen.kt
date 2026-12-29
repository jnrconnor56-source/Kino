package com.example.ui.screens.profile

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.FeedRepository
import com.example.data.firebase.KinoRepository
import com.example.data.firebase.StorageRepository
import com.example.data.model.KinoPost
import com.example.data.model.PostComment
import com.example.data.model.PostVisibility
import com.example.data.model.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KinoLoadingSpinner
import com.example.ui.components.KinoMediaSurface
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatCompactCount
import com.example.ui.screens.home.FeedViewModel
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileVideoViewerScreen(
    ownerUserId: String,
    sourceTab: String, // "POSTED", "REPOSTED", "LIKED", "SAVED"
    startPostId: String,
    currentUserId: String,
    defaultMuted: Boolean,
    feedRepo: FeedRepository,
    kinoRepo: KinoRepository,
    storageRepo: StorageRepository,
    feedVm: FeedViewModel,
    profileVm: ProfileViewModel,
    onOpenUserProfile: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val likedIds by feedVm.likedPostIds.collectAsStateWithLifecycle()
    val bookmarkedIds by feedVm.bookmarkedPostIds.collectAsStateWithLifecycle()
    val repostedIds by feedVm.repostedPostIds.collectAsStateWithLifecycle()
    val followingIds by feedVm.followingIds.collectAsStateWithLifecycle()
    val commentsState by feedVm.comments.collectAsStateWithLifecycle()

    var videosState by remember { mutableStateOf<UiState<List<KinoPost>>>(UiState.Loading) }
    var muted by remember(defaultMuted) { mutableStateOf(defaultMuted) }
    var commentsPost by remember { mutableStateOf<KinoPost?>(null) }
    var managingPost by remember { mutableStateOf<KinoPost?>(null) }

    // Load the exact ordered list of eligible videos for the tapped profile tab.
    LaunchedEffect(ownerUserId, sourceTab, startPostId) {
        videosState = UiState.Loading
        try {
            val isOwner = ownerUserId == currentUserId
            val posts: List<KinoPost> = when (sourceTab) {
                "POSTED" -> {
                    val isFollowing = if (isOwner) false else kinoRepo.isFollowing(currentUserId, ownerUserId)
                    val isFollowedBy = if (isOwner) false else kinoRepo.isFollowedBy(currentUserId, ownerUserId)
                    feedRepo.observeEligibleCreatorPosts(
                        creatorId = ownerUserId,
                        isOwner = isOwner,
                        isFollower = isFollowing,
                        isMutualFriend = isFollowing && isFollowedBy,
                        limit = 60L,
                    ).firstOrNull().orEmpty()
                }
                "REPOSTED" -> {
                    val records = feedRepo.observeUserReposts(ownerUserId).firstOrNull().orEmpty()
                    records.mapNotNull { r ->
                        val id = r.postId.ifBlank { r.id }
                        feedRepo.getPostById(id).getOrNull()
                    }
                }
                "LIKED" -> {
                    val records = feedRepo.observeUserLikedPosts(ownerUserId).firstOrNull().orEmpty()
                    records.mapNotNull { r ->
                        val id = r.postId.ifBlank { r.id }
                        feedRepo.getPostById(id).getOrNull()
                    }
                }
                "SAVED" -> {
                    if (!isOwner) emptyList()
                    else {
                        val bms = kinoRepo.observeBookmarks(currentUserId).firstOrNull().orEmpty()
                        bms.mapNotNull { bm ->
                            val id = bm.postId.ifBlank { bm.id }
                            feedRepo.getPostById(id).getOrNull()
                        }
                    }
                }
                else -> emptyList()
            }

            // Ensure the exact tapped video is present even if pagination differed
            val withTarget = if (posts.none { it.id == startPostId } && startPostId.isNotBlank()) {
                val single = feedRepo.getPostById(startPostId).getOrNull()
                if (single != null) listOf(single) + posts else posts
            } else {
                posts
            }

            // Resolve storage paths to HTTPS URLs when needed
            val resolved = withTarget.map { p ->
                val url = storageRepo.resolveDownloadUrl(p.storagePath, p.mediaUrl)
                val thumb = storageRepo.resolveDownloadUrl(p.thumbnailStoragePath, p.thumbnailUrl)
                p.copy(mediaUrl = url, thumbnailUrl = thumb)
            }
            videosState = UiState.Success(resolved)
        } catch (e: Exception) {
            videosState = UiState.Error(e.localizedMessage ?: "Couldn't load videos.")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07080D)),
    ) {
        when (val state = videosState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                KinoLoadingSpinner()
            }
            is UiState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Lock,
                    title = "Video unavailable",
                    subtitle = state.message,
                    actionLabel = "Go Back",
                    onAction = onBack,
                )
            }
            is UiState.Success -> {
                val posts = state.data
                if (posts.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Lock,
                            title = "Video unavailable or private",
                            subtitle = "This video may have been deleted or restricted by its creator.",
                            actionLabel = "Go Back",
                            onAction = onBack,
                        )
                    }
                } else {
                    val startIndex = remember(posts, startPostId) {
                        posts.indexOfFirst { it.id == startPostId }.coerceAtLeast(0)
                    }
                    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { posts.size })

                    LaunchedEffect(pagerState.currentPage, posts) {
                        posts.getOrNull(pagerState.currentPage)?.let { feedVm.recordPostViewed(it) }
                    }

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { index ->
                        val post = posts[index]
                        var isPlaying by remember(post.id) { mutableStateOf(true) }
                        var showHeartBurst by remember { mutableStateOf(false) }
                        var progress by remember(post.id) { mutableFloatStateOf(0f) }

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
                                            if (post.id !in likedIds) feedVm.toggleLike(post)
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
                                onProgressChanged = { progress = it },
                            )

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

                            if (!isPlaying) {
                                Surface(
                                    color = Color(0x88000000),
                                    shape = CircleShape,
                                    modifier = Modifier.align(Alignment.Center).size(72.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Paused", tint = Color.White, modifier = Modifier.size(44.dp))
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = showHeartBurst,
                                enter = scaleIn(spring(dampingRatio = 0.45f)),
                                exit = fadeOut(),
                                modifier = Modifier.align(Alignment.Center),
                            ) {
                                Icon(Icons.Rounded.Favorite, contentDescription = "Liked", tint = KinoCoral, modifier = Modifier.size(104.dp))
                            }

                            // Right action rail
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 10.dp, bottom = 26.dp),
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
                                    if (post.authorId != currentUserId && post.authorId !in followingIds) {
                                        IconButton(
                                            onClick = { feedVm.toggleFollow(post.authorId, post.authorName, post.authorUsername, post.authorAvatarUrl) },
                                            modifier = Modifier.padding(top = 34.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier.size(20.dp).clip(CircleShape).background(KinoCoral),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Follow creator", tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                                val liked = post.id in likedIds
                                ViewerActionButton(
                                    icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    label = formatCompactCount(post.likesCount),
                                    tint = if (liked) KinoCoral else Color.White,
                                    contentDescription = "Like video",
                                    onClick = { feedVm.toggleLike(post) },
                                )
                                ViewerActionButton(
                                    icon = Icons.Rounded.ChatBubbleOutline,
                                    label = formatCompactCount(post.commentsCount),
                                    contentDescription = "Comments",
                                    onClick = {
                                        commentsPost = post
                                        feedVm.loadComments(post)
                                    },
                                )
                                val saved = post.id in bookmarkedIds
                                ViewerActionButton(
                                    icon = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    label = formatCompactCount(post.bookmarksCount),
                                    tint = if (saved) KinoCyan else Color.White,
                                    contentDescription = "Bookmark video",
                                    onClick = { feedVm.toggleBookmark(post) },
                                )
                                val reposted = post.id in repostedIds
                                ViewerActionButton(
                                    icon = Icons.Rounded.Repeat,
                                    label = if (reposted) "Reposted" else "Repost",
                                    tint = if (reposted) KinoCyan else Color.White,
                                    contentDescription = "Repost video",
                                    onClick = { feedVm.repost(post) },
                                )
                                ViewerActionButton(
                                    icon = Icons.Rounded.Share,
                                    label = formatCompactCount(post.sharesCount),
                                    contentDescription = "Share video",
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Watch @${post.authorUsername} on KINO: https://kino.app/post/${post.id}")
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Video"))
                                        feedVm.sharePost(post)
                                    },
                                )
                                ViewerActionButton(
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
                                    .navigationBarsPadding()
                                    .padding(start = 16.dp, end = 84.dp, bottom = 26.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "@${post.authorUsername}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.clickable { onOpenUserProfile(post.authorId) },
                                    )
                                    if (post.isPinned) {
                                        Surface(color = KinoCoral, shape = RoundedCornerShape(4.dp)) {
                                            Row(Modifier.padding(horizontal = 5.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text("Pinned", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                            }
                                        }
                                    }
                                    if (post.authorId == currentUserId && post.visibility != "PUBLIC") {
                                        Surface(color = Color(0x88000000), shape = RoundedCornerShape(4.dp)) {
                                            Text(
                                                PostVisibility.fromRaw(post.visibility).label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KinoCyan,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                if (post.caption.isNotBlank()) {
                                    Text(post.caption, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFEDF0F8), maxLines = 3, overflow = TextOverflow.Ellipsis)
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${formatCompactCount(post.viewsCount)} views", style = MaterialTheme.typography.labelSmall, color = Color(0xFFDDE2F0))
                                    }
                                    if (post.soundTitle.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text(post.soundTitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFFDDE2F0), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }

                            // Real ExoPlayer playback progress bar
                            LinearProgressIndicator(
                                progress = { progress },
                                color = KinoCoral,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding(),
                            )
                        }
                    }

                    // Top bar overlay
                    val currentPost = posts.getOrNull(pagerState.currentPage)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("viewer_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text(
                            text = when (sourceTab) {
                                "REPOSTED" -> "Reposts"
                                "LIKED" -> "Liked Videos"
                                "SAVED" -> "Saved Videos"
                                else -> "Videos"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        if (currentPost != null && currentPost.authorId == currentUserId) {
                            IconButton(onClick = { managingPost = currentPost }, modifier = Modifier.testTag("viewer_manage_button")) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Manage video", tint = Color.White)
                            }
                        } else {
                            Spacer(Modifier.width(48.dp))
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
            ViewerCommentsSheet(
                post = post,
                currentUserId = currentUserId,
                state = commentsState,
                onSend = { text -> feedVm.postComment(post, text, "") {} },
                onDelete = { feedVm.deleteComment(post, it.id) },
            )
        }
    }

    managingPost?.let { post ->
        val pinnedCount = (videosState as? UiState.Success)?.data?.count { it.isPinned } ?: 0
        VideoManagementSheet(
            post = post,
            pinnedCount = pinnedCount,
            onDismiss = { managingPost = null },
            onSaveDetails = { cap, tags, vis, allowCom, allowDl ->
                profileVm.updatePostDetails(post.id, cap, tags, vis, allowCom, allowDl) {
                    onShowMessage("Video updated")
                }
            },
            onTogglePin = { profileVm.togglePinPost(post) },
            onDeleteConfirmed = {
                profileVm.deletePost(post)
                scope.launch {
                    val cur = (videosState as? UiState.Success)?.data.orEmpty()
                    val remaining = cur.filterNot { it.id == post.id }
                    if (remaining.isEmpty()) onBack()
                    else videosState = UiState.Success(remaining)
                }
            },
        )
    }
}

@Composable
private fun ViewerActionButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(30.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun ViewerCommentsSheet(
    post: KinoPost,
    currentUserId: String,
    state: UiState<List<PostComment>>,
    onSend: (String) -> Unit,
    onDelete: (PostComment) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        Text("Comments (${post.commentsCount})", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        when (state) {
            is UiState.Loading -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                KinoLoadingSpinner(size = 28.dp)
            }
            is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 20.dp))
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    Text("No comments yet. Start the conversation!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(230.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.data, key = { it.id }) { c ->
                            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                    UserAvatar(url = c.authorAvatarUrl, name = c.authorName, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.authorName, style = MaterialTheme.typography.titleSmall)
                                        Text(c.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (c.authorId == currentUserId || post.authorId == currentUserId) {
                                        IconButton(onClick = { onDelete(c) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete comment", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(if (post.allowComments) "Add a comment..." else "Comments disabled") },
                enabled = post.allowComments,
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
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
