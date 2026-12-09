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

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breezyweather.domain.location.model.Location
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.breezyweather.R
import org.breezyweather.common.utils.helpers.SnackbarHelper
import org.breezyweather.ui.theme.originos.DisableSheetNavigationBarContrast
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.ui.theme.originos.originGlassSurface
import org.breezyweather.ui.theme.resource.providers.ResourceProvider

private val ShareSheetTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val ShareSheetHandleShape = RoundedCornerShape(999.dp)
private val ShareSheetPillShape = RoundedCornerShape(percent = 50)
private val ShareSheetPreviewShape = RoundedCornerShape(24.dp)
private val ShareSheetButtonShape = RoundedCornerShape(20.dp)

@Composable
fun OriginShareWeatherSheet(
    location: Location,
    resourceProvider: ResourceProvider,
    onShareTextFallback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var selectedStyle by remember { mutableStateOf(OriginShareCardStyle.ATMOSPHERIC) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(location, selectedStyle) {
        previewBitmap = withContext(Dispatchers.Default) {
            ShareCardBitmapRenderer.render(context, location, resourceProvider, selectedStyle)
        }
    }

    val sheetBottom = if (colors.isLightSky) {
        lerp(colors.skyMid, Color(0xFF0F1E36), 0.34f)
    } else {
        colors.skyBottom
    }
    val sheetBgBrush = remember(colors.skyTop, sheetBottom) {
        Brush.verticalGradient(colors = listOf(colors.skyTop, sheetBottom))
    }
    val previewImageBitmap = remember(previewBitmap) {
        previewBitmap?.asImageBitmap()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBottom,
        scrimColor = Color(0xA60F172A),
        contentColor = colors.onGlassPrimary,
        contentWindowInsets = { WindowInsets(0) },
        shape = ShareSheetTopShape,
        dragHandle = null
    ) {
        DisableSheetNavigationBarContrast()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val scrollState = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetBgBrush)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .originBottomGestureEdgeFade(fadeHeight = navBottom, scrollableState = scrollState)
                    .verticalScroll(scrollState)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 6.dp)
                        .size(width = 34.dp, height = 4.dp)
                        .clip(ShareSheetHandleShape)
                        .background(Color(0x45FFFFFF))
                )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.origin_share_sheet_title),
                    style = typography.cityTitle.copy(fontSize = 20.sp, lineHeight = 24.sp),
                    color = colors.onGlassPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = colors.onGlassPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Style Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OriginShareCardStyle.entries.forEach { style ->
                    val selected = style == selectedStyle
                    val label = when (style) {
                        OriginShareCardStyle.ATMOSPHERIC -> stringResource(R.string.origin_share_style_atmospheric)
                        OriginShareCardStyle.CRYSTAL_GLASS -> stringResource(R.string.origin_share_style_glass)
                        OriginShareCardStyle.MIDNIGHT -> stringResource(R.string.origin_share_style_editorial)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .originGlassSurface(
                                shape = ShareSheetPillShape,
                                role = OriginGlassSurfaceRole.PILL,
                                tintOverride = if (selected) colors.accentPrimary.copy(alpha = 0.28f) else null
                            )
                            .clickable { selectedStyle = style }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = typography.captionTabular.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = colors.onGlassPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            previewImageBitmap?.let { imageBitmap ->
                Image(
                    bitmap = imageBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(3f / 4f)
                        .clip(ShareSheetPreviewShape)
                        .border(0.8.dp, colors.glassBorderBrush, ShareSheetPreviewShape)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(ShareSheetButtonShape)
                        .background(colors.glassSurfaceElevated)
                        .border(0.8.dp, colors.glassBorderBrush, ShareSheetButtonShape)
                        .clickable {
                            onDismiss()
                            onShareTextFallback()
                        }
                        .padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TextFields,
                        contentDescription = null,
                        tint = colors.onGlassPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.origin_share_text_button),
                        style = typography.bodyCompact.copy(fontWeight = FontWeight.Medium),
                        color = colors.onGlassPrimary
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1.25f)
                        .clip(ShareSheetButtonShape)
                        .background(colors.accentPrimary)
                        .clickable {
                            val bmp = previewBitmap ?: return@clickable
                            scope.launch {
                                val uri = withContext(Dispatchers.IO) {
                                    ShareCardBitmapRenderer.writeToShareUri(context, bmp)
                                }
                                if (uri != null) {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            shareIntent,
                                            context.getString(R.string.origin_share_sheet_title)
                                        )
                                    )
                                    onDismiss()
                                } else {
                                    SnackbarHelper.showSnackbar(
                                        context.getString(R.string.origin_share_error)
                                    )
                                }
                            }
                        }
                        .padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.origin_share_image_button),
                        style = typography.bodyCompact.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF0F172A)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
        }
    }
}
