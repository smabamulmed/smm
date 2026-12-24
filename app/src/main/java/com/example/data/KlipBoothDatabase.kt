package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        FrameTemplateEntity::class,
        PhotoSessionEntity::class,
        VoucherEntity::class,
        BoothPackageEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KlipBoothDatabase : RoomDatabase() {
    abstract fun frameTemplateDao(): FrameTemplateDao
    abstract fun photoSessionDao(): PhotoSessionDao
    abstract fun voucherDao(): VoucherDao
    abstract fun boothPackageDao(): BoothPackageDao

    companion object {
        @Volatile
        private var INSTANCE: KlipBoothDatabase? = null

        fun getInstance(context: Context): KlipBoothDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): KlipBoothDatabase {
            lateinit var db: KlipBoothDatabase
            db = Room.databaseBuilder(
                context,
                KlipBoothDatabase::class.java,
                "klipbooth.db",
            )
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            db.frameTemplateDao().insertAll(defaultTemplates())
                            db.boothPackageDao().insertAll(defaultPackages())
                            db.voucherDao().insertAll(defaultVouchers())
                        }
                    }
                })
                .build()
            return db
        }

        fun defaultTemplates(): List<FrameTemplateEntity> = listOf(
            FrameTemplateEntity(
                name = "Krem Studio 4-Cut",
                category = "Minimalis",
                layoutType = BoothLayout.STRIP_4.name,
                backgroundHex = 0xFFFAF6F0,
                accentHex = 0xFFFF4F6D,
                textHex = 0xFF1C1821,
                eventTitle = "KLIPBOOTH STUDIO",
                eventSubtitle = "Capture your sweetest moment",
                patternStyle = FramePattern.CLEAN.name,
                fontStyle = FrameFontStyle.MODERN.name,
                cornerRadiusDp = 12,
                isBuiltIn = true,
            ),
            FrameTemplateEntity(
                name = "Obsidian Roll Film",
                category = "Retro",
                layoutType = BoothLayout.STRIP_4.name,
                backgroundHex = 0xFF191620,
                accentHex = 0xFFFFB020,
                textHex = 0xFFFAF6F0,
                eventTitle = "MIDNIGHT FILM",
                eventSubtitle = "35MM • ANALOG EDITION",
                patternStyle = FramePattern.FILM.name,
                fontStyle = FrameFontStyle.MONO.name,
                cornerRadiusDp = 4,
                isBuiltIn = true,
            ),
            FrameTemplateEntity(
                name = "Ivory Wedding",
                category = "Wedding",
                layoutType = BoothLayout.GRID_2X2.name,
                backgroundHex = 0xFFFFFFFF,
                accentHex = 0xFFC8A97E,
                textHex = 0xFF2B2420,
                eventTitle = "Raka & Nisa",
                eventSubtitle = "THE WEDDING CELEBRATION",
                patternStyle = FramePattern.BORDER.name,
                fontStyle = FrameFontStyle.SERIF.name,
                cornerRadiusDp = 6,
                isBuiltIn = true,
            ),
            FrameTemplateEntity(
                name = "Blush Party Dots",
                category = "Party",
                layoutType = BoothLayout.GRID_2X2.name,
                backgroundHex = 0xFFFFD6DF,
                accentHex = 0xFFFF4F6D,
                textHex = 0xFF541C2B,
                eventTitle = "SWEET 21ST",
                eventSubtitle = "Best night with the crew!",
                patternStyle = FramePattern.DOTS.name,
                fontStyle = FrameFontStyle.MODERN.name,
                cornerRadiusDp = 16,
                isBuiltIn = true,
            ),
            FrameTemplateEntity(
                name = "Butter Pop Triple",
                category = "Party",
                layoutType = BoothLayout.TRIPLE_3.name,
                backgroundHex = 0xFFFFF0B8,
                accentHex = 0xFFFF4F6D,
                textHex = 0xFF2E2208,
                eventTitle = "WEEKEND VIBES",
                eventSubtitle = "Good times & big smiles",
                patternStyle = FramePattern.CORNERS.name,
                fontStyle = FrameFontStyle.MODERN.name,
                cornerRadiusDp = 14,
                isBuiltIn = true,
            ),
            FrameTemplateEntity(
                name = "Sage Editorial Duo",
                category = "Minimalis",
                layoutType = BoothLayout.DUO_POLAROID.name,
                backgroundHex = 0xFFD6EAE0,
                accentHex = 0xFF1F4E42,
                textHex = 0xFF163830,
                eventTitle = "SERENITY DAY",
                eventSubtitle = "Two frames, endless story",
                patternStyle = FramePattern.BORDER.name,
                fontStyle = FrameFontStyle.SERIF.name,
                cornerRadiusDp = 8,
                isBuiltIn = true,
            ),
            FrameTemplateEntity(
                name = "Burgundy Gala",
                category = "Wedding",
                layoutType = BoothLayout.TRIPLE_3.name,
                backgroundHex = 0xFF541C2B,
                accentHex = 0xFFE6C896,
                textHex = 0xFFFAF2EA,
                eventTitle = "GALA NIGHT",
                eventSubtitle = "Memories that last forever",
                patternStyle = FramePattern.CORNERS.name,
                fontStyle = FrameFontStyle.SERIF.name,
                cornerRadiusDp = 6,
                isBuiltIn = true,
            ),
            FrameTemplateEntity(
                name = "Sky Mingle Candid",
                category = "Party",
                layoutType = BoothLayout.MINGLE_1.name,
                backgroundHex = 0xFFD4ECFA,
                accentHex = 0xFF1D4E89,
                textHex = 0xFF112A46,
                eventTitle = "MINGLE BOOTH",
                eventSubtitle = "Snap & share live!",
                patternStyle = FramePattern.DOTS.name,
                fontStyle = FrameFontStyle.MONO.name,
                cornerRadiusDp = 14,
                isBuiltIn = true,
            ),
        )

        fun defaultPackages(): List<BoothPackageEntity> = listOf(
            BoothPackageEntity(
                name = "Basic",
                description = "1x cetak strip 2×6 + softcopy digital",
                priceRupiah = 25000,
                printsIncluded = 1,
                shotCount = 4,
                isPopular = false,
            ),
            BoothPackageEntity(
                name = "Plus",
                description = "2x cetak + pilih filter & frame event",
                priceRupiah = 35000,
                printsIncluded = 2,
                shotCount = 4,
                isPopular = true,
            ),
            BoothPackageEntity(
                name = "Premium",
                description = "4x cetak + stiker custom + QR info sesi",
                priceRupiah = 55000,
                printsIncluded = 4,
                shotCount = 4,
                isPopular = false,
            ),
        )

        fun defaultVouchers(): List<VoucherEntity> = listOf(
            VoucherEntity(
                code = "EVENT100",
                label = "Tamu VIP Gratis 1 Sesi",
                discountPercent = 100,
                maxUses = 50,
            ),
            VoucherEntity(
                code = "PESTA50",
                label = "Diskon Spesial Event 50%",
                discountPercent = 50,
                maxUses = 30,
            ),
        )
    }
}
