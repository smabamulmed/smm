package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FrameTemplateDao {
    @Query("SELECT * FROM frame_templates ORDER BY isBuiltIn DESC, createdAt DESC")
    fun getAllTemplates(): Flow<List<FrameTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: FrameTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<FrameTemplateEntity>)

    @Delete
    suspend fun deleteTemplate(template: FrameTemplateEntity)
}

@Dao
interface PhotoSessionDao {
    @Query("SELECT * FROM photo_sessions ORDER BY createdAt DESC")
    fun getAllSessions(): Flow<List<PhotoSessionEntity>>

    @Query("SELECT * FROM photo_sessions WHERE id = :id LIMIT 1")
    fun getSessionById(id: Long): Flow<PhotoSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: PhotoSessionEntity): Long

    @Query("UPDATE photo_sessions SET printCount = printCount + 1 WHERE id = :id")
    suspend fun incrementPrintCount(id: Long)

    @Query("UPDATE photo_sessions SET mediaStoreUri = :uri WHERE id = :id")
    suspend fun updateMediaStoreUri(id: Long, uri: String)

    @Delete
    suspend fun deleteSession(session: PhotoSessionEntity)
}

@Dao
interface VoucherDao {
    @Query("SELECT * FROM vouchers ORDER BY createdAt DESC")
    fun getAllVouchers(): Flow<List<VoucherEntity>>

    @Query("SELECT * FROM vouchers WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun findByCode(code: String): VoucherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoucher(voucher: VoucherEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vouchers: List<VoucherEntity>)

    @Update
    suspend fun updateVoucher(voucher: VoucherEntity)

    @Query("UPDATE vouchers SET usedCount = usedCount + 1 WHERE id = :id")
    suspend fun incrementUsedCount(id: Long)

    @Delete
    suspend fun deleteVoucher(voucher: VoucherEntity)
}

@Dao
interface BoothPackageDao {
    @Query("SELECT * FROM booth_packages ORDER BY priceRupiah ASC")
    fun getAllPackages(): Flow<List<BoothPackageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPackage(pkg: BoothPackageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(packages: List<BoothPackageEntity>)

    @Update
    suspend fun updatePackage(pkg: BoothPackageEntity)
}
