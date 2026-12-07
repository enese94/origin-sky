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

package org.breezyweather.ui.main.fragments

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import breezyweather.domain.location.model.Location
import kotlinx.coroutines.launch
import org.breezyweather.R
import org.breezyweather.common.activities.BreezyActivity
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.common.extensions.setSystemBarStyle
import org.breezyweather.common.utils.helpers.IntentHelper
import org.breezyweather.databinding.FragmentHomeBinding
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.widgets.SwipeSwitchLayout
import org.breezyweather.ui.main.MainActivity
import org.breezyweather.ui.main.MainActivityViewModel
import org.breezyweather.ui.main.originos.OriginHomeScreen
import org.breezyweather.ui.theme.ThemeManager
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.ui.theme.WeatherViewController
import org.breezyweather.unit.formatting.UnitWidth

class HomeFragment : MainModuleFragment() {

    private lateinit var binding: FragmentHomeBinding
    private lateinit var viewModel: MainActivityViewModel

    private var resourceProvider: ResourceProvider? = null
    private var callback: Callback? = null
    private var lastCurrentLocation: Location? = null
    private var isFragmentHidden by mutableStateOf(false)

    interface Callback {
        fun onEditIconClicked()
        fun onManageIconClicked()
        fun onOpenInOtherAppIconClicked()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentHomeBinding.inflate(layoutInflater, container, false)
        isFragmentHidden = isHidden

        initModel()
        initView()
        setCallback(requireActivity() as Callback)

        return binding.root
    }

    override fun setSystemBarStyle() {
        val delegate = ThemeManager
            .getInstance(requireContext())
            .weatherThemeDelegate
        val location = if (::viewModel.isInitialized) viewModel.currentLocation.value?.location else null
        val isLightBackground = location?.let {
            delegate.isLightBackground(
                requireContext(),
                WeatherViewController.getWeatherKind(it),
                WeatherViewController.isDaylight(it)
            )
        } ?: false

        requireActivity().window.setSystemBarStyle(isLightBackground)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        isFragmentHidden = hidden
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateViews()
    }

    private fun initModel() {
        viewModel = ViewModelProvider(requireActivity())[MainActivityViewModel::class.java]
    }

