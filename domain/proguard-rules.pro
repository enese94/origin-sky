# Domain module ProGuard rules
# Applied when building this module with minifyEnabled

# Keep all domain model classes (used with kotlinx.serialization)
-keep class breezyweather.domain.** { *; }

# Keep serialization support
-keepattributes *Annotation*, EnclosingMethod, InnerClasses, Signature
-keep class kotlinx.serialization.** { *; }

# Keep Parcelable support
-keep class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Keep Enum support
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}