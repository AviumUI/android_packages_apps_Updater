/*
 * Copyright (C) 2025 PixelOS
 * Copyright (C) 2026 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.avium.updater

import android.os.Bundle
import android.os.SystemProperties
import androidx.annotation.CallSuper
import androidx.annotation.XmlRes
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceManager
import androidx.preference.SwitchPreferenceCompat
import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity
import com.android.settingslib.widget.SettingsBasePreferenceFragment
import org.avium.updater.controller.UpdaterController
import org.avium.updater.misc.Constants
import org.avium.updater.misc.Utils

class SettingsActivity : CollapsingToolbarBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.menu_preferences)

        if (savedInstanceState == null) {
            supportFragmentManager
                .beginTransaction()
                .replace(com.android.settingslib.collapsingtoolbar.R.id.content_frame, RootSettingsFragment())
                .commit()
        }
    }

    override fun onNavigateUp(): Boolean {
        finish()
        return true
    }

    abstract class SettingsFragment(@XmlRes private val preferencesResId: Int) :
        SettingsBasePreferenceFragment() {

        @CallSuper
        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(preferencesResId, rootKey)
        }
    }

    class RootSettingsFragment : SettingsFragment(R.xml.preferences) {
        private val updaterController by lazy {
            UpdaterController.getInstance(requireContext())
        }

        private val autoUpdateCheck by lazy {
            findPreference<SwitchPreferenceCompat>(Constants.PREF_AUTO_UPDATES_CHECK)!!
        }
        private val abPerfMode by lazy {
            findPreference<SwitchPreferenceCompat>(Constants.PREF_AB_PERF_MODE)
        }
        private val updateRecovery by lazy {
            findPreference<SwitchPreferenceCompat>(Constants.PREF_UPDATE_RECOVERY)!!
        }

        private val sharedPreference by lazy {
            PreferenceManager.getDefaultSharedPreferences(requireContext())
        }
        private val generalCategory by lazy {
            preferenceScreen.findPreference<PreferenceCategory>("general")!!
        }

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            super.onCreatePreferences(savedInstanceState, rootKey)

            abPerfMode?.let {
                if (supportsPerfMode()) {
                    it.isChecked = sharedPreference.getBoolean(Constants.PREF_AB_PERF_MODE, Constants.DEFAULT_AB_PERF_MODE)
                } else {
                    generalCategory.removePreference(it)
                }
                it.onPreferenceChangeListener =
                    Preference.OnPreferenceChangeListener { _, newValue ->
                        sharedPreference
                            .edit()
                            .putBoolean(Constants.PREF_AB_PERF_MODE, newValue as Boolean)
                            .apply()
                        updaterController.setPerformanceMode(isPerfModeEnabled(newValue))

                        true
                    }
            }

            updateRecovery.let {
                if (resources.getBoolean(R.bool.config_hideRecoveryUpdate)) {
                    // Hide the update feature if explicitly requested.
                    // Might be the case of A-only devices using prebuilt vendor images.
                    generalCategory.removePreference(it)
                } else if (Utils.isRecoveryUpdateExecPresent) {
                    it.isChecked =
                        SystemProperties.getBoolean(Constants.UPDATE_RECOVERY_PROPERTY, false)
                } else {
                    // There is no recovery updater script in the device, so the feature is considered
                    // forcefully enabled, just to avoid users to be confused and complain that
                    // recovery gets overwritten. That's the case of A/B and recovery-in-boot devices.
                    it.isChecked = true
                    generalCategory.removePreference(it)
                }

                it.onPreferenceChangeListener =
                    Preference.OnPreferenceChangeListener { _, newValue ->
                        SystemProperties.set(
                            Constants.UPDATE_RECOVERY_PROPERTY,
                            newValue.toString()
                        )
                        true
                    }
            }

            autoUpdateCheck.let {
                it.isChecked = sharedPreference.getBoolean(Constants.PREF_AUTO_UPDATES_CHECK, Constants.DEFAULT_AUTO_UPDATES_CHECK)
                it.onPreferenceChangeListener =
                    Preference.OnPreferenceChangeListener { _, newValue ->
                        sharedPreference
                            .edit()
                            .putBoolean(Constants.PREF_AUTO_UPDATES_CHECK, (newValue as Boolean))
                            .apply()
                        if (Utils.isUpdateCheckEnabled(requireContext())) {
                            UpdatesCheckReceiver.scheduleRepeatingUpdatesCheck(requireContext())
                        } else {
                            UpdatesCheckReceiver.cancelRepeatingUpdatesCheck(requireContext())
                            UpdatesCheckReceiver.cancelUpdatesCheck(requireContext())
                        }
                        true
                    }
            }
        }

        private fun supportsPerfMode(): Boolean {
            return Utils.isABDevice && resources.getBoolean(R.bool.config_ab_perf_mode)
        }

        private fun isPerfModeEnabled(isEnabled: Boolean): Boolean {
            return supportsPerfMode() && isEnabled
        }
    }
}
