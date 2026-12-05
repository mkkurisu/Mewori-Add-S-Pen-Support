package com.mewori.app.core.permission

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.mewori.app.R

object BatteryOptimizationHelper {

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun batteryOptimizationSettingsIntent(context: Context): Intent {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        return if (intent.resolveActivity(context.packageManager) != null) {
            intent
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    fun manufacturerGuidance(
        context: Context,
        manufacturer: String = Build.MANUFACTURER,
    ): String {
        val resId = when (manufacturer.lowercase()) {
            "xiaomi", "redmi", "poco" -> R.string.battery_guide_xiaomi
            "samsung" -> R.string.battery_guide_samsung
            "huawei", "honor" -> R.string.battery_guide_huawei
            "oppo", "realme", "oneplus" -> R.string.battery_guide_oppo
            else -> R.string.battery_guide_generic
        }
        return context.getString(resId)
    }
}
