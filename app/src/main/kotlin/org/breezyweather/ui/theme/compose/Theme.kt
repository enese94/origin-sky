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

package org.breezyweather.ui.theme.compose

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.breezyweather.domain.settings.SettingsManager

private val OriginSpaceDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF06152B),
    primaryContainer = Color(0xFF1D3B6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF071B2E),
    secondaryContainer = Color(0xFF192B4A),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF38BDF8),
    background = Color(0xFF090F22),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0C1429),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF182542),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF080E1E),
    surfaceContainerLow = Color(0xFF101A32),
    surfaceContainer = Color(0xFF152240),
    surfaceContainerHigh = Color(0xFF1B2B4F),
    surfaceContainerHighest = Color(0xFF22345E),
    outline = Color(0xFF334155),
    outlineVariant = Color(0x28FFFFFF),
    error = Color(0xFFF87171),
    onError = Color(0xFF2B0B0E)
)

private val OriginSpaceLightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFF0EA5E9),
    background = Color(0xFFEEF4FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF2F6FC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2EBF6),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FBFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEAF1FA),
    surfaceContainerHighest = Color(0xFFDCE7F5),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0x3364748B),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val OriginSpaceTypography = Typography.copy(
    headlineMedium = Typography.headlineMedium.copy(
        fontWeight = FontWeight.Light,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = Typography.headlineSmall.copy(
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = Typography.titleMedium.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp
    ),
    bodyMedium = Typography.bodyMedium.copy(
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    )
)

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@Composable
fun BreezyWeatherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) OriginSpaceDarkColorScheme else OriginSpaceLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OriginSpaceTypography,
        content = content
    )
}

@Composable
fun themeRipple(
    bounded: Boolean = true,
) = ripple(
    color = MaterialTheme.colorScheme.primary,
    bounded = bounded
)
