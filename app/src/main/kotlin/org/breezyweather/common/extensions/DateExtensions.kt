/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.common.extensions

import android.annotation.SuppressLint
import android.content.Context
import android.icu.text.DateTimePatternGenerator
import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.icu.util.ULocale
import android.os.Build
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.annotation.RequiresApi
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.reference.Month
import org.breezyweather.BreezyWeather
import org.breezyweather.common.options.appearance.CalendarHelper
import org.breezyweather.common.utils.helpers.LogHelper
import org.chickenhook.restrictionbypass.RestrictionBypass
import java.lang.reflect.Method
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private const val MAX_PATTERN_CACHE_SIZE = 256
private const val MAX_FORMATTER_CACHE_SIZE = 32
private const val MAX_DATE_TIME_FORMATTER_CACHE_SIZE = 64

private val DEFAULT_LOCALE: Locale = Locale.Builder().setLanguage("en").setRegion("001").build()

private data class BestPatternCacheKey(
    val localeKey: String,
    val skeleton: String,
)

private data class DateFormatCacheKey(
    val pattern: String,
    val localeKey: String,
    val timeZoneId: String,
)

private data class DateTimeFormatterCacheKey(
    val pattern: String,
    val localeTag: String,
)

private val bestPatternCache = ConcurrentHashMap<BestPatternCacheKey, String>()
private val dateTimeFormatterCache = ConcurrentHashMap<DateTimeFormatterCacheKey, DateTimeFormatter>()

private val threadLocalDateFormats = object : ThreadLocal<LinkedHashMap<DateFormatCacheKey, SimpleDateFormat>>() {
    override fun initialValue(): LinkedHashMap<DateFormatCacheKey, SimpleDateFormat> {
        return object : LinkedHashMap<DateFormatCacheKey, SimpleDateFormat>(16, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<DateFormatCacheKey, SimpleDateFormat>?,
            ): Boolean = size > MAX_FORMATTER_CACHE_SIZE
        }
    }
}

private val threadLocalCalendar = object : ThreadLocal<Calendar>() {
    override fun initialValue(): Calendar = Calendar.getInstance()
}

@SuppressLint("PrivateApi")
private fun resolveRelativeTimeSpanStringMethod(): Method? = try {
    RestrictionBypass.getMethod(
        Class.forName("android.text.format.RelativeDateTimeFormatter"),
        "getRelativeTimeSpanString",
        Locale::class.java,
        java.util.TimeZone::class.java,
        Long::class.javaPrimitiveType,
        Long::class.javaPrimitiveType,
        Long::class.javaPrimitiveType,
        Int::class.javaPrimitiveType
    )
} catch (_: Exception) {
    null
}

private val relativeTimeSpanStringMethod: Method? by lazy(LazyThreadSafetyMode.PUBLICATION) {
    resolveRelativeTimeSpanStringMethod()
}

internal fun clearDateFormattingCachesForTest() {
    bestPatternCache.clear()
    dateTimeFormatterCache.clear()
    threadLocalDateFormats.get()?.clear()
}

internal fun getCachedBestPattern(locale: Locale, skeleton: String): String {
    val key = BestPatternCacheKey(locale.toLanguageTag(), skeleton)
    bestPatternCache[key]?.let { return it }
    val resolved = DateTimePatternGenerator.getInstance(locale).getBestPattern(skeleton)
    if (bestPatternCache.size >= MAX_PATTERN_CACHE_SIZE) {
        bestPatternCache.clear()
    }
    return bestPatternCache.putIfAbsent(key, resolved) ?: resolved
}

private fun getCachedBestPattern(uLocale: ULocale, skeleton: String): String {
    val key = BestPatternCacheKey("u:${uLocale.name}", skeleton)
    bestPatternCache[key]?.let { return it }
    val resolved = DateTimePatternGenerator.getInstance(uLocale).getBestPattern(skeleton)
    if (bestPatternCache.size >= MAX_PATTERN_CACHE_SIZE) {
        bestPatternCache.clear()
    }
    return bestPatternCache.putIfAbsent(key, resolved) ?: resolved
}

private fun getCachedSimpleDateFormat(
    pattern: String,
    locale: Locale,
    timeZoneId: String,
): SimpleDateFormat {
    val cache = threadLocalDateFormats.get()!!
    val key = DateFormatCacheKey(pattern, locale.toLanguageTag(), timeZoneId)
    return cache[key] ?: SimpleDateFormat(pattern, locale).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
    }.also { cache[key] = it }
}

