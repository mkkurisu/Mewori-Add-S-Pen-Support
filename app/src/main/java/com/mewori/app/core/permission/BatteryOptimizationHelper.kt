package com.mewori.app.core.permission

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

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

    fun manufacturerGuidance(manufacturer: String = Build.MANUFACTURER): String {
        return when (manufacturer.lowercase()) {
            "xiaomi", "redmi", "poco" ->
                "Xiaomi / Redmi cihazlarda Ayarlar > Uygulamalar > Mewori > Pil tasarrufu bölümünden \"Kısıtlama yok\" ve \"Otomatik başlatma\" seçeneklerini açman önerilir."
            "samsung" ->
                "Samsung cihazlarda Ayarlar > Uygulamalar > Mewori > Pil ekranında \"Kısıtlanmamış\" seçeneğini seçmen alarmların zamanında çalmasını sağlar."
            "huawei", "honor" ->
                "Huawei / Honor cihazlarda Pil > Uygulama başlatma bölümünden Mewori için manuel yönetime geçip arka planda çalışmaya izin ver."
            "oppo", "realme", "oneplus" ->
                "Oppo / Realme / OnePlus cihazlarda Uygulama Yönetimi > Mewori > Pil kullanımı altından arka plan etkinliğine ve otomatik başlatmaya izin ver."
            else ->
                "Alarmların telefon uyku modundayken gecikmemesi için Pil Optimizasyonu ayarından Mewori için \"Kısıtlanmamış\" seçeneğini etkinleştir."
        }
    }
}
