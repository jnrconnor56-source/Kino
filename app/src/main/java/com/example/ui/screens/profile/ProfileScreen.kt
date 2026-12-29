package com.example.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAddAlt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DraftEntity
import com.example.data.model.KinoPost
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onEditProfile: () -> Unit,
    onOpenConnections: (userId: String, initialTab: Int) -> Unit,
    onOpenVideoViewer: (userId: String, sourceTab: String, startPostId: String) -> Unit,
    onOpenCreatorStudio: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenLive: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLoadDraftToPublish: (DraftEntity) -> Unit,
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val myPosts by viewModel.myPosts.collectAsStateWithLifecycle()
    val reposts by viewModel.reposts.collectAsStateWithLifecycle()
    val likedPosts by viewModel.likedPosts.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Posted, 1=Reposts, 2=Liked, 3=Saved
    var selectedCollection by remember { mutableStateOf("All") }
    var managingPost by remember { mutableStateOf<KinoPost?>(null) }
    var showLikesDialog by remember { mutableStateOf(false) }
    var showDraftsSheet by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = viewModel.savedGridScrollIndex,
        initialFirstVisibleItemScrollOffset = viewModel.savedGridScrollOffset,
    )
    LaunchedEffect(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset) {
        viewModel.savedGridScrollIndex = gridState.firstVisibleItemIndex
        viewModel.savedGridScrollOffset = gridState.firstVisibleItemScrollOffset
    }

    val totalLikes = remember(myPosts, profile?.likesCount) {
        val fromPosts = myPosts.sumOf { it.likesCount }
        maxOf(fromPosts, profile?.likesCount ?: 0L)
    }
    val pinnedCount = remember(myPosts) { myPosts.count { it.isPinned } }
    val collections = remember(bookmarks) {
        listOf("All") + bookmarks.map { it.collectionName.ifBlank { "Favorites" } }.distinct().sorted()
    }
    val filteredBookmarks = remember(bookmarks, selectedCollection) {
        if (selectedCollection == "All") bookmarks else bookmarks.filter { it.collectionName == selectedCollection }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        item(span = { GridItemSpan(3) }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ProfileCoverBanner(
                    coverUrl = profile?.coverUrl.orEmpty(),
                    title = profile?.displayName?.ifBlank { profile?.username ?: "Profile" } ?: "Profile",
                    leadingAction = {
                        IconButton(onClick = { onOpenConnections(viewModel.currentUserId, 0) }) {
                            Icon(
                                Icons.Rounded.PersonAddAlt,
                                contentDescription = "Connections",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    },
                    topActions = {
                        IconButton(onClick = { shareUserProfile(context, profile) }, modifier = Modifier.testTag("profile_share_button")) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = "Share profile",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Box {
                            IconButton(onClick = { showProfileMenu = true }, modifier = Modifier.testTag("profile_settings_button")) {
                                Icon(
                                    Icons.Rounded.Menu,
                                    contentDescription = "Profile menu",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            DropdownMenu(expanded = showProfileMenu, onDismissRequest = { showProfileMenu = false }) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Analytics, contentDescription = null) },
                                    text = { Text("Creator Studio") },
                                    onClick = { showProfileMenu = false; onOpenCreatorStudio() },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                                    text = { Text("Wallet") },
                                    onClick = { showProfileMenu = false; onOpenWallet() },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.LiveTv, contentDescription = null) },
                                    text = { Text("Go Live") },
                                    onClick = { showProfileMenu = false; onOpenLive() },
                                )
                                if (drafts.isNotEmpty()) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.Drafts, contentDescription = null) },
                                        text = { Text("Local Drafts (${drafts.size})") },
                                        onClick = { showProfileMenu = false; showDraftsSheet = true },
                                    )
                                }
                                if (viewModel.isAdmin) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = KinoCyan) },
                                        text = { Text("Admin Dashboard", color = KinoCyan) },
                                        onClick = { showProfileMenu = false; onOpenAdmin() },
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    text = { Text("Share Profile") },
                                    onClick = { showProfileMenu = false; shareUserProfile(context, profile) },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                    text = { Text("Settings") },
                                    onClick = { showProfileMenu = false; onOpenSettings() },
                                )
                            }
                        }
                    },
                )

                ProfileIdentityBlock(
                    profile = profile,
                    onWebsiteClick = { openWebsiteUrl(context, it) },
                )

                ProfileStatsRow(
                    followingCount = maxOf(profile?.followingCount ?: 0L, following.size.toLong()),
                    followersCount = maxOf(profile?.followersCount ?: 0L, followers.size.toLong()),
                    totalLikes = totalLikes,
                    onFollowingClick = { onOpenConnections(viewModel.currentUserId, 1) },
                    onFollowersClick = { onOpenConnections(viewModel.currentUserId, 0) },
                    onLikesClick = { showLikesDialog = true },
                )

                // Centered minimal "Edit profile" + compact square action button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onEditProfile,
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("profile_edit_button"),
                    ) {
                        Text(
                            "Edit profile",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = { showProfileMenu = true },
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "More tools",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                ProfileBioSection(
                    profile = profile,
                    onWebsiteClick = { openWebsiteUrl(context, it) },
                )

                if (!message.isNullOrBlank()) {
                    Text(
                        text = message.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = KinoCyan,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    LaunchedEffect(message) {
                        kotlinx.coroutines.delay(2500L)
                        viewModel.consumeMessage()
                    }
                }

                Spacer(Modifier.height(14.dp))
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    indicator = { positions ->
                        if (selectedTab < positions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                                height = 2.dp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    },
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.GridOn, contentDescription = "Posted videos", modifier = Modifier.size(21.dp)) },
                        modifier = Modifier.testTag("profile_tab_posted"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.Repeat, contentDescription = "Reposted videos", modifier = Modifier.size(21.dp)) },
                        modifier = Modifier.testTag("profile_tab_reposts"),
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.FavoriteBorder, contentDescription = "Liked videos", modifier = Modifier.size(21.dp)) },
                        modifier = Modifier.testTag("profile_tab_liked"),
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Rounded.Bookmark, contentDescription = "Saved videos", modifier = Modifier.size(21.dp)) },
                        modifier = Modifier.testTag("profile_tab_saved"),
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (myPosts.isEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.VideoLibrary,
                            title = "No videos yet",
                            subtitle = "Videos you publish from Create Studio will appear here.",
                        )
                    }
                } else {
                    items(myPosts, key = { it.id }) { post ->
                        ProfileVideoGridCell(
                            thumbnailUrl = post.thumbnailUrl,
                            mediaUrl = post.mediaUrl,
                            mediaType = post.mediaType,
                            viewsCount = post.viewsCount,
                            isPinned = post.isPinned,
                            visibility = post.visibility,
                            processingStatus = post.processingStatus,
                            showOwnerBadges = true,
                            onClick = { onOpenVideoViewer(viewModel.currentUserId, "POSTED", post.id) },
                            onManageClick = { managingPost = post },
                        )
                    }
                    if (myPosts.size >= 18) {
                        item(span = { GridItemSpan(3) }) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                TextButton(onClick = viewModel::loadMoreMyPosts) { Text("Load more videos") }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (reposts.isEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Repeat,
                            title = "No reposts yet.",
                            subtitle = "Tap Repost on a video in the feed to share it on your profile.",
                        )
                    }
                } else {
                    items(reposts, key = { it.postId.ifBlank { it.id } }) { r ->
                        ProfileVideoGridCell(
                            thumbnailUrl = r.originalThumbnailUrl,
                            mediaUrl = r.originalMediaUrl,
                            mediaType = r.originalMediaType,
                            attributionLabel = "@${r.originalAuthorUsername}",
                            onClick = { onOpenVideoViewer(viewModel.currentUserId, "REPOSTED", r.postId.ifBlank { r.id }) },
                        )
                    }
                }
            }
            2 -> {
                if (likedPosts.isEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = "Your liked videos will appear here.",
                            subtitle = if (profile?.showLikedVideos == true) {
                                "Your liked tab is visible to visitors."
                            } else {
                                "Your liked tab is private. Enable visibility in Edit Profile."
                            },
                        )
                    }
                } else {
                    items(likedPosts, key = { it.postId.ifBlank { it.id } }) { item ->
                        ProfileVideoGridCell(
                            thumbnailUrl = item.thumbnailUrl,
                            mediaUrl = item.mediaUrl,
                            mediaType = item.mediaType,
                            attributionLabel = "@${item.authorUsername}",
                            onClick = { onOpenVideoViewer(viewModel.currentUserId, "LIKED", item.postId.ifBlank { item.id }) },
                        )
                    }
                }
            }
            3 -> {
                item(span = { GridItemSpan(3) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        collections.forEach { col ->
                            FilterChip(
                                selected = selectedCollection == col,
                                onClick = { selectedCollection = col },
                                label = { Text(col) },
                            )
                        }
                    }
                }
                if (filteredBookmarks.isEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Bookmark,
                            title = "Your saved videos will appear here.",
                            subtitle = "Private to you. Bookmark videos from the feed to organize collections.",
                        )
                    }
                } else {
                    items(filteredBookmarks, key = { it.postId.ifBlank { it.id } }) { bm ->
                        ProfileVideoGridCell(
                            thumbnailUrl = bm.thumbnailUrl,
                            mediaUrl = bm.mediaUrl,
                            mediaType = bm.mediaType,
                            attributionLabel = bm.collectionName,
                            onClick = { onOpenVideoViewer(viewModel.currentUserId, "SAVED", bm.postId.ifBlank { bm.id }) },
                        )
                    }
                }
            }
        }
    }

    managingPost?.let { post ->
        VideoManagementSheet(
            post = post,
            pinnedCount = pinnedCount,
            onDismiss = { managingPost = null },
            onSaveDetails = { cap, tags, vis, allowCom, allowDl ->
                viewModel.updatePostDetails(post.id, cap, tags, vis, allowCom, allowDl)
            },
            onTogglePin = { viewModel.togglePinPost(post) },
            onDeleteConfirmed = { viewModel.deletePost(post) },
        )
    }

    if (showLikesDialog) {
        TotalLikesDialog(
            displayName = profile?.displayName ?: "You",
            totalLikes = totalLikes,
            publishedVideosCount = myPosts.size,
            onDismiss = { showLikesDialog = false },
        )
    }

    if (showDraftsSheet) {
        AlertDialog(
            onDismissRequest = { showDraftsSheet = false },
            title = { Text("Local Drafts (${drafts.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    drafts.forEach { d ->
                        Surface(
                            onClick = {
                                showDraftsSheet = false
                                onLoadDraftToPublish(d)
                            },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(d.caption.ifBlank { "Untitled draft" }, style = MaterialTheme.typography.titleSmall)
                                    Text("${d.category} • ${d.filterName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.deleteDraft(d) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete draft", tint = KinoCoral)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDraftsSheet = false }) { Text("Close") }
            },
        )
    }
}

