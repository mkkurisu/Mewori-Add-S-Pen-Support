package com.mewori.app.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "voice_notes",
    indices = [Index(value = ["epoch_day"])],
)
data class VoiceNoteEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "page_index")
    val pageIndex: Int = 0,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "file_path")
    val filePath: String,
    @ColumnInfo(name = "duration_millis")
    val durationMillis: Long = 0L,
    @ColumnInfo(name = "created_at_millis")
    val createdAtMillis: Long = System.currentTimeMillis(),
)
