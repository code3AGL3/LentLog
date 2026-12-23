# Keep Room entities & Kotlinx Serialization backup models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.lentlog.app.data.backup.**$$serializer { *; }
-keepclassmembers class com.lentlog.app.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.lentlog.app.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
