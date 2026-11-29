# Maps-utils module ProGuard rules
# Applied when building this module with minifyEnabled

# Keep all public API classes (Google Maps Android utilities)
-keep class com.google.maps.android.** { *; }

# Keep serialization support (if used)
-keepattributes *Annotation*, EnclosingMethod, InnerClasses, Signature
-keep class kotlinx.serialization.** { *; }

# Keep Enum support
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}