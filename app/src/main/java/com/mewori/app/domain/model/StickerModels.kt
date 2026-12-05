package com.mewori.app.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.mewori.app.R

data class StickerAsset(
    val id: String,
    @StringRes val labelRes: Int,
    @DrawableRes val drawableRes: Int,
)

data class PlacedSticker(
    val id: Long = 0L,
    val epochDay: Long,
    val pageIndex: Int = 0,
    val stickerId: String,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.45f,
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
)

object StickerCatalog {
    val allStickers: List<StickerAsset> = listOf(
        StickerAsset("black_cat", R.string.sticker_black_cat, R.drawable.sticker_black_cat),
        StickerAsset("sakura", R.string.sticker_sakura, R.drawable.sticker_sakura),
        StickerAsset("sparkles", R.string.sticker_sparkles, R.drawable.sticker_sparkle_stars),
        StickerAsset("pastel_bow", R.string.sticker_pastel_bow, R.drawable.sticker_pastel_bow),
        StickerAsset("paw_print", R.string.sticker_paw_print, R.drawable.sticker_paw_print),
        StickerAsset("tea_cup", R.string.sticker_tea_cup, R.drawable.sticker_tea_cup),
    )

    fun findById(id: String): StickerAsset? = allStickers.firstOrNull { it.id == id }
}
