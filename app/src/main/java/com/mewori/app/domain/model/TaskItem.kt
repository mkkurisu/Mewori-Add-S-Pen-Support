package com.mewori.app.domain.model

data class TaskItem(
    val id: Long = 0L,
    val epochDay: Long,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val alarmEnabled: Boolean = false,
    val alarmHour: Int? = null,
    val alarmMinute: Int? = null,
    val soundUri: String? = null,
    val soundTitle: String? = null,
    val sortOrder: Int = 0,
    val colorArgb: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val formattedAlarmTime: String?
        get() = if (alarmEnabled && alarmHour != null && alarmMinute != null) {
            "%02d:%02d".format(alarmHour, alarmMinute)
        } else {
            null
        }
}
