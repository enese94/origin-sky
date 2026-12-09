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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.breezyweather.R
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginTheme

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    val originTypography = if (isOriginAtmospheric) OriginTheme.typography else null
    val m3Typography = if (!isOriginAtmospheric) MaterialTheme.typography else null
    val textStyle = remember(isOriginAtmospheric, originTypography, m3Typography) {
        if (originTypography != null) {
            originTypography.captionTabular.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.4.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            m3Typography!!.labelLarge.copy(
                fontSize = 12.sp,
                letterSpacing = 0.5.sp
            )
        }
    }
    Box(
        modifier = modifier.padding(
            start = if (isOriginAtmospheric) 8.dp else dimensionResource(R.dimen.normal_margin),
            end = if (isOriginAtmospheric) 8.dp else dimensionResource(R.dimen.normal_margin),
            top = if (isOriginAtmospheric) 4.dp else 8.dp,
            bottom = 8.dp
        )
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            color = if (isOriginAtmospheric) OriginTheme.colors.onGlassMuted else MaterialTheme.colorScheme.primary,
            style = textStyle
        )
    }
}

@Composable
fun SectionFooter() {
    if (!LocalIsOriginAtmosphericSurface.current) {
        HorizontalDivider(color = Color.Transparent)
    }
}
