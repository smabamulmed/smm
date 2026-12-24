package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BoothFilter
import com.example.data.BoothLayout
import com.example.data.BoothSettings
import com.example.data.FrameTemplateEntity
import com.example.data.PhotoSessionEntity
import com.example.ui.ActiveBoothState
import com.example.ui.components.LiveStripPreview
import com.example.ui.components.QrSessionDialog
import com.example.util.BoothMediaHelper
import com.example.util.StripComposer
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun StripEditorScreen(
    boothState: ActiveBoothState,
    templates: List<FrameTemplateEntity>,
    activeTemplate: FrameTemplateEntity,
    settings: BoothSettings,
    onSelectTemplate: (FrameTemplateEntity) -> Unit,
    onSelectLayout: (BoothLayout) -> Unit,
    onSelectFilter: (BoothFilter) -> Unit,
    onSaveSession: (
        template: FrameTemplateEntity,
        layout: BoothLayout,
        filter: BoothFilter,
        title: String,
        subtitle: String,
        date: String,
        showDate: Boolean,
        exportGallery: Boolean,
        onSaved: (PhotoSessionEntity, android.graphics.Bitmap) -> Unit,
    ) -> Unit,
    onMarkPrinted: (Long) -> Unit,
    onNotify: (String) -> Unit,
    onNewSession: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var eventTitle by remember(settings.activeEventTitle) { mutableStateOf(settings.activeEventTitle) }
    var eventSubtitle by remember(settings.activeEventSubtitle) { mutableStateOf(settings.activeEventSubtitle) }
    var eventDate by remember(settings.activeEventDate) { mutableStateOf(settings.activeEventDate) }
    var showDate by remember(settings.showDateOnStrip) { mutableStateOf(settings.showDateOnStrip) }
    var editorTab by remember { mutableIntStateOf(0) }
    var savedSession by remember { mutableStateOf<PhotoSessionEntity?>(null) }
    var showQrDialog by remember { mutableStateOf(false) }
    var isWorkingAction by remember { mutableStateOf(false) }

    val photoModels = remember(boothState.capturedPhotos) {
        boothState.capturedPhotos.map { path ->
            if (path.startsWith("content://") || path.startsWith("file://")) Uri.parse(path) else File(path)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                text = "Studio Edit Strip",
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(
                onClick = onNewSession,
                modifier = Modifier.testTag("editor_new_session_button"),
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = stringResource(R.string.action_new_session))
            }
        }

        // Scrollable preview area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 18.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val targetWidth = when (boothState.selectedLayout) {
                    BoothLayout.STRIP_4, BoothLayout.TRIPLE_3 -> 220.dp
                    else -> 288.dp
                }
                LiveStripPreview(
                    template = activeTemplate,
                    layout = boothState.selectedLayout,
                    filter = boothState.selectedFilter,
                    photoSources = photoModels,
                    eventTitle = eventTitle,
                    eventSubtitle = eventSubtitle,
                    eventDate = eventDate,
                    showDate = showDate,
                    compact = false,
                    elevation = 14.dp,
                    modifier = Modifier.widthIn(max = targetWidth),
                )
            }
        }

        // Editing Controls Sheet
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    "Frame" to Icons.Rounded.Palette,
                    "Filter" to Icons.Rounded.AutoAwesome,
                    "Layout" to Icons.Rounded.GridView,
                    "Teks" to Icons.Rounded.TextFields,
                )
                TabRow(
                    selectedTabIndex = editorTab,
                    containerColor = Color.Transparent,
                ) {
                    tabs.forEachIndexed { idx, (label, icon) ->
                        Tab(
                            selected = editorTab == idx,
                            onClick = { editorTab = idx },
                            text = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    when (editorTab) {
                        0 -> {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                templates.forEach { tpl ->
                                    val selected = tpl.id == activeTemplate.id
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                        modifier = Modifier
                                            .width(122.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onSelectTemplate(tpl) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(tpl.backgroundHex))
                                                    .border(2.dp, Color(tpl.accentHex), CircleShape),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = tpl.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BoothFilter.entries.forEach { filter ->
                                    val selected = filter == boothState.selectedFilter
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectFilter(filter) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(Color(filter.badgeColorHex))
                                                .border(
                                                    width = if (selected) 3.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = filter.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    }
                                }
                            }
                        }
                        2 -> {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BoothLayout.entries.forEach { layout ->
                                    val selected = layout == boothState.selectedLayout
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectLayout(layout) },
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                            Text(
                                                text = layout.shortLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "${layout.slotCount} foto",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        3 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = eventTitle,
                                    onValueChange = { if (it.length <= 26) eventTitle = it },
                                    label = { Text("Judul") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f),
                                )
                                OutlinedTextField(
                                    value = eventDate,
                                    onValueChange = { if (it.length <= 20) eventDate = it },
                                    label = { Text("Tanggal") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Tgl", style = MaterialTheme.typography.labelSmall)
                                    Switch(
                                        checked = showDate,
                                        onCheckedChange = { showDate = it },
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Bar: Simpan, Bagikan, Cetak, QR Sesi
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            onSaveSession(
                                activeTemplate,
                                boothState.selectedLayout,
                                boothState.selectedFilter,
                                eventTitle,
                                eventSubtitle,
                                eventDate,
                                showDate,
                                settings.autoSaveToGallery,
                            ) { entity, _ ->
                                savedSession = entity
                            }
                        },
                        enabled = !boothState.isSaving && !isWorkingAction,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("save_strip_button"),
                    ) {
                        if (boothState.isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_save_strip))
                        }
                    }

                    // Share action
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isWorkingAction) {
                                scope.launch {
                                    isWorkingAction = true
                                    val bmp = StripComposer.composeStrip(
                                        context = context,
                                        photos = boothState.capturedPhotos,
                                        template = activeTemplate,
                                        layout = boothState.selectedLayout,
                                        filter = boothState.selectedFilter,
                                        eventTitle = eventTitle,
                                        eventSubtitle = eventSubtitle,
                                        eventDate = eventDate,
                                        showDate = showDate,
                                        outputWidth = 1080,
                                    )
                                    BoothMediaHelper.shareBitmap(context, bmp, eventTitle)
                                    bmp.recycle()
                                    isWorkingAction = false
                                }
                            }
                            .testTag("share_strip_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share_strip), modifier = Modifier.size(20.dp))
                        }
                    }

                    // Print action
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isWorkingAction) {
                                scope.launch {
                                    isWorkingAction = true
                                    val bmp = StripComposer.composeStrip(
                                        context = context,
                                        photos = boothState.capturedPhotos,
                                        template = activeTemplate,
                                        layout = boothState.selectedLayout,
                                        filter = boothState.selectedFilter,
                                        eventTitle = eventTitle,
                                        eventSubtitle = eventSubtitle,
                                        eventDate = eventDate,
                                        showDate = showDate,
                                        outputWidth = 1080,
                                    )
                                    BoothMediaHelper.printStrip(context, bmp, "KlipBooth_${eventTitle}")
                                    savedSession?.let { onMarkPrinted(it.id) }
                                    onNotify("Membuka dialog cetak sistem.")
                                    isWorkingAction = false
                                }
                            }
                            .testTag("print_strip_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Print, contentDescription = stringResource(R.string.action_print_strip), modifier = Modifier.size(20.dp))
                        }
                    }

                    // QR Pass action
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showQrDialog = true }
                            .testTag("qr_strip_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = stringResource(R.string.action_qr_info), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        QrSessionDialog(
            sessionCode = savedSession?.sessionCode ?: "KB-LIVE",
            eventTitle = eventTitle,
            eventDate = eventDate,
            frameName = activeTemplate.name,
            filterName = boothState.selectedFilter.displayName,
            photoCount = boothState.capturedPhotos.size,
            onDismiss = { showQrDialog = false },
        )
    }
}
