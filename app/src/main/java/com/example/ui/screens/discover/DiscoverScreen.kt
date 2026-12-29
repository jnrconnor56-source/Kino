package com.example.ui.screens.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FeedRepository
import com.example.data.firebase.KinoAiService
import com.example.data.firebase.KinoRepository
import com.example.data.local.KinoDatabase
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.KINO_CATEGORIES
import com.example.data.model.KinoPost
import com.example.data.model.LiveSession
import com.example.data.model.SoundTrack
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KinoLoadingSpinner
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DiscoverViewModel(
    private val feedRepo: FeedRepository,
    private val kinoRepo: KinoRepository,
    private val aiService: KinoAiService,
    private val localDb: KinoDatabase,
    val currentUserId: String,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _aiAnswer = MutableStateFlow<String?>(null)
    val aiAnswer: StateFlow<String?> = _aiAnswer.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    val posts: StateFlow<List<KinoPost>> = feedRepo.observePublicPosts()
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val creators: StateFlow<List<UserProfile>> = (
        if (currentUserId.isBlank()) flowOf(emptyList()) else kinoRepo.observePublicProfiles()
        )
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sounds: StateFlow<List<SoundTrack>> = feedRepo.observeSounds()
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val liveSessions: StateFlow<List<LiveSession>> = feedRepo.observeLiveSessions()
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = localDb.searchHistoryDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun updateQuery(q: String) {
        _query.value = q
    }

    fun submitSearch(q: String) {
        val clean = q.trim()
        _query.value = clean
        if (clean.isNotBlank()) {
            viewModelScope.launch {
                localDb.searchHistoryDao().insert(SearchHistoryEntity(query = clean))
            }
        }
    }

    fun deleteHistory(q: String) {
        viewModelScope.launch {
            localDb.searchHistoryDao().deleteByQuery(q)
        }
    }

    fun selectCategory(cat: String?) {
        _selectedCategory.value = if (_selectedCategory.value == cat) null else cat
    }

    fun askAiSearch() {
        val q = _query.value.trim().ifBlank { _selectedCategory.value.orEmpty() }
        if (q.isBlank()) {
            _aiError.value = "Type a topic or keyword first."
            return
        }
        viewModelScope.launch {
            _aiLoading.value = true
            _aiError.value = null
            _aiAnswer.value = ""
            val result = aiService.generateDiscoveryAnswer(q) { partial ->
                _aiAnswer.value = partial
            }
            _aiLoading.value = false
            result.onFailure {
                _aiError.value = it.localizedMessage ?: "AI Search failed."
                _aiAnswer.value = null
            }
        }
    }

    fun followCreator(creator: UserProfile) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            kinoRepo.toggleFollow(creator, currentlyFollowing = false)
        }
    }

    private fun hasFsCause(e: Throwable): Boolean =
        generateSequence(e) { it.cause }.any { it is FirebaseFirestoreException }
}

@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    onOpenLive: () -> Unit,
    onOpenMusicLibrary: () -> Unit,
    onOpenFeed: () -> Unit,
    onOpenUserProfile: (String) -> Unit = {},
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val creators by viewModel.creators.collectAsStateWithLifecycle()
    val sounds by viewModel.sounds.collectAsStateWithLifecycle()
    val lives by viewModel.liveSessions.collectAsStateWithLifecycle()
    val history by viewModel.searchHistory.collectAsStateWithLifecycle()
    val aiAnswer by viewModel.aiAnswer.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()

    val q = query.trim().lowercase()
    val filteredPosts = remember(posts, q, selectedCategory) {
        posts.filter { p ->
            val matchesCat = selectedCategory == null || p.category.equals(selectedCategory, ignoreCase = true)
            val matchesQ = q.isBlank() ||
                p.caption.lowercase().contains(q) ||
                p.authorName.lowercase().contains(q) ||
                p.hashtags.any { it.lowercase().contains(q) }
            matchesCat && matchesQ
        }
    }
    val filteredCreators = remember(creators, q) {
        creators.filter { c ->
            c.userId != viewModel.currentUserId && (
                q.isBlank() ||
                    c.displayName.lowercase().contains(q) ||
                    c.username.lowercase().contains(q)
                )
        }
    }
    val trendingTags = remember(posts) {
        posts.flatMap { it.hashtags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(10)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Discover", style = MaterialTheme.typography.headlineLarge)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text("Search creators, videos, #hashtags, sounds...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { viewModel.updateQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        viewModel.submitSearch(query)
                        viewModel.askAiSearch()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("discover_ai_search_button"),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask Gemini AI")
                }
                OutlinedButton(onClick = onOpenMusicLibrary, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sounds")
                }
                OutlinedButton(onClick = onOpenLive, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = KinoCoral, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Live (${lives.size})")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KINO_CATEGORIES.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { viewModel.selectCategory(cat) },
                    label = { Text(cat) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (aiLoading || !aiAnswer.isNullOrBlank() || !aiError.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KinoCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gemini Discover Insights", style = MaterialTheme.typography.titleSmall)
                            }
                            when {
                                aiLoading && aiAnswer.isNullOrBlank() -> KinoLoadingSpinner(size = 24.dp)
                                aiError != null -> Text(aiError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                else -> Text(aiAnswer.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (q.isBlank() && history.isNotEmpty()) {
                item {
                    Text("Recent Searches", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        history.forEach { h ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { viewModel.updateQuery(h.query) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(h.query, style = MaterialTheme.typography.labelMedium)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove search",
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { viewModel.deleteHistory(h.query) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (trendingTags.isNotEmpty()) {
                item {
                    Text("Trending Hashtags", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        trendingTags.forEach { (tag, count) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { viewModel.submitSearch(tag) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Tag, contentDescription = null, tint = KinoCyan, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("$tag ($count)", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            if (filteredCreators.isNotEmpty()) {
                item { Text("Creators on KINO", style = MaterialTheme.typography.titleMedium) }
                items(filteredCreators.take(6), key = { it.id }) { creator ->
                    Surface(
                        onClick = { onOpenUserProfile(creator.userId.ifBlank { creator.id }) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UserAvatar(url = creator.avatarUrl, name = creator.displayName, size = 46.dp, verified = creator.verified)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(creator.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("@${creator.username} • ${formatCompactCount(creator.followersCount)} followers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { viewModel.followCreator(creator) }, shape = RoundedCornerShape(12.dp)) {
                                Text("Follow")
                            }
                        }
                    }
                }
            }

            item { Text("Videos (${filteredPosts.size})", style = MaterialTheme.typography.titleMedium) }
            if (filteredPosts.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Search,
                        title = "No matching clips yet",
                        subtitle = "Try another keyword, clear filters, or ask Gemini AI for creative video ideas.",
                    )
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    Surface(
                        onClick = onOpenFeed,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UserAvatar(url = post.authorAvatarUrl, name = post.authorName, size = 42.dp, verified = post.authorVerified)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = post.caption.ifBlank { "${post.category} clip" },
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "@${post.authorUsername} • ${post.category} • ${formatCompactCount(post.likesCount)} likes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (sounds.isNotEmpty() && q.isNotBlank()) {
                item { Text("Sounds", style = MaterialTheme.typography.titleMedium) }
                items(sounds.filter { it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }) { s ->
                    Surface(
                        onClick = onOpenMusicLibrary,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = KinoCoral)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(s.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(s.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
