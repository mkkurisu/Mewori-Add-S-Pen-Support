-keepattributes Signature
-keepattributes *Annotation*

-keep class com.mewori.app.core.navigation.** { *; }
-keep class com.mewori.app.domain.model.** { *; }
-keep class com.mewori.app.data.local.db.entity.** { *; }
-keep class com.mewori.app.data.local.datastore.** { *; }
-keep class com.mewori.app.feature.widget.** { *; }
-keep class com.tempestian.mewori.widget.** { *; }
-keep class com.mewori.app.core.util.MeworiBackupManifest** { *; }

-keep,includedescriptorclasses class com.mewori.app.**$$serializer { *; }
-keepclassmembers class com.mewori.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.mewori.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
