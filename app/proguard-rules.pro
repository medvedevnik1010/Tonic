# Keep kotlinx.serialization generated serializers used by type-safe navigation routes.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer {
    *** serializer(...);
}
-keepclasseswithmembers class com.tonic.app.** {
    @kotlinx.serialization.Serializable <fields>;
}
