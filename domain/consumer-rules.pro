# Domain module consumer ProGuard rules
# kotlinx.serialization ships its own official consumer rules.

# Keep Parcelable CREATOR for Location
-keepclassmembers class breezyweather.domain.location.model.Location {
    public static final ** CREATOR;
}
