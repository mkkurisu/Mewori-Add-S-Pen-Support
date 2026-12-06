package com.mewori.app.domain.model

data class DiaryReference(
    val id: Long = 0L,
    val sourceEpochDay: Long,
    val targetEpochDay: Long,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)
