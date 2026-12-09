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

package org.breezyweather.ui.about

import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.breezyweather.BreezyWeather
import org.breezyweather.BuildConfig
import org.breezyweather.R
import org.breezyweather.background.updater.interactor.GetApplicationRelease
import org.breezyweather.common.extensions.plus
import org.breezyweather.common.extensions.withIOContext
import org.breezyweather.common.extensions.withUIContext
import org.breezyweather.common.utils.helpers.SnackbarHelper
import org.breezyweather.data.appContributors
import org.breezyweather.data.appTranslators
import org.breezyweather.ui.common.composables.AlertDialogLink
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.generateCollapsedScrollBehavior
import org.breezyweather.ui.common.widgets.getCardListItemMarginDp
import org.breezyweather.ui.common.widgets.insets.FitStatusBarTopAppBar
import org.breezyweather.ui.common.widgets.insets.bottomInsetItem
import org.breezyweather.ui.settings.preference.SmallSeparatorItem
import org.breezyweather.ui.settings.preference.largeSeparatorItem
import org.breezyweather.ui.theme.compose.themeRipple
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import java.util.Locale

internal class AboutAppLinkItem(
    @DrawableRes val iconId: Int,
    @StringRes val titleId: Int,
    val onClick: () -> Unit,
)

@Composable
internal fun AboutScreen(
    onBackPressed: () -> Unit,
    aboutViewModel: AboutViewModel = viewModel(),
) {
    val scrollBehavior = generateCollapsedScrollBehavior()

    val scope = rememberCoroutineScope()
    val isCheckingUpdates = remember { mutableStateOf(false) }

    val context = LocalContext.current
    val activity = LocalActivity.current
    val configuration = LocalConfiguration.current
    val locale = configuration.locales.get(0)

    val uriHandler = LocalUriHandler.current
    val linkToOpen = rememberSaveable { mutableStateOf("") }
    val dialogLinkOpenState = rememberSaveable { mutableStateOf(false) }

    val language = locale.language
    val languageWithCountry = locale.language + (if (!locale.country.isNullOrEmpty()) "_r" + locale.country else "")
    val filteredTranslators = remember(language, languageWithCountry) {
        appTranslators.filter {
            it.lang.contains(language) || it.lang.contains(languageWithCountry)
        }.ifEmpty {
            // No translators found? Language doesn’t exist, so defaulting to English
            appTranslators.filter { it.lang.contains("en") }
        }
    }

    val contactLinks = remember {
        buildList {
            BuildConfig.SOURCE_CODE_LINK.takeIf {
                it.startsWith("https://") &&
                    (
                        !BuildConfig.SOURCE_CODE_LINK.contains("breezy", ignoreCase = true) ||
                            BreezyWeather.instance.isSignedByBreezy ||
                            BreezyWeather.instance.debugMode
                        )
            }?.let {
                add(
                    AboutAppLinkItem(
                        iconId = R.drawable.ic_code,
                        titleId = R.string.about_source_code
                    ) {
                        linkToOpen.value = it
                        dialogLinkOpenState.value = true
                    }
                )
            }
            BuildConfig.CONTACT_MATRIX.takeIf {
                it.startsWith("https://") &&
                    (
                        !BuildConfig.CONTACT_MATRIX.contains("breezy", ignoreCase = true) ||
                            BreezyWeather.instance.isSignedByBreezy ||
                            BreezyWeather.instance.debugMode
                        )
            }?.let {
                add(
                    AboutAppLinkItem(
                        iconId = R.drawable.ic_forum,
                        titleId = R.string.about_matrix
                    ) {
                        linkToOpen.value = it
                        dialogLinkOpenState.value = true
                    }
                )
            }
        }
    }
    val aboutAppLinks = remember(aboutViewModel, activity) {
        activity?.let { aboutViewModel.getAboutAppLinks(it) }.orEmpty()
    }

    val isUpdateCheckerEnabled = remember {
        BreezyWeather.instance.isGitHubUpdateCheckerEnabled ||
            (
                BuildConfig.RELEASES_LINK.isNotEmpty() &&
                    (
                        !BuildConfig.RELEASES_LINK.contains("breezy", ignoreCase = true) ||
                            BreezyWeather.instance.isSignedByBreezy ||
                            BreezyWeather.instance.debugMode
                        )
                )
    }

    Material3Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            FitStatusBarTopAppBar(
                title = stringResource(R.string.action_about),
                onBackPressed = onBackPressed,
                scrollBehavior = scrollBehavior
            )
        }
    ) {
        val notificationUpdateAvailable = stringResource(R.string.notification_app_update_available)
        val actionDownload = stringResource(R.string.action_download)
        val aboutNoNewUpdates = stringResource(R.string.about_no_new_updates)
        val aboutUpdateCheckEol = stringResource(R.string.about_update_check_eol)

        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxHeight()
                .originBottomGestureEdgeFade(scrollableState = listState),
            contentPadding = it.plus(
                PaddingValues(horizontal = dimensionResource(R.dimen.normal_margin))
            )
        ) {
            item(key = "about_header", contentType = "header") {
                Header()
            }

            if (isUpdateCheckerEnabled) {
                item(key = "about_update_checker", contentType = "app_link") {
                    AboutAppLink(
                        isFirst = true,
                        isLast = true,
                        icon = {
                            // Use crossfade animation to prevent the progress indicator from flickering when repeatedly
                            // pressing the update card as this causes the loading state to change back and forth almost
                            // instantly.
                            Crossfade(
                                targetState = isCheckingUpdates.value,
                                label = ""
                            ) { loading ->
                                when (loading) {
                                    false -> {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_sync),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    true -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        },
                        title = stringResource(R.string.about_check_for_app_updates),
                        onClick = {
                            if (BreezyWeather.instance.isGitHubUpdateCheckerEnabled) {
                                if (!isCheckingUpdates.value) {
                                    scope.launch {
                                        isCheckingUpdates.value = true

                                        withUIContext {
                                            try {
                                                when (
                                                    val result = withIOContext {
                                                        aboutViewModel.checkForUpdate(
                                                            context,
                                                            forceCheck = true
                                                        )
                                                    }
                                                ) {
                                                    is GetApplicationRelease.Result.NewUpdate -> {
                                                        SnackbarHelper.showSnackbar(
                                                            notificationUpdateAvailable,
                                                            actionDownload
                                                        ) {
                                                            uriHandler.openUri(result.release.releaseLink)
                                                        }
                                                    }

                                                    is GetApplicationRelease.Result.NoNewUpdate -> {
                                                        SnackbarHelper.showSnackbar(
                                                            aboutNoNewUpdates
                                                        )
                                                    }

                                                    is GetApplicationRelease.Result.OsTooOld -> {
                                                        SnackbarHelper.showSnackbar(
                                                            aboutUpdateCheckEol
                                                        )
                                                    }

                                                    else -> {}
                                                }
                                            } catch (e: Exception) {
                                                e.message?.let { msg ->
                                                    SnackbarHelper.showSnackbar(
                                                        msg
                                                    )
                                                }
                                                e.printStackTrace()
                                            } finally {
                                                isCheckingUpdates.value = false
                                            }
                                        }
                                    }
                                }
                            } else {
                                linkToOpen.value = BuildConfig.RELEASES_LINK
                                dialogLinkOpenState.value = true
                            }
                        }
                    )
                }
            }
            largeSeparatorItem()

            if (contactLinks.isNotEmpty()) {
                item(key = "section_contact", contentType = "section_title") {
                    SectionTitle(stringResource(R.string.about_contact))
                }
                itemsIndexed(
                    items = contactLinks,
                    key = { _, item -> "contact_${item.titleId}" },
                    contentType = { _, _ -> "app_link" }
                ) { index, item ->
                    AboutAppLink(
                        iconId = item.iconId,
                        title = stringResource(item.titleId),
                        isFirst = index == 0,
                        isLast = index == contactLinks.lastIndex,
                        onClick = item.onClick
                    )
                    if (index != contactLinks.lastIndex) {
                        SmallSeparatorItem()
                    }
                }
                largeSeparatorItem()
            }

            item(key = "section_app", contentType = "section_title") { SectionTitle(stringResource(R.string.about_app)) }
            if (aboutAppLinks.isNotEmpty()) {
                itemsIndexed(
                    items = aboutAppLinks,
                    key = { _, item -> "app_${item.titleId}" },
                    contentType = { _, _ -> "app_link" }
                ) { index, item ->
                    AboutAppLink(
                        iconId = item.iconId,
                        title = stringResource(item.titleId),
                        isFirst = index == 0,
                        isLast = index == aboutAppLinks.lastIndex,
                        onClick = item.onClick
                    )
                    if (index != aboutAppLinks.lastIndex) {
                        SmallSeparatorItem()
                    }
                }
            }

            largeSeparatorItem()
            item(key = "section_contributors", contentType = "section_title") {
                SectionTitle(stringResource(R.string.about_contributors))
            }
            itemsIndexed(
                items = appContributors,
                key = { index, item -> "contributor_${item.name}_$index" },
                contentType = { _, _ -> "contributor" }
            ) { index, item ->
                ContributorView(
                    name = item.name,
                    contribution = item.contribution,
                    isFirst = index == 0,
                    isLast = index == appContributors.lastIndex
                ) {
                    linkToOpen.value = item.link
                    if (linkToOpen.value.isNotEmpty()) {
                        dialogLinkOpenState.value = true
                    }
                }
                if (index != appContributors.lastIndex) {
                    SmallSeparatorItem()
                }
            }

            largeSeparatorItem()
            item(key = "section_translators", contentType = "section_title") {
                SectionTitle(stringResource(R.string.about_translators))
            }
            itemsIndexed(
                items = filteredTranslators,
                key = { index, item -> "translator_${item.name}_$index" },
                contentType = { _, _ -> "translator" }
            ) { index, item ->
                ContributorView(
                    name = item.name,
                    isFirst = index == 0,
                    isLast = index == filteredTranslators.lastIndex
                ) {
                    linkToOpen.value = when {
                        !item.github.isNullOrEmpty() -> "https://github.com/${item.github}"
                        !item.weblate.isNullOrEmpty() -> "https://hosted.weblate.org/user/${item.weblate}/"
                        !item.mail.isNullOrEmpty() -> "mailto:${item.mail}"
                        !item.url.isNullOrEmpty() -> item.url
                        else -> ""
                    }
                    if (linkToOpen.value.isNotEmpty()) {
                        dialogLinkOpenState.value = true
                    }
                }
                if (index != filteredTranslators.lastIndex) {
                    SmallSeparatorItem()
                }
            }

            bottomInsetItem(
                extraHeight = getCardListItemMarginDp(context).dp
            )
        }

        if (dialogLinkOpenState.value) {
            AlertDialogLink(
                onClose = { dialogLinkOpenState.value = false },
                linkToOpen = linkToOpen.value
            )
        }
    }
}

