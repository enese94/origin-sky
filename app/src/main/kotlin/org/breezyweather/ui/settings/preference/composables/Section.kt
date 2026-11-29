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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.breezyweather.R
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginTheme

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    Box(
        modifier = modifier.padding(
            horizontal = if (isOriginAtmospheric) 20.dp else dimensionResource(R.dimen.normal_margin),
            vertical = 8.dp
        )
    ) {
        Text(
            text = title,
            fontWeight = if (isOriginAtmospheric) FontWeight.Medium else FontWeight.SemiBold,
            color = if (isOriginAtmospheric) OriginTheme.colors.onGlassMuted else MaterialTheme.colorScheme.primary,
            style = if (isOriginAtmospheric) {
                OriginTheme.typography.bodyCompact.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    letterSpacing = 0.5.sp
                )
            }
        )
    }
}

@Composable
fun SectionFooter() {
    HorizontalDivider(color = Color.Transparent)
}
