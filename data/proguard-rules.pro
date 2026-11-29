# Data module ProGuard rules
# Applied when building this module with minifyEnabled

# Keep SQLDelight generated database classes
-keep class breezyweather.data.** { *; }

# Keep Repository interfaces for Hilt injection
-keep interface breezyweather.data.location.LocationRepository { *; }
-keep interface breezyweather.data.weather.WeatherRepository { *; }

# Keep mappers used via reflection/serialization
-keep class breezyweather.data.location.LocationMapper { *; }
-keep class breezyweather.data.weather.WeatherMapper { *; }

# Keep database entities and handlers
-keep class breezyweather.data.DatabaseHandler { *; }
-keep class breezyweather.data.DatabaseAdapter { *; }
-keep class breezyweather.data.AndroidDatabaseHandler { *; }
-keep class breezyweather.data.TransactionContext { *; }

# Keep serialization support
-keepattributes *Annotation*, EnclosingMethod, InnerClasses, Signature
-keep class kotlinx.serialization.** { *; }