@Composable
private fun Header() {
    Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_round),
            contentDescription = null,
            modifier = Modifier.size(72.dp)
        )
        Spacer(
            modifier = Modifier
                .height(dimensionResource(R.dimen.small_margin))
                .fillMaxWidth()
        )
        Text(
            text = stringResource(R.string.brand_name),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = versionFormatted,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    val isOrigin = org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface.current
    Text(
        text = title,
        modifier = Modifier.padding(
            horizontal = if (isOrigin) 20.dp else dimensionResource(R.dimen.normal_margin),
            vertical = if (isOrigin) 8.dp else dimensionResource(R.dimen.normal_margin)
        ),
        color = if (isOrigin) org.breezyweather.ui.theme.originos.OriginTheme.colors.onGlassMuted else MaterialTheme.colorScheme.onSurfaceVariant,
        style = if (isOrigin) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium
    )
}

private val versionFormatted: String
    get() = when {
        BuildConfig.DEBUG -> "Debug ${BuildConfig.COMMIT_SHA}"
        else -> "Release ${BuildConfig.VERSION_NAME}"
    }

@Composable
private fun AboutAppLink(
    icon: @Composable () -> Unit,
    title: String,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onClick: () -> Unit,
) {
    Material3ExpressiveCardListItem(isFirst = isFirst, isLast = isLast) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = themeRipple(),
                    onClick = onClick
                )
                .padding(dimensionResource(R.dimen.normal_margin)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(dimensionResource(R.dimen.normal_margin)))
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun AboutAppLink(
    @DrawableRes iconId: Int,
    title: String,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onClick: () -> Unit,
) {
    AboutAppLink(
        icon = {
            Icon(
                painter = painterResource(iconId),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        },
        title = title,
        isFirst = isFirst,
        isLast = isLast,
        onClick = onClick
    )
}

@Composable
private fun ContributorView(
    name: String,
    @StringRes contribution: Int? = null,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onClick: () -> Unit,
) {
    Material3ExpressiveCardListItem(isFirst = isFirst, isLast = isLast) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = themeRipple(),
                    onClick = onClick
                )
                .padding(dimensionResource(R.dimen.normal_margin))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (contribution != null) {
                Text(
                    text = stringResource(contribution),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
