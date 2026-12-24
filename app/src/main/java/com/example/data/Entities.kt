package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "frame_templates")
data class FrameTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val layoutType: String,
    val backgroundHex: Long,
    val accentHex: Long,
    val textHex: Long,
    val eventTitle: String,
    val eventSubtitle: String,
    val patternStyle: String,
    val fontStyle: String,
    val cornerRadiusDp: Int,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "photo_sessions")
data class PhotoSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionCode: String,
    val eventTitle: String,
    val eventDate: String,
    val layoutType: String,
    val filterName: String,
    val frameName: String,
    val stripFilePath: String,
    val mediaStoreUri: String? = null,
    val photoCount: Int,
    val printCount: Int = 0,
    val packageName: String,
    val priceRupiah: Int,
    val voucherCode: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "vouchers")
data class VoucherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val label: String,
    val discountPercent: Int,
    val maxUses: Int,
    val usedCount: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "booth_packages")
data class BoothPackageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val priceRupiah: Int,
    val printsIncluded: Int,
    val shotCount: Int,
    val isPopular: Boolean = false,
)
