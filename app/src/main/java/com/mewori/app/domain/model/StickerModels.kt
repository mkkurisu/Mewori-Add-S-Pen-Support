package com.mewori.app.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.mewori.app.R

enum class StickerSurfaceType {
    DAILY_PAGE,
    DIARY;

    companion object {
        fun fromName(raw: String?): StickerSurfaceType {
            if (raw.isNullOrBlank()) return DAILY_PAGE
            return entries.firstOrNull { it.name == raw } ?: DAILY_PAGE
        }
    }
}

enum class StickerPackId(@StringRes val labelRes: Int) {
    MEWORI_CATS(R.string.sticker_pack_mewori_cats),
}

data class StickerAsset(
    val id: String,
    @StringRes val labelRes: Int,
    @DrawableRes val drawableRes: Int,
    @DrawableRes val darkDrawableRes: Int? = null,
    val packId: StickerPackId = StickerPackId.MEWORI_CATS,
) {
    @DrawableRes
    fun resolveDrawableRes(isDarkTheme: Boolean): Int {
        return if (isDarkTheme && darkDrawableRes != null) darkDrawableRes else drawableRes
    }
}

data class PlacedSticker(
    val id: Long = 0L,
    val epochDay: Long,
    val pageIndex: Int = 0,
    val surfaceType: StickerSurfaceType = StickerSurfaceType.DAILY_PAGE,
    val stickerId: String,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.45f,
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val flipX: Boolean = false,
)

object StickerCatalog {
    val allStickers: List<StickerAsset> = listOf(
        // Pack 1: Mewori Cat Journal (20 stickers)
        StickerAsset("cat_sleepy", R.string.sticker_cat_sleepy, R.drawable.sticker_cat_sleepy, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_coffee", R.string.sticker_cat_coffee, R.drawable.sticker_cat_coffee, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_writing", R.string.sticker_cat_writing, R.drawable.sticker_cat_writing, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_music", R.string.sticker_cat_music, R.drawable.sticker_cat_music, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_love", R.string.sticker_cat_love, R.drawable.sticker_cat_love, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_tired", R.string.sticker_cat_tired, R.drawable.sticker_cat_tired, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_surprised", R.string.sticker_cat_surprised, R.drawable.sticker_cat_surprised, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_celebrate", R.string.sticker_cat_celebrate, R.drawable.sticker_cat_celebrate, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_reading", R.string.sticker_cat_reading, R.drawable.sticker_cat_reading, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_angry", R.string.sticker_cat_angry, R.drawable.sticker_cat_angry, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_crying", R.string.sticker_cat_crying, R.drawable.sticker_cat_crying, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_starry", R.string.sticker_cat_starry, R.drawable.sticker_cat_starry, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_cool", R.string.sticker_cat_cool, R.drawable.sticker_cat_cool, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_workout", R.string.sticker_cat_workout, R.drawable.sticker_cat_workout, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_eating", R.string.sticker_cat_eating, R.drawable.sticker_cat_eating, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_rainy", R.string.sticker_cat_rainy, R.drawable.sticker_cat_rainy, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_camera", R.string.sticker_cat_camera, R.drawable.sticker_cat_camera, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_sick", R.string.sticker_cat_sick, R.drawable.sticker_cat_sick, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_idea", R.string.sticker_cat_idea, R.drawable.sticker_cat_idea, packId = StickerPackId.MEWORI_CATS),
        StickerAsset("cat_sakura", R.string.sticker_cat_sakura, R.drawable.sticker_cat_sakura, packId = StickerPackId.MEWORI_CATS),
    )

    // Backwards-compatibility map so stickers placed before v0.5 or restored from older backups still render.
    private val legacyIdAliases: Map<String, String> = mapOf(
        "black_cat" to "cat_sakura",
        "sakura" to "cat_sakura",
        "sparkles" to "cat_starry",
        "pastel_bow" to "cat_love",
        "paw_print" to "cat_idea",
        "tea_cup" to "cat_coffee",
    )

    val availablePacks: List<StickerPackId>
        get() = allStickers.map { it.packId }.distinct()

    fun stickersForPack(packId: StickerPackId?): List<StickerAsset> {
        return if (packId == null) allStickers else allStickers.filter { it.packId == packId }
    }

    fun findById(id: String): StickerAsset? {
        val resolvedId = legacyIdAliases[id] ?: id
        return allStickers.firstOrNull { it.id == resolvedId }
    }
}
