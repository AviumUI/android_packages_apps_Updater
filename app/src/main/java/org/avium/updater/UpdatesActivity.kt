/*
 * Copyright (C) 2017-2023 The LineageOS Project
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

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemProperties
import android.text.TextUtils
import android.text.format.Formatter
import android.text.method.LinkMovementMethod
import android.util.Log
import android.util.TypedValue
import android.widget.TextView
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.lifecycleScope
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.preference.PreferenceManager
import io.noties.markwon.Markwon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.avium.updater.controller.UpdaterController
import org.avium.updater.controller.UpdaterService
import org.avium.updater.controller.UpdaterService.LocalBinder
import org.avium.updater.download.DownloadClient
import org.avium.updater.misc.Constants
import org.avium.updater.misc.StringGenerator
import org.avium.updater.misc.Utils
import org.avium.updater.model.Update
import org.avium.updater.model.UpdateInfo
import org.avium.updater.model.UpdateStatus
import org.avium.updater.ui.GroupPosition
import org.avium.updater.ui.UpdaterTheme
import org.avium.updater.ui.groupPositionFor
import org.avium.updater.ui.groupedItemShape
import org.json.JSONException
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.Path
import java.text.DateFormat
import java.text.NumberFormat
import java.util.UUID

class UpdatesActivity : AppCompatActivity(), UpdateImporter.Callbacks {

    private var updaterController: UpdaterController? = null
    private var updaterService: UpdaterService? = null
    private var isServiceBound = false
    private var latestDownloadId: String = ""
    private var pendingExportDownloadId: String? = null
    private var changelogLoaded = false

    private lateinit var updateImporter: UpdateImporter

    private var uiState by mutableStateOf(UpdaterUiState())
    private var activeDialog by mutableStateOf<UpdaterDialog?>(null)
    private var showChangelogSheet by mutableStateOf(false)
    private var snackbarEvent by mutableStateOf<SnackbarMessage?>(null)

    private val localUpdatePickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                updateImporter.startImport(uri)
            }
        }

    private val exportUpdateLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
            val downloadId = pendingExportDownloadId
            pendingExportDownloadId = null
            if (uri != null && downloadId != null) {
                exportUpdateToUri(downloadId, uri)
            }
        }

    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val downloadId = intent.getStringExtra(UpdaterController.EXTRA_DOWNLOAD_ID) ?: return
            when (intent.action) {
                UpdaterController.ACTION_UPDATE_STATUS -> {
                    handleDownloadStatusChange(downloadId)
                    refreshUpdateState(downloadId)
                }
                UpdaterController.ACTION_DOWNLOAD_PROGRESS,
                UpdaterController.ACTION_INSTALL_PROGRESS -> {
                    refreshUpdateState(downloadId)
                }
                UpdaterController.ACTION_UPDATE_REMOVED -> {
                    removeUpdate(downloadId)
                    downloadUpdatesList(false)
                }
            }
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            val binder = service as LocalBinder
            updaterService = binder.service
            updaterController = updaterService?.updaterController
            loadCachedOrDownloadUpdates()
        }

        override fun onServiceDisconnected(componentName: ComponentName) {
            updaterService = null
            updaterController = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        updateImporter = UpdateImporter(this, this)
        refreshSystemInfo()

        setContent {
            UpdaterTheme {
                UpdatesScreen(
                    state = uiState,
                    activeDialog = activeDialog,
                    showChangelogSheet = showChangelogSheet,
                    snackbarEvent = snackbarEvent,
                    onSnackbarConsumed = { snackbarEvent = null },
                    onNavigateBack = { onBackPressedDispatcher.onBackPressed() },
                    onRefresh = {
                        uiState = uiState.copy(warningMessageRes = null)
                        downloadUpdatesList(true)
                    },
                    onImportLocalUpdate = {
                        localUpdatePickerLauncher.launch(arrayOf("application/zip"))
                    },
                    onOpenSettings = {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    },
                    onOpenChangelog = {
                        if (uiState.changelogMarkdown == null && !uiState.isLoadingChangelog) {
                            fetchChangelog()
                        }
                        showChangelogSheet = true
                    },
                    onDismissChangelog = { showChangelogSheet = false },
                    onPrimaryAction = { handleAction(it) },
                    onSecondaryAction = { handleAction(it) },
                    onExportUpdate = { startExportUpdate() },
                    onCopyUpdateInfo = { copyUpdateInfo() },
                    onShareUpdateInfo = { shareUpdateInfo() },
                    onDismissDialog = { dialog ->
                        if (dialog is UpdaterDialog.ImportSuccess) {
                            UpdaterController.getInstance(this).deleteUpdate(dialog.update.downloadId)
                        }
                        activeDialog = null
                    },
                    onConfirmDialog = { dialog -> handleDialogConfirm(dialog) },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val intent = Intent(this, UpdaterService::class.java)
        startService(intent)
        isServiceBound = bindService(intent, serviceConnection, BIND_AUTO_CREATE)

        val intentFilter = IntentFilter().apply {
            addAction(UpdaterController.ACTION_UPDATE_STATUS)
            addAction(UpdaterController.ACTION_DOWNLOAD_PROGRESS)
            addAction(UpdaterController.ACTION_INSTALL_PROGRESS)
            addAction(UpdaterController.ACTION_UPDATE_REMOVED)
        }
        LocalBroadcastManager.getInstance(this).registerReceiver(broadcastReceiver, intentFilter)
        refreshSystemInfo()
    }

    override fun onPause() {
        if (activeDialog is UpdaterDialog.ImportInProgress) {
            activeDialog = null
            updateImporter.stopImport()
        }
        super.onPause()
    }

    override fun onStop() {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(broadcastReceiver)
        if (isServiceBound) {
            unbindService(serviceConnection)
            isServiceBound = false
        }
        super.onStop()
    }

    override fun onImportStarted() {
        runOnUiThread {
            activeDialog = UpdaterDialog.ImportInProgress
        }
    }

    override fun onImportCompleted(update: Update?) {
        runOnUiThread {
            if (activeDialog is UpdaterDialog.ImportInProgress) {
                activeDialog = null
            }
            if (update == null) {
                activeDialog = UpdaterDialog.ImportFailure
                return@runOnUiThread
            }
            activeDialog = UpdaterDialog.ImportSuccess(update)
        }
    }

    private fun refreshSystemInfo() {
        val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
        val lastCheckMillis = prefs.getLong(Constants.PREF_LAST_UPDATE_CHECK, -1L)
        val lastCheckedText = if (lastCheckMillis > 0L) {
            val seconds = lastCheckMillis / 1000L
            getString(
                R.string.header_last_updates_check,
                StringGenerator.getDateLocalized(this, DateFormat.LONG, seconds),
                StringGenerator.getTimeLocalized(this, seconds),
            )
        } else {
            getString(R.string.updater_never_checked)
        }
        val buildVersion = SystemProperties.get(Constants.PROP_BUILD_VERSION, "")
        uiState = uiState.copy(
            androidVersion = Build.VERSION.RELEASE,
            securityPatch = Utils.securityPatch ?: getString(R.string.text_download_size_unknown),
            currentBuildVersion = buildVersion,
            lastCheckedText = lastCheckedText,
        )
    }

    private fun loadCachedOrDownloadUpdates() {
        val jsonFile = Utils.getCachedUpdateList(this)
        if (jsonFile.exists()) {
            try {
                loadUpdatesList(jsonFile, false)
                Log.d(TAG, "Cached list parsed")
            } catch (e: IOException) {
                Log.e(TAG, "Error while parsing json list", e)
            } catch (e: JSONException) {
                Log.e(TAG, "Error while parsing json list", e)
            }
        } else {
            downloadUpdatesList(false)
        }
    }

    @Throws(IOException::class, JSONException::class)
    private fun loadUpdatesList(jsonFile: File, manualRefresh: Boolean) {
        Log.d(TAG, "Adding remote updates")
        val controller = updaterService?.updaterController ?: return
        var newUpdates = false

        val updates: List<UpdateInfo> = Utils.parseJson(jsonFile, true)
        val updatesOnline = ArrayList<String>()
        for (update in updates) {
            newUpdates = newUpdates or controller.addUpdate(update)
            updatesOnline.add(update.downloadId)
        }
        controller.setUpdatesAvailableOnline(updatesOnline, true)

        if (manualRefresh && newUpdates) {
            fetchChangelog()
        }

        val sortedUpdates = controller.updates.sortedByDescending { it.timestamp }
        val rebootWaiting = sortedUpdates.firstOrNull { controller.isWaitingForReboot(it.downloadId) }
        if (rebootWaiting != null) {
            latestDownloadId = rebootWaiting.downloadId
            refreshUpdateState(latestDownloadId)
        } else if (sortedUpdates.isEmpty()) {
            latestDownloadId = ""
            refreshUpdateState("")
        } else {
            latestDownloadId = sortedUpdates[0].downloadId
            refreshUpdateState(latestDownloadId)
        }
    }

    private fun processNewJson(json: File, jsonNew: File, manualRefresh: Boolean) {
        try {
            val prefs = PreferenceManager.getDefaultSharedPreferences(this)
            val millis = System.currentTimeMillis()
            loadUpdatesList(jsonNew, manualRefresh)
            prefs.edit().putLong(Constants.PREF_LAST_UPDATE_CHECK, millis).apply()
            refreshSystemInfo()
            if (json.exists() && Utils.isUpdateCheckEnabled(this) && Utils.checkForNewUpdates(json, jsonNew)) {
                UpdatesCheckReceiver.updateRepeatingUpdatesCheck(this)
            }
            UpdatesCheckReceiver.cancelUpdatesCheck(this)
            jsonNew.renameTo(json)
        } catch (e: IOException) {
            Log.e(TAG, "Could not read json", e)
            markCheckFailed()
        } catch (e: JSONException) {
            Log.e(TAG, "Could not read json", e)
            markCheckFailed()
        }
    }

    private fun markCheckFailed(showWarning: Boolean = true) {
        uiState = uiState.copy(
            isCheckingUpdates = false,
            checkFailed = true,
            statusTitleRes = R.string.check_for_update_failed,
            statusKind = StatusKind.ERROR,
            warningMessageRes = if (showWarning) R.string.snack_updates_check_failed else uiState.warningMessageRes,
            primaryAction = ActionState(UpdateAction.CHECK_UPDATES, enabled = true),
            secondaryAction = null,
            showMeteredWarning = false,
        )
        if (showWarning) {
            emitSnackbar(getString(R.string.snack_updates_check_failed))
        }
    }

    private fun downloadUpdatesList(manualRefresh: Boolean) {
        val jsonFile = Utils.getCachedUpdateList(this)
        val jsonFileTmp = File(jsonFile.absolutePath + UUID.randomUUID())
        val url = Utils.getServerURL(this)
        Log.d(TAG, "Checking $url")

        val callback = object : DownloadClient.DownloadCallback {
            override fun onFailure(cancelled: Boolean) {
                Log.e(TAG, "Could not download updates list")
                runOnUiThread {
                    markCheckFailed(showWarning = !cancelled)
                }
            }

            override fun onResponse(headers: DownloadClient.Headers) {}

            override fun onSuccess() {
                runOnUiThread {
                    Log.d(TAG, "List downloaded")
                    uiState = uiState.copy(isCheckingUpdates = false, checkFailed = false)
                    processNewJson(jsonFile, jsonFileTmp, manualRefresh)
                }
            }
        }

        val downloadClient = try {
            DownloadClient.Builder()
                .setUrl(url)
                .setDestination(jsonFileTmp)
                .setDownloadCallback(callback)
                .build()
        } catch (exception: IOException) {
            Log.e(TAG, "Could not build download client", exception)
            markCheckFailed()
            return
        }

        uiState = uiState.copy(
            isCheckingUpdates = true,
            checkFailed = false,
            warningMessageRes = null,
            statusTitleRes = R.string.checking_for_update,
        )
        downloadClient.start()
    }

    private fun fetchChangelog() {
        val changelogUrl = Utils.getChangelogURL(this)
        uiState = uiState.copy(isLoadingChangelog = true)
        lifecycleScope.launch {
            val markdown = withContext(Dispatchers.IO) {
                try {
                    val url = URL(changelogUrl)
                    val connection = url.openConnection() as HttpURLConnection
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    connection.inputStream.bufferedReader().use { reader ->
                        if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                            reader.readText()
                        } else {
                            getString(R.string.fetch_changelogs_failed)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Could not load changelog", e)
                    getString(R.string.fetch_changelogs_failed)
                }
            }
            changelogLoaded = true
            uiState = uiState.copy(
                changelogMarkdown = markdown,
                isLoadingChangelog = false,
            )
        }
    }

    private fun handleDownloadStatusChange(downloadId: String) {
        if (Update.LOCAL_ID == downloadId) return
        val update = updaterController?.getUpdate(downloadId) ?: return
        when (update.status) {
            UpdateStatus.PAUSED_ERROR -> {
                uiState = uiState.copy(warningMessageRes = R.string.snack_download_failed)
                emitSnackbar(getString(R.string.snack_download_failed))
            }
            UpdateStatus.VERIFICATION_FAILED -> {
                uiState = uiState.copy(warningMessageRes = R.string.snack_download_verification_failed)
                emitSnackbar(getString(R.string.snack_download_verification_failed))
            }
            UpdateStatus.VERIFIED -> {
                uiState = uiState.copy(warningMessageRes = null)
                emitSnackbar(getString(R.string.snack_download_verified))
            }
            else -> Unit
        }
    }

    private fun refreshUpdateState(downloadId: String) {
        val controller = updaterController
        if (downloadId.isEmpty() || controller == null) {
            latestDownloadId = ""
            if (controller != null && controller.isWaitingForReboot()) {
                uiState = uiState.copy(
                    isCheckingUpdates = false,
                    checkFailed = false,
                    statusTitleRes = R.string.installing_update_finished,
                    statusKind = StatusKind.READY_TO_REBOOT,
                    updateSnapshot = null,
                    progressState = null,
                    showMeteredWarning = false,
                    primaryAction = ActionState(UpdateAction.REBOOT, enabled = true),
                    secondaryAction = null,
                    canExportUpdate = false,
                    isBusy = isBusy(controller),
                )
                return
            }
            uiState = uiState.copy(
                isCheckingUpdates = false,
                checkFailed = false,
                statusTitleRes = R.string.system_up_to_date,
                statusKind = StatusKind.UP_TO_DATE,
                updateSnapshot = null,
                progressState = null,
                showMeteredWarning = false,
                primaryAction = ActionState(UpdateAction.CHECK_UPDATES, enabled = true),
                secondaryAction = null,
                canExportUpdate = false,
                isBusy = false,
            )
            return
        }

        val update = controller.getUpdate(downloadId)
        if (update == null) {
            latestDownloadId = ""
            refreshUpdateState("")
            return
        }

        latestDownloadId = downloadId
        val isLocal = Update.LOCAL_ID == update.downloadId
        val waitingForReboot = controller.isWaitingForReboot(downloadId)
        if (!waitingForReboot &&
            isLocal &&
            update.status == UpdateStatus.DELETED &&
            update.persistentStatus == UpdateStatus.Persistent.UNKNOWN
        ) {
            latestDownloadId = ""
            refreshUpdateState("")
            return
        }
        if (!isLocal && !changelogLoaded && !uiState.isLoadingChangelog) {
            fetchChangelog()
        }

        val busy = isBusy(controller)
        val buildDate = StringGenerator.getDateLocalizedUTC(this, DateFormat.MEDIUM, update.timestamp)
        val versionDateText = getString(R.string.list_build_version_date, update.version, buildDate)
        val fileSizeText = if (update.fileSize > 0L) {
            Formatter.formatShortFileSize(this, update.fileSize)
        } else {
            getString(R.string.text_download_size_unknown)
        }

        val snapshot = UpdateSnapshot(
            downloadId = update.downloadId,
            version = update.version,
            versionDateLabel = versionDateText,
            fileName = update.name,
            fileSizeLabel = fileSizeText,
            downloadUrl = update.downloadUrl ?: "",
            isLocalUpdate = isLocal,
            status = update.status,
            persistentStatus = update.persistentStatus,
        )

        val activeLayout = update.persistentStatus == UpdateStatus.Persistent.INCOMPLETE ||
            update.status == UpdateStatus.STARTING ||
            update.status == UpdateStatus.INSTALLING ||
            update.status == UpdateStatus.INSTALLATION_SUSPENDED ||
            controller.isVerifyingUpdate

        val percentFormat = NumberFormat.getPercentInstance()
        val canExport = !isLocal &&
            update.persistentStatus == UpdateStatus.Persistent.VERIFIED &&
            update.file != null &&
            update.file.exists()

        if (activeLayout) {
            when {
                controller.isDownloading(downloadId) -> {
                    val downloaded = Formatter.formatShortFileSize(this, update.file?.length() ?: 0L)
                    val total = Formatter.formatShortFileSize(this, update.fileSize)
                    val pctText = percentFormat.format((update.progress / 100f).toDouble())
                    val speedEtaText = if (update.speed > 0L && update.eta > 0L) {
                        val speed = Formatter.formatFileSize(this, update.speed)
                        val eta = StringGenerator.formatETA(this, update.eta * 1000L)
                        getString(R.string.text_download_speed, eta, speed)
                    } else {
                        null
                    }
                    uiState = uiState.copy(
                        isCheckingUpdates = false,
                        checkFailed = false,
                        statusTitleRes = R.string.system_update_downloading,
                        statusKind = StatusKind.DOWNLOADING,
                        updateSnapshot = snapshot,
                        progressState = ProgressUiState(
                            fraction = (update.progress / 100f).coerceIn(0f, 1f),
                            indeterminate = update.status == UpdateStatus.STARTING,
                            paused = false,
                            percentLabel = pctText,
                            detailLabel = getString(R.string.list_download_progress_newer, downloaded, total),
                            speedEtaLabel = speedEtaText,
                        ),
                        showMeteredWarning = true,
                        primaryAction = ActionState(UpdateAction.PAUSE, enabled = true),
                        secondaryAction = ActionState(UpdateAction.DELETE, enabled = true),
                        canExportUpdate = false,
                        isBusy = busy,
                    )
                }

                controller.isInstallingUpdate(downloadId) -> {
                    val notAB = !controller.isInstallingABUpdate
                    val stageRes = when {
                        notAB -> R.string.dialog_prepare_zip_message
                        update.finalizing -> R.string.finalizing_package
                        else -> R.string.preparing_ota_first_boot
                    }
                    val pctText = percentFormat.format((update.installProgress / 100f).toDouble())
                    val isSuspended = update.status == UpdateStatus.INSTALLATION_SUSPENDED
                    uiState = uiState.copy(
                        isCheckingUpdates = false,
                        checkFailed = false,
                        statusTitleRes = if (isLocal) R.string.local_update_installing else R.string.system_update_installing,
                        statusKind = StatusKind.INSTALLING,
                        updateSnapshot = snapshot,
                        progressState = ProgressUiState(
                            fraction = (update.installProgress / 100f).coerceIn(0f, 1f),
                            indeterminate = false,
                            paused = isSuspended,
                            percentLabel = pctText,
                            detailLabel = getString(stageRes),
                            speedEtaLabel = null,
                        ),
                        showMeteredWarning = false,
                        primaryAction = if (isSuspended) ActionState(UpdateAction.RESUME_INSTALL, enabled = true) else null,
                        secondaryAction = if (!isLocal) ActionState(UpdateAction.CANCEL_INSTALLATION, enabled = true) else null,
                        canExportUpdate = false,
                        isBusy = busy,
                    )
                }

                controller.isVerifyingUpdate(downloadId) -> {
                    uiState = uiState.copy(
                        isCheckingUpdates = false,
                        checkFailed = false,
                        statusTitleRes = R.string.system_update_verifying,
                        statusKind = StatusKind.VERIFYING,
                        updateSnapshot = snapshot,
                        progressState = ProgressUiState(
                            fraction = 0f,
                            indeterminate = true,
                            paused = false,
                            percentLabel = "",
                            detailLabel = getString(R.string.list_verifying_update),
                            speedEtaLabel = null,
                        ),
                        showMeteredWarning = false,
                        primaryAction = ActionState(UpdateAction.INSTALL, enabled = false),
                        secondaryAction = null,
                        canExportUpdate = false,
                        isBusy = busy,
                    )
                }

                else -> {
                    val downloaded = Formatter.formatShortFileSize(this, update.file?.length() ?: 0L)
                    val total = Formatter.formatShortFileSize(this, update.fileSize)
                    val pctText = percentFormat.format((update.progress / 100f).toDouble())
                    val isError = update.status == UpdateStatus.PAUSED_ERROR
                    uiState = uiState.copy(
                        isCheckingUpdates = false,
                        checkFailed = false,
                        statusTitleRes = R.string.system_update_downloading_paused,
                        statusKind = if (isError) StatusKind.ERROR else StatusKind.PAUSED,
                        updateSnapshot = snapshot,
                        progressState = ProgressUiState(
                            fraction = (update.progress / 100f).coerceIn(0f, 1f),
                            indeterminate = false,
                            paused = true,
                            percentLabel = pctText,
                            detailLabel = getString(R.string.list_download_progress_newer, downloaded, total),
                            speedEtaLabel = null,
                        ),
                        showMeteredWarning = true,
                        primaryAction = ActionState(UpdateAction.RESUME, enabled = !busy),
                        secondaryAction = ActionState(UpdateAction.DELETE, enabled = !busy),
                        canExportUpdate = false,
                        isBusy = busy,
                    )
                }
            }
        } else {
            when {
                controller.isWaitingForReboot(downloadId) -> {
                    uiState = uiState.copy(
                        isCheckingUpdates = false,
                        checkFailed = false,
                        statusTitleRes = R.string.installing_update_finished,
                        statusKind = StatusKind.READY_TO_REBOOT,
                        updateSnapshot = snapshot,
                        progressState = null,
                        showMeteredWarning = false,
                        primaryAction = ActionState(UpdateAction.REBOOT, enabled = true),
                        secondaryAction = null,
                        canExportUpdate = false,
                        isBusy = busy,
                    )
                }

                update.persistentStatus == UpdateStatus.Persistent.VERIFIED -> {
                    val installable = Utils.canInstall(update)
                    uiState = uiState.copy(
                        isCheckingUpdates = false,
                        checkFailed = false,
                        statusTitleRes = R.string.snack_download_verified,
                        statusKind = StatusKind.VERIFIED,
                        updateSnapshot = snapshot,
                        progressState = null,
                        showMeteredWarning = false,
                        primaryAction = if (installable) ActionState(UpdateAction.INSTALL, enabled = !busy) else null,
                        secondaryAction = ActionState(UpdateAction.DELETE, enabled = !busy),
                        canExportUpdate = canExport,
                        isBusy = busy,
                    )
                }

                else -> {
                    val isVerificationError = update.status == UpdateStatus.VERIFICATION_FAILED
                    uiState = uiState.copy(
                        isCheckingUpdates = false,
                        checkFailed = false,
                        statusTitleRes = R.string.system_update_available,
                        statusKind = if (isVerificationError) StatusKind.ERROR else StatusKind.AVAILABLE,
                        updateSnapshot = snapshot,
                        progressState = null,
                        showMeteredWarning = true,
                        primaryAction = ActionState(UpdateAction.DOWNLOAD, enabled = !busy),
                        secondaryAction = null,
                        canExportUpdate = false,
                        isBusy = busy,
                    )
                }
            }
        }
    }

    private fun removeUpdate(downloadId: String) {
        if (latestDownloadId == downloadId) {
            latestDownloadId = ""
            refreshUpdateState("")
        }
    }

    private fun isBusy(controller: UpdaterController): Boolean {
        return controller.hasActiveDownloads() ||
            controller.isVerifyingUpdate ||
            controller.isInstallingUpdate
    }

    private fun handleAction(action: UpdateAction) {
        val controller = updaterController
        when (action) {
            UpdateAction.CHECK_UPDATES -> {
                uiState = uiState.copy(warningMessageRes = null)
                downloadUpdatesList(true)
            }

            UpdateAction.DOWNLOAD -> {
                if (controller == null || latestDownloadId.isEmpty()) return
                if (isActiveNetworkMetered()) {
                    activeDialog = UpdaterDialog.ConfirmMeteredDownload(
                        downloadId = latestDownloadId,
                        isResume = false,
                    )
                } else {
                    controller.startDownload(latestDownloadId)
                }
            }

            UpdateAction.PAUSE -> {
                if (controller == null || latestDownloadId.isEmpty()) return
                controller.pauseDownload(latestDownloadId)
            }

            UpdateAction.RESUME -> {
                if (controller == null || latestDownloadId.isEmpty()) return
                uiState = uiState.copy(warningMessageRes = null)
                val update = controller.getUpdate(latestDownloadId) ?: return
                val fileLength = update.file?.length() ?: 0L
                if (Utils.canInstall(update) || (update.fileSize > 0L && fileLength == update.fileSize)) {
                    if (isActiveNetworkMetered()) {
                        activeDialog = UpdaterDialog.ConfirmMeteredDownload(
                            downloadId = latestDownloadId,
                            isResume = true,
                        )
                    } else {
                        controller.resumeDownload(latestDownloadId)
                    }
                } else {
                    uiState = uiState.copy(warningMessageRes = R.string.snack_update_not_installable)
                    emitSnackbar(getString(R.string.snack_update_not_installable))
                }
            }

            UpdateAction.RESUME_INSTALL -> {
                val intent = Intent(this, UpdaterService::class.java).apply {
                    this.action = UpdaterService.ACTION_INSTALL_RESUME
                }
                startService(intent)
            }

            UpdateAction.INSTALL -> {
                if (controller == null || latestDownloadId.isEmpty()) return
                val update = controller.getUpdate(latestDownloadId) ?: return
                if (Utils.canInstall(update)) {
                    openInstallDialog(latestDownloadId)
                } else {
                    uiState = uiState.copy(warningMessageRes = R.string.snack_update_not_installable)
                    emitSnackbar(getString(R.string.snack_update_not_installable))
                }
            }

            UpdateAction.DELETE -> {
                if (latestDownloadId.isEmpty()) return
                activeDialog = UpdaterDialog.ConfirmDelete(latestDownloadId)
            }

            UpdateAction.CANCEL_INSTALLATION -> {
                activeDialog = UpdaterDialog.ConfirmCancelInstallation
            }

            UpdateAction.REBOOT -> {
                activeDialog = UpdaterDialog.ConfirmReboot
            }
        }
    }

    private fun checkInstallPrerequisites(): Boolean {
        if (!isBatteryLevelOk) {
            val message = resources.getString(
                R.string.dialog_battery_low_message_pct,
                resources.getInteger(R.integer.battery_ok_percentage_discharging),
                resources.getInteger(R.integer.battery_ok_percentage_charging),
            )
            activeDialog = UpdaterDialog.InfoNotice(
                title = getString(R.string.dialog_battery_low_title),
                message = message,
            )
            return false
        }
        if (isScratchMounted) {
            activeDialog = UpdaterDialog.InfoNotice(
                title = getString(R.string.dialog_scratch_mounted_title),
                message = getString(R.string.dialog_scratch_mounted_message),
            )
            return false
        }
        return true
    }

    private fun openInstallDialog(downloadId: String) {
        if (!checkInstallPrerequisites()) {
            return
        }
        val update = updaterController?.getUpdate(downloadId) ?: return
        val resId = try {
            if (Utils.isABUpdate(update.file)) {
                R.string.apply_update_dialog_message_ab
            } else {
                R.string.apply_update_dialog_message
            }
        } catch (e: IOException) {
            Log.e(TAG, "Could not determine the type of the update", e)
            if (Utils.isABDevice) {
                R.string.apply_update_dialog_message_ab
            } else {
                R.string.apply_update_dialog_message
            }
        }
        val buildDate = StringGenerator.getDateLocalizedUTC(this, DateFormat.MEDIUM, update.timestamp)
        val buildInfoText = getString(R.string.list_build_version_date, update.version, buildDate)
        activeDialog = UpdaterDialog.ConfirmInstall(
            downloadId = downloadId,
            message = getString(resId, buildInfoText, getString(android.R.string.ok)),
        )
    }

    private fun handleDialogConfirm(dialog: UpdaterDialog) {
        activeDialog = null
        when (dialog) {
            is UpdaterDialog.ConfirmDelete -> {
                updaterController?.pauseDownload(dialog.downloadId)
                updaterController?.deleteUpdate(dialog.downloadId)
                uiState = uiState.copy(warningMessageRes = null, showMeteredWarning = false)
            }

            is UpdaterDialog.ConfirmInstall -> {
                Utils.triggerUpdate(this, dialog.downloadId)
            }

            is UpdaterDialog.ConfirmReboot -> {
                val pm = getSystemService(PowerManager::class.java)
                pm?.reboot(null)
            }

            is UpdaterDialog.ConfirmCancelInstallation -> {
                val intent = Intent(this, UpdaterService::class.java).apply {
                    action = UpdaterService.ACTION_INSTALL_STOP
                }
                startService(intent)
                uiState = uiState.copy(showMeteredWarning = false)
            }

            is UpdaterDialog.ConfirmMeteredDownload -> {
                if (dialog.isResume) {
                    updaterController?.resumeDownload(dialog.downloadId)
                } else {
                    updaterController?.startDownload(dialog.downloadId)
                }
            }

            is UpdaterDialog.ImportSuccess -> {
                latestDownloadId = dialog.update.downloadId
                refreshUpdateState(dialog.update.downloadId)
                if (checkInstallPrerequisites()) {
                    Utils.triggerUpdate(this, dialog.update.downloadId)
                }
            }

            is UpdaterDialog.ImportFailure,
            is UpdaterDialog.InfoNotice,
            UpdaterDialog.ImportInProgress -> Unit
        }
    }

    private fun startExportUpdate() {
        val controller = updaterController ?: return
        if (latestDownloadId.isEmpty()) return
        val update = controller.getUpdate(latestDownloadId) ?: return
        if (update.file == null || !update.file.exists()) return
        pendingExportDownloadId = update.downloadId
        exportUpdateLauncher.launch(update.name)
    }

    private fun exportUpdateToUri(downloadId: String, destinationUri: Uri) {
        val update = updaterController?.getUpdate(downloadId) ?: return
        val sourceFile = update.file ?: return
        if (!sourceFile.exists()) return

        uiState = uiState.copy(isExporting = true)
        lifecycleScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    contentResolver.openOutputStream(destinationUri)?.use { outStream ->
                        FileInputStream(sourceFile).use { inStream ->
                            val buffer = ByteArray(64 * 1024)
                            var read: Int
                            while (inStream.read(buffer).also { read = it } > 0) {
                                outStream.write(buffer, 0, read)
                            }
                            outStream.flush()
                        }
                    } ?: return@withContext false
                    true
                } catch (e: IOException) {
                    Log.e(TAG, "Failed to export update", e)
                    false
                }
            }
            uiState = uiState.copy(isExporting = false)
            emitSnackbar(
                getString(
                    if (success) R.string.updater_export_success else R.string.updater_export_failed
                )
            )
        }
    }

    private fun copyUpdateInfo() {
        val snapshot = uiState.updateSnapshot ?: return
        val summary = buildString {
            appendLine(snapshot.versionDateLabel)
            appendLine("${getString(R.string.updater_file_name_label)}: ${snapshot.fileName}")
            appendLine("${getString(R.string.updater_file_size_label)}: ${snapshot.fileSizeLabel}")
            append("ID: ${snapshot.downloadId}")
        }
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), summary))
        emitSnackbar(getString(R.string.updater_info_copied))
    }

    private fun shareUpdateInfo() {
        val snapshot = uiState.updateSnapshot ?: return
        val shareText = buildString {
            appendLine(snapshot.versionDateLabel)
            appendLine(snapshot.fileName)
            appendLine(snapshot.fileSizeLabel)
            if (snapshot.downloadUrl.isNotBlank()) {
                append(snapshot.downloadUrl)
            }
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, snapshot.versionDateLabel)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(sendIntent, getString(R.string.updater_share_info)))
    }

    private fun isActiveNetworkMetered(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return false
        return cm.isActiveNetworkMetered
    }

    private fun emitSnackbar(message: String) {
        snackbarEvent = SnackbarMessage(message = message)
    }

    private val isBatteryLevelOk: Boolean
        get() {
            val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent == null || !intent.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false)) {
                return true
            }
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 100)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val percent = Math.round(100f * level / scale)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val required = if ((plugged and BATTERY_PLUGGED_ANY) != 0) {
                resources.getInteger(R.integer.battery_ok_percentage_charging)
            } else {
                resources.getInteger(R.integer.battery_ok_percentage_discharging)
            }
            return percent >= required
        }

    companion object {
        private const val TAG = "UpdatesActivity"
        private const val BATTERY_PLUGGED_ANY =
            BatteryManager.BATTERY_PLUGGED_AC or
                BatteryManager.BATTERY_PLUGGED_USB or
                BatteryManager.BATTERY_PLUGGED_WIRELESS

        private val isScratchMounted: Boolean
            get() {
                return try {
                    Files.lines(Path.of("/proc/mounts")).use { lines ->
                        lines.anyMatch { line ->
                            val parts = line.split(" ").filter { it.isNotEmpty() }
                            parts.size > 1 && parts[1] == "/mnt/scratch"
                        }
                    }
                } catch (_: IOException) {
                    false
                }
            }
    }
}

private enum class StatusKind {
    UP_TO_DATE,
    AVAILABLE,
    DOWNLOADING,
    PAUSED,
    VERIFYING,
    VERIFIED,
    INSTALLING,
    READY_TO_REBOOT,
    ERROR,
}

private enum class UpdateAction {
    CHECK_UPDATES,
    DOWNLOAD,
    PAUSE,
    RESUME,
    RESUME_INSTALL,
    INSTALL,
    DELETE,
    CANCEL_INSTALLATION,
    REBOOT,
}

private data class ActionState(
    val action: UpdateAction,
    val enabled: Boolean,
)

private data class ProgressUiState(
    val fraction: Float,
    val indeterminate: Boolean,
    val paused: Boolean,
    val percentLabel: String,
    val detailLabel: String,
    val speedEtaLabel: String?,
)

private data class UpdateSnapshot(
    val downloadId: String,
    val version: String,
    val versionDateLabel: String,
    val fileName: String,
    val fileSizeLabel: String,
    val downloadUrl: String,
    val isLocalUpdate: Boolean,
    val status: UpdateStatus,
    val persistentStatus: Int,
)

private data class SnackbarMessage(
    val message: String,
    val id: Long = System.nanoTime(),
)

private data class UpdaterUiState(
    val isCheckingUpdates: Boolean = false,
    val checkFailed: Boolean = false,
    val isExporting: Boolean = false,
    val statusTitleRes: Int = R.string.system_up_to_date,
    val statusKind: StatusKind = StatusKind.UP_TO_DATE,
    val warningMessageRes: Int? = null,
    val updateSnapshot: UpdateSnapshot? = null,
    val progressState: ProgressUiState? = null,
    val showMeteredWarning: Boolean = false,
    val primaryAction: ActionState? = ActionState(UpdateAction.CHECK_UPDATES, enabled = true),
    val secondaryAction: ActionState? = null,
    val canExportUpdate: Boolean = false,
    val isBusy: Boolean = false,
    val androidVersion: String = Build.VERSION.RELEASE,
    val securityPatch: String = "",
    val currentBuildVersion: String = "",
    val lastCheckedText: String = "",
    val changelogMarkdown: String? = null,
    val isLoadingChangelog: Boolean = false,
)

private sealed interface UpdaterDialog {
    data object ImportInProgress : UpdaterDialog
    data object ImportFailure : UpdaterDialog
    data class ImportSuccess(val update: Update) : UpdaterDialog
    data class ConfirmDelete(val downloadId: String) : UpdaterDialog
    data class ConfirmInstall(val downloadId: String, val message: String) : UpdaterDialog
    data object ConfirmReboot : UpdaterDialog
    data object ConfirmCancelInstallation : UpdaterDialog
    data class ConfirmMeteredDownload(val downloadId: String, val isResume: Boolean) : UpdaterDialog
    data class InfoNotice(val title: String, val message: String) : UpdaterDialog
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdatesScreen(
    state: UpdaterUiState,
    activeDialog: UpdaterDialog?,
    showChangelogSheet: Boolean,
    snackbarEvent: SnackbarMessage?,
    onSnackbarConsumed: () -> Unit,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onImportLocalUpdate: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChangelog: () -> Unit,
    onDismissChangelog: () -> Unit,
    onPrimaryAction: (UpdateAction) -> Unit,
    onSecondaryAction: (UpdateAction) -> Unit,
    onExportUpdate: () -> Unit,
    onCopyUpdateInfo: () -> Unit,
    onShareUpdateInfo: () -> Unit,
    onDismissDialog: (UpdaterDialog) -> Unit,
    onConfirmDialog: (UpdaterDialog) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        snapAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()
    var overflowExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarEvent?.id) {
        if (snackbarEvent != null) {
            snackbarHostState.showSnackbar(snackbarEvent.message)
            onSnackbarConsumed()
        }
    }

    val containerColor = MaterialTheme.colorScheme.surfaceContainer
    val iconButtonShapes = IconButtonDefaults.shapes(
        shape = IconButtonDefaults.smallRoundShape,
        pressedShape = IconButtonDefaults.smallPressedShape,
    )
    val tonalIconColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.display_name),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = onNavigateBack,
                        shapes = iconButtonShapes,
                        colors = tonalIconColors,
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
                actions = {
                    FilledTonalIconButton(
                        onClick = onRefresh,
                        shapes = iconButtonShapes,
                        enabled = !state.isCheckingUpdates && !state.isBusy,
                        colors = tonalIconColors,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.check_for_update),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    FilledTonalIconButton(
                        onClick = onOpenSettings,
                        shapes = iconButtonShapes,
                        colors = tonalIconColors,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.menu_preferences),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        FilledTonalIconButton(
                            onClick = { overflowExpanded = true },
                            shapes = iconButtonShapes,
                            colors = tonalIconColors,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.updater_more_options),
                            )
                        }
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.local_update_import)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                                },
                                enabled = !state.isBusy,
                                onClick = {
                                    overflowExpanded = false
                                    onImportLocalUpdate()
                                },
                            )
                            if (state.canExportUpdate) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.updater_export_update)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.SaveAlt, contentDescription = null)
                                    },
                                    enabled = !state.isExporting,
                                    onClick = {
                                        overflowExpanded = false
                                        onExportUpdate()
                                    },
                                )
                            }
                            if (state.updateSnapshot != null) {
                                if (!state.updateSnapshot.isLocalUpdate) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.updater_changelog_title)) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Description, contentDescription = null)
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            onOpenChangelog()
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.updater_copy_info)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        onCopyUpdateInfo()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.updater_share_info)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Share, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        onShareUpdateInfo()
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_preferences)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Settings, contentDescription = null)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenSettings()
                                },
                            )
                        }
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
        bottomBar = {
            if (!state.isCheckingUpdates && (state.primaryAction != null || state.secondaryAction != null)) {
                UpdaterActionBar(
                    primaryAction = state.primaryAction,
                    secondaryAction = state.secondaryAction,
                    canExport = state.canExportUpdate,
                    isExporting = state.isExporting,
                    onPrimaryAction = onPrimaryAction,
                    onSecondaryAction = onSecondaryAction,
                    onExportUpdate = onExportUpdate,
                )
            }
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isCheckingUpdates,
            onRefresh = {
                if (!state.isBusy && !state.isCheckingUpdates) {
                    onRefresh()
                }
            },
            state = pullToRefreshState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = state.isCheckingUpdates,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StatusHeroCard(state = state)

                AnimatedVisibility(visible = state.warningMessageRes != null) {
                    state.warningMessageRes?.let { warningRes ->
                        WarningBannerCard(message = stringResource(warningRes))
                    }
                }

                AnimatedVisibility(visible = state.isExporting) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            ContainedLoadingIndicator(modifier = Modifier.size(36.dp))
                            Text(
                                text = stringResource(R.string.updater_exporting_update),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                if (!state.isCheckingUpdates && state.updateSnapshot != null) {
                    UpdateDetailsSection(
                        snapshot = state.updateSnapshot,
                        changelogMarkdown = state.changelogMarkdown,
                        isLoadingChangelog = state.isLoadingChangelog,
                        showChangelog = !state.updateSnapshot.isLocalUpdate &&
                            state.statusKind != StatusKind.READY_TO_REBOOT,
                        onOpenChangelog = onOpenChangelog,
                    )
                }

                AnimatedVisibility(visible = !state.isCheckingUpdates && state.showMeteredWarning) {
                    MeteredWarningCard()
                }

                if (!state.isCheckingUpdates) {
                    SystemInfoSection(state = state)
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showChangelogSheet) {
        ChangelogBottomSheet(
            markdown = state.changelogMarkdown,
            isLoading = state.isLoadingChangelog,
            versionLabel = state.updateSnapshot?.versionDateLabel,
            onDismiss = onDismissChangelog,
        )
    }

    if (activeDialog != null) {
        UpdaterDialogHost(
            dialog = activeDialog,
            onDismiss = { onDismissDialog(activeDialog) },
            onConfirm = { onConfirmDialog(activeDialog) },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatusHeroCard(state: UpdaterUiState) {
    val (heroIcon, badgeContainer, badgeContent) = when (state.statusKind) {
        StatusKind.UP_TO_DATE -> Triple(
            Icons.Rounded.CheckCircle,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        StatusKind.READY_TO_REBOOT -> Triple(
            Icons.Rounded.Verified,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        StatusKind.ERROR -> Triple(
            Icons.Rounded.ErrorOutline,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
        StatusKind.VERIFIED -> Triple(
            Icons.Rounded.InstallMobile,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        StatusKind.PAUSED -> Triple(
            Icons.Rounded.Pause,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        else -> Triple(
            Icons.Rounded.SystemUpdate,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceBright,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AnimatedContent(
                    targetState = state.isCheckingUpdates || state.statusKind == StatusKind.VERIFYING,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "heroIndicator",
                ) { showMorphLoader ->
                    if (showMorphLoader) {
                        ContainedLoadingIndicator(modifier = Modifier.size(56.dp))
                    } else {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = CircleShape,
                            color = badgeContainer,
                            contentColor = badgeContent,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = heroIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(state.statusTitleRes),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val subtitle = when {
                        state.isCheckingUpdates -> stringResource(R.string.header_android_version, state.androidVersion)
                        state.updateSnapshot != null -> state.updateSnapshot.versionDateLabel
                        state.currentBuildVersion.isNotBlank() -> state.currentBuildVersion
                        else -> stringResource(R.string.header_android_version, state.androidVersion)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            state.progressState?.let { progress ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (progress.indeterminate) {
                        LinearWavyProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        LinearWavyProgressIndicator(
                            progress = { progress.fraction },
                            modifier = Modifier.fillMaxWidth(),
                            amplitude = { if (progress.paused) 0f else 1f },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = progress.detailLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (progress.percentLabel.isNotEmpty()) {
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = progress.percentLabel,
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    if (!progress.speedEtaLabel.isNullOrBlank()) {
                        Text(
                            text = progress.speedEtaLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WarningBannerCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MeteredWarningCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.SignalCellularAlt,
                contentDescription = stringResource(R.string.update_over_metered_network_info),
                modifier = Modifier.padding(top = 2.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.update_over_metered_network_info),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
                Text(
                    text = stringResource(R.string.update_over_metered_network_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun UpdateDetailsSection(
    snapshot: UpdateSnapshot,
    changelogMarkdown: String?,
    isLoadingChangelog: Boolean,
    showChangelog: Boolean,
    onOpenChangelog: () -> Unit,
) {
    SectionHeader(title = stringResource(R.string.updater_update_details_header))

    val itemCount = if (showChangelog) 3 else 2
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        GroupedListItemCard(
            position = groupPositionFor(0, itemCount),
            leadingIcon = Icons.Rounded.Update,
            headline = snapshot.versionDateLabel,
            supporting = snapshot.fileName,
        )

        GroupedListItemCard(
            position = groupPositionFor(1, itemCount),
            leadingIcon = Icons.Rounded.Info,
            headline = stringResource(R.string.updater_file_size_label),
            supporting = snapshot.fileSizeLabel,
        )

        if (showChangelog) {
            val shape = groupedItemShape(groupPositionFor(2, itemCount))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .clickable(onClick = onOpenChangelog),
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceBright,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        modifier = Modifier.defaultMinSize(minHeight = 72.dp),
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.updater_changelog_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = if (isLoadingChangelog) {
                                    stringResource(R.string.updater_loading_changelog)
                                } else {
                                    stringResource(R.string.updater_view_full_changelog)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )

                    if (!changelogMarkdown.isNullOrBlank()) {
                        val previewLines = remember(changelogMarkdown) {
                            changelogMarkdown.lineSequence()
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .take(4)
                                .joinToString("\n")
                        }
                        if (previewLines.isNotBlank()) {
                            MarkdownTextView(
                                markdown = previewLines,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 56.dp, end = 20.dp, bottom = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemInfoSection(state: UpdaterUiState) {
    SectionHeader(title = stringResource(R.string.updater_system_info_header))

    val rows = buildList {
        if (state.currentBuildVersion.isNotBlank()) {
            add(
                Triple(
                    Icons.Rounded.SystemUpdate,
                    stringResource(R.string.updater_build_version_label),
                    state.currentBuildVersion,
                )
            )
        }
        add(
            Triple(
                Icons.Rounded.Android,
                stringResource(R.string.header_android_version, state.androidVersion),
                null,
            )
        )
        add(
            Triple(
                Icons.Rounded.Security,
                stringResource(R.string.header_android_security_patch, state.securityPatch),
                null,
            )
        )
        add(
            Triple(
                Icons.Rounded.Schedule,
                state.lastCheckedText,
                null,
            )
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        rows.forEachIndexed { index, (icon, headline, supporting) ->
            GroupedListItemCard(
                position = groupPositionFor(index, rows.size),
                leadingIcon = icon,
                headline = headline,
                supporting = supporting,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp),
    )
}

@Composable
private fun GroupedListItemCard(
    position: GroupPosition,
    leadingIcon: ImageVector,
    headline: String,
    supporting: String? = null,
) {
    val shape = groupedItemShape(position)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceBright,
    ) {
        ListItem(
            modifier = Modifier.defaultMinSize(minHeight = 72.dp),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            headlineContent = {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            supportingContent = supporting?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdaterActionBar(
    primaryAction: ActionState?,
    secondaryAction: ActionState?,
    canExport: Boolean,
    isExporting: Boolean,
    onPrimaryAction: (UpdateAction) -> Unit,
    onSecondaryAction: (UpdateAction) -> Unit,
    onExportUpdate: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (primaryAction != null) {
                Button(
                    onClick = { onPrimaryAction(primaryAction.action) },
                    shapes = ButtonDefaults.shapes(),
                    enabled = primaryAction.enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                ) {
                    Icon(
                        imageVector = actionIcon(primaryAction.action),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(actionLabelRes(primaryAction.action)),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            }

            if (secondaryAction != null || canExport) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (secondaryAction != null) {
                        OutlinedButton(
                            onClick = { onSecondaryAction(secondaryAction.action) },
                            shapes = ButtonDefaults.shapes(),
                            enabled = secondaryAction.enabled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = actionIcon(secondaryAction.action),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = stringResource(actionLabelRes(secondaryAction.action)))
                        }
                    }

                    if (canExport) {
                        FilledTonalButton(
                            onClick = onExportUpdate,
                            shapes = ButtonDefaults.shapes(),
                            enabled = !isExporting,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SaveAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = stringResource(R.string.updater_export_update))
                        }
                    }
                }
            }
        }
    }
}

private fun actionLabelRes(action: UpdateAction): Int = when (action) {
    UpdateAction.CHECK_UPDATES -> R.string.check_for_update
    UpdateAction.DOWNLOAD -> R.string.action_download
    UpdateAction.PAUSE -> R.string.action_pause
    UpdateAction.RESUME -> R.string.action_resume
    UpdateAction.RESUME_INSTALL -> R.string.resume_button
    UpdateAction.INSTALL -> R.string.action_install
    UpdateAction.DELETE -> R.string.action_delete
    UpdateAction.CANCEL_INSTALLATION -> R.string.action_cancel
    UpdateAction.REBOOT -> R.string.action_reboot
}

private fun actionIcon(action: UpdateAction): ImageVector = when (action) {
    UpdateAction.CHECK_UPDATES -> Icons.Rounded.Refresh
    UpdateAction.DOWNLOAD -> Icons.Rounded.Download
    UpdateAction.PAUSE -> Icons.Rounded.Pause
    UpdateAction.RESUME, UpdateAction.RESUME_INSTALL -> Icons.Rounded.PlayArrow
    UpdateAction.INSTALL -> Icons.Rounded.InstallMobile
    UpdateAction.DELETE -> Icons.Rounded.Delete
    UpdateAction.CANCEL_INSTALLATION -> Icons.Rounded.Cancel
    UpdateAction.REBOOT -> Icons.Rounded.RestartAlt
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChangelogBottomSheet(
    markdown: String?,
    isLoading: Boolean,
    versionLabel: String?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.updater_changelog_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
            if (!versionLabel.isNullOrBlank()) {
                Text(
                    text = versionLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ContainedLoadingIndicator(modifier = Modifier.size(48.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    MarkdownTextView(
                        markdown = markdown ?: stringResource(R.string.fetch_changelogs_failed),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownTextView(
    markdown: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    val context = LocalContext.current
    val markwon = remember(context) { Markwon.create(context) }
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val linkColor = MaterialTheme.colorScheme.primary.toArgb()

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setLineSpacing(0f, 1.25f)
                if (maxLines == Int.MAX_VALUE) {
                    movementMethod = LinkMovementMethod.getInstance()
                }
            }
        },
        update = { textView ->
            textView.setTextColor(textColor)
            textView.setLinkTextColor(linkColor)
            textView.maxLines = maxLines
            textView.ellipsize = if (maxLines != Int.MAX_VALUE) {
                TextUtils.TruncateAt.END
            } else {
                null
            }
            markwon.setMarkdown(textView, markdown)
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdaterDialogHost(
    dialog: UpdaterDialog,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val dialogShape = RoundedCornerShape(28.dp)
    val dialogContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh

    when (dialog) {
        UpdaterDialog.ImportInProgress -> {
            AlertDialog(
                onDismissRequest = {},
                shape = dialogShape,
                containerColor = dialogContainerColor,
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                ),
                title = {
                    Text(
                        text = stringResource(R.string.local_update_import),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ContainedLoadingIndicator(modifier = Modifier.size(44.dp))
                        Text(
                            text = stringResource(R.string.local_update_import_progress),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                },
                confirmButton = {},
            )
        }

        UpdaterDialog.ImportFailure -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = dialogShape,
                containerColor = dialogContainerColor,
                icon = { Icon(Icons.Rounded.ErrorOutline, contentDescription = null) },
                title = {
                    Text(
                        text = stringResource(R.string.local_update_import),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = { Text(stringResource(R.string.local_update_import_failure)) },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                },
            )
        }

        is UpdaterDialog.ImportSuccess -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = dialogShape,
                containerColor = dialogContainerColor,
                icon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                title = {
                    Text(
                        text = stringResource(R.string.local_update_import),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = {
                    Text(stringResource(R.string.local_update_import_success, dialog.update.version))
                },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(R.string.local_update_import_install))
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }

        is UpdaterDialog.ConfirmDelete -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = dialogShape,
                containerColor = dialogContainerColor,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.confirm_delete_dialog_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = { Text(stringResource(R.string.confirm_delete_dialog_message)) },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }

        is UpdaterDialog.ConfirmInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = dialogShape,
                containerColor = dialogContainerColor,
                icon = { Icon(Icons.Rounded.InstallMobile, contentDescription = null) },
                title = {
                    Text(
                        text = stringResource(R.string.apply_update_dialog_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = { Text(dialog.message) },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }

        UpdaterDialog.ConfirmReboot -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = dialogShape,
                containerColor = dialogContainerColor,
                icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
                title = {
                    Text(
                        text = stringResource(R.string.action_reboot),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = { Text(stringResource(R.string.reboot_installation_dialog_message)) },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }

        UpdaterDialog.ConfirmCancelInstallation -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = dialogShape,
                containerColor = dialogContainerColor,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = { Text(stringResource(R.string.cancel_installation_dialog_message)) },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }

        is UpdaterDialog.ConfirmMeteredDownload -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = dialogShape,
                containerColor = dialogContainerColor,
                icon = { Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null) },
                title = {
                    Text(
                        text = stringResource(R.string.update_over_metered_network_info),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = { Text(stringResource(R.string.update_over_metered_network_message)) },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(
                            stringResource(
                                if (dialog.isResume) R.string.action_resume else R.string.action_download
                            )
                        )
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }

        is UpdaterDialog.InfoNotice -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                shape = dialogShape,
                containerColor = dialogContainerColor,
                icon = { Icon(Icons.Rounded.Warning, contentDescription = null) },
                title = {
                    Text(
                        text = dialog.title,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = { Text(dialog.message) },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                },
            )
        }
    }
}
