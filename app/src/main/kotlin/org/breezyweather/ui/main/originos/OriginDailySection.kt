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

package org.breezyweather.ui.main.originos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getFormattedShortDayAndMonth
import org.breezyweather.common.extensions.getWeek
import org.breezyweather.domain.weather.model.isToday
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.TemperatureUnit
import kotlin.math.roundToInt

@Composable
fun OriginDailySection(
    location: Location,
    resourceProvider: ResourceProvider,
    temperatureUnit: TemperatureUnit,
    onDayClick: (dailyIndexInWeather: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val weather = location.weather ?: return
    val startingIndex = weather.todayIndex ?: 0
    val days = remember(weather.dailyForecast, startingIndex) {
        weather.dailyForecastStartingToday.take(15)
    }
    if (days.isEmpty()) return

    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.35f)
    val dateSlotWidth = (46f * fontScale).dp
    val iconSlotWidth = 24.dp
    val precipSlotWidth = (34f * fontScale).dp
    val tempSlotWidth = (34f * fontScale).dp
    var expanded by rememberSaveable { mutableStateOf(false) }
    val visibleDays = if (expanded || days.size <= 8) days else days.take(8)

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        visibleDays.forEachIndexed { offset, daily ->
            val isToday = daily.isToday(location)
            val dayLabel = when {
                isToday -> stringResource(R.string.daily_today)
                offset == 1 && days.firstOrNull()?.isToday(location) == true -> stringResource(R.string.daily_tomorrow)
                else -> daily.date.getWeek(location, context, full = true)
            }
            val dateLabel = daily.date.getFormattedShortDayAndMonth(location, context)
            val lowTemp = daily.night?.temperature?.temperature
            val highTemp = daily.day?.temperature?.temperature
            val precipProb = maxOf(
                daily.day?.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0,
                daily.night?.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDayClick(startingIndex + offset) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateLabel,
                        style = typography.bodyCompact.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.onGlassPrimary,
                        modifier = Modifier.width(dateSlotWidth),
                        maxLines = 1,
                        softWrap = false
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = dayLabel,
                        style = typography.bodyCompact.copy(
                            fontSize = 15.sp,
                            fontWeight = if (isToday) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (isToday) colors.onGlassPrimary else colors.onGlassMuted,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier.width(iconSlotWidth),
                        contentAlignment = Alignment.Center
                    ) {
                        OriginWeatherIcon(
                            provider = resourceProvider,
                            weatherCode = daily.day?.weatherCode ?: daily.night?.weatherCode,
                            isDaylight = true,
                            size = 24.dp
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Box(
                        modifier = Modifier.width(precipSlotWidth),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (precipProb >= 15) {
                            Text(
                                text = "$precipProb%",
                                style = typography.captionTabular.copy(
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.onGlassSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = lowTemp?.formatValue(context, temperatureUnit, UnitWidth.NARROW) ?: "--",
                    style = typography.bodyCompact.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.onGlassMuted,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(tempSlotWidth)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = highTemp?.formatValue(context, temperatureUnit, UnitWidth.NARROW) ?: "--",
                    style = typography.bodyCompact.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.onGlassPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(tempSlotWidth)
                )
            }
        }

        if (days.size > 8) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(min = 190.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color(0x20FFFFFF))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(if (expanded) R.string.origin_see_less else R.string.origin_see_more),
                    style = typography.bodyCompact.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                    color = colors.onGlassPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
