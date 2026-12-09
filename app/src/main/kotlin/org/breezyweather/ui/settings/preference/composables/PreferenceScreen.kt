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

package org.breezyweather.ui.settings.preference.composables

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.breezyweather.ui.common.widgets.LocalOriginHeaderCollapseState
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade

@Composable
fun PreferenceScreen(
    modifier: Modifier = Modifier,
    paddingValues: PaddingValues = PaddingValues(0.dp),
    editorialTitle: String? = null,
    content: LazyListScope.() -> Unit,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    val collapseState = LocalOriginHeaderCollapseState.current
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val collapseSpanPx = remember(density) { with(density) { 52.dp.toPx() } }
    val resolvedEditorialTitle = editorialTitle?.takeIf { isOriginAtmospheric && it.isNotBlank() }
    val showEditorialTitle = resolvedEditorialTitle != null

    DisposableEffect(collapseState, showEditorialTitle) {
        collapseState?.hasEditorialTitle = showEditorialTitle
        onDispose {
            collapseState?.hasEditorialTitle = false
            collapseState?.progress = 0f
        }
    }

    LaunchedEffect(listState, collapseState, collapseSpanPx) {
        if (collapseState == null) return@LaunchedEffect
        snapshotFlow {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / collapseSpanPx).coerceIn(0f, 1f)
            }
        }.collect { progress ->
            collapseState.progress = progress
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isOriginAtmospheric) {
                    Modifier.originBottomGestureEdgeFade(scrollableState = listState)
                } else {
                    Modifier
                }
            ),
        contentPadding = paddingValues,
    ) {
        if (resolvedEditorialTitle != null) {
            item(
                key = "origin_editorial_title",
                contentType = "origin_editorial_title"
            ) {
                val colors = OriginTheme.colors
                val typography = OriginTheme.typography
                Text(
                    text = resolvedEditorialTitle,
                    style = typography.cityTitle,
                    color = colors.onGlassPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 14.dp)
                        .graphicsLayer {
                            val p = collapseState?.progress ?: 0f
                            alpha = (1f - p * 1.55f).coerceIn(0f, 1f)
                            translationY = -p * 10f
                        }
                )
            }
        }
        content()
    }
}
