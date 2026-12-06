package com.mewori.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "diary_references",
    indices = [
        Index(value = ["source_epoch_day"]),
        Index(value = ["target_epoch_day"]),
    ],
)
data class DiaryReferenceEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "source_epoch_day")
    val sourceEpochDay: Long,
    @ColumnInfo(name = "target_epoch_day")
    val targetEpochDay: Long,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long = System.currentTimeMillis(),
)