@Composable
fun OtherUserProfileScreen(
    viewModel: UserProfileViewModel,
    onBack: () -> Unit,
    onOpenConnections: (userId: String, initialTab: Int) -> Unit,
    onOpenVideoViewer: (userId: String, sourceTab: String, startPostId: String) -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val reposts by viewModel.reposts.collectAsStateWithLifecycle()
    val likedPosts by viewModel.likedPosts.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val following by viewModel.following.collectAsStateWithLifecycle()
    val isFollowing by viewModel.isFollowing.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Posted, 1=Reposts, 2=Liked (if public)
    var showMoreMenu by remember { mutableStateOf(false) }
    var showLikesDialog by remember { mutableStateOf(false) }
    val likedTabVisible = profile != null && profile?.accountPrivate == false && profile?.showLikedVideos == true

    val totalLikes = remember(posts, profile?.likesCount) {
        maxOf(posts.sumOf { it.likesCount }, profile?.likesCount ?: 0L)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        item(span = { GridItemSpan(3) }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ProfileCoverBanner(
                    coverUrl = profile?.coverUrl.orEmpty(),
                    title = profile?.displayName?.ifBlank { profile?.username ?: "Profile" } ?: "Profile",
                    leadingAction = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    },
                    topActions = {
                        IconButton(onClick = { shareUserProfile(context, profile) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share profile", tint = MaterialTheme.colorScheme.onBackground)
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = MaterialTheme.colorScheme.onBackground)
                            }
                            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Share Profile") },
                                    onClick = {
                                        showMoreMenu = false
                                        shareUserProfile(context, profile)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Report Account", color = KinoCoral) },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.reportUser("Inappropriate profile or spam")
                                    },
                                )
                            }
                        }
                    },
                )

                ProfileIdentityBlock(
                    profile = profile,
                    onWebsiteClick = { openWebsiteUrl(context, it) },
                )

                ProfileStatsRow(
                    followingCount = maxOf(profile?.followingCount ?: 0L, following.size.toLong()),
                    followersCount = maxOf(profile?.followersCount ?: 0L, followers.size.toLong()),
                    totalLikes = totalLikes,
                    onFollowingClick = { onOpenConnections(viewModel.targetUserId, 1) },
                    onFollowersClick = { onOpenConnections(viewModel.targetUserId, 0) },
                    onLikesClick = { showLikesDialog = true },
                )

                // Centered visitor action bar matching the reference styling
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isFollowing) {
                        OutlinedButton(
                            onClick = viewModel::toggleFollow,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).testTag("other_profile_follow_button"),
                        ) { Text("Following", color = MaterialTheme.colorScheme.onBackground) }
                    } else {
                        Button(
                            onClick = viewModel::toggleFollow,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).testTag("other_profile_follow_button"),
                        ) { Text("Follow") }
                    }
                    Spacer(Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = { viewModel.startDirectMessage(onOpenChat) },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f).testTag("other_profile_message_button"),
                    ) { Text("Message", color = MaterialTheme.colorScheme.onBackground) }
                }

                Spacer(Modifier.height(10.dp))
                ProfileBioSection(
                    profile = profile,
                    onWebsiteClick = { openWebsiteUrl(context, it) },
                )

                if (!message.isNullOrBlank()) {
                    Text(
                        text = message.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = KinoCyan,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    LaunchedEffect(message) {
                        kotlinx.coroutines.delay(2500L)
                        viewModel.consumeMessage()
                    }
                }

                Spacer(Modifier.height(14.dp))
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    indicator = { positions ->
                        if (selectedTab < positions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                                height = 2.dp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    },
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.GridOn, contentDescription = "Posted videos", modifier = Modifier.size(21.dp)) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.Repeat, contentDescription = "Reposts", modifier = Modifier.size(21.dp)) },
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = {
                            Icon(
                                if (likedTabVisible) Icons.Rounded.FavoriteBorder else Icons.Rounded.Lock,
                                contentDescription = "Liked videos",
                                modifier = Modifier.size(21.dp),
                            )
                        },
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (posts.isEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.VideoLibrary,
                            title = "No videos yet",
                            subtitle = "Videos eligible for your account relationship will appear here.",
                        )
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        ProfileVideoGridCell(
                            thumbnailUrl = post.thumbnailUrl,
                            mediaUrl = post.mediaUrl,
                            mediaType = post.mediaType,
                            viewsCount = post.viewsCount,
                            isPinned = post.isPinned,
                            onClick = { onOpenVideoViewer(viewModel.targetUserId, "POSTED", post.id) },
                        )
                    }
                }
            }
            1 -> {
                if (reposts.isEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Repeat,
                            title = "No reposts yet.",
                            subtitle = "Reposted videos from this creator will appear here.",
                        )
                    }
                } else {
                    items(reposts, key = { it.postId.ifBlank { it.id } }) { r ->
                        ProfileVideoGridCell(
                            thumbnailUrl = r.originalThumbnailUrl,
                            mediaUrl = r.originalMediaUrl,
                            mediaType = r.originalMediaType,
                            attributionLabel = "@${r.originalAuthorUsername}",
                            onClick = { onOpenVideoViewer(viewModel.targetUserId, "REPOSTED", r.postId.ifBlank { r.id }) },
                        )
                    }
                }
            }
            2 -> {
                if (!likedTabVisible) {
                    item(span = { GridItemSpan(3) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Lock,
                            title = "This user's liked videos are private",
                            subtitle = "Only the account owner can make liked videos visible.",
                        )
                    }
                } else if (likedPosts.isEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = "Your liked videos will appear here.",
                            subtitle = "No liked videos to display yet.",
                        )
                    }
                } else {
                    items(likedPosts, key = { it.postId.ifBlank { it.id } }) { item ->
                        ProfileVideoGridCell(
                            thumbnailUrl = item.thumbnailUrl,
                            mediaUrl = item.mediaUrl,
                            mediaType = item.mediaType,
                            attributionLabel = "@${item.authorUsername}",
                            onClick = { onOpenVideoViewer(viewModel.targetUserId, "LIKED", item.postId.ifBlank { item.id }) },
                        )
                    }
                }
            }
        }
    }

    if (showLikesDialog) {
        TotalLikesDialog(
            displayName = profile?.displayName ?: "Creator",
            totalLikes = totalLikes,
            publishedVideosCount = posts.size,
            onDismiss = { showLikesDialog = false },
        )
    }
}

@Composable
private fun QuickChipButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
