package com.example.util

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider

enum class CameraSourceMode(val shortLabel: String, val fullLabel: String) {
    FRONT("Depan", "Kamera Depan"),
    BACK("Belakang", "Kamera Belakang"),
    EXTERNAL("USB", "Kamera Eksternal (USB)");

    companion object {
        fun fromName(value: String): CameraSourceMode =
            entries.firstOrNull { it.name == value } ?: FRONT
    }
}

data class ExternalCameraStatus(
    val hasExternalCameraX: Boolean = false,
    val externalCameraId: String? = null,
    val usbVideoDevices: List<String> = emptyList(),
    val otherUsbDevices: List<String> = emptyList(),
) {
    val isReadyForLiveView: Boolean
        get() = hasExternalCameraX

    val hasUsbVideoHardwareAttached: Boolean
        get() = usbVideoDevices.isNotEmpty()
}

object ExternalCameraHelper {

    @OptIn(ExperimentalCamera2Interop::class)
    fun isExternalCamera(cameraInfo: CameraInfo): Boolean {
        return runCatching {
            val facing = Camera2CameraInfo.from(cameraInfo)
                .getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
            facing == CameraCharacteristics.LENS_FACING_EXTERNAL
        }.getOrDefault(false)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun inspectExternalCameras(
        context: Context,
        cameraProvider: ProcessCameraProvider? = null,
    ): ExternalCameraStatus {
        val externalInfo = cameraProvider?.availableCameraInfos?.firstOrNull { isExternalCamera(it) }
        val externalId = externalInfo?.let {
            runCatching { Camera2CameraInfo.from(it).cameraId }.getOrNull()
        }

        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val videoDevices = mutableListOf<String>()
        val otherDevices = mutableListOf<String>()

        runCatching {
            usbManager?.deviceList?.values?.forEach { device ->
                val label = formatUsbDeviceName(device)
                if (isUsbVideoDevice(device)) {
                    videoDevices.add(label)
                } else {
                    otherDevices.add(label)
                }
            }
        }

        return ExternalCameraStatus(
            hasExternalCameraX = externalInfo != null,
            externalCameraId = externalId,
            usbVideoDevices = videoDevices,
            otherUsbDevices = otherDevices,
        )
    }

    fun buildCameraSelector(
        mode: CameraSourceMode,
        provider: ProcessCameraProvider,
    ): CameraSelector? {
        return when (mode) {
            CameraSourceMode.FRONT -> {
                if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    null
                }
            }
            CameraSourceMode.BACK -> {
                if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    null
                }
            }
            CameraSourceMode.EXTERNAL -> {
                val hasExternal = provider.availableCameraInfos.any { isExternalCamera(it) }
                if (hasExternal) {
                    CameraSelector.Builder()
                        .addCameraFilter { infos -> infos.filter { isExternalCamera(it) } }
                        .build()
                } else {
                    null
                }
            }
        }
    }

    private fun isUsbVideoDevice(device: UsbDevice): Boolean {
        if (device.deviceClass == UsbConstants.USB_CLASS_VIDEO) return true
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            if (intf.interfaceClass == UsbConstants.USB_CLASS_VIDEO) return true
        }
        val combinedName = "${device.manufacturerName.orEmpty()} ${device.productName.orEmpty()}".lowercase()
        return combinedName.contains("capture") ||
            combinedName.contains("hdmi") ||
            combinedName.contains("webcam") ||
            combinedName.contains("uvc") ||
            combinedName.contains("fujifilm") ||
            combinedName.contains("cam link")
    }

    private fun formatUsbDeviceName(device: UsbDevice): String {
        val mfg = device.manufacturerName?.trim().orEmpty()
        val prod = device.productName?.trim().orEmpty()
        return when {
            prod.isNotBlank() && mfg.isNotBlank() && !prod.startsWith(mfg, ignoreCase = true) -> "$mfg $prod"
            prod.isNotBlank() -> prod
            mfg.isNotBlank() -> "$mfg (USB)"
            else -> "Perangkat USB (${device.vendorId}:${device.productId})"
        }
    }
}
