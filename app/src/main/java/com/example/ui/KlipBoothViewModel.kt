package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BoothFilter
import com.example.data.BoothLayout
import com.example.data.BoothPackageEntity
import com.example.data.BoothPreferences
import com.example.data.BoothSettings
import com.example.data.FrameTemplateEntity
import com.example.data.KlipBoothDatabase
import com.example.data.KlipBoothRepository
import com.example.data.PhotoSessionEntity
import com.example.data.VoucherEntity
import com.example.util.BoothMediaHelper
import com.example.util.CameraSourceMode
import com.example.util.StripComposer
import com.example.util.generateSessionCode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class ActiveBoothState(
    val selectedLayout: BoothLayout = BoothLayout.STRIP_4,
    val selectedFilter: BoothFilter = BoothFilter.ORIGINAL,
    val selectedTemplateId: Long? = null,
    val capturedPhotos: List<String> = emptyList(),
    val appliedVoucher: VoucherEntity? = null,
    val retakeIndex: Int? = null,
    val lastSavedSessionId: Long? = null,
    val isSaving: Boolean = false,
)

class KlipBoothViewModel(application: Application) : AndroidViewModel(application) {
    private val db = KlipBoothDatabase.getInstance(application)
    private val repository = KlipBoothRepository(db)
    private val preferences = BoothPreferences(application)

