package com.mewori.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_pages")
data class DailyPageEntity(
    @PrimaryKey
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "template_id")
    val templateId: String = DEFAULT_TEMPLATE_ID,
    @ColumnInfo(name = "font_asset_name")
    val fontAssetName: String? = null,
    @ColumnInfo(name = "background_image_uri")
    val backgroundImageUri: String? = null,
    @ColumnInfo(name = "note_text")
    val noteText: String = "",
    @ColumnInfo(name = "mood")
    val mood: String? = null,
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    companion object {
        const val DEFAULT_TEMPLATE_ID = "cream_lined"
    }
}
