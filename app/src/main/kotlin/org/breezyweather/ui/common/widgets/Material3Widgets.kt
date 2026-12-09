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

package org.breezyweather.ui.common.widgets

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import org.breezyweather.R
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.theme.originos.LocalOriginBackdrop
import org.breezyweather.ui.theme.originos.LocalOriginOverlayBackdrop
import org.breezyweather.ui.theme.originos.components.OriginSettingsGroupCard
import kotlin.math.ln

@Stable
class OriginHeaderCollapseState {
    var progress by mutableFloatStateOf(0f)
    var hasEditorialTitle by mutableStateOf(false)
}

@SuppressLint("ComposeCompositionLocalUsage")
val LocalOriginHeaderCollapseState = compositionLocalOf<OriginHeaderCollapseState?> { null }

// helper.

@Composable
fun getWidgetSurfaceColor(
    elevation: Dp,
    surface: Color = MaterialTheme.colorScheme.surface,
): Color {
    if (elevation == 0.dp) {
        return surface
    }

    return MaterialTheme
        .colorScheme
        .surfaceTint
        .copy(alpha = ((4.5f * ln(elevation.value + 1)) + 2f) / 100f)
        .compositeOver(surface)
}

@Composable
fun generateCollapsedScrollBehavior(): TopAppBarScrollBehavior {
    // OriginGlassTopHeaderBar is a pinned glass header (never collapses vertically).
    // Using pinnedScrollBehavior() prevents an unattached exitUntilCollapsedScrollBehavior
    // (whose default heightOffsetLimit is -Float.MAX_VALUE) from swallowing all upward scrolls.
    return TopAppBarDefaults.pinnedScrollBehavior()
}

// scaffold.
@Composable
fun Material3Scaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    contentWindowInsets: WindowInsets = WindowInsets.safeDrawing,
    content: @Composable (PaddingValues) -> Unit,
) {
    val isOriginAtmospheric = org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface.current
    val isDark = isSystemInDarkTheme()
    val originColors = org.breezyweather.ui.theme.originos.OriginTheme.colors
    val backdrop = remember(isOriginAtmospheric, isDark, originColors) {
        if (isOriginAtmospheric) {
            originColors.skyBackdropBrush
        } else if (isDark) {
            Brush.verticalGradient(
                colors = listOf(Color(0xFF0E1B3B), Color(0xFF0A1228), Color(0xFF090F22))
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color(0xFFDCEAFB), Color(0xFFECF3FC), Color(0xFFF3F7FD))
            )
        }
    }
    val effectiveContentColor = if (isOriginAtmospheric) {
        originColors.onGlassPrimary
    } else {
        contentColor
    }
    Box(modifier = Modifier.fillMaxSize()) {
        // Static atmospheric gradient backdrop with cached radial light-pocket brushes.
        // Intentionally omits layerBackdrop recording: secondary screens render a static
        // smooth gradient, so skipping per-card RenderEffect Gaussian blur passes eliminates
        // 10-15+ offscreen GPU blur passes per scroll frame with identical visual appearance.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val drawCelestial = isOriginAtmospheric || isDark
                    val topRightCenter = Offset(size.width * 0.85f, size.height * 0.14f)
                    val topRightRadius = size.width * 0.72f
                    val midLeftCenter = Offset(size.width * 0.16f, size.height * 0.56f)
                    val midLeftRadius = size.width * 0.68f
                    val bottomRightCenter = Offset(size.width * 0.78f, size.height * 0.88f)
                    val bottomRightRadius = size.width * 0.75f

                    val topRightBrush = if (drawCelestial) {
                        Brush.radialGradient(
                            colors = listOf(
                                originColors.accentPrimary.copy(alpha = 0.24f),
                                originColors.accentPrimary.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = topRightCenter,
                            radius = topRightRadius
                        )
                    } else null
                    val midLeftBrush = if (drawCelestial) {
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0x2838BDF8),
                                Color(0x0D0EA5E9),
                                Color.Transparent
                            ),
                            center = midLeftCenter,
                            radius = midLeftRadius
                        )
                    } else null
                    val bottomRightBrush = if (drawCelestial) {
                        Brush.radialGradient(
                            colors = listOf(
                                originColors.skyHorizonGlow.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = bottomRightCenter,
                            radius = bottomRightRadius
                        )
                    } else null

                    onDrawBehind {
                        drawRect(backdrop)
                        if (topRightBrush != null && midLeftBrush != null && bottomRightBrush != null) {
                            drawCircle(brush = topRightBrush, center = topRightCenter, radius = topRightRadius)
                            drawCircle(brush = midLeftBrush, center = midLeftCenter, radius = midLeftRadius)
                            drawCircle(brush = bottomRightBrush, center = bottomRightCenter, radius = bottomRightRadius)
                        }
                    }
                }
        )

        val headerCollapseState = remember { OriginHeaderCollapseState() }
        CompositionLocalProvider(
            LocalOriginBackdrop provides null,
            LocalOriginOverlayBackdrop provides null,
            LocalOriginHeaderCollapseState provides headerCollapseState
        ) {
            Scaffold(
                modifier = modifier,
                topBar = topBar,
                bottomBar = bottomBar,
                snackbarHost = snackbarHost,
                floatingActionButton = floatingActionButton,
                floatingActionButtonPosition = floatingActionButtonPosition,
                containerColor = Color.Transparent,
                contentColor = effectiveContentColor,
                contentWindowInsets = contentWindowInsets,
                content = content
            )
        }
    }
}