private fun getCachedSimpleDateFormat(
    pattern: String,
    uLocale: ULocale,
    timeZoneId: String,
): SimpleDateFormat {
    val cache = threadLocalDateFormats.get()!!
    val key = DateFormatCacheKey(pattern, "u:${uLocale.name}", timeZoneId)
    return cache[key] ?: SimpleDateFormat(pattern, uLocale).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
    }.also { cache[key] = it }
}

@RequiresApi(Build.VERSION_CODES.O)
private fun getCachedDateTimeFormatter(pattern: String, locale: Locale): DateTimeFormatter {
    val key = DateTimeFormatterCacheKey(pattern, locale.toLanguageTag())
    dateTimeFormatterCache[key]?.let { return it }
    val formatter = DateTimeFormatter.ofPattern(pattern).withLocale(locale)
    if (dateTimeFormatterCache.size >= MAX_DATE_TIME_FORMATTER_CACHE_SIZE) {
        dateTimeFormatterCache.clear()
    }
    return dateTimeFormatterCache.putIfAbsent(key, formatter) ?: formatter
}

val Context.is12Hour: Boolean
    get() = !DateFormat.is24HourFormat(this)

@SuppressLint("PrivateApi")
fun Date.getRelativeTime(context: Context): String {
    val nowMillis = System.currentTimeMillis()
    try {
        // Reflection allows us to specify the locale
        // If we don't, we always have system locale instead of per-app language preference
        val method = relativeTimeSpanStringMethod
        if (method != null) {
            return method.invoke(
                null,
                context.currentLocale,
                java.util.TimeZone.getDefault(),
                time,
                nowMillis,
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            ) as String
        }
    } catch (_: Exception) {
        if (BreezyWeather.instance.debugMode) {
            LogHelper.log(msg = "Reflection of relative time failed")
        }
    }
    return DateUtils.getRelativeTimeSpanString(
        time,
        nowMillis,
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE
    ) as String
}

// Makes the code more readable by not having to do a null check condition
fun Long.toDate(): Date {
    return Date(this)
}

fun Date.getFormattedDate(
    pattern: String,
    location: Location? = null,
    context: Context? = null,
    withBestPattern: Boolean = false,
): String {
    val locale = context?.currentLocale ?: DEFAULT_LOCALE
    return getFormattedDate(pattern, location, locale, withBestPattern)
}

fun Date.getFormattedDate(
    pattern: String,
    location: Location? = null,
    locale: Locale,
    withBestPattern: Boolean = false,
): String {
    val resolvedPattern = if (withBestPattern) {
        getCachedBestPattern(locale, pattern)
    } else {
        pattern
    }
    val timeZoneId = location?.timeZone?.id ?: TimeZone.getDefault().id
    return getCachedSimpleDateFormat(resolvedPattern, locale, timeZoneId).format(this)
}

fun Date.getFormattedTime(
    location: Location? = null,
    context: Context?,
    twelveHour: Boolean,
): String {
    return if (twelveHour) {
        getFormattedDate("h:mm a", location, context, withBestPattern = true)
    } else {
        getFormattedDate("HH:mm", location, context)
    }
}

fun Date.getFormattedTime(
    location: Location? = null,
    locale: Locale,
    twelveHour: Boolean,
): String {
    return if (twelveHour) {
        getFormattedDate("h:mm a", location, locale = locale, withBestPattern = true)
    } else {
        getFormattedDate("HH:mm", location, locale = locale)
    }
}

@RequiresApi(Build.VERSION_CODES.O)
fun LocalTime.getFormattedTime(
    locale: Locale = DEFAULT_LOCALE,
    twelveHour: Boolean,
): String {
    val pattern = if (twelveHour) {
        getCachedBestPattern(locale, "h:mm a")
    } else {
        "HH:mm"
    }
    return format(getCachedDateTimeFormatter(pattern, locale))
}

fun Date.getFormattedShortDayAndMonth(
    location: Location,
    context: Context?,
): String {
    return getFormattedDate("MM-dd", location, context, withBestPattern = true)
}

fun Date.getFormattedDayOfTheMonth(
    location: Location,
    context: Context?,
): String {
    return getFormattedDate("dd", location, context, withBestPattern = true)
}

