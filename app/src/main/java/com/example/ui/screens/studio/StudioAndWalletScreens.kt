package com.example.ui.screens.studio

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LiveSession
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.KinoLoadingSpinner
import com.example.ui.components.MetricPill
import com.example.ui.components.formatCompactCount
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.theme.KinoAmber
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import com.example.ui.theme.KinoEmerald

@Composable
fun CreatorStudioScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
) {
    val myPosts by viewModel.myPosts.collectAsStateWithLifecycle()
    val ideas by viewModel.creatorIdeas.collectAsStateWithLifecycle()
    val ideasLoading by viewModel.ideasLoading.collectAsStateWithLifecycle()
    var niche by remember { mutableStateOf("") }

    val totalViews = remember(myPosts) { myPosts.sumOf { it.viewsCount } }
    val totalLikes = remember(myPosts) { myPosts.sumOf { it.likesCount } }
    val totalComments = remember(myPosts) { myPosts.sumOf { it.commentsCount } }
    val totalShares = remember(myPosts) { myPosts.sumOf { it.sharesCount } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Creator Studio", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Live Firestore Analytics", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill("Views", formatCompactCount(totalViews), KinoCyan, Modifier.weight(1f))
                MetricPill("Likes", formatCompactCount(totalLikes), KinoCoral, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill("Comments", formatCompactCount(totalComments), KinoEmerald, Modifier.weight(1f))
                MetricPill("Shares", formatCompactCount(totalShares), KinoAmber, Modifier.weight(1f))
            }

            // Real Canvas chart comparing creator's published posts
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Engagement by Metric", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(12.dp))
                    val barValues = listOf(
                        totalViews.toFloat(),
                        totalLikes.toFloat(),
                        totalComments.toFloat(),
                        totalShares.toFloat(),
                    )
                    val maxVal = (barValues.maxOrNull() ?: 1f).coerceAtLeast(1f)
                    val barColors = listOf(KinoCyan, KinoCoral, KinoEmerald, KinoAmber)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                    ) {
                        val slot = size.width / barValues.size
                        val barW = slot * 0.52f
                        barValues.forEachIndexed { idx, value ->
                            val frac = (value / maxVal).coerceIn(0.06f, 1f)
                            val h = size.height * frac
                            drawRoundRect(
                                color = barColors[idx],
                                topLeft = Offset(idx * slot + (slot - barW) / 2f, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(10f, 10f),
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        listOf("Views", "Likes", "Comments", "Shares").forEach {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KinoCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gemini Content Coach", style = MaterialTheme.typography.titleSmall)
                    }
                    OutlinedTextField(
                        value = niche,
                        onValueChange = { niche = it },
                        label = { Text("Your creator niche") },
                        placeholder = { Text("e.g., Accra street food, Afrobeats dance") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { viewModel.generateCreatorIdeas(niche) },
                        enabled = !ideasLoading,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Suggest Next Viral Ideas")
                    }
                    if (ideasLoading && ideas.isNullOrBlank()) KinoLoadingSpinner(size = 24.dp)
                    if (!ideas.isNullOrBlank()) {
                        Text(ideas.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun WalletScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
) {
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf("Paystack MoMo") }

    val pendingTotal = remember(txs) { txs.filter { it.status == "PENDING" }.sumOf { it.amountGhs } }
    val completedTotal = remember(txs) { txs.filter { it.status == "COMPLETED" }.sumOf { it.amountGhs } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Wallet & Monetization", style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                InfoBannerCard(
                    icon = Icons.Rounded.Payments,
                    title = "Paystack / Flutterwave (Ghana MoMo) Ready",
                    description = "Raw card details are never stored on device. Configure PAYSTACK_PUBLIC_KEY or FLUTTERWAVE_PUBLIC_KEY server-side to settle payouts.",
                    accent = KinoAmber,
                )
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("Completed (GHS)", String.format("%.2f", completedTotal), KinoEmerald, Modifier.weight(1f))
                    MetricPill("Pending (GHS)", String.format("%.2f", pendingTotal), KinoAmber, Modifier.weight(1f))
                }
            }
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Record Payout Request", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Paystack MoMo", "Flutterwave MoMo", "Bank Transfer").forEach { p ->
                                FilterChip(selected = provider == p, onClick = { provider = p }, label = { Text(p) })
                            }
                        }
                        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (GHS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Account reference / note (no card numbers)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                viewModel.requestPayout(amount, provider, note)
                                amount = ""
                                note = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Submit Pending Request")
                        }
                    }
                }
            }
            item { Text("Transaction Ledger (${txs.size})", style = MaterialTheme.typography.titleMedium) }
            if (txs.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CardGiftcard,
                        title = "No transactions recorded",
                        subtitle = "Verified gifts, rewards, subscriptions, and payout requests will appear here.",
                    )
                }
            } else {
                items(txs, key = { it.id }) { tx ->
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(tx.type.replace("_", " "), style = MaterialTheme.typography.titleSmall)
                                Text("${tx.provider} • ${tx.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("GHS ${String.format("%.2f", tx.amountGhs)}", style = MaterialTheme.typography.titleMedium, color = KinoCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveSessionsScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
) {
    val sessions by viewModel.liveSessions.collectAsStateWithLifecycle()
    val liveChat by viewModel.liveChat.collectAsStateWithLifecycle()
    var activeSession by remember { mutableStateOf<LiveSession?>(null) }
    var title by remember { mutableStateOf("") }
    var chatText by remember { mutableStateOf("") }

    LaunchedEffect(activeSession?.id) {
        activeSession?.let { viewModel.observeLiveChat(it.id) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("KINO Live Rooms", style = MaterialTheme.typography.titleLarge)
        }

        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoBannerCard(
                icon = Icons.Rounded.LiveTv,
                title = "LiveKit / Agora Video Transport Required",
                description = "Firestore live session signaling and real-time chat work now. Configure LIVEKIT_SERVER_URL & token endpoint to stream live WebRTC video (no prerecorded video is simulated).",
                accent = KinoCoral,
            )

            val current = activeSession
            if (current != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(current.title, style = MaterialTheme.typography.titleMedium)
                            Text("Host: ${current.hostName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (current.hostId == viewModel.currentUserId) {
                            OutlinedButton(onClick = {
                                viewModel.endLive(current.id)
                                activeSession = null
                            }) { Text("End") }
                        } else {
                            OutlinedButton(onClick = { activeSession = null }) { Text("Leave") }
                        }
                    }
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(liveChat, key = { it.id }) { m ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(12.dp)) {
                            Text("${m.senderName}: ${m.text}", modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                    OutlinedTextField(value = chatText, onValueChange = { chatText = it }, placeholder = { Text("Send live comment...") }, singleLine = true, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = chatText.isNotBlank(),
                        onClick = {
                            viewModel.sendLiveChat(current.id, current.hostId, chatText)
                            chatText = ""
                        },
                    ) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send live chat") }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, placeholder = { Text("Broadcast title...") }, singleLine = true, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            val t = title
                            title = ""
                            viewModel.startLive(t, "Entertainment") { id ->
                                activeSession = LiveSession(id = id, hostId = viewModel.currentUserId, hostName = "You", title = t)
                            }
                        },
                    ) { Text("Start") }
                }
                if (sessions.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.LiveTv,
                        title = "No active live rooms",
                        subtitle = "Start a live room above to test real-time Firestore chat signaling.",
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sessions, key = { it.id }) { s ->
                            Surface(onClick = { activeSession = s }, color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(s.title, style = MaterialTheme.typography.titleSmall)
                                        Text("By ${s.hostName} • ${s.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("JOIN", color = KinoCoral, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
