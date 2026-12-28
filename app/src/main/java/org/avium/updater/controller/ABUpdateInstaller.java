/*
 * Copyright (C) 2017-2024 The LineageOS Project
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
package org.avium.updater.controller;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.ServiceSpecificException;
import android.os.UpdateEngine;
import android.os.UpdateEngineCallback;
import android.text.TextUtils;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.avium.updater.misc.Constants;
import org.avium.updater.misc.Utils;
import org.avium.updater.model.Update;
import org.avium.updater.model.UpdateStatus;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

class ABUpdateInstaller {

    private static final String TAG = "ABUpdateInstaller";

    private static final String PREF_INSTALLING_AB_ID = "installing_ab_id";
    private static final String PREF_INSTALLING_SUSPENDED_AB_ID = "installing_suspended_ab_id";

    private static ABUpdateInstaller sInstance = null;

    private final UpdaterController mUpdaterController;
    private final Context mContext;
    private final UpdateEngine mUpdateEngine;
    private String mDownloadId;
    private boolean mBound;

    private boolean mFinalizing;
    private int mProgress;

    private final UpdateEngineCallback mUpdateEngineCallback =
            new UpdateEngineCallback() {

                @Override
                public void onStatusUpdate(int status, float percent) {
                    Update update = mUpdaterController.getActualUpdate(mDownloadId);
                    if (update == null) {
                        // We read the id from a preference, the update could no longer exist.
                        // Never overwrite PREF_NEEDS_REBOOT_ID when mDownloadId is null.
                        if (mDownloadId != null) {
                            installationDone(
                                    status == UpdateEngine.UpdateStatusConstants.UPDATED_NEED_REBOOT);
                        }
                        return;
                    }

                    switch (status) {
                        case UpdateEngine.UpdateStatusConstants.DOWNLOADING:
                        case UpdateEngine.UpdateStatusConstants.FINALIZING: {
                            if (update.getStatus() != UpdateStatus.INSTALLING) {
                                update.setStatus(UpdateStatus.INSTALLING);
                                mUpdaterController.notifyUpdateChange(mDownloadId);
                            }
                            mProgress = Math.round(percent * 100);
                            update.setInstallProgress(mProgress);
                            mFinalizing =
                                    status == UpdateEngine.UpdateStatusConstants.FINALIZING;
                            update.setFinalizing(mFinalizing);
                            mUpdaterController.notifyInstallProgress(mDownloadId);
                        }
                        break;

                        case UpdateEngine.UpdateStatusConstants.UPDATED_NEED_REBOOT: {
                            installationDone(true);
                            update.setInstallProgress(0);
                            update.setStatus(UpdateStatus.INSTALLED);
                            mUpdaterController.notifyUpdateChange(mDownloadId);
                        }
                        break;

                        case UpdateEngine.UpdateStatusConstants.IDLE: {
                            // The service was restarted because we thought we were installing
                            // an update, but we aren't, so clear everything.
                            installationDone(false);
                        }
                        break;
                    }
                }

                @Override
                public void onPayloadApplicationComplete(int errorCode) {
                    if (errorCode != UpdateEngine.ErrorCodeConstants.SUCCESS) {
                        installationDone(false);
                        Update update = mUpdaterController.getActualUpdate(mDownloadId);
                        if (update != null) {
                            update.setInstallProgress(0);
                            update.setStatus(UpdateStatus.INSTALLATION_FAILED);
                            mUpdaterController.notifyUpdateChange(mDownloadId);
                        }
                    }
                }
            };

    private ABUpdateInstaller(Context context, UpdaterController updaterController) {
        mUpdaterController = updaterController;
        mContext = context.getApplicationContext();
        mUpdateEngine = new UpdateEngine();
    }

    static synchronized boolean isInstallingUpdate(Context context) {
        SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(context);
        return pref.getString(ABUpdateInstaller.PREF_INSTALLING_AB_ID, null) != null
                || pref.getString(Constants.PREF_NEEDS_REBOOT_ID, null) != null;
    }

    static synchronized boolean isInstallingUpdate(Context context, String downloadId) {
        SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(context);
        return downloadId.equals(pref.getString(ABUpdateInstaller.PREF_INSTALLING_AB_ID, null))
                || TextUtils.equals(
                pref.getString(Constants.PREF_NEEDS_REBOOT_ID, null), downloadId);
    }

    static synchronized boolean isInstallingUpdateSuspended(Context context) {
        SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(context);
        return pref.getString(ABUpdateInstaller.PREF_INSTALLING_SUSPENDED_AB_ID, null) != null;
    }

    static synchronized boolean isWaitingForReboot(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getString(Constants.PREF_NEEDS_REBOOT_ID, null) != null;
    }

    static synchronized boolean isWaitingForReboot(Context context, String downloadId) {
        String waitingId =
                PreferenceManager.getDefaultSharedPreferences(context)
                        .getString(Constants.PREF_NEEDS_REBOOT_ID, null);
        return waitingId != null && TextUtils.equals(waitingId, downloadId);
    }

    static synchronized ABUpdateInstaller getInstance(
            Context context, UpdaterController updaterController) {
        if (sInstance == null) {
            sInstance = new ABUpdateInstaller(context, updaterController);
        }
        return sInstance;
    }

    public void install(String downloadId) {
        if (isInstallingUpdate(mContext)) {
            Log.e(TAG, "Already installing an update");
            return;
        }

        mDownloadId = downloadId;

        Update update = mUpdaterController.getActualUpdate(mDownloadId);
        if (update == null || update.getFile() == null) {
            Log.e(TAG, "install: update or file is null for " + downloadId);
            markInstallationFailed(downloadId);
            return;
        }
        install(update.getFile(), downloadId);
    }

    private void markInstallationFailed(String downloadId) {
        if (downloadId == null) {
            return;
        }
        Update update = mUpdaterController.getActualUpdate(downloadId);
        if (update != null) {
            update.setStatus(UpdateStatus.INSTALLATION_FAILED);
            mUpdaterController.notifyUpdateChange(downloadId);
        }
    }

    public void install(File file, String downloadId) {
        if (file == null || !file.exists()) {
            Log.e(TAG, "The given update doesn't exist");
            markInstallationFailed(downloadId);
            return;
        }

        long offset;
        String[] headerKeyValuePairs;
        try (ZipFile zipFile = new ZipFile(file)) {
            offset = Utils.getZipEntryOffset(zipFile, Constants.AB_PAYLOAD_BIN_PATH);
            ZipEntry payloadPropEntry = zipFile.getEntry(Constants.AB_PAYLOAD_PROPERTIES_PATH);
            if (payloadPropEntry == null) {
                throw new IOException("Missing " + Constants.AB_PAYLOAD_PROPERTIES_PATH);
            }
            try (InputStream is = zipFile.getInputStream(payloadPropEntry);
                 InputStreamReader isr = new InputStreamReader(is);
                 BufferedReader br = new BufferedReader(isr)) {
                List<String> lines = new ArrayList<>();
                for (String line; (line = br.readLine()) != null; ) {
                    lines.add(line);
                }
                headerKeyValuePairs = lines.toArray(new String[0]);
            }
        } catch (IOException | IllegalArgumentException e) {
            Log.e(TAG, "Could not prepare " + file, e);
            markInstallationFailed(downloadId);
            return;
        }

        if (!mBound) {
            mBound = mUpdateEngine.bind(mUpdateEngineCallback);
            if (!mBound) {
                Log.e(TAG, "Could not bind");
                markInstallationFailed(downloadId);
                return;
            }
        }

        boolean enableABPerfMode =
                PreferenceManager.getDefaultSharedPreferences(mContext)
                        .getBoolean(Constants.PREF_AB_PERF_MODE, Constants.DEFAULT_AB_PERF_MODE);
        setPerformanceMode(enableABPerfMode);

        String zipFileUri = "file://" + file.getAbsolutePath();
        try {
            mUpdateEngine.applyPayload(zipFileUri, offset, 0, headerKeyValuePairs);
        } catch (ServiceSpecificException e) {
            if (e.errorCode == 66 /* kUpdateAlreadyInstalled */) {
                installationDone(true);
                Update installed = mUpdaterController.getActualUpdate(downloadId);
                if (installed != null) {
                    installed.setStatus(UpdateStatus.INSTALLED);
                    mUpdaterController.notifyUpdateChange(downloadId);
                }
                return;
            }
            Log.e(TAG, "applyPayload failed with errorCode=" + e.errorCode, e);
            installationDone(false);
            markInstallationFailed(downloadId);
            return;
        } catch (RuntimeException e) {
            Log.e(TAG, "applyPayload failed unexpectedly", e);
            installationDone(false);
            markInstallationFailed(downloadId);
            return;
        }

        Update actual = mUpdaterController.getActualUpdate(downloadId);
        if (actual != null) {
            actual.setStatus(UpdateStatus.INSTALLING);
            mUpdaterController.notifyUpdateChange(downloadId);
        }

        PreferenceManager.getDefaultSharedPreferences(mContext)
                .edit()
                .putString(PREF_INSTALLING_AB_ID, mDownloadId)
                .apply();
    }

    public void reconnect() {
        if (!isInstallingUpdate(mContext)) {
            Log.e(TAG, "reconnect: Not installing any update");
            return;
        }

        if (mBound) {
            return;
        }

        String installingId =
                PreferenceManager.getDefaultSharedPreferences(mContext)
                        .getString(PREF_INSTALLING_AB_ID, null);
        if (installingId == null) {
            // Installation already completed and is waiting for reboot; do not bind with a null
            // download ID, which would wipe PREF_NEEDS_REBOOT_ID on UPDATED_NEED_REBOOT.
            return;
        }
        mDownloadId = installingId;

        // We will get a status notification as soon as we are connected
        mBound = mUpdateEngine.bind(mUpdateEngineCallback);
        if (!mBound) {
            Log.e(TAG, "Could not bind");
        }
    }

    private void installationDone(boolean needsReboot) {
        String id = needsReboot ? mDownloadId : null;
        PreferenceManager.getDefaultSharedPreferences(mContext)
                .edit()
                .putString(Constants.PREF_NEEDS_REBOOT_ID, id)
                .remove(PREF_INSTALLING_AB_ID)
                .apply();
    }

    public void cancel() {
        if (!isInstallingUpdate(mContext)) {
            Log.e(TAG, "cancel: Not installing any update");
            return;
        }

        if (!mBound) {
            Log.e(TAG, "Not connected to update engine");
            return;
        }

        try {
            mUpdateEngine.cancel();
        } catch (RuntimeException e) {
            Log.e(TAG, "Failed to cancel update engine", e);
        }
        installationDone(false);

        Update update = mUpdaterController.getActualUpdate(mDownloadId);
        if (update != null) {
            update.setStatus(UpdateStatus.INSTALLATION_CANCELLED);
            mUpdaterController.notifyUpdateChange(mDownloadId);
        }
    }

    public void setPerformanceMode(boolean enable) {
        try {
            mUpdateEngine.setPerformanceMode(enable);
        } catch (RuntimeException e) {
            Log.e(TAG, "Failed to set performance mode", e);
        }
    }

    public void suspend() {
        if (!isInstallingUpdate(mContext)) {
            Log.e(TAG, "suspend: Not installing any update");
            return;
        }

        if (!mBound) {
            Log.e(TAG, "Not connected to update engine");
            return;
        }

        try {
            mUpdateEngine.suspend();
        } catch (RuntimeException e) {
            Log.e(TAG, "Failed to suspend update engine", e);
            return;
        }

        Update update = mUpdaterController.getActualUpdate(mDownloadId);
        if (update != null) {
            update.setStatus(UpdateStatus.INSTALLATION_SUSPENDED);
            mUpdaterController.notifyUpdateChange(mDownloadId);
        }

        PreferenceManager.getDefaultSharedPreferences(mContext)
                .edit()
                .putString(PREF_INSTALLING_SUSPENDED_AB_ID, mDownloadId)
                .apply();
    }

    public void resume() {
        if (!isInstallingUpdateSuspended(mContext)) {
            Log.e(TAG, "resume: No update is suspended");
            return;
        }

        if (!mBound) {
            Log.e(TAG, "Not connected to update engine");
            return;
        }

        try {
            mUpdateEngine.resume();
        } catch (RuntimeException e) {
            Log.e(TAG, "Failed to resume update engine", e);
            return;
        }

        Update update = mUpdaterController.getActualUpdate(mDownloadId);
        if (update != null) {
            update.setStatus(UpdateStatus.INSTALLING);
            mUpdaterController.notifyUpdateChange(mDownloadId);
            update.setInstallProgress(mProgress);
            update.setFinalizing(mFinalizing);
            mUpdaterController.notifyInstallProgress(mDownloadId);
        }

        PreferenceManager.getDefaultSharedPreferences(mContext)
                .edit()
                .remove(PREF_INSTALLING_SUSPENDED_AB_ID)
                .apply();
    }
}
