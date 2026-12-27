# Keep kotlinx.serialization models, serializers, and Navigation3 NavKey routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class ir.porsa.app.domain.model.**$$serializer { *; }
-keepclassmembers class ir.porsa.app.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class ir.porsa.app.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class ir.porsa.app.*Route* { *; }
-keep,includedescriptorclasses class ir.porsa.app.*Route*$$serializer { *; }
-keepclassmembers class ir.porsa.app.*Route* {
    *** Companion;
}
