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

package org.breezyweather.ui.details.components

import android.content.Context
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.breezyweather.R
import org.breezyweather.common.extensions.pxToDp
import org.breezyweather.common.extensions.spToPx
import org.breezyweather.common.extensions.toBitmap
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.resource.ResourceHelper
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import breezyweather.domain.weather.reference.WeatherCode
import kotlin.math.roundToInt

internal class ChartAnimationTracker(
    var hasAnimated: Boolean = false,
)

@Composable
internal fun rememberChartAnimationTracker(): ChartAnimationTracker = remember { ChartAnimationTracker() }

@Composable
internal fun consumeChartAnimateIn(tracker: ChartAnimationTracker): Boolean {
    val shouldAnimate = remember(tracker) { !tracker.hasAnimated }
    DisposableEffect(tracker) {
        onDispose { tracker.hasAnimated = true }
    }
    return shouldAnimate
}

internal object DetailsChartIconCache {
    private val weatherIconCache = LruCache<String, ImageBitmap>(64)
    private val drawableIconCache = LruCache<String, ImageBitmap>(32)

    fun getWeatherIcon(
        provider: ResourceProvider,
        providerKey: String?,
        code: WeatherCode,
        isDaylight: Boolean,
        sizePx: Int,
    ): ImageBitmap {
        val cacheKey = "${providerKey ?: "default"}_${code.name}_${isDaylight}_$sizePx"
        return weatherIconCache.get(cacheKey) ?: run {
            val bmp = ResourceHelper.getWeatherIcon(provider, code, isDaylight)
                .toBitmap(sizePx, sizePx)
                .asImageBitmap()
            weatherIconCache.put(cacheKey, bmp)
            bmp
        }
    }

    fun getUntintedDrawableIcon(
        context: Context,
        @DrawableRes resId: Int,
        sizePx: Int,
    ): ImageBitmap? {
        val cacheKey = "${resId}_$sizePx"
        drawableIconCache.get(cacheKey)?.let { return it }
        val drawable = AppCompatResources.getDrawable(context, resId) ?: return null
        drawable.mutate()
        drawable.setTintList(null)
        val bmp = drawable.toBitmap(sizePx, sizePx).asImageBitmap()
        drawableIconCache.put(cacheKey, bmp)
        return bmp
    }
}

@Composable
fun DetailsItem(
    headlineText: String,
    supportingText: String?,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    withHelp: Boolean = false,
) {
    val context = LocalContext.current
    val isOrigin = LocalIsOriginAtmosphericSurface.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(if (isOrigin) 10.dp else dimensionResource(R.dimen.small_margin)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        if (icon != null) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(
                    if (isOrigin) OriginTheme.colors.onGlassSecondary else MaterialTheme.colorScheme.onSurface
                ),
                modifier = if (isOrigin) Modifier.size(18.dp) else Modifier
            )
        }
        Column {
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headlineText,
                    color = if (isOrigin) OriginTheme.colors.onGlassPrimary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isOrigin) FontWeight.Medium else FontWeight.Bold
                )
                if (withHelp) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        // TooltipBox already takes care of adding the info that there is a tooltip
                        contentDescription = null,
                        tint = if (isOrigin) OriginTheme.colors.onGlassMuted else Color.Unspecified,
                        modifier = Modifier
                            .size(
                                if (isOrigin) {
                                    14.dp
                                } else {
                                    context.pxToDp(
                                        context.spToPx(
                                            MaterialTheme.typography.bodyLarge.fontSize.value.roundToInt()
                                        ).roundToInt()
                                    ).dp
                                }
                            )
                    )
                }
            }
            supportingText?.let {
                Text(
                    text = it,
                    style = if (isOrigin) MaterialTheme.typography.bodyMedium else LocalTextStyle.current,
                    color = if (isOrigin) OriginTheme.colors.onGlassSecondary else Color.Unspecified
                )
            }
        }
    }
}

@Composable
fun UnavailableChart(
    size: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = dimensionResource(R.dimen.small_margin))
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .clearAndSetSemantics {} // Chart is not read by screen readers, so just ignore the info message
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_about),
                contentDescription = null
            )
            Text(
                text = if (size == 0) {
                    stringResource(R.string.chart_no_hourly_data)
                } else {
                    stringResource(R.string.chart_not_enough_hourly_data)
                },
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun DaytimeLabel(
    modifier: Modifier = Modifier,
) {
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    TextFixedHeight(
        text = stringResource(R.string.daytime),
        style = MaterialTheme.typography.labelMedium,
        color = if (isOrigin) OriginTheme.colors.onGlassMuted else Color.Unspecified,
        modifier = modifier
    )
}

@Composable
fun NighttimeLabelWithInfo(
    modifier: Modifier = Modifier,
) {
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    val tooltipState = rememberTooltipState(isPersistent = true)
    val coroutineScope = rememberCoroutineScope()

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip { Text(stringResource(R.string.nighttime_details)) }
        },
        state = tooltipState
    ) {
        Row(
            modifier = modifier
                .clickable {
                    coroutineScope.launch {
                        tooltipState.show()
                    }
                }
                .height(
                    with(LocalDensity.current) {
                        MaterialTheme.typography.labelMedium.lineHeight.toDp()
                    }
                ),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.nighttime),
                style = MaterialTheme.typography.labelMedium,
                color = if (isOrigin) OriginTheme.colors.onGlassMuted else Color.Unspecified,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = null, // TooltipBox already takes care of adding the info that there is a tooltip
                tint = if (isOrigin) OriginTheme.colors.onGlassMuted else Color.Unspecified,
                modifier = if (isOrigin) Modifier.size(13.dp) else Modifier.fillMaxHeight()
            )
        }
    }
}

