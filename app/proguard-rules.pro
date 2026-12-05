-keepattributes Signature
-keepattributes *Annotation*

-keep class com.mewori.app.core.navigation.** { *; }
-keep class com.mewori.app.domain.model.DrawingStroke** { *; }
-keep class com.mewori.app.domain.model.StrokePoint** { *; }
-keep class com.mewori.app.feature.widget.MeworiWidgetProvider { *; }

-keep,includedescriptorclasses class com.mewori.app.**$$serializer { *; }
-keepclassmembers class com.mewori.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.mewori.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