// Search bar (derived from androix.compose.material3:material3:1.1.0)
@Composable
fun Material3SearchBarInputField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    active: Boolean,
    onActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    colors: TextFieldColors = SearchBarDefaults.inputFieldColors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val focusRequester = remember { FocusRequester() }

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .height(SearchBarDefaults.InputFieldHeight)
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onFocusChanged { if (it.isFocused) onActiveChange(true) }
            .semantics {
                onClick {
                    focusRequester.requestFocus()
                    true
                }
            },
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
        interactionSource = interactionSource,
        decorationBox = @Composable { innerTextField ->
            TextFieldDefaults.DecorationBox(
                value = query,
                innerTextField = innerTextField,
                enabled = enabled,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                placeholder = placeholder,
                leadingIcon = leadingIcon?.let { leading ->
                    {
                        Box(Modifier.offset(x = 4.dp)) { leading() }
                    }
                },
                trailingIcon = trailingIcon?.let { trailing ->
                    {
                        Box(Modifier.offset(x = (-4).dp)) { trailing() }
                    }
                },
                shape = SearchBarDefaults.inputFieldShape,
                colors = colors,
                contentPadding = TextFieldDefaults.contentPaddingWithoutLabel(),
                container = {}
            )
        }
    )
}

// list items.
val defaultCardListItemElevation = 2.dp

fun getCardListItemMarginDp(context: Context) = context
    .resources
    .getDimension(R.dimen.small_margin)

private val ExpressiveCardShapeSingle = RoundedCornerShape(24.dp)
private val ExpressiveCardShapeFirst = RoundedCornerShape(
    topStart = 24.dp,
    topEnd = 24.dp,
    bottomStart = 6.dp,
    bottomEnd = 6.dp
)
private val ExpressiveCardShapeMiddle = RoundedCornerShape(6.dp)
private val ExpressiveCardShapeLast = RoundedCornerShape(
    topStart = 6.dp,
    topEnd = 6.dp,
    bottomStart = 24.dp,
    bottomEnd = 24.dp
)

@Composable
fun Material3ExpressiveCardListItem(
    modifier: Modifier = Modifier,
    elevation: Dp = defaultCardListItemElevation,
    surface: Color = MaterialTheme.colorScheme.surface,
    onSurface: Color = MaterialTheme.colorScheme.onSurface,
    isFirst: Boolean = true,
    isLast: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = when {
        isFirst && isLast -> ExpressiveCardShapeSingle
        isFirst -> ExpressiveCardShapeFirst
        isLast -> ExpressiveCardShapeLast
        else -> ExpressiveCardShapeMiddle
    }

    val isOriginAtmospheric = org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface.current
    if (isOriginAtmospheric) {
        val defaultSurface = MaterialTheme.colorScheme.surface
        OriginSettingsGroupCard(
            modifier = modifier,
            shape = shape,
            tintOverride = surface.takeIf { it != defaultSurface },
            content = content
        )
    } else {
        val glassFill = if (isSystemInDarkTheme()) {
            Color(0x9916233F)
        } else {
            Color(0xE8FFFFFF)
        }
        Column(
            modifier = modifier
                .clip(shape)
                .background(glassFill, shape),
            content = content
        )
    }
}
