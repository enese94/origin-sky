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

package org.breezyweather.ui.search

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModelProvider
import breezyweather.domain.location.model.Location
import dagger.hilt.android.AndroidEntryPoint
import org.breezyweather.BreezyWeather
import org.breezyweather.BuildConfig
import org.breezyweather.R
import org.breezyweather.common.activities.BreezyActivity
import org.breezyweather.common.extensions.inputMethodManager
import org.breezyweather.common.extensions.setSystemBarStyle
import org.breezyweather.common.source.ConfigurableSource
import org.breezyweather.common.source.NonFreeNetSource
import org.breezyweather.common.source.RemovedSource
import org.breezyweather.common.source.getName
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.sources.SourceManager
import org.breezyweather.ui.common.composables.AlertDialogLink
import org.breezyweather.ui.common.composables.AlertDialogNoPadding
import org.breezyweather.ui.common.composables.SecondarySourcesPreference
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.Material3SearchBarInputField
import org.breezyweather.ui.settings.preference.LargeSeparatorItem
import org.breezyweather.ui.settings.preference.composables.RadioButton
import org.breezyweather.ui.theme.compose.BreezyWeatherTheme
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import javax.inject.Inject

@AndroidEntryPoint
class SearchActivity : BreezyActivity() {
    private lateinit var viewModel: SearchViewModel

