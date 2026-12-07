package com.mewori.app.core.navigation

import kotlinx.serialization.Serializable

@Serializable
data object CalendarRoute

@Serializable
data object DiaryRoute

@Serializable
data class DiaryEntryRoute(
    val epochDay: Long,
)

@Serializable
data class DailyPageRoute(
    val epochDay: Long,
)

@Serializable
data object UpcomingRoute

@Serializable
data object SearchRoute

@Serializable
data object MediaGalleryRoute

@Serializable
data object NotificationsRoute

@Serializable
data object SettingsRoute

@Serializable
data object SPenSettingsRoute