@Composable
fun DetailsSectionHeader(
    sectionName: AnnotatedString,
    subtitle: AnnotatedString? = null,
    modifier: Modifier = Modifier,
) {
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    DetailsSectionHeader(
        section = {
            Text(
                text = sectionName,
                style = MaterialTheme.typography.titleLarge,
                color = if (isOrigin) OriginTheme.colors.onGlassPrimary else Color.Unspecified,
                modifier = Modifier
                    .padding(
                        bottom = if (subtitle == null) dimensionResource(R.dimen.small_margin) else 2.dp
                    )
            )
        },
        subtitle = subtitle?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOrigin) OriginTheme.colors.onGlassMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(
                            bottom = dimensionResource(R.dimen.small_margin)
                        )
                )
            }
        },
        modifier = modifier
    )
}

@Composable
fun DetailsSectionHeader(
    sectionName: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    DetailsSectionHeader(
        section = {
            Text(
                text = sectionName,
                style = MaterialTheme.typography.titleLarge,
                color = if (isOrigin) OriginTheme.colors.onGlassPrimary else Color.Unspecified,
                modifier = Modifier
                    .padding(
                        bottom = if (subtitle == null) dimensionResource(R.dimen.small_margin) else 2.dp
                    )
            )
        },
        subtitle = subtitle?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOrigin) OriginTheme.colors.onGlassMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(
                            bottom = dimensionResource(R.dimen.small_margin)
                        )
                )
            }
        },
        modifier = modifier
    )
}

@Composable
internal fun DetailsSectionHeader(
    section: @Composable () -> Unit,
    subtitle: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    Column(
        modifier = modifier
            .padding(start = if (isOrigin) 4.dp else dimensionResource(R.dimen.normal_margin))
    ) {
        section()
        subtitle?.invoke()
    }
}

@Composable
fun DetailsSectionDivider(
    modifier: Modifier = Modifier,
) {
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    HorizontalDivider(
        thickness = if (isOrigin) 0.5.dp else 1.dp,
        color = if (isOrigin) OriginTheme.colors.glassDivider else MaterialTheme.colorScheme.outlineVariant,
        modifier = modifier
            .padding(vertical = if (isOrigin) 12.dp else dimensionResource(R.dimen.normal_margin))
    )
}

@Composable
fun DetailsCardText(
    text1: String,
    text2: String? = null,
    modifier: Modifier = Modifier,
) {
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    Material3ExpressiveCardListItem(
        isFirst = true,
        isLast = true,
        modifier = modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isOrigin) 18.dp else dimensionResource(R.dimen.normal_margin),
                vertical = if (isOrigin) 14.dp else dimensionResource(R.dimen.small_margin)
            ),
            verticalArrangement = Arrangement.spacedBy(if (isOrigin) 10.dp else dimensionResource(R.dimen.normal_margin))
        ) {
            Text(
                text = text1,
                style = if (isOrigin) MaterialTheme.typography.bodyMedium else LocalTextStyle.current,
                color = if (isOrigin) OriginTheme.colors.onGlassSecondary else Color.Unspecified
            )
            text2?.let {
                Text(
                    text = it,
                    style = if (isOrigin) MaterialTheme.typography.bodyMedium else LocalTextStyle.current,
                    color = if (isOrigin) OriginTheme.colors.onGlassSecondary else Color.Unspecified
                )
            }
        }
    }
}

@Composable
fun TextFixedHeight(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    autoSize: TextAutoSize? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = 1,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(
        text,
        modifier
            .height(
                with(LocalDensity.current) {
                    style.lineHeight.times(maxLines).toDp()
                }
            )
            .wrapContentHeight(align = Alignment.CenterVertically),
        color,
        autoSize,
        fontSize,
        fontStyle,
        fontWeight,
        fontFamily,
        letterSpacing,
        textDecoration,
        textAlign,
        lineHeight,
        overflow,
        softWrap,
        maxLines,
        minLines,
        onTextLayout,
        style
    )
}

@Composable
fun TextFixedHeight(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    autoSize: TextAutoSize? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = 1,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = mapOf(),
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    Text(
        text,
        modifier
            .height(
                with(LocalDensity.current) {
                    style.lineHeight.times(maxLines).toDp()
                }
            )
            .wrapContentHeight(align = Alignment.CenterVertically),
        color,
        autoSize,
        fontSize,
        fontStyle,
        fontWeight,
        fontFamily,
        letterSpacing,
        textDecoration,
        textAlign,
        lineHeight,
        overflow,
        softWrap,
        maxLines,
        minLines,
        inlineContent,
        onTextLayout,
        style
    )
}

/**
 * Add an inset of top + bottom padding + fab menu size
 * Currently top + bottom padding is applied twice due to an upstream bug, but we only apply the top padding once on
 *  our side (hence the * 3 multiplier)
 */
fun LazyListScope.bottomDetailsInset(modifier: Modifier = Modifier) {
    item(key = "bottom_inset", contentType = "bottom_inset") {
        Spacer(modifier = modifier.height(16.dp))
    }
}
