package com.mewori.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mewori.app.feature.calendar.CalendarScreen
import com.mewori.app.feature.dailypage.DailyPageScreen
import com.mewori.app.feature.notifications.NotificationsScreen
import com.mewori.app.feature.settings.SettingsScreen

@Composable
fun MeworiNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = CalendarRoute,
        modifier = modifier,
    ) {
        composable<CalendarRoute> {
            CalendarScreen(
                onDayClick = { epochDay ->
                    navController.navigate(DailyPageRoute(epochDay = epochDay))
                },
                onNotificationsClick = {
                    navController.navigate(NotificationsRoute)
                },
                onSettingsClick = {
                    navController.navigate(SettingsRoute)
                },
            )
        }

        composable<DailyPageRoute> {
            DailyPageScreen(
                onBackClick = { navController.popBackStack() },
            )
        }

        composable<NotificationsRoute> {
            NotificationsScreen(
                onBackClick = { navController.popBackStack() },
                onOpenDayClick = { epochDay ->
                    navController.navigate(DailyPageRoute(epochDay = epochDay))
                },
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
            )
        }
    }
}