fun Date.getFormattedMediumDayAndMonth(
    location: Location,
    context: Context?,
): String {
    val locale = context?.currentLocale ?: DEFAULT_LOCALE
    return getFormattedDate("d MMM", location, locale, withBestPattern = true).capitalize(locale)
}

fun Date.getFormattedFullDayAndMonth(
    location: Location,
    context: Context?,
): String {
    val locale = context?.currentLocale ?: DEFAULT_LOCALE
    return getFormattedDate("d MMMM", location, locale, withBestPattern = true).capitalize(locale)
}

fun getShortWeekdayDayMonth(
    context: Context?,
): String {
    return getCachedBestPattern(
        context?.currentLocale ?: DEFAULT_LOCALE,
        "EEE d MMM"
    )
}

fun getLongWeekdayDayMonth(
    context: Context?,
): String {
    return getCachedBestPattern(
        context?.currentLocale ?: DEFAULT_LOCALE,
        "EEEE d MMMM"
    )
}

fun Date.getWeek(location: Location, context: Context?, full: Boolean = false): String {
    val locale = context?.currentLocale ?: DEFAULT_LOCALE
    return getFormattedDate(if (full) "EEEE" else "E", location, locale).capitalize(locale)
}

fun Date.getHour(location: Location, context: Context): String {
    val twelveHour = context.is12Hour
    return getFormattedDate(
        if (twelveHour) "h a" else "H:mm",
        location,
        context,
        withBestPattern = twelveHour
    )
}

fun Date.getHourIn24Format(location: Location): String {
    return getFormattedDate("H", location)
}

/**
 * See CalendarHelper.supportedCalendars for full list of supported calendars
 */
fun Date.getFormattedMediumDayAndMonthInAdditionalCalendar(
    location: Location? = null,
    context: Context,
): String? {
    val calendarId = CalendarHelper.getAlternateCalendarSetting(context)
    return if (calendarId != null) {
        val alternateCalendar = CalendarHelper.getCalendars(context).firstOrNull { it.id == calendarId }
        if (alternateCalendar != null) {
            val locale = context.currentLocale
            val uLocale = ULocale.Builder().apply {
                setLanguageTag(locale.toLanguageTag())
                setUnicodeLocaleKeyword(CalendarHelper.CALENDAR_EXTENSION_TYPE, calendarId)
                alternateCalendar.additionalParams?.forEach {
                    setUnicodeLocaleKeyword(it.key, it.value)
                }
            }.build()
            val resolvedPattern = if (!alternateCalendar.specificPattern.isNullOrEmpty()) {
                alternateCalendar.specificPattern
            } else {
                getCachedBestPattern(uLocale, "d MMM")
            }
            val timeZoneId = location?.timeZone?.id ?: TimeZone.getDefault().id
            getCachedSimpleDateFormat(resolvedPattern, uLocale, timeZoneId).format(this)
        } else {
            null
        }
    } else {
        null
    }
}

fun Date.toCalendar(location: Location): Calendar {
    return Calendar.getInstance().also {
        it.time = this
        it.timeZone = location.timeZone
    }
}

/**
 * Optimized function to get yyyy-MM-dd formatted date
 * Takes 0 ms on my device compared to 2-3 ms for getFormattedDate() (which uses SimpleDateFormat)
 * Saves about 1 second when looping through 24 hourly over a 16 day period
 */
fun Calendar.getIsoFormattedDate(): String {
    return "${this[Calendar.YEAR]}-${getMonth(twoDigits = true)}-${getDayOfMonth(twoDigits = true)}"
}

fun Calendar.getMonth(twoDigits: Boolean = false): String {
    val month = this[Calendar.MONTH] + 1
    return if (twoDigits && month < 10) "0$month" else month.toString()
}

fun Calendar.getDayOfMonth(twoDigits: Boolean = false): String {
    val day = this[Calendar.DAY_OF_MONTH]
    return if (twoDigits && day < 10) "0$day" else day.toString()
}

fun Date.getIsoFormattedDate(location: Location): String {
    val cal = threadLocalCalendar.get()!!
    cal.timeZone = location.timeZone
    cal.timeInMillis = time
    return cal.getIsoFormattedDate()
}

fun Date.getCalendarMonth(location: Location): Month {
    val cal = threadLocalCalendar.get()!!
    cal.timeZone = location.timeZone
    cal.timeInMillis = time
    return Month.fromCalendarMonth(cal[Calendar.MONTH])
}
