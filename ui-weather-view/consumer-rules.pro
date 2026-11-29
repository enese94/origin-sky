# UI-weather-view module consumer ProGuard rules
# These rules are packaged in the AAR and applied to consumers (app module)

# Keep weather view implementors
-keep class org.breezyweather.ui.theme.weatherView.** { *; }

# Keep Enum support
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
