package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BoothLayout
import com.example.data.BoothSettings
import com.example.data.FrameTemplateEntity
import com.example.data.PhotoSessionEntity
import com.example.data.VoucherEntity
import com.example.ui.ActiveBoothState
import com.example.ui.components.EventBrandingDialog
import com.example.ui.components.ExternalCameraGuideDialog
import com.example.ui.components.LiveStripPreview
import com.example.ui.theme.BoothObsidian
import com.example.ui.theme.CoralFlash
import com.example.ui.theme.MintLive
import com.example.util.CameraSourceMode
import com.example.util.ExternalCameraHelper
import java.io.File

@Composable
fun BoothHomeScreen(
    boothState: ActiveBoothState,
    activeTemplate: FrameTemplateEntity,
    settings: BoothSettings,
    recentSessions: List<PhotoSessionEntity>,
    onSelectLayout: (BoothLayout) -> Unit,
    onUpdateTimer: (Int) -> Unit,
    onToggleMirror: (Boolean) -> Unit,
    onToggleFlash: (Boolean) -> Unit,
    onSelectCameraSource: (CameraSourceMode) -> Unit,
    onUpdateEventBranding: (String, String, String, Boolean) -> Unit,
    onValidateVoucher: (String, (Boolean, String) -> Unit) -> Unit,
    onStartCapture: () -> Unit,
    onPhotosImported: (List<String>) -> Unit,
    onOpenFramesTab: () -> Unit,
    onOpenSessionDetail: (PhotoSessionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showBrandingDialog by remember { mutableStateOf(false) }
    var showVoucherGate by remember { mutableStateOf(false) }
    var showCameraGuide by remember { mutableStateOf(false) }
    var externalStatus by remember {
        mutableStateOf(ExternalCameraHelper.inspectExternalCameras(context))
    }

    val multiPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onPhotosImported(uris.map { it.toString() })
        }
    }

    val heroPlaceholder = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_studio) else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Editorial top brand header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MintLive),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "STUDIO SIAP • ${boothState.selectedLayout.shortLabel.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .clickable { showBrandingDialog = true }
                        .testTag("edit_event_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Ubah nama event",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = settings.activeEventTitle.take(14),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Studio Hero Banner with Start CTA
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(214.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(BoothObsidian),
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_studio,
                    contentDescription = stringResource(R.string.cd_hero_studio),
                    placeholder = heroPlaceholder,
                    error = heroPlaceholder,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x22121016),
                                    Color(0x88121016),
                                    Color(0xE8121016),
                                ),
                            )
                        ),
                )

                // Top floating pill
                Surface(
                    color = Color(0xCC121016),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = settings.activeEventDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }

                // Bottom hero copy + CTA
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                ) {
                    Text(
                        text = settings.activeEventTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = settings.activeEventSubtitle.ifBlank { "Pose seru, cetak instan, bagikan seketika." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                if (settings.requireVoucherMode && boothState.appliedVoucher == null) {
                                    showVoucherGate = true
                                } else {
                                    onStartCapture()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralFlash),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("start_booth_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.cta_start_session),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                multiPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("import_photos_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "Impor foto dari galeri",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Impor")
                        }
                    }
                }
            }
        }

        // Voucher active chip if applied or required
        if (settings.requireVoucherMode || boothState.appliedVoucher != null) {
            item {
                val voucher = boothState.appliedVoucher
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (voucher != null) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showVoucherGate = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ConfirmationNumber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (voucher != null) {
                                    "Voucher ${voucher.code} aktif (${voucher.discountPercent}% diskon)"
                                } else {
                                    "Mode Kiosk aktif • Masukkan voucher sebelum sesi"
                                },
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Text(
                            text = if (voucher != null) "Ganti" else "Isi",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Active Frame & Mode Selector Card (Asymmetric Preview Layout)
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Live mini strip preview
                    LiveStripPreview(
                        template = activeTemplate,
                        layout = boothState.selectedLayout,
                        filter = boothState.selectedFilter,
                        eventTitle = settings.activeEventTitle,
                        eventSubtitle = settings.activeEventSubtitle,
                        eventDate = settings.activeEventDate,
                        showDate = settings.showDateOnStrip,
                        compact = true,
                        elevation = 6.dp,
                        modifier = Modifier.width(96.dp),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "FRAME TERPILIH",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = activeTemplate.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${boothState.selectedLayout.displayName} • ${boothState.selectedLayout.slotCount} foto • ${boothState.selectedFilter.displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = onOpenFramesTab,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("browse_frames_button"),
                        ) {
                            Text("Ganti Frame")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Layout Mode Picker Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih Mode Booth",
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BoothLayout.entries.forEach { layout ->
                        val selected = layout == boothState.selectedLayout
                        val container by animateColorAsState(
                            if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface,
                            label = "layout_bg",
                        )
                        val contentColor by animateColorAsState(
                            if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            label = "layout_fg",
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = container,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .width(136.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectLayout(layout) }
                                .testTag("layout_card_${layout.name.lowercase()}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) CoralFlash else MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "${layout.slotCount} FOTO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = layout.shortLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = contentColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Format ${layout.aspectHint}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = contentColor.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Capture Settings Row
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Timer cycle pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val next = when (settings.timerSeconds) {
                                    3 -> 5
                                    5 -> 10
                                    else -> 3
                                }
                                onUpdateTimer(next)
                            }
                            .testTag("timer_toggle_button"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Timer hitung mundur",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${settings.timerSeconds} dtk",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    // Mirror toggle pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (settings.mirrorFrontCamera) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleMirror(!settings.mirrorFrontCamera) }
                            .testTag("mirror_toggle_button"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = "Mirror kamera depan",
                                tint = if (settings.mirrorFrontCamera) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (settings.mirrorFrontCamera) "Mirror On" else "Normal",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    // Screen Flash pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (settings.screenFlashEnabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleFlash(!settings.screenFlashEnabled) }
                            .testTag("flash_toggle_button"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FlashOn,
                                contentDescription = "Flash layar",
                                tint = if (settings.screenFlashEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (settings.screenFlashEnabled) "Flash On" else "Flash Off",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    // External Camera / Fujifilm Guide pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (settings.cameraSourceMode == CameraSourceMode.EXTERNAL || externalStatus.hasUsbVideoHardwareAttached) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                externalStatus = ExternalCameraHelper.inspectExternalCameras(context)
                                showCameraGuide = true
                            }
                            .testTag("home_external_camera_button"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Usb,
                                contentDescription = "Sumber kamera dan panduan Fujifilm",
                                tint = if (settings.cameraSourceMode == CameraSourceMode.EXTERNAL || externalStatus.hasUsbVideoHardwareAttached) {
                                    MintLive
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = settings.cameraSourceMode.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Recent captured strips carousel
        if (recentSessions.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Hasil Terbaru",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentSessions.take(8), key = { it.id }) { session ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .width(120.dp)
                                    .clickable { onOpenSessionDetail(session) },
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    AsyncImage(
                                        model = File(session.stripFilePath),
                                        contentDescription = session.eventTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.68f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = session.sessionCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = session.frameName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showBrandingDialog) {
        EventBrandingDialog(
            initialTitle = settings.activeEventTitle,
            initialSubtitle = settings.activeEventSubtitle,
            initialDate = settings.activeEventDate,
            initialShowDate = settings.showDateOnStrip,
            onSave = onUpdateEventBranding,
            onDismiss = { showBrandingDialog = false },
        )
    }

    if (showVoucherGate) {
        VoucherGateDialog(
            currentVoucher = boothState.appliedVoucher,
            onValidate = onValidateVoucher,
            onSuccessStart = {
                showVoucherGate = false
                onStartCapture()
            },
            onDismiss = { showVoucherGate = false },
        )
    }

    if (showCameraGuide) {
        ExternalCameraGuideDialog(
            status = externalStatus,
            currentMode = settings.cameraSourceMode,
            onRescan = {
                externalStatus = ExternalCameraHelper.inspectExternalCameras(context)
            },
            onSelectExternal = { onSelectCameraSource(CameraSourceMode.EXTERNAL) },
            onDismiss = { showCameraGuide = false },
        )
    }
}

@Composable
private fun VoucherGateDialog(
    currentVoucher: VoucherEntity?,
    onValidate: (String, (Boolean, String) -> Unit) -> Unit,
    onSuccessStart: () -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf(currentVoucher?.code ?: "") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "Masukkan Kode Voucher",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mode Kiosk aktif. Contoh voucher bawaan: EVENT100 atau PESTA50.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase() },
                    label = { Text("Kode Voucher") },
                    singleLine = true,
                    isError = isError,
                    supportingText = feedback?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            onValidate(code) { ok, msg ->
                                isError = !ok
                                feedback = msg
                                if (ok) onSuccessStart()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Gunakan")
                    }
                }
            }
        }
    }
}
