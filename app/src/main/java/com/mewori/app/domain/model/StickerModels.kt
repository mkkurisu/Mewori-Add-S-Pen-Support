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
    MEMORIES_MOOD(R.string.sticker_pack_memories_mood),
    PLANNER_WASHI(R.string.sticker_pack_planner_washi),
    SEASONAL_SAKURA(R.string.sticker_pack_seasonal_sakura),
    CAFE_CUPS(R.string.sticker_pack_cafe_cups),
    COOKIE_BUDDIES(R.string.sticker_pack_cookie_buddies),
    CAKE_FACES(R.string.sticker_pack_cake_faces),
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
        // Pack 2: Memories & Mood (20 stickers)
        StickerAsset("mood_sun", R.string.sticker_mood_sun, R.drawable.sticker_mood_sun, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_moon", R.string.sticker_mood_moon, R.drawable.sticker_mood_moon, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_rainbow", R.string.sticker_mood_rainbow, R.drawable.sticker_mood_rainbow, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_raincloud", R.string.sticker_mood_raincloud, R.drawable.sticker_mood_raincloud, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_stars", R.string.sticker_mood_stars, R.drawable.sticker_mood_stars, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_heart_letter", R.string.sticker_mood_heart_letter, R.drawable.sticker_mood_heart_letter, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_polaroid", R.string.sticker_mood_polaroid, R.drawable.sticker_mood_polaroid, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_vinyl", R.string.sticker_mood_vinyl, R.drawable.sticker_mood_vinyl, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_coffee_cup", R.string.sticker_mood_coffee_cup, R.drawable.sticker_mood_coffee_cup, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_tea_pot", R.string.sticker_mood_tea_pot, R.drawable.sticker_mood_tea_pot, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_candle", R.string.sticker_mood_candle, R.drawable.sticker_mood_candle, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_book_stack", R.string.sticker_mood_book_stack, R.drawable.sticker_mood_book_stack, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_flower_bouquet", R.string.sticker_mood_flower_bouquet, R.drawable.sticker_mood_flower_bouquet, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_butterfly", R.string.sticker_mood_butterfly, R.drawable.sticker_mood_butterfly, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_clover", R.string.sticker_mood_clover, R.drawable.sticker_mood_clover, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_ribbon", R.string.sticker_mood_ribbon, R.drawable.sticker_mood_ribbon, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_diary_lock", R.string.sticker_mood_diary_lock, R.drawable.sticker_mood_diary_lock, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_ticket", R.string.sticker_mood_ticket, R.drawable.sticker_mood_ticket, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_crystal_heart", R.string.sticker_mood_crystal_heart, R.drawable.sticker_mood_crystal_heart, packId = StickerPackId.MEMORIES_MOOD),
        StickerAsset("mood_compass", R.string.sticker_mood_compass, R.drawable.sticker_mood_compass, packId = StickerPackId.MEMORIES_MOOD),
        // Pack 3: Planner & Washi Tapes (20 stickers)
        StickerAsset("plan_washi_sakura", R.string.sticker_plan_washi_sakura, R.drawable.sticker_plan_washi_sakura, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_washi_gingham", R.string.sticker_plan_washi_gingham, R.drawable.sticker_plan_washi_gingham, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_washi_stars", R.string.sticker_plan_washi_stars, R.drawable.sticker_plan_washi_stars, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_washi_kraft", R.string.sticker_plan_washi_kraft, R.drawable.sticker_plan_washi_kraft, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_washi_dots", R.string.sticker_plan_washi_dots, R.drawable.sticker_plan_washi_dots, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_washi_stripe", R.string.sticker_plan_washi_stripe, R.drawable.sticker_plan_washi_stripe, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_sticky_yellow", R.string.sticker_plan_sticky_yellow, R.drawable.sticker_plan_sticky_yellow, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_sticky_pink", R.string.sticker_plan_sticky_pink, R.drawable.sticker_plan_sticky_pink, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_paperclip", R.string.sticker_plan_paperclip, R.drawable.sticker_plan_paperclip, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_pushpin", R.string.sticker_plan_pushpin, R.drawable.sticker_plan_pushpin, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_flag_tab", R.string.sticker_plan_flag_tab, R.drawable.sticker_plan_flag_tab, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_label_frame", R.string.sticker_plan_label_frame, R.drawable.sticker_plan_label_frame, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_check_badge", R.string.sticker_plan_check_badge, R.drawable.sticker_plan_check_badge, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_priority_flag", R.string.sticker_plan_priority_flag, R.drawable.sticker_plan_priority_flag, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_alarm_clock", R.string.sticker_plan_alarm_clock, R.drawable.sticker_plan_alarm_clock, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_calendar_mini", R.string.sticker_plan_calendar_mini, R.drawable.sticker_plan_calendar_mini, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_pencil", R.string.sticker_plan_pencil, R.drawable.sticker_plan_pencil, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_trophy", R.string.sticker_plan_trophy, R.drawable.sticker_plan_trophy, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_water_bottle", R.string.sticker_plan_water_bottle, R.drawable.sticker_plan_water_bottle, packId = StickerPackId.PLANNER_WASHI),
        StickerAsset("plan_piggy_bank", R.string.sticker_plan_piggy_bank, R.drawable.sticker_plan_piggy_bank, packId = StickerPackId.PLANNER_WASHI),
        // Pack 4: Seasonal & Sakura Special (20 stickers)
        StickerAsset("season_sakura_branch", R.string.sticker_season_sakura_branch, R.drawable.sticker_season_sakura_branch, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_sakura_petal", R.string.sticker_season_sakura_petal, R.drawable.sticker_season_sakura_petal, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_dango", R.string.sticker_season_dango, R.drawable.sticker_season_dango, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_matcha", R.string.sticker_season_matcha, R.drawable.sticker_season_matcha, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_tulip", R.string.sticker_season_tulip, R.drawable.sticker_season_tulip, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_ice_cream", R.string.sticker_season_ice_cream, R.drawable.sticker_season_ice_cream, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_watermelon", R.string.sticker_season_watermelon, R.drawable.sticker_season_watermelon, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_seashell", R.string.sticker_season_seashell, R.drawable.sticker_season_seashell, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_sunflower", R.string.sticker_season_sunflower, R.drawable.sticker_season_sunflower, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_lemonade", R.string.sticker_season_lemonade, R.drawable.sticker_season_lemonade, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_maple_leaf", R.string.sticker_season_maple_leaf, R.drawable.sticker_season_maple_leaf, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_acorn", R.string.sticker_season_acorn, R.drawable.sticker_season_acorn, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_mushroom", R.string.sticker_season_mushroom, R.drawable.sticker_season_mushroom, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_pumpkin", R.string.sticker_season_pumpkin, R.drawable.sticker_season_pumpkin, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_sweater", R.string.sticker_season_sweater, R.drawable.sticker_season_sweater, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_snowflake", R.string.sticker_season_snowflake, R.drawable.sticker_season_snowflake, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_snowman", R.string.sticker_season_snowman, R.drawable.sticker_season_snowman, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_hot_cocoa", R.string.sticker_season_hot_cocoa, R.drawable.sticker_season_hot_cocoa, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_starlight", R.string.sticker_season_starlight, R.drawable.sticker_season_starlight, packId = StickerPackId.SEASONAL_SAKURA),
        StickerAsset("season_gift_box", R.string.sticker_season_gift_box, R.drawable.sticker_season_gift_box, packId = StickerPackId.SEASONAL_SAKURA),
        // Pack 5: Cafe & Fancy Cups (20 stickers)
        StickerAsset("cafe_porcelain_rose", R.string.sticker_cafe_porcelain_rose, R.drawable.sticker_cafe_porcelain_rose, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_turkish_coffee", R.string.sticker_cafe_turkish_coffee, R.drawable.sticker_cafe_turkish_coffee, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_tulip_tea", R.string.sticker_cafe_tulip_tea, R.drawable.sticker_cafe_tulip_tea, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_iced_latte", R.string.sticker_cafe_iced_latte, R.drawable.sticker_cafe_iced_latte, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_boba_milk", R.string.sticker_cafe_boba_milk, R.drawable.sticker_cafe_boba_milk, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_frappe_cream", R.string.sticker_cafe_frappe_cream, R.drawable.sticker_cafe_frappe_cream, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_strawberry_milk", R.string.sticker_cafe_strawberry_milk, R.drawable.sticker_cafe_strawberry_milk, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_iced_matcha", R.string.sticker_cafe_iced_matcha, R.drawable.sticker_cafe_iced_matcha, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_takeaway_cup", R.string.sticker_cafe_takeaway_cup, R.drawable.sticker_cafe_takeaway_cup, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_espresso_cup", R.string.sticker_cafe_espresso_cup, R.drawable.sticker_cafe_espresso_cup, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_cappuccino", R.string.sticker_cafe_cappuccino, R.drawable.sticker_cafe_cappuccino, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_vintage_floral", R.string.sticker_cafe_vintage_floral, R.drawable.sticker_cafe_vintage_floral, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_bear_glass", R.string.sticker_cafe_bear_glass, R.drawable.sticker_cafe_bear_glass, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_cat_mug", R.string.sticker_cafe_cat_mug, R.drawable.sticker_cafe_cat_mug, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_ribbed_amber", R.string.sticker_cafe_ribbed_amber, R.drawable.sticker_cafe_ribbed_amber, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_mojito_mint", R.string.sticker_cafe_mojito_mint, R.drawable.sticker_cafe_mojito_mint, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_french_press", R.string.sticker_cafe_french_press, R.drawable.sticker_cafe_french_press, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_chemex", R.string.sticker_cafe_chemex, R.drawable.sticker_cafe_chemex, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_milkshake", R.string.sticker_cafe_milkshake, R.drawable.sticker_cafe_milkshake, packId = StickerPackId.CAFE_CUPS),
        StickerAsset("cafe_mocha_glass", R.string.sticker_cafe_mocha_glass, R.drawable.sticker_cafe_mocha_glass, packId = StickerPackId.CAFE_CUPS),
        // Pack 6: Cookie Buddies (20 stickers)
        StickerAsset("cookie_dance", R.string.sticker_cookie_dance, R.drawable.sticker_cookie_dance, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_laugh", R.string.sticker_cookie_laugh, R.drawable.sticker_cookie_laugh, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_sad", R.string.sticker_cookie_sad, R.drawable.sticker_cookie_sad, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_angry", R.string.sticker_cookie_angry, R.drawable.sticker_cookie_angry, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_love", R.string.sticker_cookie_love, R.drawable.sticker_cookie_love, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_sleepy", R.string.sticker_cookie_sleepy, R.drawable.sticker_cookie_sleepy, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_wave", R.string.sticker_cookie_wave, R.drawable.sticker_cookie_wave, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_shocked", R.string.sticker_cookie_shocked, R.drawable.sticker_cookie_shocked, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_cool", R.string.sticker_cookie_cool, R.drawable.sticker_cookie_cool, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_party", R.string.sticker_cookie_party, R.drawable.sticker_cookie_party, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_shy", R.string.sticker_cookie_shy, R.drawable.sticker_cookie_shy, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_run", R.string.sticker_cookie_run, R.drawable.sticker_cookie_run, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_starry", R.string.sticker_cookie_starry, R.drawable.sticker_cookie_starry, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_tired", R.string.sticker_cookie_tired, R.drawable.sticker_cookie_tired, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_idea", R.string.sticker_cookie_idea, R.drawable.sticker_cookie_idea, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_music", R.string.sticker_cookie_music, R.drawable.sticker_cookie_music, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_reading", R.string.sticker_cookie_reading, R.drawable.sticker_cookie_reading, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_coffee", R.string.sticker_cookie_coffee, R.drawable.sticker_cookie_coffee, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_bitten", R.string.sticker_cookie_bitten, R.drawable.sticker_cookie_bitten, packId = StickerPackId.COOKIE_BUDDIES),
        StickerAsset("cookie_chocochip", R.string.sticker_cookie_chocochip, R.drawable.sticker_cookie_chocochip, packId = StickerPackId.COOKIE_BUDDIES),
        // Pack 7: Cake Faces (20 stickers)
        StickerAsset("cake_happy", R.string.sticker_cake_happy, R.drawable.sticker_cake_happy, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_laugh", R.string.sticker_cake_laugh, R.drawable.sticker_cake_laugh, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_cry", R.string.sticker_cake_cry, R.drawable.sticker_cake_cry, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_angry", R.string.sticker_cake_angry, R.drawable.sticker_cake_angry, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_love", R.string.sticker_cake_love, R.drawable.sticker_cake_love, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_shocked", R.string.sticker_cake_shocked, R.drawable.sticker_cake_shocked, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_sleepy", R.string.sticker_cake_sleepy, R.drawable.sticker_cake_sleepy, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_cool", R.string.sticker_cake_cool, R.drawable.sticker_cake_cool, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_shy", R.string.sticker_cake_shy, R.drawable.sticker_cake_shy, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_starry", R.string.sticker_cake_starry, R.drawable.sticker_cake_starry, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_birthday", R.string.sticker_cake_birthday, R.drawable.sticker_cake_birthday, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_dizzy", R.string.sticker_cake_dizzy, R.drawable.sticker_cake_dizzy, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_smug", R.string.sticker_cake_smug, R.drawable.sticker_cake_smug, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_wink", R.string.sticker_cake_wink, R.drawable.sticker_cake_wink, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_macaron_happy", R.string.sticker_cake_macaron_happy, R.drawable.sticker_cake_macaron_happy, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_donut_cool", R.string.sticker_cake_donut_cool, R.drawable.sticker_cake_donut_cool, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_pudding_shy", R.string.sticker_cake_pudding_shy, R.drawable.sticker_cake_pudding_shy, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_croissant_proud", R.string.sticker_cake_croissant_proud, R.drawable.sticker_cake_croissant_proud, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_waffle_love", R.string.sticker_cake_waffle_love, R.drawable.sticker_cake_waffle_love, packId = StickerPackId.CAKE_FACES),
        StickerAsset("cake_muffin_grumpy", R.string.sticker_cake_muffin_grumpy, R.drawable.sticker_cake_muffin_grumpy, packId = StickerPackId.CAKE_FACES),
    )

    // Backwards-compatibility map so stickers placed before v0.5 or restored from older backups still render.
    private val legacyIdAliases: Map<String, String> = mapOf(
        "black_cat" to "cat_sakura",
        "sakura" to "season_sakura_branch",
        "sparkles" to "season_starlight",
        "pastel_bow" to "mood_ribbon",
        "paw_print" to "cat_idea",
        "tea_cup" to "mood_tea_pot",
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
