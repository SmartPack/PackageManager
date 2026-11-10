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

import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.dialogs.InfoDialog;
import com.smartpack.packagemanager.dialogs.ProgressDialog;
import com.smartpack.packagemanager.utils.FileUtils;
import com.smartpack.packagemanager.utils.PackageData;

import java.io.File;
import java.io.IOException;

import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;
import in.sunilpaulmathew.sCommon.CommonUtils.sExecutor;
import in.sunilpaulmathew.sCommon.FileUtils.sFileUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on February 12, 2023
 */
public class SaveToDownloadsTasks extends sExecutor {

    private final Activity mActivity;
    private final File mSource;
    private final String mPackageName;
    private static ProgressDialog mProgressDialog;

    public SaveToDownloadsTasks(File source, String packageName, Activity activity) {
        this.mSource = source;
        this.mPackageName = packageName;
        this.mActivity = activity;

    }

    @Override
    public void onPreExecute() {
        mProgressDialog = new ProgressDialog(mActivity);
        mProgressDialog.setIcon(R.mipmap.ic_launcher);
        mProgressDialog.setTitle(R.string.preparing_message);
        mProgressDialog.show();
    }

    @Override
    public void doInBackground() {
        PackageData.makePackageFolder(mActivity);
        File mParentFile = new File(PackageData.getPackageDir(mActivity), mPackageName);
        if (!mParentFile.exists()) {
            sFileUtils.mkdir(mParentFile);
        }
        FileUtils FileUtils = new FileUtils(new File(mParentFile, mSource.getName()), mProgressDialog);
        try {
            FileUtils.copy(mSource.getAbsolutePath());
        } catch (IOException ignored) {}
    }

    @SuppressLint("StringFormatInvalid")
    @Override
    public void onPostExecute() {
        if (mActivity.isFinishing() || mActivity.isDestroyed()) return;
        mProgressDialog.dismiss();
        new InfoDialog(sCommonUtils.getDrawable(R.mipmap.ic_launcher, mActivity), mActivity.getString(R.string.export_success_message,"Downloads -> " + mActivity.getString(R.string.app_name) + " -> " + mPackageName), mActivity);
    }

}