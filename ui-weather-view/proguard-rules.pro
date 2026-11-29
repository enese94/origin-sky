# UI-weather-view module ProGuard rules
# Applied when building this module with minifyEnabled

# Keep weather view implementors
-keep class org.breezyweather.ui.theme.weatherView.** { *; }

# Keep Enum support
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
