package com.example.ui.screens

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BoothFilter
import com.example.data.BoothSettings
import com.example.ui.ActiveBoothState
import com.example.ui.components.ExternalCameraGuideDialog
import com.example.ui.theme.BoothObsidian
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.BoothSurfaceHigh
import com.example.ui.theme.CoralFlash
import com.example.ui.theme.MintLive
import com.example.util.BoothMediaHelper
import com.example.util.CameraSourceMode
import com.example.util.ExternalCameraHelper
import com.example.util.ExternalCameraStatus
import com.example.util.StripComposer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun BoothCaptureScreen(
    boothState: ActiveBoothState,
    settings: BoothSettings,
    onSelectFilter: (BoothFilter) -> Unit,
    onSelectCameraSource: (CameraSourceMode) -> Unit,
    onPhotoCaptured: (String, Int?) -> Unit,
    onPhotosImported: (List<String>) -> Unit,
    onRequestRetake: (Int) -> Unit,
    onFinishToEditor: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var externalStatus by remember {
        mutableStateOf(ExternalCameraHelper.inspectExternalCameras(context))
    }
    var usbScanTrigger by remember { mutableIntStateOf(0) }
    var showExternalGuide by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var countdown by remember { mutableIntStateOf(0) }
    var isSequenceRunning by remember { mutableStateOf(false) }
    var showFlashOverlay by remember { mutableStateOf(false) }

    val cameraMode = settings.cameraSourceMode

    // Auto-detect USB cameras/capture cards when plugged in or removed
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                usbScanTrigger++
            }
        }
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val totalSlots = boothState.selectedLayout.slotCount
    val capturedCount = boothState.capturedPhotos.size

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    val multiPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = totalSlots.coerceAtLeast(2)),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onPhotosImported(uris.map { it.toString() })
        }
    }

    val singlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            onPhotoCaptured(uri.toString(), boothState.retakeIndex)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun takeSingleShot(targetSlot: Int?, onDone: () -> Unit = {}) {
        val capture = imageCapture
        if (capture == null) {
            cameraError = "Kamera belum siap. Anda juga bisa impor foto dari galeri."
            onDone()
            return
        }
        val outputFile = BoothMediaHelper.createTempCaptureFile(context)
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        if (settings.screenFlashEnabled) {
            showFlashOverlay = true
        }
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                        if (cameraMode == CameraSourceMode.FRONT && settings.mirrorFrontCamera) {
                            StripComposer.mirrorBitmapIfNeeded(outputFile, true)
                        }
                        onPhotoCaptured(outputFile.absolutePath, targetSlot)
                        delay(180)
                        showFlashOverlay = false
                        onDone()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    showFlashOverlay = false
                    cameraError = "Gagal memotret: ${exception.message ?: "coba lagi"}"
                    onDone()
                }
            },
        )
    }

    fun startAutoSequence() {
        if (isSequenceRunning) return
        val retakeIdx = boothState.retakeIndex
        val shotsNeeded = if (retakeIdx != null) 1 else (totalSlots - capturedCount).coerceAtLeast(0)
        if (shotsNeeded == 0) {
            onFinishToEditor()
            return
        }
        isSequenceRunning = true
        scope.launch {
            repeat(shotsNeeded) { step ->
                val secs = settings.timerSeconds.coerceAtLeast(1)
                for (t in secs downTo 1) {
                    countdown = t
                    delay(900)
                }
                countdown = 0
                var shotDone = false
                takeSingleShot(targetSlot = if (step == 0) retakeIdx else null) {
                    shotDone = true
                }
                while (!shotDone) {
                    delay(80)
                }
                if (step < shotsNeeded - 1) {
                    delay(650)
                }
            }
            isSequenceRunning = false
        }
    }

    // Auto-tint hint overlay matching selected filter vibe
    val filterOverlayTint = when (boothState.selectedFilter) {
        BoothFilter.WARM_GLOW -> Color(0x18FFA836)
        BoothFilter.SOFT_PEACH -> Color(0x1CFF8FA3)
        BoothFilter.RETRO_FILM -> Color(0x20C49A6C)
        BoothFilter.COOL_MINT -> Color(0x1C38BDF8)
        BoothFilter.SEPIA_VINTAGE -> Color(0x28966F33)
        BoothFilter.BW_CLASSIC -> Color(0x28111111)
        BoothFilter.CONTRAST_POP -> Color(0x10FF4F6D)
        BoothFilter.ORIGINAL -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BoothObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (hasCameraPermission) {
            val previewView = remember {
                PreviewView(context).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            DisposableEffect(cameraMode, usbScanTrigger, lifecycleOwner) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val listener = Runnable {
                    runCatching {
                        val provider = cameraProviderFuture.get()
                        externalStatus = ExternalCameraHelper.inspectExternalCameras(context, provider)
                        val selector = ExternalCameraHelper.buildCameraSelector(cameraMode, provider)
                        if (selector == null) {
                            provider.unbindAll()
                            imageCapture = null
                            cameraError = if (cameraMode == CameraSourceMode.EXTERNAL) {
                                if (externalStatus.hasUsbVideoHardwareAttached) {
                                    "Perangkat USB video terdeteksi (${externalStatus.usbVideoDevices.joinToString()}), namun tablet belum meneruskannya ke CameraX. Lihat panduan Fujifilm atau gunakan Impor."
                                } else {
                                    "Belum ada kamera eksternal (USB) yang terdeteksi. Sambungkan kabel Fujifilm/Capture Card lalu tekan Pindai Ulang."
                                }
                            } else {
                                "Kamera ${cameraMode.fullLabel} tidak tersedia di perangkat ini."
                            }
                            return@runCatching
                        }
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                        imageCapture = capture
                        cameraError = null
                    }.onFailure { err ->
                        imageCapture = null
                        cameraError = "Kamera tidak tersedia di perangkat ini. Gunakan tombol Galeri untuk memilih foto."
                        err.printStackTrace()
                    }
                }
                cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))
                onDispose {
                    runCatching { cameraProviderFuture.get().unbindAll() }
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Top capture bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("capture_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White,
                        )
                    }

                    Surface(
                        color = BoothSurfaceHigh,
                        shape = RoundedCornerShape(50.dp),
                    ) {
                        Text(
                            text = if (boothState.retakeIndex != null) {
                                "FOTO ULANG SLOT ${boothState.retakeIndex + 1}"
                            } else {
                                "${capturedCount.coerceAtMost(totalSlots)} / $totalSlots • ${boothState.selectedLayout.shortLabel.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            usbScanTrigger++
                            showExternalGuide = true
                        },
                        modifier = Modifier.testTag("external_guide_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Usb,
                            contentDescription = "Panduan kamera eksternal dan Fujifilm",
                            tint = if (externalStatus.isReadyForLiveView || cameraMode == CameraSourceMode.EXTERNAL) MintLive else Color.White,
                        )
                    }
                }

                // 3-Way Camera Source Selector (Depan | Belakang | USB)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CameraSourceMode.entries.forEach { mode ->
                        val selected = mode == cameraMode
                        val isUsbReady = mode == CameraSourceMode.EXTERNAL && externalStatus.isReadyForLiveView
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (selected) CoralFlash else BoothSurfaceHigh,
                            border = if (isUsbReady && !selected) BorderStroke(1.5.dp, MintLive) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .clickable {
                                    onSelectCameraSource(mode)
                                    if (mode == CameraSourceMode.EXTERNAL) {
                                        usbScanTrigger++
                                    }
                                }
                                .testTag("camera_source_${mode.name.lowercase()}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp),
                            ) {
                                if (mode == CameraSourceMode.EXTERNAL) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (externalStatus.isReadyForLiveView) MintLive else Color.White.copy(alpha = 0.4f)),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Live camera preview container
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(BoothSurface)
                        .border(1.5.dp, BoothSurfaceHigh, RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (filterOverlayTint != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(filterOverlayTint),
                        )
                    }

                    // Camera unavailable fallback overlay
                    cameraError?.let { msg ->
                        Surface(
                            color = Color(0xD8121016),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = if (cameraMode == CameraSourceMode.EXTERNAL) Icons.Rounded.Usb else Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = if (cameraMode == CameraSourceMode.EXTERNAL) MintLive else CoralFlash,
                                    modifier = Modifier.size(36.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = msg,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (cameraMode == CameraSourceMode.EXTERNAL) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { usbScanTrigger++ },
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text("Pindai")
                                        }
                                        Button(
                                            onClick = { showExternalGuide = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = MintLive),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text("Panduan")
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                Button(
                                    onClick = {
                                        multiPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralFlash),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(stringResource(R.string.action_pick_gallery))
                                }
                            }
                        }
                    }

                    // Animated Countdown Ring
                    androidx.compose.animation.AnimatedVisibility(
                        visible = countdown > 0,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        val pulse by animateFloatAsState(
                            targetValue = if (countdown > 0) 1.08f else 0.7f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "countdown_pulse",
                        )
                        Box(
                            modifier = Modifier
                                .size(128.dp)
                                .scale(pulse)
                                .clip(CircleShape)
                                .background(CoralFlash.copy(alpha = 0.88f))
                                .border(4.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = countdown.toString(),
                                color = Color.White,
                                fontSize = 62.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Captured filmstrip slot thumbnails
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    repeat(totalSlots) { index ->
                        val photo = boothState.capturedPhotos.getOrNull(index)
                        val isRetaking = boothState.retakeIndex == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BoothSurfaceHigh)
                                .border(
                                    width = if (isRetaking) 2.5.dp else 1.dp,
                                    color = if (isRetaking) CoralFlash else Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    if (photo != null) {
                                        onRequestRetake(index)
                                    } else {
                                        singlePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (photo != null) {
                                AsyncImage(
                                    model = if (photo.startsWith("content://")) Uri.parse(photo) else File(photo),
                                    contentDescription = "Hasil foto slot ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xBB121016)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Foto ulang slot ${index + 1}",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            } else {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.45f),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BoothFilter.entries.forEach { filter ->
                        val selected = filter == boothState.selectedFilter
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (selected) CoralFlash else BoothSurfaceHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { onSelectFilter(filter) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(filter.badgeColorHex)),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = filter.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Bottom tactile shutter dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Pick from gallery
                    IconButton(
                        onClick = {
                            multiPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(BoothSurfaceHigh)
                            .testTag("capture_import_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Pilih foto dari galeri",
                            tint = Color.White,
                        )
                    }

                    // Shutter / Auto Sequence button
                    val readyToFinish = capturedCount >= totalSlots && boothState.retakeIndex == null
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CircleShape)
                            .border(4.dp, Color.White, CircleShape)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(if (readyToFinish) MintLive else CoralFlash)
                            .clickable(enabled = !isSequenceRunning) {
                                if (readyToFinish) {
                                    onFinishToEditor()
                                } else {
                                    startAutoSequence()
                                }
                            }
                            .testTag("shutter_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (readyToFinish) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Lanjut ke editor strip",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Mulai potret otomatis",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }

                    // Next / Done button
                    IconButton(
                        onClick = { if (capturedCount > 0) onFinishToEditor() },
                        enabled = capturedCount > 0,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(if (capturedCount > 0) MintLive else BoothSurfaceHigh)
                            .alpha(if (capturedCount > 0) 1f else 0.4f)
                            .testTag("finish_capture_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Lanjut edit hasil",
                            tint = Color.White,
                        )
                    }
                }
            }
        } else {
            // Permission prompt with zero-permission Photo Picker alternative
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = CircleShape,
                    color = CoralFlash.copy(alpha = 0.2f),
                    modifier = Modifier.size(84.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = CoralFlash,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.camera_permission_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.camera_permission_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(26.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralFlash),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("grant_camera_button"),
                ) {
                    Text(stringResource(R.string.action_grant_camera))
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        multiPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("permission_fallback_gallery_button"),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_pick_gallery))
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onBack,
                    border = BorderStroke(1.dp, Color.Transparent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White.copy(alpha = 0.7f)),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Kembali")
                }
            }
        }

        // Full-screen soft flash pulse
        AnimatedVisibility(
            visible = showFlashOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.92f)),
            )
        }
    }

    if (showExternalGuide) {
        ExternalCameraGuideDialog(
            status = externalStatus,
            currentMode = cameraMode,
            onRescan = { usbScanTrigger++ },
            onSelectExternal = {
                onSelectCameraSource(CameraSourceMode.EXTERNAL)
                usbScanTrigger++
            },
            onDismiss = { showExternalGuide = false },
        )
    }
}
