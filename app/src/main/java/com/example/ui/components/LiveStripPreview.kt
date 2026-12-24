package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BoothFilter
import com.example.data.BoothLayout
import com.example.data.FrameFontStyle
import com.example.data.FramePattern
import com.example.data.FrameTemplateEntity
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.SpaceGrotesk

/**
 * Reusable live-rendered photobooth strip preview that mirrors the exact
 * StripComposer layout, color matrix filter, border pattern, and typography.
 */
@Composable
fun LiveStripPreview(
    template: FrameTemplateEntity,
    layout: BoothLayout = BoothLayout.fromName(template.layoutType),
    filter: BoothFilter = BoothFilter.ORIGINAL,
    photoSources: List<Any> = emptyList(),
    eventTitle: String = template.eventTitle,
    eventSubtitle: String = template.eventSubtitle,
    eventDate: String = "",
    showDate: Boolean = true,
    compact: Boolean = false,
    elevation: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val bgColor = remember(template.backgroundHex) { Color(template.backgroundHex) }
    val accentColor = remember(template.accentHex) { Color(template.accentHex) }
    val textColor = remember(template.textHex) { Color(template.textHex) }
    val pattern = remember(template.patternStyle) { FramePattern.fromName(template.patternStyle) }
    val fontStyle = remember(template.fontStyle) { FrameFontStyle.fromName(template.fontStyle) }
    val colorFilter = remember(filter) {
        if (filter == BoothFilter.ORIGINAL) null
        else ColorFilter.colorMatrix(ColorMatrix(filter.toColorMatrix().array))
    }

    val titleFont = when (fontStyle) {
        FrameFontStyle.MODERN -> SpaceGrotesk
        FrameFontStyle.SERIF -> PlayfairDisplay
        FrameFontStyle.MONO -> JetBrainsMono
    }

    val isFilm = pattern == FramePattern.FILM
    val horizPad = when {
        compact && isFilm -> 14.dp
        compact -> 8.dp
        isFilm -> 28.dp
        else -> 16.dp
    }
    val topPad = if (compact) 8.dp else 14.dp
    val gap = if (compact) 4.dp else 8.dp
    val corner = (if (compact) template.cornerRadiusDp * 0.55f else template.cornerRadiusDp.toFloat()).dp

    val defaultSampleRes = if (template.category.equals("Wedding", ignoreCase = true)) {
        R.drawable.img_sample_wedding
    } else {
        R.drawable.img_sample_friends
    }

    val slotModels: List<Any> = List(layout.slotCount) { idx ->
        photoSources.getOrNull(idx) ?: photoSources.firstOrNull() ?: defaultSampleRes
    }

    Box(
        modifier = modifier
            .shadow(elevation, RoundedCornerShape(if (compact) 8.dp else 12.dp), clip = false)
            .clip(RoundedCornerShape(if (compact) 8.dp else 12.dp))
            .background(bgColor),
    ) {
        // Pattern overlay behind slots
        Canvas(modifier = Modifier.matchParentSize()) {
            when (pattern) {
                FramePattern.CLEAN -> Unit
                FramePattern.FILM -> {
                    val holeColor = textColor.copy(alpha = 0.28f)
                    val hw = size.width * 0.048f
                    val hh = size.width * 0.032f
                    val step = size.width * 0.072f
                    val lx = size.width * 0.032f
                    val rx = size.width - lx - hw
                    var y = size.width * 0.035f
                    while (y + hh < size.height - size.width * 0.03f) {
                        drawRoundRect(holeColor, Offset(lx, y), Size(hw, hh), CornerRadius(3f, 3f))
                        drawRoundRect(holeColor, Offset(rx, y), Size(hw, hh), CornerRadius(3f, 3f))
                        y += step
                    }
                }
                FramePattern.DOTS -> {
                    val dotColor = accentColor.copy(alpha = 0.25f)
                    val r = size.width * 0.012f
                    val step = size.width * 0.078f
                    var row = 0
                    var y = step * 0.5f
                    while (y < size.height) {
                        var x = if (row % 2 == 0) step * 0.5f else step
                        while (x < size.width) {
                            drawCircle(dotColor, r, Offset(x, y))
                            x += step
                        }
                        y += step * 0.85f
                        row++
                    }
                }
                FramePattern.BORDER -> {
                    val inset = size.width * 0.025f
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = if (compact) 1.5f else 3f),
                    )
                    val inset2 = size.width * 0.04f
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.7f),
                        topLeft = Offset(inset2, inset2),
                        size = Size(size.width - inset2 * 2, size.height - inset2 * 2),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = if (compact) 1f else 1.5f),
                    )
                }
                FramePattern.CORNERS -> {
                    val pad = size.width * 0.035f
                    val len = size.width * 0.075f
                    val sw = if (compact) 2f else 5f
                    drawLine(accentColor, Offset(pad, pad), Offset(pad + len, pad), sw)
                    drawLine(accentColor, Offset(pad, pad), Offset(pad, pad + len), sw)
                    drawLine(accentColor, Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), sw)
                    drawLine(accentColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), sw)
                    drawLine(accentColor, Offset(pad, size.height - pad), Offset(pad + len, size.height - pad), sw)
                    drawLine(accentColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - len), sw)
                    drawLine(accentColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - len, size.height - pad), sw)
                    drawLine(accentColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - len), sw)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = horizPad, end = horizPad, top = topPad, bottom = if (compact) 10.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (layout) {
                BoothLayout.STRIP_4 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        slotModels.forEach { src ->
                            StripPhotoSlot(src, 1f / 0.66f, corner, colorFilter, textColor)
                        }
                    }
                }
                BoothLayout.GRID_2X2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            StripPhotoSlot(slotModels[0], 1f / 1.18f, corner, colorFilter, textColor, Modifier.weight(1f))
                            StripPhotoSlot(slotModels[1], 1f / 1.18f, corner, colorFilter, textColor, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            StripPhotoSlot(slotModels[2], 1f / 1.18f, corner, colorFilter, textColor, Modifier.weight(1f))
                            StripPhotoSlot(slotModels[3], 1f / 1.18f, corner, colorFilter, textColor, Modifier.weight(1f))
                        }
                    }
                }
                BoothLayout.TRIPLE_3 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        slotModels.forEach { src ->
                            StripPhotoSlot(src, 1f / 0.72f, corner, colorFilter, textColor)
                        }
                    }
                }
                BoothLayout.DUO_POLAROID -> {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        slotModels.forEach { src ->
                            StripPhotoSlot(src, 1f / 0.68f, corner, colorFilter, textColor)
                        }
                    }
                }
                BoothLayout.MINGLE_1 -> {
                    StripPhotoSlot(slotModels[0], 1f / 1.15f, corner, colorFilter, textColor)
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 12.dp))
            Box(
                modifier = Modifier
                    .width(if (compact) 22.dp else 44.dp)
                    .height(if (compact) 1.5.dp else 2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor),
            )
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
            Text(
                text = eventTitle.ifBlank { template.eventTitle },
                color = textColor,
                fontFamily = titleFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 9.sp else 15.sp,
                letterSpacing = if (fontStyle == FrameFontStyle.MONO) 1.2.sp else 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (!compact && eventSubtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = eventSubtitle,
                    color = textColor.copy(alpha = 0.72f),
                    fontFamily = PlusJakartaSans,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            if (showDate && eventDate.isNotBlank()) {
                Spacer(modifier = Modifier.height(if (compact) 1.dp else 4.dp))
                Text(
                    text = eventDate,
                    color = accentColor,
                    fontFamily = JetBrainsMono,
                    fontSize = if (compact) 6.sp else 8.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StripPhotoSlot(
    model: Any,
    aspectRatio: Float,
    corner: Dp,
    colorFilter: ColorFilter?,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current && model is Int) {
        painterResource(model)
    } else {
        null
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(corner))
            .background(borderColor.copy(alpha = 0.08f))
            .border(0.75.dp, borderColor.copy(alpha = 0.14f), RoundedCornerShape(corner)),
    ) {
        AsyncImage(
            model = model,
            contentDescription = "Slot foto booth",
            placeholder = previewPainter,
            error = previewPainter,
            colorFilter = colorFilter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
