package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan

data class KinoNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isCreate: Boolean = false,
)

val KINO_NAV_TABS = listOf(
    KinoNavTab(KinoRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    KinoNavTab(KinoRoutes.DISCOVER, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    KinoNavTab(KinoRoutes.CREATE, "Create", Icons.Filled.Add, Icons.Filled.Add, isCreate = true),
    KinoNavTab(KinoRoutes.INBOX, "Inbox", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    KinoNavTab(KinoRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person),
)

@Composable
fun KinoBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    darkOverlay: Boolean = false,
) {
    val useDark = darkOverlay || MaterialTheme.colorScheme.background == Color(0xFF070709)
    val containerColor = if (useDark) Color(0xFF070709) else MaterialTheme.colorScheme.surface
    val activeColor = if (useDark) Color.White else MaterialTheme.colorScheme.onSurface
    val inactiveColor = if (useDark) Color(0xFF9EA2AE) else MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = if (useDark) Color(0xFF1F2026) else MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = containerColor,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(dividerColor),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(58.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KINO_NAV_TABS.forEach { tab ->
                    val selected = currentRoute == tab.route
                    if (tab.isCreate) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .width(52.dp)
                                .height(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onNavigate(tab.route) }
                                .testTag("nav_create_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Cyan left edge + magenta-red right edge layered pill
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(end = 6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(KinoCyan),
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(start = 6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(KinoCoral),
                            )
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (useDark) Color(0xFF0D0E12) else MaterialTheme.colorScheme.onSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Create video",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigate(tab.route) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("nav_${tab.route}_button"),
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) activeColor else inactiveColor,
                                modifier = Modifier.size(23.dp),
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) activeColor else inactiveColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KinoNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
        KINO_NAV_TABS.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(tab.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                    )
                },
                label = { Text(tab.label) },
            )
        }
    }
}
