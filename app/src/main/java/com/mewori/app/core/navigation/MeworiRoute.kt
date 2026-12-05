package com.mewori.app.core.navigation

import kotlinx.serialization.Serializable

@Serializable
data object CalendarRoute

@Serializable
data class DailyPageRoute(
    val epochDay: Long,
)

@Serializable
data object UpcomingRoute

@Serializable
data object SearchRoute

@Serializable
data object NotificationsRoute

@Serializable
data object SettingsRoute
