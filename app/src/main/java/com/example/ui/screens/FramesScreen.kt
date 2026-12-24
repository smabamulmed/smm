package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BoothLayout
import com.example.data.BoothSettings
import com.example.data.FrameFontStyle
import com.example.data.FramePattern
import com.example.data.FrameTemplateEntity
import com.example.ui.components.LiveStripPreview

@Composable
fun FramesScreen(
    templates: List<FrameTemplateEntity>,
    activeTemplateId: Long?,
    settings: BoothSettings,
    onSelectTemplate: (FrameTemplateEntity) -> Unit,
    onSaveCustomTemplate: (FrameTemplateEntity) -> Unit,
    onDeleteTemplate: (FrameTemplateEntity) -> Unit,
    onUseTemplateNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = listOf("Semua", "Minimalis", "Wedding", "Party", "Retro", "Custom")
    var selectedCategory by remember { mutableStateOf("Semua") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredTemplates = remember(templates, selectedCategory) {
        when (selectedCategory) {
            "Semua" -> templates
            "Custom" -> templates.filter { !it.isBuiltIn }
            else -> templates.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Koleksi Frame",
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    Text(
                        text = "Pilih template siap pakai atau desain frame event sendiri.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("create_frame_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Buat")
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    val selected = cat == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
        }

        items(filteredTemplates, key = { it.id }) { tpl ->
            val isActive = tpl.id == activeTemplateId
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (isActive) 2.5.dp else 1.dp,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onSelectTemplate(tpl)
                    }
                    .testTag("frame_card_${tpl.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(198.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val previewWidth = when (BoothLayout.fromName(tpl.layoutType)) {
                            BoothLayout.STRIP_4 -> 78.dp
                            BoothLayout.TRIPLE_3 -> 88.dp
                            else -> 122.dp
                        }
                        LiveStripPreview(
                            template = tpl,
                            eventTitle = tpl.eventTitle,
                            eventDate = settings.activeEventDate,
                            compact = true,
                            elevation = 5.dp,
                            modifier = Modifier.width(previewWidth),
                        )

                        if (isActive) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 6.dp)
                                    .size(26.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Frame aktif",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tpl.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${BoothLayout.fromName(tpl.layoutType).shortLabel} • ${tpl.category}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        if (!tpl.isBuiltIn) {
                            IconButton(onClick = { onDeleteTemplate(tpl) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus frame custom",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    if (isActive) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onUseTemplateNow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("Pakai & Potret")
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCreateDialog) {
        CreateCustomFrameDialog(
            onSave = {
                onSaveCustomTemplate(it)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }
}

@Composable
private fun CreateCustomFrameDialog(
    onSave: (FrameTemplateEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val bgPalette = listOf(0xFFFAF6F0, 0xFFFFFFFF, 0xFF191620, 0xFFFFD6DF, 0xFFFFF0B8, 0xFFD6EAE0, 0xFFD4ECFA, 0xFFE7DCFA, 0xFF541C2B)
    val accentPalette = listOf(0xFFFF4F6D, 0xFFFFB020, 0xFF14B8A6, 0xFFC8A97E, 0xFF1D4E89, 0xFF541C2B, 0xFFFAF6F0)

    var name by remember { mutableStateOf("Frame Eventku") }
    var eventTitle by remember { mutableStateOf("HAPPY DAY") }
    var layout by remember { mutableStateOf(BoothLayout.STRIP_4) }
    var pattern by remember { mutableStateOf(FramePattern.DOTS) }
    var fontStyle by remember { mutableStateOf(FrameFontStyle.MODERN) }
    var bgHex by remember { mutableStateOf(bgPalette[3]) }
    var accentHex by remember { mutableStateOf(accentPalette[0]) }
    var cornerDp by remember { mutableIntStateOf(12) }

    val textHex = remember(bgHex) {
        if (bgHex == 0xFF191620 || bgHex == 0xFF541C2B) 0xFFFAF6F0 else 0xFF1C1821
    }

    val previewTemplate = remember(name, eventTitle, layout, pattern, fontStyle, bgHex, accentHex, textHex, cornerDp) {
        FrameTemplateEntity(
            name = name,
            category = "Custom",
            layoutType = layout.name,
            backgroundHex = bgHex,
            accentHex = accentHex,
            textHex = textHex,
            eventTitle = eventTitle,
            eventSubtitle = "Custom KlipBooth Frame",
            patternStyle = pattern.name,
            fontStyle = fontStyle.name,
            cornerRadiusDp = cornerDp,
            isBuiltIn = false,
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Buat Frame Custom",
                    style = MaterialTheme.typography.headlineMedium,
                )

                // Live Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    LiveStripPreview(
                        template = previewTemplate,
                        eventTitle = eventTitle,
                        eventDate = "2026",
                        compact = true,
                        modifier = Modifier.width(if (layout == BoothLayout.STRIP_4 || layout == BoothLayout.TRIPLE_3) 76.dp else 118.dp),
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text("Nama Template") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = eventTitle,
                    onValueChange = { if (it.length <= 24) eventTitle = it },
                    label = { Text("Judul di Footer Strip") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Layout", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BoothLayout.entries.forEach { l ->
                        FilterChip(
                            selected = l == layout,
                            onClick = { layout = l },
                            label = { Text(l.shortLabel) },
                        )
                    }
                }

                Text("Warna Latar Frame", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    bgPalette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (bgHex == hex) 3.dp else 1.dp,
                                    color = if (bgHex == hex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                )
                                .clickable { bgHex = hex },
                        )
                    }
                }

                Text("Warna Aksen", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    accentPalette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (accentHex == hex) 3.dp else 1.dp,
                                    color = if (accentHex == hex) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                )
                                .clickable { accentHex = hex },
                        )
                    }
                }

                Text("Motif Bingkai", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FramePattern.entries.forEach { p ->
                        FilterChip(
                            selected = p == pattern,
                            onClick = { pattern = p },
                            label = { Text(p.displayName) },
                        )
                    }
                }

                Text("Gaya Huruf", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FrameFontStyle.entries.forEach { f ->
                        FilterChip(
                            selected = f == fontStyle,
                            onClick = { fontStyle = f },
                            label = { Text(f.displayName) },
                        )
                    }
                }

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
                        onClick = { onSave(previewTemplate.copy(name = name.ifBlank { "Custom Frame" })) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_custom_frame_button"),
                    ) {
                        Text("Simpan")
                    }
                }
            }
        }
    }
}
