-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class dev.vane.launcher.model.** {
    *** Companion;
}
-keepclasseswithmembers class dev.vane.launcher.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
