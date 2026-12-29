package com.example.ui.screens.create

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.StorageRepository
import com.example.ui.theme.KinoCoral
import com.example.ui.theme.KinoCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CreateStudioScreen(
    viewModel: CreateViewModel,
    onClose: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenMusicLibrary: () -> Unit,
    onOpenPublish: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val draft by viewModel.draft.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashOn by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var timerSec by remember { mutableIntStateOf(0) }
    var countdownLeft by remember { mutableIntStateOf(0) }
    var recordedSeconds by remember { mutableIntStateOf(0) }
    var selectedDuration by remember { mutableStateOf("15s") }
    var selectedMode by remember { mutableStateOf("Camera") }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val isVideo = mime.startsWith("video")
            val type = if (isVideo) "VIDEO" else "IMAGE"
            coroutineScope.launch {
                val cachedUri = StorageRepository.copyMediaToAppCache(
                    context = context.applicationContext,
                    sourceUri = uri,
                    isVideo = isVideo,
                ) ?: uri
                viewModel.setMedia(cachedUri.toString(), type)
                onOpenEditor()
            }
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                delay(1000L)
                recordedSeconds += 1
            }
        }
    }

    LaunchedEffect(countdownLeft) {
        if (countdownLeft > 0) {
            delay(1000L)
            countdownLeft -= 1
            if (countdownLeft == 0) isRecording = true
        }
    }

    LaunchedEffect(flashOn, activeCamera) {
        activeCamera?.cameraControl?.enableTorch(flashOn)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070709)),
    ) {
        if (hasCameraPermission) {
            val previewView = remember { PreviewView(context) }
            DisposableEffect(lensFacing, lifecycleOwner) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val executor = ContextCompat.getMainExecutor(context)
                cameraProviderFuture.addListener(
                    {
                        try {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                            provider.unbindAll()
                            activeCamera = provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        } catch (_: Exception) {
                            activeCamera = null
                        }
                    },
                    executor,
                )
                onDispose {
                    runCatching { cameraProviderFuture.get().unbindAll() }
                }
            }
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(54.dp))
                Text(
                    "Enable Camera",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Allow camera and mic to shoot clips, or tap Upload to pick media from your gallery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA0A4B0),
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
                        )
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("grant_camera_button"),
                ) {
                    Text("Allow Camera")
                }
            }
        }

        // Countdown overlay
        if (countdownLeft > 0) {
            Text(
                text = countdownLeft.toString(),
                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = KinoCyan,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Top controls: Close (X) + centered "Add sound" pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.CenterStart),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close studio", tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Surface(
                onClick = onOpenMusicLibrary,
                color = Color(0x881A1B20),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = draft.soundTitle.ifBlank { "Add sound" },
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            if (isRecording || recordedSeconds > 0) {
                Text(
                    text = String.format("%02d:%02d", recordedSeconds / 60, recordedSeconds % 60),
                    color = if (isRecording) KinoCoral else Color.White,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp),
                )
            }
        }

        // Right vertical labeled tool rail (Flip, Speed, Filters, Edit, Timer, Flash)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 64.dp, end = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StudioRailTool(
                icon = Icons.Rounded.Cameraswitch,
                label = "Flip",
                onClick = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                        CameraSelector.LENS_FACING_FRONT
                    } else {
                        CameraSelector.LENS_FACING_BACK
                    }
                },
            )
            StudioRailTool(
                icon = Icons.Rounded.Speed,
                label = if (draft.speed == 1f) "Speed" else "${draft.speed}x",
                tint = if (draft.speed != 1f) KinoCyan else Color.White,
                onClick = {
                    val next = when (draft.speed) {
                        0.5f -> 1f
                        1f -> 1.5f
                        1.5f -> 2f
                        else -> 0.5f
                    }
                    viewModel.updateDraft { it.copy(speed = next) }
                },
            )
            StudioRailTool(
                icon = Icons.Rounded.FilterVintage,
                label = "Filters",
                onClick = onOpenEditor,
            )
            StudioRailTool(
                icon = Icons.Rounded.AutoFixHigh,
                label = "Beautify",
                onClick = onOpenEditor,
            )
            StudioRailTool(
                icon = Icons.Rounded.Timer,
                label = if (timerSec > 0) "${timerSec}s" else "Timer",
                tint = if (timerSec > 0) KinoCyan else Color.White,
                onClick = {
                    timerSec = when (timerSec) {
                        0 -> 3
                        3 -> 10
                        else -> 0
                    }
                },
            )
            StudioRailTool(
                icon = if (flashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                label = "Flash",
                tint = if (flashOn) KinoCyan else Color.White,
                onClick = { flashOn = !flashOn },
            )
        }

        // Bottom controls matching the reference camera layout
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Duration row: 3m  60s  15s
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 18.dp),
            ) {
                listOf("3m", "60s", "15s").forEach { dur ->
                    val selected = selectedDuration == dur
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color(0x44FFFFFF) else Color.Transparent)
                            .clickable { selectedDuration = dur }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = dur,
                            color = if (selected) Color.White else Color(0xFFA0A4B0),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                        )
                    }
                }
            }

            // Shutter row: Effects — Record — Upload
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenEditor)
                        .testTag("studio_effects_button"),
                ) {
                    Surface(
                        color = Color(0x33FFFFFF),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.SentimentSatisfiedAlt,
                                contentDescription = "Effects and editor",
                                tint = Color(0xFFFFD6C9),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text("Effects", color = Color.White, style = MaterialTheme.typography.labelSmall)
                }

                // Concentric magenta-red shutter button
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .border(3.5.dp, KinoCoral.copy(alpha = 0.72f), CircleShape)
                        .clickable {
                            if (isRecording) {
                                isRecording = false
                                onOpenPublish()
                            } else if (timerSec > 0) {
                                countdownLeft = timerSec
                            } else {
                                isRecording = true
                            }
                        }
                        .padding(6.dp)
                        .testTag("studio_record_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isRecording) 30.dp else 62.dp)
                            .clip(if (isRecording) RoundedCornerShape(8.dp) else CircleShape)
                            .background(KinoCoral),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                            )
                        }
                        .testTag("pick_media_button"),
                ) {
                    Surface(
                        color = Color(0x33FFFFFF),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .size(44.dp)
                            .border(1.5.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(10.dp)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = "Upload from gallery",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text("Upload", color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }

            // Bottom mode selector: Camera · Story · Templates
            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.Top,
            ) {
                listOf("Camera", "Story", "Templates").forEach { mode ->
                    val active = selectedMode == mode
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                selectedMode = mode
                                if (mode == "Templates") {
                                    onOpenEditor()
                                }
                            },
                    ) {
                        Text(
                            text = mode,
                            color = if (active) Color.White else Color(0xFF9E9FA8),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioRailTool(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
