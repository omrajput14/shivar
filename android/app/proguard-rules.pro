# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptornames class com.shivar.krishimitra.data.model.**$$serializer { *; }
-keepclassmembers class com.shivar.krishimitra.data.model.** {
    *** Companion;
}
