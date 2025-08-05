/*
 * SPDX-FileCopyrightText: crDroid Android Project
 * SPDX-FileCopyrightText: AresOS
 * SPDX-License-Identifier: GPL-3.0
 */

package com.crdroid.settings

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.lifecycle.lifecycleScope
import com.android.internal.logging.nano.MetricsProto.MetricsEvent
import com.android.settings.R
import com.android.settings.SettingsActivity
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settingslib.search.SearchIndexable
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.crdroid.settings.fragments.Buttons
import com.crdroid.settings.fragments.LockScreen
import com.crdroid.settings.fragments.Miscellaneous
import com.crdroid.settings.fragments.Navigation
import com.crdroid.settings.fragments.Notifications
import com.crdroid.settings.fragments.QuickSettings
import com.crdroid.settings.fragments.Sound
import com.crdroid.settings.fragments.StatusBar
import com.crdroid.settings.fragments.UserInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SearchIndexable
class crDroidSettingsLayout : SettingsPreferenceFragment() {

    private var highlightedKey by mutableStateOf<String?>(null)
    private var showResetDialog by mutableStateOf(false)
    private var iconRevision by mutableIntStateOf(0)

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
        requireActivity().setTitle(R.string.crdroid_settings_title)
        if (savedInstanceState == null) {
            val rawKey = arguments?.getString(SettingsActivity.EXTRA_FRAGMENT_ARG_KEY)
                ?: activity?.intent?.getStringExtra(SettingsActivity.EXTRA_FRAGMENT_ARG_KEY)
            highlightedKey = rawKey?.substringAfterLast('/')
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        ViewCompat.setNestedScrollingEnabled(this, true)
        setContent {
            val context = LocalContext.current
            SettingsTheme {
                CustomSettingsDashboard(
                    highlightedKey = highlightedKey,
                    onClearHighlight = { highlightedKey = null },
                    showResetDialog = showResetDialog,
                    onDismissResetDialog = { showResetDialog = false },
                    onConfirmReset = {
                        showResetDialog = false
                        resetAll(context)
                    },
                    iconRevision = iconRevision,
                    onOpenCategory = ::openCategory,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        requireActivity().setTitle(R.string.crdroid_settings_title)
        iconRevision++
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        menu.add(0, MENU_RESET, 0, R.string.reset_settings_title)
            .setIcon(R.drawable.ic_reset)
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == MENU_RESET) {
            showResetDialog = true
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun openCategory(fragmentClass: String, @StringRes titleRes: Int) {
        SubSettingLauncher(requireContext())
            .setDestination(fragmentClass)
            .setTitleRes(titleRes)
            .setSourceMetricsCategory(metricsCategory)
            .launch()
    }

    private fun resetAll(context: Context) {
        val appContext = context.applicationContext
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Default) {
            Buttons.reset(appContext)
            LockScreen.reset(appContext)
            Miscellaneous.reset(appContext)
            Navigation.reset(appContext)
            Notifications.reset(appContext)
            QuickSettings.reset(appContext)
            Sound.reset(appContext)
            StatusBar.reset(appContext)
            UserInterface.reset(appContext)

            withContext(Dispatchers.Main) {
                if (isAdded) {
                    requireActivity().recreate()
                }
            }
        }
    }

    override fun getMetricsCategory(): Int = MetricsEvent.CRDROID_SETTINGS

    companion object {
        private const val MENU_RESET = Menu.FIRST

        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER = BaseSearchIndexProvider(R.xml.crdroid_settings)
    }
}
