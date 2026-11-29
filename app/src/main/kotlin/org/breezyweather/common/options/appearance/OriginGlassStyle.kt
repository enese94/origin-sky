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

package org.breezyweather.common.options.appearance

import android.content.Context
import androidx.annotation.StringRes
import org.breezyweather.R
import org.breezyweather.common.options.BaseEnum
import org.breezyweather.common.utils.UnitUtils

enum class OriginGlassStyle(
    override val id: String,
    @StringRes val nameId: Int,
    @StringRes val summaryId: Int,
) : BaseEnum {

    LIQUID_GLASS(
        id = "liquid_glass",
        nameId = R.string.settings_appearance_glass_style_liquid,
        summaryId = R.string.settings_appearance_glass_style_liquid_summary
    ),
    FROSTED_GLASS(
        id = "frosted_glass",
        nameId = R.string.settings_appearance_glass_style_frosted,
        summaryId = R.string.settings_appearance_glass_style_frosted_summary
    ),
    SIMPLE_BLUR(
        id = "simple_blur",
        nameId = R.string.settings_appearance_glass_style_simple,
        summaryId = R.string.settings_appearance_glass_style_simple_summary
    ),
    ;

    companion object {

        fun getInstance(
            value: String?,
        ): OriginGlassStyle = entries.firstOrNull {
            it.id == value
        } ?: LIQUID_GLASS
    }

    override val valueArrayId = R.array.origin_glass_style_values
    override val nameArrayId = R.array.origin_glass_styles

    override fun getName(context: Context): String = UnitUtils.getName(context, this)
}
