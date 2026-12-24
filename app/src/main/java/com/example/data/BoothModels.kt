package com.example.data

import android.graphics.ColorMatrix

enum class BoothLayout(
    val displayName: String,
    val shortLabel: String,
    val slotCount: Int,
    val aspectHint: String,
    val description: String,
) {
    STRIP_4(
        displayName = "4-Cut Strip",
        shortLabel = "4-Cut",
        slotCount = 4,
        aspectHint = "2x6",
        description = "Strip klasik 4 foto vertikal ala studio",
    ),
    GRID_2X2(
        displayName = "2×2 Grid",
        shortLabel = "Grid 2×2",
        slotCount = 4,
        aspectHint = "4x6",
        description = "Kolase kotak 4 foto favorit untuk event",
    ),
    TRIPLE_3(
        displayName = "Triple Strip",
        shortLabel = "3-Cut",
        slotCount = 3,
        aspectHint = "2x6",
        description = "3 pose kompak dengan ruang teks lega",
    ),
    DUO_POLAROID(
        displayName = "Polaroid Duo",
        shortLabel = "Duo",
        slotCount = 2,
        aspectHint = "4x5",
        description = "2 momen besar ala film instan polaroid",
    ),
    MINGLE_1(
        displayName = "Mingle Candid",
        shortLabel = "Mingle",
        slotCount = 1,
        aspectHint = "4x5",
        description = "1 jepretan cepat untuk tamu berjalan",
    );

    companion object {
        fun fromName(value: String): BoothLayout =
            entries.firstOrNull { it.name == value } ?: STRIP_4
    }
}

enum class FramePattern(val displayName: String) {
    CLEAN("Polos"),
    FILM("Roll Film"),
    DOTS("Polkadot"),
    BORDER("Garis Halus"),
    CORNERS("Bingkai Sudut");

    companion object {
        fun fromName(value: String): FramePattern =
            entries.firstOrNull { it.name == value } ?: CLEAN
    }
}

enum class FrameFontStyle(val displayName: String) {
    MODERN("Modern"),
    SERIF("Editorial"),
    MONO("Film Mono");

    companion object {
        fun fromName(value: String): FrameFontStyle =
            entries.firstOrNull { it.name == value } ?: MODERN
    }
}

enum class BoothFilter(
    val displayName: String,
    val badgeColorHex: Long,
) {
    ORIGINAL("Original", 0xFF8C8292),
    WARM_GLOW("Warm Glow", 0xFFF29F58),
    SOFT_PEACH("Soft Peach", 0xFFFF8BA0),
    BW_CLASSIC("B&W", 0xFF2B2730),
    RETRO_FILM("Retro 90s", 0xFFD4A373),
    COOL_MINT("Cool Mint", 0xFF45B6AC),
    SEPIA_VINTAGE("Sepia", 0xFF9C7A54),
    CONTRAST_POP("Pop!", 0xFFFF4F6D);

    fun toColorMatrix(): ColorMatrix {
        val matrix = ColorMatrix()
        when (this) {
            ORIGINAL -> Unit
            WARM_GLOW -> {
                val warm = floatArrayOf(
                    1.08f, 0f, 0f, 0f, 10f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 0.90f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f,
                )
                matrix.set(warm)
            }
            SOFT_PEACH -> {
                val peach = floatArrayOf(
                    1.09f, 0.03f, 0f, 0f, 14f,
                    0f, 1.00f, 0.02f, 0f, 8f,
                    0.02f, 0f, 0.98f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f,
                )
                matrix.set(peach)
            }
            BW_CLASSIC -> {
                matrix.setSaturation(0f)
                val contrast = 1.15f
                val translate = (-0.5f * contrast + 0.5f) * 255f + 4f
                val c = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                matrix.postConcat(c)
            }
            RETRO_FILM -> {
                val sat = ColorMatrix().apply { setSaturation(0.82f) }
                val fade = ColorMatrix(
                    floatArrayOf(
                        0.96f, 0.04f, 0f, 0f, 18f,
                        0.02f, 0.94f, 0.02f, 0f, 14f,
                        0f, 0.05f, 0.85f, 0f, 22f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                matrix.set(sat)
                matrix.postConcat(fade)
            }
            COOL_MINT -> {
                val cool = floatArrayOf(
                    0.94f, 0f, 0.04f, 0f, -2f,
                    0f, 1.05f, 0.04f, 0f, 6f,
                    0f, 0.03f, 1.08f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f,
                )
                matrix.set(cool)
            }
            SEPIA_VINTAGE -> {
                matrix.set(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 8f,
                        0.349f, 0.686f, 0.168f, 0f, 4f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            }
            CONTRAST_POP -> {
                val sat = ColorMatrix().apply { setSaturation(1.28f) }
                val c = 1.12f
                val t = (-0.5f * c + 0.5f) * 255f
                val contrast = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                matrix.set(sat)
                matrix.postConcat(contrast)
            }
        }
        return matrix
    }

    companion object {
        fun fromName(value: String): BoothFilter =
            entries.firstOrNull { it.name == value } ?: ORIGINAL
    }
}