    val templates: StateFlow<List<FrameTemplateEntity>> = repository.allTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<PhotoSessionEntity>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vouchers: StateFlow<List<VoucherEntity>> = repository.allVouchers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val packages: StateFlow<List<BoothPackageEntity>> = repository.allPackages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<BoothSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BoothSettings())

    private val _boothState = MutableStateFlow(ActiveBoothState())
    val boothState: StateFlow<ActiveBoothState> = _boothState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    fun activeTemplate(): FrameTemplateEntity {
        val list = templates.value
        val id = _boothState.value.selectedTemplateId
        return list.firstOrNull { it.id == id }
            ?: list.firstOrNull { it.layoutType == _boothState.value.selectedLayout.name }
            ?: list.firstOrNull()
            ?: KlipBoothDatabase.defaultTemplates().first()
    }

    fun selectLayout(layout: BoothLayout) {
        val matchingTemplate = templates.value.firstOrNull { it.layoutType == layout.name }
        _boothState.value = _boothState.value.copy(
            selectedLayout = layout,
            selectedTemplateId = matchingTemplate?.id ?: _boothState.value.selectedTemplateId,
        )
    }

    fun selectTemplate(template: FrameTemplateEntity) {
        _boothState.value = _boothState.value.copy(
            selectedTemplateId = template.id,
            selectedLayout = BoothLayout.fromName(template.layoutType),
        )
    }

    fun selectFilter(filter: BoothFilter) {
        _boothState.value = _boothState.value.copy(selectedFilter = filter)
    }

    fun startFreshSession() {
        _boothState.value = _boothState.value.copy(
            capturedPhotos = emptyList(),
            retakeIndex = null,
            lastSavedSessionId = null,
        )
    }

    fun setCapturedPhoto(pathOrUri: String, targetIndex: Int? = null) {
        val current = _boothState.value.capturedPhotos.toMutableList()
        val idx = targetIndex ?: _boothState.value.retakeIndex
        if (idx != null && idx in current.indices) {
            current[idx] = pathOrUri
        } else {
            current.add(pathOrUri)
        }
        _boothState.value = _boothState.value.copy(
            capturedPhotos = current,
            retakeIndex = null,
        )
    }

    fun setImportedPhotos(uris: List<String>) {
        if (uris.isEmpty()) return
        val maxSlots = _boothState.value.selectedLayout.slotCount
        _boothState.value = _boothState.value.copy(
            capturedPhotos = uris.take(maxSlots),
            retakeIndex = null,
            lastSavedSessionId = null,
        )
    }

    fun requestRetake(index: Int) {
        _boothState.value = _boothState.value.copy(retakeIndex = index)
    }

    fun clearRetake() {
        _boothState.value = _boothState.value.copy(retakeIndex = null)
    }

    fun clearVoucher() {
        _boothState.value = _boothState.value.copy(appliedVoucher = null)
    }

    fun validateAndApplyVoucher(code: String, onResult: (Boolean, String) -> Unit) {
        val clean = code.trim().uppercase()
        if (clean.isEmpty()) {
            onResult(false, "Masukkan kode voucher terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            val found = repository.findVoucher(clean)
            when {
                found == null -> onResult(false, "Kode voucher \"$clean\" tidak ditemukan.")
                !found.isActive -> onResult(false, "Voucher \"$clean\" sedang nonaktif.")
                found.usedCount >= found.maxUses -> onResult(false, "Kuota voucher \"$clean\" sudah habis.")
                else -> {
                    _boothState.value = _boothState.value.copy(appliedVoucher = found)
                    onResult(true, "Voucher ${found.code} aktif (${found.discountPercent}% diskon)!")
                }
            }
        }
    }

    fun saveSessionComposite(
        template: FrameTemplateEntity,
        layout: BoothLayout,
        filter: BoothFilter,
        eventTitle: String,
        eventSubtitle: String,
        eventDate: String,
        showDate: Boolean,
        exportToGallery: Boolean,
        onSaved: (PhotoSessionEntity, Bitmap) -> Unit,
    ) {
        if (_boothState.value.isSaving) return
        val photos = _boothState.value.capturedPhotos
        if (photos.isEmpty()) {
            _snackbarEvents.tryEmit("Belum ada foto untuk disusun.")
            return
        }
        viewModelScope.launch {
            _boothState.value = _boothState.value.copy(isSaving = true)
            try {
                val context = getApplication<Application>()
                val composed = StripComposer.composeStrip(
                    context = context,
                    photos = photos,
                    template = template,
                    layout = layout,
                    filter = filter,
                    eventTitle = eventTitle,
                    eventSubtitle = eventSubtitle,
                    eventDate = eventDate,
                    showDate = showDate,
                    outputWidth = 1080,
                )
                val code = generateSessionCode()
                val internalFile = BoothMediaHelper.saveInternalStrip(context, composed, code)
                val mediaUri = if (exportToGallery) {
                    BoothMediaHelper.saveToDeviceGallery(context, composed, "KlipBooth_$code")
                } else {
                    null
                }

                val activePkg = packages.value.firstOrNull { it.name == settings.value.activePackageName }
                    ?: packages.value.firstOrNull()
                val basePrice = activePkg?.priceRupiah ?: 35000
                val voucher = _boothState.value.appliedVoucher
                val finalPrice = if (voucher != null) {
                    (basePrice * (100 - voucher.discountPercent) / 100).coerceAtLeast(0)
                } else {
                    basePrice
                }

                val entity = PhotoSessionEntity(
                    sessionCode = code,
                    eventTitle = eventTitle.ifBlank { template.eventTitle },
                    eventDate = eventDate,
                    layoutType = layout.name,
                    filterName = filter.name,
                    frameName = template.name,
                    stripFilePath = internalFile.absolutePath,
                    mediaStoreUri = mediaUri?.toString(),
                    photoCount = photos.size,
                    printCount = 0,
                    packageName = activePkg?.name ?: "Plus",
                    priceRupiah = finalPrice,
                    voucherCode = voucher?.code,
                )
                val id = repository.saveSession(entity)
                if (voucher != null) {
                    repository.redeemVoucher(voucher.id)
                }
                val savedEntity = entity.copy(id = id)
                _boothState.value = _boothState.value.copy(
                    isSaving = false,
                    lastSavedSessionId = id,
                    appliedVoucher = null,
                )
                val msg = if (exportToGallery && mediaUri != null) {
                    "Strip $code tersimpan di Galeri HP & Riwayat!"
                } else {
                    "Strip $code tersimpan di Riwayat!"
                }
                _snackbarEvents.tryEmit(msg)
                onSaved(savedEntity, composed)
            } catch (e: Exception) {
                _boothState.value = _boothState.value.copy(isSaving = false)
                _snackbarEvents.tryEmit("Gagal menyimpan strip: ${e.message ?: "kesalahan sistem"}")
            }
        }
    }

    fun exportExistingToGallery(session: PhotoSessionEntity) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val bmp = StripComposer.loadOrientedBitmap(context, session.stripFilePath, maxDimension = 1600)
            if (bmp == null) {
                _snackbarEvents.tryEmit("File foto tidak ditemukan.")
                return@launch
            }
            val uri = BoothMediaHelper.saveToDeviceGallery(context, bmp, "KlipBooth_${session.sessionCode}")
            bmp.recycle()
            if (uri != null) {
                repository.updateMediaStoreUri(session.id, uri.toString())
                _snackbarEvents.tryEmit("Disimpan ke Galeri HP (Pictures/KlipBooth).")
            } else {
                _snackbarEvents.tryEmit("Gagal mengekspor ke Galeri HP.")
            }
        }
    }

    fun markPrinted(sessionId: Long) {
        viewModelScope.launch {
            repository.incrementPrintCount(sessionId)
            _snackbarEvents.tryEmit("Jumlah cetak diperbarui.")
        }
    }

    fun deleteSession(session: PhotoSessionEntity) {
        viewModelScope.launch {
            runCatching { File(session.stripFilePath).delete() }
            repository.deleteSession(session)
            _snackbarEvents.tryEmit("Sesi ${session.sessionCode} dihapus.")
        }
    }

    fun saveCustomTemplate(template: FrameTemplateEntity) {
        viewModelScope.launch {
            val id = repository.saveTemplate(template)
            _boothState.value = _boothState.value.copy(
                selectedTemplateId = id,
                selectedLayout = BoothLayout.fromName(template.layoutType),
            )
            _snackbarEvents.tryEmit("Frame \"${template.name}\" berhasil disimpan!")
        }
    }

    fun deleteTemplate(template: FrameTemplateEntity) {
        if (template.isBuiltIn) return
        viewModelScope.launch {
            repository.deleteTemplate(template)
            _snackbarEvents.tryEmit("Frame \"${template.name}\" dihapus.")
        }
    }

    fun addVoucher(code: String, label: String, discountPercent: Int, maxUses: Int) {
        val clean = code.trim().uppercase().replace(" ", "")
        if (clean.length < 3) {
            _snackbarEvents.tryEmit("Kode voucher minimal 3 karakter.")
            return
        }
        viewModelScope.launch {
            repository.saveVoucher(
                VoucherEntity(
                    code = clean,
                    label = label.ifBlank { "Promo Event" },
                    discountPercent = discountPercent.coerceIn(5, 100),
                    maxUses = maxUses.coerceIn(1, 9999),
                )
            )
            _snackbarEvents.tryEmit("Voucher $clean dibuat!")
        }
    }

    fun toggleVoucherActive(voucher: VoucherEntity) {
        viewModelScope.launch {
            repository.updateVoucher(voucher.copy(isActive = !voucher.isActive))
        }
    }

    fun deleteVoucher(voucher: VoucherEntity) {
        viewModelScope.launch {
            repository.deleteVoucher(voucher)
            _snackbarEvents.tryEmit("Voucher ${voucher.code} dihapus.")
        }
    }

    fun updatePackage(pkg: BoothPackageEntity) {
        viewModelScope.launch {
            repository.updatePackage(pkg)
            _snackbarEvents.tryEmit("Paket ${pkg.name} diperbarui.")
        }
    }

    fun updateTimer(seconds: Int) {
        viewModelScope.launch { preferences.setTimerSeconds(seconds) }
    }

    fun updateMirrorFront(enabled: Boolean) {
        viewModelScope.launch { preferences.setMirrorFrontCamera(enabled) }
    }

    fun updateScreenFlash(enabled: Boolean) {
        viewModelScope.launch { preferences.setScreenFlashEnabled(enabled) }
    }

    fun updateAutoSave(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoSaveToGallery(enabled) }
    }

    fun updateRequireVoucherMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setRequireVoucherMode(enabled) }
    }

    fun updateActivePackage(name: String) {
        viewModelScope.launch { preferences.setActivePackage(name) }
    }

    fun updateCameraSourceMode(mode: CameraSourceMode) {
        viewModelScope.launch { preferences.setCameraSourceMode(mode) }
    }

    fun updateEventBranding(title: String, subtitle: String, date: String, showDate: Boolean) {
        viewModelScope.launch {
            preferences.updateEventBranding(title, subtitle, date, showDate)
            _snackbarEvents.tryEmit("Branding event diperbarui!")
        }
    }

    fun notify(message: String) {
        _snackbarEvents.tryEmit(message)
    }
}
