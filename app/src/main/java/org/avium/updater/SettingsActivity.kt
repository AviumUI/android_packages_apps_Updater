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
import android.view.HapticFeedbackConstants
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import org.avium.updater.controller.UpdaterController
import org.avium.updater.misc.Constants
import org.avium.updater.misc.Utils
import org.avium.updater.ui.GroupPosition
import org.avium.updater.ui.UpdaterTheme
import org.avium.updater.ui.groupPositionFor
import org.avium.updater.ui.groupedItemShape

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val sharedPrefs = PreferenceManager.getDefaultSharedPreferences(this)
        val updaterController = UpdaterController.getInstance(this)
        val supportsPerfMode = Utils.isABDevice && resources.getBoolean(R.bool.config_ab_perf_mode)
        val showUpdateRecovery = !resources.getBoolean(R.bool.config_hideRecoveryUpdate) &&
            Utils.isRecoveryUpdateExecPresent

        val initialAutoCheck =
            sharedPrefs.getBoolean(Constants.PREF_AUTO_UPDATES_CHECK, Constants.DEFAULT_AUTO_UPDATES_CHECK)
        val initialAbPerfMode =
            sharedPrefs.getBoolean(Constants.PREF_AB_PERF_MODE, Constants.DEFAULT_AB_PERF_MODE)
        val initialUpdateRecovery = if (showUpdateRecovery) {
            SystemProperties.getBoolean(Constants.UPDATE_RECOVERY_PROPERTY, false)
        } else {
            true
        }

        setContent {
            UpdaterTheme {
                var autoUpdateCheck by remember { mutableStateOf(initialAutoCheck) }
                var abPerfMode by remember { mutableStateOf(initialAbPerfMode) }
                var updateRecovery by remember { mutableStateOf(initialUpdateRecovery) }

                UpdaterSettingsScreen(
                    autoUpdateCheck = autoUpdateCheck,
                    onAutoUpdateCheckChanged = { enabled ->
                        autoUpdateCheck = enabled
                        sharedPrefs.edit()
                            .putBoolean(Constants.PREF_AUTO_UPDATES_CHECK, enabled)
                            .apply()
                        if (Utils.isUpdateCheckEnabled(this)) {
                            UpdatesCheckReceiver.scheduleRepeatingUpdatesCheck(this)
                        } else {
                            UpdatesCheckReceiver.cancelRepeatingUpdatesCheck(this)
                            UpdatesCheckReceiver.cancelUpdatesCheck(this)
                        }
                    },
                    showAbPerfMode = supportsPerfMode,
                    abPerfMode = abPerfMode,
                    onAbPerfModeChanged = { enabled ->
                        abPerfMode = enabled
                        sharedPrefs.edit()
                            .putBoolean(Constants.PREF_AB_PERF_MODE, enabled)
                            .apply()
                        updaterController.setPerformanceMode(supportsPerfMode && enabled)
                    },
                    showUpdateRecovery = showUpdateRecovery,
                    updateRecovery = updateRecovery,
                    onUpdateRecoveryChanged = { enabled ->
                        updateRecovery = enabled
                        SystemProperties.set(
                            Constants.UPDATE_RECOVERY_PROPERTY,
                            enabled.toString(),
                        )
                    },
                    onNavigateBack = { onBackPressedDispatcher.onBackPressed() },
                )
            }
        }
    }
}

private data class SwitchSettingModel(
    val icon: ImageVector,
    val title: String,
    val summary: String,
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdaterSettingsScreen(
    autoUpdateCheck: Boolean,
    onAutoUpdateCheckChanged: (Boolean) -> Unit,
    showAbPerfMode: Boolean,
    abPerfMode: Boolean,
    onAbPerfModeChanged: (Boolean) -> Unit,
    showUpdateRecovery: Boolean,
    updateRecovery: Boolean,
    onUpdateRecoveryChanged: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        snapAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )
    val containerColor = MaterialTheme.colorScheme.surfaceContainer

    val items = buildList {
        add(
            SwitchSettingModel(
                icon = Icons.Rounded.Schedule,
                title = stringResource(R.string.menu_auto_updates_check),
                summary = stringResource(R.string.auto_updates_check_summary),
                checked = autoUpdateCheck,
                onCheckedChange = onAutoUpdateCheckChanged,
            )
        )
        if (showAbPerfMode) {
            add(
                SwitchSettingModel(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.menu_ab_perf_mode),
                    summary = stringResource(R.string.ab_perf_mode_summary),
                    checked = abPerfMode,
                    onCheckedChange = onAbPerfModeChanged,
                )
            )
        }
        if (showUpdateRecovery) {
            add(
                SwitchSettingModel(
                    icon = Icons.Rounded.Restore,
                    title = stringResource(R.string.menu_update_recovery),
                    summary = stringResource(R.string.update_recovery_summary),
                    checked = updateRecovery,
                    onCheckedChange = onUpdateRecoveryChanged,
                )
            )
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.menu_preferences),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = onNavigateBack,
                        shapes = IconButtonDefaults.shapes(
                            shape = IconButtonDefaults.smallRoundShape,
                            pressedShape = IconButtonDefaults.smallPressedShape,
                        ),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .padding(start = 12.dp, end = 4.dp)
                            .size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.updater_navigate_up),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = containerColor,
                    scrolledContainerColor = containerColor,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.general_header),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 10.dp),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items.forEachIndexed { index, item ->
                    SettingsSwitchCard(
                        item = item,
                        position = groupPositionFor(index, items.size),
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSwitchCard(
    item: SwitchSettingModel,
    position: GroupPosition,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = groupedItemShape(position)
    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .toggleable(
                value = item.checked,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Switch,
                onValueChange = { next ->
                    view.performHapticFeedback(
                        if (next) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF,
                    )
                    item.onCheckedChange(next)
                },
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceBright,
    ) {
        ListItem(
            modifier = Modifier.defaultMinSize(minHeight = 72.dp),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            supportingContent = {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                Switch(
                    checked = item.checked,
                    onCheckedChange = null,
                    interactionSource = interactionSource,
                    thumbContent = {
                        AnimatedContent(
                            targetState = item.checked,
                            transitionSpec = {
                                (fadeIn(fastEffects) + scaleIn(initialScale = 0.6f, animationSpec = fastSpatial)) togetherWith
                                    (fadeOut(fastEffects) + scaleOut(targetScale = 0.6f, animationSpec = fastSpatial))
                            },
                            label = "switchThumbIcon",
                        ) { isChecked ->
                            Icon(
                                imageVector = if (isChecked) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize),
                            )
                        }
                    },
                )
            },
        )
    }
}
