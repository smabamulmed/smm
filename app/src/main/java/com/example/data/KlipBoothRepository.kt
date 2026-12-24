package com.example.data

import kotlinx.coroutines.flow.Flow

class KlipBoothRepository(private val db: KlipBoothDatabase) {
    val allTemplates: Flow<List<FrameTemplateEntity>> = db.frameTemplateDao().getAllTemplates()
    val allSessions: Flow<List<PhotoSessionEntity>> = db.photoSessionDao().getAllSessions()
    val allVouchers: Flow<List<VoucherEntity>> = db.voucherDao().getAllVouchers()
    val allPackages: Flow<List<BoothPackageEntity>> = db.boothPackageDao().getAllPackages()

    fun observeSession(id: Long): Flow<PhotoSessionEntity?> =
        db.photoSessionDao().getSessionById(id)

    suspend fun saveTemplate(template: FrameTemplateEntity): Long =
        db.frameTemplateDao().insertTemplate(template)

    suspend fun deleteTemplate(template: FrameTemplateEntity) =
        db.frameTemplateDao().deleteTemplate(template)

    suspend fun saveSession(session: PhotoSessionEntity): Long =
        db.photoSessionDao().insertSession(session)

    suspend fun incrementPrintCount(sessionId: Long) =
        db.photoSessionDao().incrementPrintCount(sessionId)

    suspend fun updateMediaStoreUri(sessionId: Long, uri: String) =
        db.photoSessionDao().updateMediaStoreUri(sessionId, uri)

    suspend fun deleteSession(session: PhotoSessionEntity) =
        db.photoSessionDao().deleteSession(session)

    suspend fun findVoucher(code: String): VoucherEntity? =
        db.voucherDao().findByCode(code.trim())

    suspend fun saveVoucher(voucher: VoucherEntity): Long =
        db.voucherDao().insertVoucher(voucher)

    suspend fun updateVoucher(voucher: VoucherEntity) =
        db.voucherDao().updateVoucher(voucher)

    suspend fun redeemVoucher(voucherId: Long) =
        db.voucherDao().incrementUsedCount(voucherId)

    suspend fun deleteVoucher(voucher: VoucherEntity) =
        db.voucherDao().deleteVoucher(voucher)

    suspend fun updatePackage(pkg: BoothPackageEntity) =
        db.boothPackageDao().updatePackage(pkg)
}
