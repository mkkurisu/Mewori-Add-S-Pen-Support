package com.mewori.app.domain.model

enum class MediaType {
    PHOTO,
    VIDEO;

    companion object {
        fun fromRaw(raw: String): MediaType {
            return entries.firstOrNull { it.name == raw } ?: PHOTO
        }
    }
}

data class MediaAttachment(
    val id: Long = 0L,
    val epochDay: Long,
    val pageIndex: Int = 0,
    val type: MediaType,
    val filePath: String,
    val thumbnailPath: String? = null,
    val caption: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)
