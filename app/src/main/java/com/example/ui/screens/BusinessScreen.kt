package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraRoll
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BoothPackageEntity
import com.example.data.BoothSettings
import com.example.data.PhotoSessionEntity
import com.example.data.VoucherEntity
import com.example.ui.components.ExternalCameraGuideDialog
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.MintSoft
import com.example.util.CameraSourceMode
import com.example.util.ExternalCameraHelper
import com.example.util.formatRupiah

@Composable
fun BusinessScreen(
    sessions: List<PhotoSessionEntity>,
    packages: List<BoothPackageEntity>,
    vouchers: List<VoucherEntity>,
    settings: BoothSettings,
    onSelectActivePackage: (String) -> Unit,
    onAddVoucher: (code: String, label: String, discount: Int, maxUses: Int) -> Unit,
    onToggleVoucher: (VoucherEntity) -> Unit,
    onDeleteVoucher: (VoucherEntity) -> Unit,
    onUpdateAutoSave: (Boolean) -> Unit,
    onUpdateMirror: (Boolean) -> Unit,
    onUpdateFlash: (Boolean) -> Unit,
    onUpdateRequireVoucher: (Boolean) -> Unit,
    onSelectCameraSource: (CameraSourceMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showAddVoucher by remember { mutableStateOf(false) }
    var showCameraGuide by remember { mutableStateOf(false) }
    var externalStatus by remember {
        mutableStateOf(ExternalCameraHelper.inspectExternalCameras(context))
    }

    val totalRevenue = remember(sessions) { sessions.sumOf { it.priceRupiah } }
    val totalPrints = remember(sessions) { sessions.sumOf { it.printCount } }
    val activeVouchers = remember(vouchers) { vouchers.count { it.isActive && it.usedCount < it.maxUses } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Panel Bisnis & Kiosk",
                    style = MaterialTheme.typography.headlineLarge,
                )
                Text(
                    text = "Pantau sesi, atur paket harga, voucher event, dan pengaturan booth.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // KPI Grid 2x2
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Total Sesi",
                        value = "${sessions.size}",
                        icon = Icons.Rounded.CameraRoll,
                        tint = CoralSoft,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Total Cetak",
                        value = "$totalPrints",
                        icon = Icons.Rounded.Print,
                        tint = MintSoft,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Omzet Sesi",
                        value = formatRupiah(totalRevenue),
                        icon = Icons.Rounded.Payments,
                        tint = AmberSoft,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Voucher Aktif",
                        value = "$activeVouchers",
                        icon = Icons.Rounded.ConfirmationNumber,
                        tint = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Packages Section
        item {
            Text("Paket Sesi Aktif", style = MaterialTheme.typography.titleLarge)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                packages.forEach { pkg ->
                    val selected = pkg.name == settings.activePackageName
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surface,
                        ),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectActivePackage(pkg.name) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = pkg.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (pkg.isPopular) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                        ) {
                                            Text(
                                                text = "Populer",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = pkg.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = formatRupiah(pkg.priceRupiah),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Vouchers Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Voucher Event", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { showAddVoucher = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_voucher_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah")
                }
            }
        }

        items(vouchers, key = { it.id }) { voucher ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = voucher.code,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = if (voucher.discountPercent >= 100) "GRATIS" else "-${voucher.discountPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "${voucher.label} • Terpakai ${voucher.usedCount}/${voucher.maxUses}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = voucher.isActive,
                        onCheckedChange = { onToggleVoucher(voucher) },
                    )
                    IconButton(onClick = { onDeleteVoucher(voucher) }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus voucher ${voucher.code}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // External Camera / Fujifilm Card
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Kamera Eksternal & Fujifilm", style = MaterialTheme.typography.titleLarge)
        }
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
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (externalStatus.hasUsbVideoHardwareAttached) MintSoft else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp),
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Usb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sumber: ${settings.cameraSourceMode.fullLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (externalStatus.hasUsbVideoHardwareAttached) {
                                "USB terdeteksi: ${externalStatus.usbVideoDevices.joinToString()}"
                            } else {
                                "Lihat cara sambung USB-C / HDMI Capture Card Fujifilm"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            externalStatus = ExternalCameraHelper.inspectExternalCameras(context)
                            showCameraGuide = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("business_camera_guide_button"),
                    ) {
                        Text("Panduan")
                    }
                }
            }
        }

        // Booth Settings Card
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Pengaturan Booth", style = MaterialTheme.typography.titleLarge)
        }
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SettingRow(
                        title = "Simpan otomatis ke Galeri HP",
                        subtitle = "Ekspor ke Pictures/KlipBooth saat menyimpan strip",
                        checked = settings.autoSaveToGallery,
                        onCheckedChange = onUpdateAutoSave,
                    )
                    SettingRow(
                        title = "Mirror kamera depan",
                        subtitle = "Balik hasil selfie agar terasa alami",
                        checked = settings.mirrorFrontCamera,
                        onCheckedChange = onUpdateMirror,
                    )
                    SettingRow(
                        title = "Flash layar putih",
                        subtitle = "Cahaya bantu lembut saat hitungan selesai",
                        checked = settings.screenFlashEnabled,
                        onCheckedChange = onUpdateFlash,
                    )
                    SettingRow(
                        title = "Wajib voucher (Mode Kiosk)",
                        subtitle = "Minta kode voucher sebelum memulai sesi foto",
                        checked = settings.requireVoucherMode,
                        onCheckedChange = onUpdateRequireVoucher,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showAddVoucher) {
        AddVoucherDialog(
            onSave = { code, label, disc, max ->
                onAddVoucher(code, label, disc, max)
                showAddVoucher = false
            },
            onDismiss = { showAddVoucher = false },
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
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = tint,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AddVoucherDialog(
    onSave: (code: String, label: String, discount: Int, maxUses: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("Promo Event") }
    var discount by remember { mutableStateOf("100") }
    var maxUses by remember { mutableStateOf("20") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Tambah Voucher Event", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 16) code = it.uppercase() },
                    label = { Text("Kode Voucher") },
                    placeholder = { Text("cth: NIKAH2026") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { if (it.length <= 32) label = it },
                    label = { Text("Keterangan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it.filter(Char::isDigit).take(3) },
                        label = { Text("Diskon (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = maxUses,
                        onValueChange = { maxUses = it.filter(Char::isDigit).take(4) },
                        label = { Text("Kuota") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            onSave(
                                code,
                                label,
                                discount.toIntOrNull() ?: 100,
                                maxUses.toIntOrNull() ?: 20,
                            )
                        },
                        enabled = code.trim().length >= 3,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Simpan")
                    }
                }
            }
        }
    }
}
