/*
 * Copyright (C) 2021-2022 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.utils.tasks;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.Drawable;

import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.dialogs.InfoDialog;
import com.smartpack.packagemanager.dialogs.ProgressDialog;
import com.smartpack.packagemanager.utils.PackageData;
import com.smartpack.packagemanager.utils.RootShell;
import com.smartpack.packagemanager.serializables.PackageEntry;
import com.smartpack.packagemanager.utils.ShizukuShell;
import com.smartpack.packagemanager.utils.Utils;

import in.sunilpaulmathew.sCommon.CommonUtils.sExecutor;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on February 12, 2023
 */
public class UninstallSystemAppsTasks extends sExecutor {

    private final Activity mActivity;
    private final Drawable mIcon;
    private final String mAppName, mPackageName;
    private static final RootShell mRootShell = new RootShell();
    private static final ShizukuShell mShizukuShell = new ShizukuShell();
    private ProgressDialog mProgressDialog;
    private String result;

    public UninstallSystemAppsTasks(String packageName, String appName, Drawable icon, Activity activity) {
        this.mPackageName = packageName;
        this.mAppName = appName;
        this.mIcon = icon;
        this.mActivity = activity;
    }

    @SuppressLint("StringFormatInvalid")
    @Override
    public void onPreExecute() {
        mProgressDialog = new ProgressDialog(mActivity);
        mProgressDialog.setIcon(mIcon);
        mProgressDialog.setTitle(mActivity.getString(R.string.uninstall_summary, mAppName));
        mProgressDialog.show();
    }

    @Override
    public void doInBackground() {
        String cmd = "pm uninstall --user " + Utils.getUserID() + " " + mPackageName;
        if (mRootShell.rootAccess()) {
            result = mRootShell.runAndGetOutput(cmd);
        } else {
            result = mShizukuShell.runAndGetOutput(cmd);
        }
        if (result.trim().equalsIgnoreCase("success")) {
            PackageEntry packageItems = PackageData.getRawData().stream()
                    .filter(item -> mPackageName.equals(item.getPackageName()))
                    .findFirst()
                    .orElse(null);
            if (packageItems != null) {
                PackageData.getRawData().remove(packageItems);
                PackageData.getRemovedPackagesData().add(new PackageEntry(packageItems.getPackageName(), packageItems.getAppName(), packageItems.getSourceDir(), true));
            }
        }
    }

    @Override
    public void onPostExecute() {
        if (mActivity.isFinishing() || mActivity.isDestroyed()) return;
        mProgressDialog.dismiss();
        if (result != null && !result.trim().isEmpty() && !result.trim().equalsIgnoreCase("success")) {
            new InfoDialog(mIcon, result.trim(), mActivity);
        } else {
            Intent intent = new Intent();
            intent.putExtra("packageName", mPackageName);
            intent.putExtra("packageRemoved", true);
            mActivity.setResult(Activity.RESULT_OK, intent);
            mActivity.finish();
        }
    }

}