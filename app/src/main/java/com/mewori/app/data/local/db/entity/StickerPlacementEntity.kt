package com.mewori.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sticker_placements",
    indices = [Index(value = ["epoch_day"])],
)
data class StickerPlacementEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "page_index")
    val pageIndex: Int = 0,
    @ColumnInfo(name = "surface_type")
    val surfaceType: String = "DAILY_PAGE",
    @ColumnInfo(name = "sticker_id")
    val stickerId: String,
    @ColumnInfo(name = "normalized_x")
    val normalizedX: Float = 0.5f,
    @ColumnInfo(name = "normalized_y")
    val normalizedY: Float = 0.5f,
    @ColumnInfo(name = "scale")
    val scale: Float = 1.0f,
    @ColumnInfo(name = "rotation_degrees")
    val rotationDegrees: Float = 0f,
    @ColumnInfo(name = "flip_x")
    val flipX: Boolean = false,
)
