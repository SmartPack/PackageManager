/*
 * Copyright (C) 2021-2022 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.utils;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import android.widget.ProgressBar;

import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.serializables.PackageEntry;

import java.io.File;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;
import in.sunilpaulmathew.sCommon.FileUtils.sFileUtils;
import in.sunilpaulmathew.sCommon.PackageUtils.sPackageUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on January 12, 2020
 */
public class PackageData {

    private static List<PackageEntry> mRawData = null,  mRemovedData = null;

    public static boolean isTextMatched(String text, String searchText) {
        for (int a = 0; a < text.length() - searchText.length() + 1; a++) {
            if (searchText.equalsIgnoreCase(text.substring(a, a + searchText.length()))) {
                return true;
            }
        }
        return false;
    }

    public static int getSortingType(Context context) {
        return sCommonUtils.getInt("sort_apps", 0, context);
    }

    public static void makePackageFolder(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            if (getPackageDir(context).exists() && getPackageDir(context).isFile()) {
                sFileUtils.delete(getPackageDir(context));
            }
            sFileUtils.mkdir(getPackageDir(context));
        } else {
            if (!getPackageDir(context).exists()) {
                sFileUtils.mkdir(getPackageDir(context));
            }
        }

    }

    public static List<PackageEntry> getData(String searchTxt, int tabPosition, Context context) {
        List<PackageEntry> mData = new CopyOnWriteArrayList<>();
        if (getRawData() != null) {
            boolean mAppType;
            for (PackageEntry item : getRawData()) {
                if (tabPosition == 1) {
                    mAppType = (sPackageUtils.isSystemApp(item.getPackageName(), context));
                } else if (tabPosition == 2) {
                    mAppType = (!sPackageUtils.isSystemApp(item.getPackageName(), context));
                } else {
                    mAppType = true;
                }

                if (mAppType) {
                    if (searchTxt == null || (isTextMatched(item.getAppName(), searchTxt)
                            || isTextMatched(item.getPackageName(), searchTxt))) {
                        mData.add(item);
                    }
                }
                if (PackageData.getSortingType(context) == 4) {
                    mData.sort(Comparator.comparingLong(PackageEntry::getAPKSize));
                } else if (PackageData.getSortingType(context) == 3) {
                    mData.sort(Comparator.nullsLast(
                            Comparator.comparing(
                                    lhs -> lhs.getUpdatedTime(context),
                                    Comparator.nullsLast(Comparator.naturalOrder())
                            )
                    ));
                } else if (PackageData.getSortingType(context) == 2) {
                    mData.sort(Comparator.nullsLast(
                            Comparator.comparing(
                                    lhs -> lhs.getInstalledTime(context),
                                    Comparator.nullsLast(Comparator.naturalOrder())
                            )
                    ));
                } else if (PackageData.getSortingType(context) == 1) {
                    mData.sort((lhs, rhs) -> String.CASE_INSENSITIVE_ORDER.compare(lhs.getPackageName(), rhs.getPackageName()));
                } else {
                    mData.sort((lhs, rhs) -> String.CASE_INSENSITIVE_ORDER.compare(lhs.getAppName(), rhs.getAppName()));
                }
            }

            sCommonUtils.saveInt("showAppType", tabPosition, context);

            if (sCommonUtils.getBoolean("reverse_order", false, context)) {
                Collections.reverse(mData);
            }
        }
        return mData;
    }

    public static PackageInfo getPackageInfo(String packageName, Context context) {
        try {
            return context.getPackageManager().getPackageInfo(packageName, PackageManager.GET_PERMISSIONS);
        } catch (Exception ignored) {
        }
        return null;
    }

    public static File getPackageDir(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    context.getString(R.string.app_name));
        } else {
            return new File(Environment.getExternalStorageDirectory(), "Package_Manager");
        }
    }

    public static void clearAppSettings(String packageID) {
        if (new RootShell().rootAccess()) {
            new RootShell().runCommand("pm clear " + packageID);
        } else {
            new ShizukuShell().runCommand("pm clear " + packageID);
        }
    }

    public static long getBundleSize(String path) {
        long size = 0;
        for (String mSplit : SplitAPKInstaller.splitApks(path)) {
            size += new File(path, mSplit).length();
        }
        return size;
    }

    public static List<PackageEntry> getRawData() {
        return mRawData;
    }

    public static List<PackageEntry> getRemovedPackagesData() {
        return mRemovedData;
    }

    public static void generateData(ProgressBar progressBar, Context context) {
        mRawData = new CopyOnWriteArrayList<>();
        mRemovedData = new CopyOnWriteArrayList<>();
        PackageManager pm = context.getPackageManager();
        List<ApplicationInfo> packages = pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES);
        if (progressBar != null) {
            if (progressBar.isIndeterminate()) {
                progressBar.setIndeterminate(false);
            }
            progressBar.setMax(packages.size());
        }
        for (ApplicationInfo packageInfo: packages) {
            if (packageInfo != null) {
                boolean disabled = !packageInfo.enabled;
                boolean removed = (packageInfo.flags & ApplicationInfo.FLAG_INSTALLED) == 0;
                String appName = pm.getApplicationLabel(packageInfo).toString();
                String apkPath = packageInfo.sourceDir;
                if (removed) {
                    mRemovedData.add(new PackageEntry(
                            packageInfo.packageName,
                            appName,
                            apkPath,
                            true)
                    );
                } else {
                    mRawData.add(new PackageEntry(
                            packageInfo.packageName,
                            appName + (disabled ? " (Disabled)" : ""),
                            apkPath,
                            false)
                    );
                }
                if (progressBar != null) {
                    if (progressBar.getProgress() < packages.size()) {
                        progressBar.setProgress(progressBar.getProgress() + 1);
                    } else {
                        progressBar.setProgress(0);
                    }
                }
            }
        }
    }

    public static void setSortingType(int value, Context context) {
        sCommonUtils.saveInt("sort_apps", value, context);
    }

}