    @Inject
    lateinit var sourceManager: SourceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        initModel()
        setContent {
            BreezyWeatherTheme {
                ContentView()
            }
        }

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    @Composable
    private fun ContentView() {
        val context = LocalContext.current
        val activity = LocalActivity.current
        val isDark = isSystemInDarkTheme()
        LaunchedEffect(activity, isDark) {
            activity?.window?.setSystemBarStyle(!isDark)
        }
        val dialogLinkOpenState = remember { mutableStateOf(false) }
        val dialogLocationSearchSourceOpenState = viewModel.dialogLocationSearchSourceOpenState.collectAsState()
        val dialogLocationSourcesOpenState = viewModel.dialogLocationSourcesOpenState.collectAsState()
        val previewSheetOpenState = viewModel.previewSheetOpenState.collectAsState()
        val isPreviewLoading = viewModel.isPreviewLoading.collectAsState()
        val previewError = viewModel.previewError.collectAsState()
        val selectedLocation = viewModel.selectedLocation.collectAsState()
        val isLoading = viewModel.isLoading.collectAsState()
        var text by rememberSaveable { mutableStateOf("") }
        var latestTextSearch by rememberSaveable { mutableStateOf("") }
        val locationSearchSourceState = viewModel.locationSearchSource.collectAsState()
        val locationSearchSource = remember(sourceManager, locationSearchSourceState.value) {
            sourceManager.getLocationSearchSourceOrDefault(locationSearchSourceState.value)
        }

        val barBackingColor = if (isDark) Color(0xD40D1930) else Color(0xDCF1F6FC)
        val barHairlineColor = MaterialTheme.colorScheme.outlineVariant

        Material3Scaffold(
            bottomBar = {
                BottomAppBar(
                    modifier = Modifier.drawBehind {
                        drawLine(
                            color = barHairlineColor,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 0.5.dp.toPx()
                        )
                    },
                    containerColor = barBackingColor,
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    ),
                    actions = {
                        Box(
                            modifier = Modifier
                                .padding(start = 16.dp, end = 16.dp)
                                .weight(100f)
                        ) {
                            Column {
                                Text(
                                    text = stringResource(
                                        R.string.location_results_by,
                                        locationSearchSource.locationSearchAttribution
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = { viewModel.openDialogLocationSearchSource() },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
                        ) {
                            Icon(Icons.Filled.Tune, stringResource(R.string.location_search_change_source))
                        }
                    }
                )
            }
        ) { paddings ->
            Surface(
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                val layoutDirection = LocalLayoutDirection.current
                Column(
                    modifier = Modifier.padding(
                        start = paddings.calculateStartPadding(layoutDirection),
                        top = paddings.calculateTopPadding(),
                        end = paddings.calculateEndPadding(layoutDirection)
                    )
                ) {
                    Material3SearchBarInputField(
                        query = text,
                        onSearch = {
                            if (it.isNotEmpty()) {
                                hideKeyboard()
                                viewModel.requestLocationList(it)
                                latestTextSearch = it
                            }
                        },
                        onQueryChange = { text = it },
                        active = true,
                        onActiveChange = {
                            if (!it) finishSelf(null)
                        },
                        placeholder = { Text(stringResource(R.string.location_search_placeholder)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    val listResourceState = viewModel.listResource.collectAsState()
                    if (listResourceState.value.second == LoadableLocationStatus.LOADING || isLoading.value) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (listResourceState.value.first.isNotEmpty()) {
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .originBottomGestureEdgeFade(scrollableState = listState),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 10.dp,
                                end = 16.dp,
                                bottom = 10.dp + paddings.calculateBottomPadding()
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                items = listResourceState.value.first,
                                key = { index, location -> "${location.formattedId}_$index" },
                                contentType = { _, _ -> "search_location" }
                            ) { _, location ->
                                val placeText = remember(location, context) { location.getPlace(context) }
                                val adminText = remember(location) { location.administrationLevels() }
                                val onResultClick = remember(location, locationSearchSource, viewModel) {
                                    { viewModel.setSelectedLocation(location, locationSearchSource) }
                                }
                                Material3ExpressiveCardListItem(
                                    isFirst = true,
                                    isLast = true
                                ) {
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        headlineContent = { Text(placeText) },
                                        supportingContent = { Text(adminText) },
                                        modifier = Modifier.clickable(onClick = onResultClick)
                                    )
                                }
                            }
                        }
                        if (previewSheetOpenState.value && selectedLocation.value != null) {
                            OriginLocationPreviewSheet(
                                location = selectedLocation.value!!,
                                isLoading = isPreviewLoading.value,
                                hasError = previewError.value,
                                onConfigureSources = {
                                    viewModel.openDialogLocationSourcesFromPreview()
                                },
                                onAddClick = {
                                    val locToReturn = selectedLocation.value!!.copy(weather = null)
                                    viewModel.closePreviewSheet()
                                    finishSelf(locToReturn)
                                },
                                onDismiss = {
                                    viewModel.closePreviewSheet()
                                }
                            )
                        }
                        if (dialogLocationSourcesOpenState.value && selectedLocation.value != null) {
                            SecondarySourcesPreference(
                                sourceManager = sourceManager,
                                location = selectedLocation.value!!,
                                onClose = { location: Location? ->
                                    if (location != null) {
                                        viewModel.updatePreviewSourcesAndRefresh(location)
                                    }
                                    viewModel.closeDialogLocationSources()
                                }
                            )
                        }
                    } else {
                        val normalMargin = dimensionResource(R.dimen.normal_margin)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = normalMargin,
                                    top = normalMargin,
                                    end = normalMargin,
                                    bottom = normalMargin + paddings.calculateBottomPadding()
                                )
                        ) {
                            if (latestTextSearch.isNotEmpty() &&
                                listResourceState.value.second == LoadableLocationStatus.SUCCESS
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.location_search_no_results,
                                        locationSearchSource.name,
                                        latestTextSearch
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
                                Text(
                                    text = stringResource(R.string.location_search_no_results_advice),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (dialogLocationSearchSourceOpenState.value) {
            AlertDialogNoPadding(
                onDismissRequest = { viewModel.closeDialogLocationSearchSource() },
                title = {
                    Text(
                        text = stringResource(R.string.location_search_source),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                text = {
                    val locationSearchSources = remember(sourceManager) {
                        sourceManager.getLocationSearchSources()
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (BuildConfig.FLAVOR == "freenet") {
                            item(key = "freenet_disclaimer", contentType = "disclaimer") {
                                Material3ExpressiveCardListItem(
                                    surface = MaterialTheme.colorScheme.secondaryContainer,
                                    onSurface = MaterialTheme.colorScheme.onSecondaryContainer,
                                    isFirst = true,
                                    isLast = true,
                                    modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.small_margin))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(
                                            top = dimensionResource(R.dimen.normal_margin),
                                            start = dimensionResource(R.dimen.normal_margin),
                                            end = dimensionResource(R.dimen.normal_margin)
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_weather_source_freenet_disclaimer),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (BuildConfig.INSTALL_INSTRUCTIONS_LINK.startsWith("https://") &&
                                            (
                                                !BuildConfig.INSTALL_INSTRUCTIONS_LINK.contains(
                                                    "breezy",
                                                    ignoreCase = true
                                                ) ||
                                                    BreezyWeather.instance.isSignedByBreezy ||
                                                    BreezyWeather.instance.debugMode
                                                )
                                        ) {
                                            TextButton(
                                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                                onClick = {
                                                    dialogLinkOpenState.value = true
                                                }
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.action_learn_more)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "freenet_separator", contentType = "separator") {
                                LargeSeparatorItem()
                            }
                        }
                        items(
                            items = locationSearchSources,
                            key = { it.id },
                            contentType = { "search_source" }
                        ) {
                            val enabled = it !is RemovedSource &&
                                (it !is ConfigurableSource || it.isConfigured) &&
                                (BuildConfig.FLAVOR != "freenet" || it !is NonFreeNetSource)
                            RadioButton(
                                selected = locationSearchSource.id == it.id,
                                enabled = enabled,
                                onClick = {
                                    if (enabled) {
                                        viewModel.closeDialogLocationSearchSource()
                                        viewModel.setEnabledSource(it.id)
                                        if (text.isNotEmpty()) {
                                            viewModel.requestLocationList(text)
                                        }
                                    }
                                },
                                text = it.getName(context)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.closeDialogLocationSearchSource() }
                    ) {
                        Text(
                            text = stringResource(android.R.string.cancel),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            )
        }

        if (dialogLinkOpenState.value) {
            AlertDialogLink(
                onClose = { dialogLinkOpenState.value = false },
                linkToOpen = BuildConfig.INSTALL_INSTRUCTIONS_LINK
            )
        }
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finishSelf(null)
        }
    }

    // init.
    private fun initModel() {
        viewModel = ViewModelProvider(this)[SearchViewModel::class.java]
    }

    // control.
    private fun finishSelf(location: Location?) {
        setResult(RESULT_OK, Intent().putExtra(KEY_LOCATION, location))
        ActivityCompat.finishAfterTransition(this)
    }

    private fun hideKeyboard() {
        currentFocus?.let {
            inputMethodManager.hideSoftInputFromWindow(it.windowToken, 0)
        }
    }

    fun openDialogLocationSearchSource() {
        viewModel.openDialogLocationSearchSource()
    }

    companion object {
        const val KEY_LOCATION = "location"
    }
}
