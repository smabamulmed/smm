package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.MintLive
import com.example.ui.theme.MintSoft
import com.example.util.CameraSourceMode
import com.example.util.ExternalCameraStatus

@Composable
fun ExternalCameraGuideDialog(
    status: ExternalCameraStatus,
    currentMode: CameraSourceMode,
    onRescan: () -> Unit,
    onSelectExternal: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(max = 680.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 10.dp, top = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Usb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Kamera Eksternal & Fujifilm",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Deteksi live & panduan koneksi",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup panduan",
                        )
                    }
                }

                // Scrollable body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Real-time Hardware Status Card
                    val ready = status.isReadyForLiveView
                    val usbOnly = !ready && status.hasUsbVideoHardwareAttached
                    val statusBg = when {
                        ready -> MintSoft
                        usbOnly -> AmberSoft
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val statusIcon = when {
                        ready -> Icons.Rounded.CheckCircle
                        else -> Icons.Rounded.Info
                    }
                    val statusTint = when {
                        ready -> MintLive
                        usbOnly -> Color(0xFFB45309)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = statusBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = statusIcon,
                                        contentDescription = null,
                                        tint = statusTint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            ready -> "Kamera Eksternal Siap!"
                                            usbOnly -> "USB Video Terdeteksi (Perlu Izin Sistem)"
                                            else -> "Belum Ada Kamera Eksternal"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Text(
                                text = when {
                                    ready -> "Tablet mengekspos kamera eksternal (ID: ${status.externalCameraId ?: "-"}). Pilih mode USB untuk live view."
                                    usbOnly -> "Terdeteksi di port USB: ${status.usbVideoDevices.joinToString()}. Namun sistem tablet belum meneruskannya sebagai kamera CameraX."
                                    status.otherUsbDevices.isNotEmpty() -> "Perangkat USB terpasang (${status.otherUsbDevices.joinToString()}), tetapi belum dalam mode Video/UVC Webcam."
                                    else -> "Sambungkan kabel USB kamera/capture card lalu tekan Pindai Ulang."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            if (status.usbVideoDevices.isNotEmpty() && ready) {
                                Text(
                                    text = "Perangkat: ${status.usbVideoDevices.joinToString()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Step-by-step Fujifilm Guides
                    GuideMethodCard(
                        badge = "METODE 1 • PALING MUDAH",
                        title = "Kabel USB-C Langsung (USB Webcam)",
                        models = "Seri baru: X-S20, X-T5, X-H2, X-H2S, X-M5, X-T50",
                        icon = Icons.Rounded.Usb,
                        steps = listOf(
                            "Di kamera Fujifilm, buka SET UP → CONNECTION SETTING → CONNECTION MODE.",
                            "Ubah mode ke USB WEBCAM (atau UVC/UAC Webcam).",
                            "Hubungkan kamera ke tablet memakai kabel data USB-C ke USB-C (atau adaptor OTG).",
                            "Tekan Pindai Ulang, lalu pilih sumber kamera USB di layar potret.",
                        ),
                    )

                    GuideMethodCard(
                        badge = "METODE 2 • SEMUA SERI LAMA",
                        title = "Clean HDMI + HDMI Capture Card USB",
                        models = "Seri lama: X-T3, X-T4, X-T30, X-A5, X-E4, X-S10",
                        icon = Icons.Rounded.Cable,
                        steps = listOf(
                            "Colok kabel Micro/Mini HDMI dari kamera ke HDMI Capture Card USB.",
                            "Colok ujung USB Capture Card ke port USB-C tablet (pakai hub/OTG bila perlu).",
                            "Di kamera, buka SET UP → SCREEN SETTING → HDMI OUTPUT INFO DISPLAY → OFF.",
                            "Set resolusi output HDMI ke 1080p, lalu tekan Pindai Ulang di KlipBooth.",
                        ),
                    )

                    GuideMethodCard(
                        badge = "METODE 3 • TANPA KABEL",
                        title = "Auto-Transfer via FUJIFILM XApp",
                        models = "Cocok jika tablet tidak mendukung USB Webcam",
                        icon = Icons.Rounded.Wifi,
                        steps = listOf(
                            "Pasangkan kamera dengan aplikasi resmi FUJIFILM XApp di HP/tablet.",
                            "Aktifkan transfer otomatis sehingga hasil jepretan langsung masuk ke Galeri.",
                            "Buka KlipBooth → tekan tombol Impor untuk menyusun foto menjadi strip.",
                        ),
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Catatan: Tidak semua merek tablet Android mengekspos perangkat UVC ke CameraX bawaan. Jika perangkat terdeteksi di USB tetapi belum muncul di live view, gunakan Metode 3 atau pastikan dukungan External Camera di firmware tablet aktif.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Bottom actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onRescan,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rescan_usb_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pindai Ulang")
                    }
                    Button(
                        onClick = {
                            onSelectExternal()
                            onDismiss()
                        },
                        enabled = status.isReadyForLiveView || currentMode != CameraSourceMode.EXTERNAL,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("activate_external_camera_button"),
                    ) {
                        Text(if (status.isReadyForLiveView) "Pakai USB" else "Pilih Mode USB")
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideMethodCard(
    badge: String,
    title: String,
    models: String,
    icon: ImageVector,
    steps: List<String>,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = models,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            steps.forEachIndexed { index, step ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
