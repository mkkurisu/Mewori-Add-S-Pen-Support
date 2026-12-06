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
    CLASSIC(R.string.sticker_pack_classic),
}

data class StickerAsset(
    val id: String,
    @StringRes val labelRes: Int,
    @DrawableRes val drawableRes: Int,
    @DrawableRes val darkDrawableRes: Int? = null,
    val packId: StickerPackId = StickerPackId.CLASSIC,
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
        StickerAsset(
            id = "black_cat",
            labelRes = R.string.sticker_black_cat,
            drawableRes = R.drawable.sticker_black_cat,
            darkDrawableRes = R.drawable.sticker_black_cat_dark,
            packId = StickerPackId.CLASSIC,
        ),
        StickerAsset("sakura", R.string.sticker_sakura, R.drawable.sticker_sakura, packId = StickerPackId.CLASSIC),
        StickerAsset("sparkles", R.string.sticker_sparkles, R.drawable.sticker_sparkle_stars, packId = StickerPackId.CLASSIC),
        StickerAsset("pastel_bow", R.string.sticker_pastel_bow, R.drawable.sticker_pastel_bow, packId = StickerPackId.CLASSIC),
        StickerAsset("paw_print", R.string.sticker_paw_print, R.drawable.sticker_paw_print, packId = StickerPackId.CLASSIC),
        StickerAsset("tea_cup", R.string.sticker_tea_cup, R.drawable.sticker_tea_cup, packId = StickerPackId.CLASSIC),
    )

    val availablePacks: List<StickerPackId>
        get() = allStickers.map { it.packId }.distinct()

    fun stickersForPack(packId: StickerPackId?): List<StickerAsset> {
        return if (packId == null) allStickers else allStickers.filter { it.packId == packId }
    }

    fun findById(id: String): StickerAsset? = allStickers.firstOrNull { it.id == id }
}