    private fun initView() {
        ensureResourceProvider()

        binding.switchLayout.setOnSwitchListener(switchListener)
        binding.switchLayout.reset()

        binding.originHomeComposeView.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            isNestedScrollingEnabled = true
            setContent {
                val currentLocState by viewModel.currentLocation.collectAsState()
                val validLocationsState by viewModel.validLocationList.collectAsState()
                val indicatorState by viewModel.indicator.collectAsState()
                val isLoadingState by viewModel.loading.collectAsState()
                val loc = currentLocState?.location
                val mainActivity = requireActivity() as MainActivity

                OriginHomeScreen(
                    location = loc,
                    hasCurrentLocation = validLocationsState.any { it.isCurrentPosition },
                    resourceProvider = resourceProvider ?: ResourcesProviderFactory.newInstance,
                    sourceManager = mainActivity.sourceManager,
                    indicatorIndex = indicatorState.index,
                    indicatorTotal = indicatorState.total,
                    isDarkTheme = requireContext().isDarkMode,
                    isRefreshing = isLoadingState,
                    isFragmentHidden = isFragmentHidden,
                    onForceRefresh = {
                        viewModel.updateWithUpdatingChecking(
                            triggeredByUser = true,
                            checkPermissions = true
                        )
                    },
                    onAddLocationClick = {
                        mainActivity.onSearchBarClicked()
                    },
                    onAddCurrentLocationClick = {
                        mainActivity.enableCurrentLocationAndRefresh(closeManagementDrawer = false)
                    },
                    onManageLocationsClick = {
                        callback?.onManageIconClicked()
                    },
                    onEditLocationClick = {
                        callback?.onEditIconClicked()
                    },
                    onSettingsClick = {
                        IntentHelper.startSettingsActivity(mainActivity)
                    },
                    onCardDisplayClick = {
                        IntentHelper.startCardDisplayManageActivity(mainActivity)
                    },
                    onOpenInOtherAppClick = {
                        callback?.onOpenInOtherAppIconClicked()
                    },
                    onMapClick = {
                        IntentHelper.startRadarMapActivity(mainActivity, loc?.formattedId)
                    },
                    onShareClick = {
                        shareWeatherSummary(loc)
                    },
                    onPreviousLocation = {
                        viewModel.offsetLocation(-1)
                    },
                    onNextLocation = {
                        viewModel.offsetLocation(1)
                    },
                    onOpenAlert = { alertId ->
                        loc?.let {
                            IntentHelper.startAlertActivity(mainActivity, it.formattedId, alertId)
                        }
                    },
                    onOpenFullDetails = { chart, dayIndex ->
                        loc?.let {
                            IntentHelper.startDailyWeatherActivity(mainActivity, it.formattedId, dayIndex, chart)
                        }
                    }
                )
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currentLocation.collect {
                    if (it?.location != lastCurrentLocation) {
                        updateViews(it?.location)
                        lastCurrentLocation = it?.location
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.indicator.collect {
                    binding.switchLayout.isEnabled = it.total > 1
                    if (binding.switchLayout.totalCount != it.total ||
                        binding.switchLayout.position != it.index
                    ) {
                        binding.switchLayout.setData(it.index, it.total)
                    }
                }
            }
        }
    }

    private fun shareWeatherSummary(location: Location?) {
        val weather = location?.weather ?: return
        val context = requireContext()
        val unit = SettingsManager.getInstance(context).getTemperatureUnit(context)
        val place = location.getPlace(context)
        val temp = weather.current?.temperature?.temperature?.formatMeasure(
            context,
            unit,
            UnitWidth.SHORT,
            UnitWidth.SHORT
        ) ?: "--"
        val cond = weather.current?.weatherText ?: ""
        val high = weather.today?.day?.temperature?.temperature?.formatMeasure(
            context,
            unit,
            UnitWidth.NARROW,
            UnitWidth.NARROW
        )
        val low = weather.today?.night?.temperature?.temperature?.formatMeasure(
            context,
            unit,
            UnitWidth.NARROW,
            UnitWidth.NARROW
        )
        val text = buildString {
            append(place).append(" • ").append(temp)
            if (cond.isNotBlank()) append(" — ").append(cond)
            if (high != null && low != null) {
                append("\n").append(getString(R.string.origin_high_low_format, high, low))
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.origin_share_weather)))
    }

    fun updateViews(location: Location? = viewModel.currentLocation.value?.location) {
        ensureResourceProvider()
        updateDarkMode(location)
        binding.switchLayout.reset()
        setSystemBarStyle()
    }

    private fun updateDarkMode(location: Location?) {
        val expectedLightTheme = ThemeManager.isLightTheme(requireContext(), location)
        (activity as BreezyActivity).updateLocalNightMode(expectedLightTheme)
    }

    private fun ensureResourceProvider() {
        val iconProvider = SettingsManager
            .getInstance(requireContext())
            .iconProvider
        if (resourceProvider == null || resourceProvider!!.packageName != iconProvider) {
            resourceProvider = ResourcesProviderFactory.newInstance
        }
    }

    private fun setCallback(callback: Callback?) {
        this.callback = callback
    }

    private val switchListener = object : SwipeSwitchLayout.OnSwitchListener {

        override fun onSwiped(swipeDirection: Int, progress: Float) = Unit

        override fun onSwitched(swipeDirection: Int) {
            viewModel.offsetLocation(
                if (swipeDirection == SwipeSwitchLayout.SWIPE_DIRECTION_LEFT) 1 else -1
            )
        }
    }
}
