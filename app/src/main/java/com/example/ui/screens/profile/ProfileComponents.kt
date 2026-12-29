package com.example.ui.screens.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.KinoPost
import com.example.data.model.UserProfile
import com.example.ui.components.KinoVideoThumbnail
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.KinoAmber
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan

fun shareUserProfile(context: Context, profile: UserProfile?) {
    val handle = profile?.username?.ifBlank { "creator" } ?: "creator"
    val name = profile?.displayName?.ifBlank { "KINO Creator" } ?: "KINO Creator"
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "$name on KINO")
        putExtra(Intent.EXTRA_TEXT, "Check out $name (@$handle) on KINO: https://kino.app/@$handle")
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Profile"))
}

fun openWebsiteUrl(context: Context, rawUrl: String) {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return
    val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://$trimmed"
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
    }
}

@Composable
fun ProfileCoverBanner(
    coverUrl: String,
    title: String = "",
    topActions: @Composable () -> Unit,
    leadingAction: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (coverUrl.isNotBlank()) Modifier.height(104.dp) else Modifier),
    ) {
        if (coverUrl.isNotBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = "Profile cover image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0x88070709), MaterialTheme.colorScheme.background)),
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(52.dp)
                .padding(horizontal = 4.dp),
        ) {
            Box(modifier = Modifier.align(Alignment.CenterStart)) { leadingAction?.invoke() }
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
            ) { topActions() }
        }
    }
}

@Composable
fun ProfileIdentityBlock(
    profile: UserProfile?,
    onWebsiteClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(KinoCoral)
                .padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!profile?.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = profile?.avatarUrl.orEmpty(),
                    contentDescription = "${profile?.displayName ?: "Creator"} avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            } else {
                val initial = profile?.displayName?.firstOrNull()?.uppercase() ?: "K"
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(KinoCoral),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "@${profile?.username?.ifBlank { "creator" } ?: "creator"}",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (profile?.verified == true) {
                Spacer(Modifier.width(5.dp))
                Icon(
                    Icons.Rounded.Verified,
                    contentDescription = "Verified account",
                    tint = KinoCyan,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (profile?.accountPrivate == true) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = "Private account",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "Private account",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ProfileBioSection(
    profile: UserProfile?,
    onWebsiteClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!profile?.bio.isNullOrBlank()) {
            Text(
                text = profile?.bio.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val hasWebsite = !profile?.website.isNullOrBlank()
        val hasLocation = !profile?.location.isNullOrBlank()
        if (hasWebsite || hasLocation) {
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasWebsite) {
                    val site = profile?.website.orEmpty()
                    Row(
                        modifier = Modifier
                            .clickable { onWebsiteClick(site) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = KinoCyan, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = site.removePrefix("https://").removePrefix("http://"),
                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.Underline),
                            color = KinoCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (hasLocation) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = profile?.location.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileStatsRow(
    followingCount: Long,
    followersCount: Long,
    totalLikes: Long,
    onFollowingClick: () -> Unit,
    onFollowersClick: () -> Unit,
    onLikesClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatCell(
            value = formatCompactCount(followingCount),
            label = "Following",
            testTag = "profile_stat_following",
            onClick = onFollowingClick,
        )
        StatCell(
            value = formatCompactCount(followersCount),
            label = "Followers",
            testTag = "profile_stat_followers",
            onClick = onFollowersClick,
        )
        StatCell(
            value = formatCompactCount(totalLikes),
            label = "Likes",
            testTag = "profile_stat_likes",
            onClick = onLikesClick,
        )
    }
}

@Composable
private fun StatCell(
    value: String,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ProfileVideoGridCell(
    thumbnailUrl: String,
    mediaUrl: String,
    mediaType: String,
    viewsCount: Long? = null,
    isPinned: Boolean = false,
    visibility: String = "PUBLIC",
    processingStatus: String = "READY",
    showOwnerBadges: Boolean = false,
    attributionLabel: String? = null,
    onClick: () -> Unit,
    onManageClick: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .aspectRatio(9f / 12f)
            .clickable(onClick = onClick),
    ) {
        KinoVideoThumbnail(
            thumbnailUrl = thumbnailUrl,
            mediaUrl = mediaUrl,
            mediaType = mediaType,
            contentDescription = "Video thumbnail",
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle readability gradient bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB000000))),
                ),
        )

        // Top-left pinned badge
        if (isPinned) {
            Surface(
                color = KinoCoral,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = Color.White, modifier = Modifier.size(10.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Pinned", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }

        // Top-right owner privacy / processing indicator or menu button
        if (showOwnerBadges) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (processingStatus) {
                    "PROCESSING" -> Icon(
                        Icons.Rounded.HourglassTop,
                        contentDescription = "Processing",
                        tint = KinoAmber,
                        modifier = Modifier.size(15.dp).padding(end = 2.dp),
                    )
                    "FAILED" -> Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = "Upload failed",
                        tint = KinoCoral,
                        modifier = Modifier.size(15.dp).padding(end = 2.dp),
                    )
                }
                when (visibility) {
                    "PRIVATE" -> Icon(Icons.Rounded.Lock, contentDescription = "Private", tint = Color.White, modifier = Modifier.size(14.dp))
                    "FOLLOWERS" -> Icon(Icons.Rounded.People, contentDescription = "Followers only", tint = Color.White, modifier = Modifier.size(14.dp))
                    "FRIENDS" -> Icon(Icons.Rounded.Group, contentDescription = "Friends only", tint = Color.White, modifier = Modifier.size(14.dp))
                }
                if (onManageClick != null) {
                    IconButton(
                        onClick = onManageClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0x88000000)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "Manage video",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bottom-left view count or repost attribution
        if (!attributionLabel.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Repeat, contentDescription = null, tint = KinoCyan, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = attributionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (viewsCount != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(1.dp))
                Text(
                    text = formatCompactCount(viewsCount),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
fun TotalLikesDialog(
    displayName: String,
    totalLikes: Long,
    publishedVideosCount: Int,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Favorite, contentDescription = null, tint = KinoCoral, modifier = Modifier.size(34.dp)) },
        title = { Text("Total Likes") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = formatCompactCount(totalLikes),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = KinoCoral,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "$displayName has received ${formatCompactCount(totalLikes)} total likes across $publishedVideosCount eligible published videos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
