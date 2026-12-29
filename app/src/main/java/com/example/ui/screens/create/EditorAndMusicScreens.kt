package com.example.ui.screens.create

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.KinoMediaSurface
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan

private val KINO_FILTERS = listOf("Original", "Cinema", "Vivid", "Noir", "Warm", "Cool")

@Composable
fun VideoEditorScreen(
    viewModel: CreateViewModel,
    onBack: () -> Unit,
    onNextPublish: () -> Unit,
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()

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
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Edit Studio", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onNextPublish) { Text("Next") }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                KinoMediaSurface(
                    mediaUrl = draft.mediaUri,
                    mediaType = draft.mediaType,
                    isPlaying = true,
                    muted = true,
                    filterName = draft.filterName,
                    brightness = draft.brightness,
                    contrast = draft.contrast,
                    saturation = draft.saturation,
                    rotationDeg = draft.rotationDeg,
                )
                if (draft.overlayText.isNotBlank()) {
                    Surface(
                        color = Color(0xAA000000),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Text(
                            draft.overlayText,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Text("Filters", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KINO_FILTERS.forEach { f ->
                    FilterChip(
                        selected = draft.filterName == f,
                        onClick = { viewModel.updateDraft { it.copy(filterName = f) } },
                        label = { Text(f) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Rotate (${draft.rotationDeg.toInt()}°)", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(
                    onClick = { viewModel.updateDraft { it.copy(rotationDeg = (it.rotationDeg + 90f) % 360f) } },
                ) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rotate 90°")
                }
            }

            Text("Brightness", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = draft.brightness,
                onValueChange = { v -> viewModel.updateDraft { it.copy(brightness = v) } },
                valueRange = -0.5f..0.5f,
            )
            Text("Contrast", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = draft.contrast,
                onValueChange = { v -> viewModel.updateDraft { it.copy(contrast = v) } },
                valueRange = 0.6f..1.6f,
            )
            Text("Saturation", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = draft.saturation,
                onValueChange = { v -> viewModel.updateDraft { it.copy(saturation = v) } },
                valueRange = 0f..2f,
            )

            OutlinedTextField(
                value = draft.overlayText,
                onValueChange = { v -> viewModel.updateDraft { it.copy(overlayText = v) } },
                label = { Text("On-Screen Text Overlay") },
                placeholder = { Text("Add a bold title or hook...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = viewModel::saveLocalDraft,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Draft")
                }
                Button(
                    onClick = onNextPublish,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Continue")
                }
            }
        }
    }
}

@Composable
fun MusicLibraryScreen(
    viewModel: CreateViewModel,
    onBack: () -> Unit,
) {
    val sounds by viewModel.sounds.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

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
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
            Text("Sounds & Music", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { showAddDialog = true }) { Icon(Icons.Rounded.Add, contentDescription = "Add original sound") }
        }

        InfoBannerCard(
            icon = Icons.Rounded.MusicNote,
            title = "Original & Licensed Tracks Only",
            description = "KINO enforces creator-safe licensing. Add your own original sounds or connect a licensed music catalog backend.",
            accent = KinoCyan,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(12.dp))

        if (sounds.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.MusicNote,
                title = "No sounds in library yet",
                subtitle = "Register an original creator sound to attach it to KINO clips.",
                actionLabel = "Add Original Sound",
                onAction = { showAddDialog = true },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(sounds, key = { it.id }) { sound ->
                    val selected = draft.soundTitle == sound.title
                    Surface(
                        onClick = {
                            viewModel.selectSound(sound)
                            onBack()
                        },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = KinoCoral)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sound.title, style = MaterialTheme.typography.titleSmall)
                                Text("${sound.artist} • ${sound.category} • ${sound.durationSec}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = KinoCyan)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var artist by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Original Sound") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Sound Title") }, singleLine = true)
                    OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Creator / Artist") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && artist.isNotBlank(),
                    onClick = {
                        viewModel.addOriginalSound(title, artist, "Original")
                        showAddDialog = false
                    },
                ) { Text("Save Sound") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
        )
    }
}
