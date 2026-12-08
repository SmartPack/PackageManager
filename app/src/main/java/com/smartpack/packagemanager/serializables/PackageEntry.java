/*
 * Copyright (C) 2021-2022 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.serializables;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import androidx.cardview.widget.CardView;

import java.io.File;
import java.io.Serializable;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import in.sunilpaulmathew.sCommon.ThemeUtils.sThemeUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on February 10, 2020
 */
public class PackageEntry implements Serializable {

    private boolean mSystemApp, mUpdatedSystemApp;
    private boolean mUserApp;
    private Drawable mAppIcon;
    private final boolean removed;
    private final String mPackageName, mAppName, mAPKPath;
    private int category;

    public PackageEntry(String packageName, String appName, String apkPath, boolean removed) {
        this.mPackageName = packageName;
        this.mAppName = appName;
        this.mAPKPath = apkPath;
        this.removed = removed;
    }

    public boolean isRemoved() {
        return removed;
    }

    public boolean isSystemApp() {
        return mSystemApp;
    }

    public boolean isUpdatedSystemApp() {
        return mUpdatedSystemApp;
    }

    public boolean isUserApp() {
        return mUserApp;
    }

    public Drawable getAppIcon() {
        return mAppIcon;
    }

    public Intent launchIntent(Context context) {
        return context.getPackageManager().getLaunchIntentForPackage(mPackageName);
    }

    public String getSourceDir() {
        return mAPKPath;
    }

    public String getPackageName() {
        return mPackageName;
    }

    public String getAppName() {
        return mAppName;
    }

    public long getAPKSize() {
        return new File(mAPKPath).length();
    }

    public long getInstalledTime(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(mPackageName, 0);
            return info.firstInstallTime;
        } catch (PackageManager.NameNotFoundException e) {
            return 0L;
        }
    }

    public long getUpdatedTime(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(mPackageName, 0);
            return info.lastUpdateTime;
        } catch (PackageManager.NameNotFoundException e) {
            return 0L;
        }
    }

    public int getBackgroundColor(int category, Context context) {
        boolean dark = sThemeUtils.isDarkTheme(context);
        String hexColor;

        switch (category) {
            case 4:
                hexColor = dark ? "#241818" : "#FDF2F2";
                break;
            case 3:
                hexColor = dark ? "#2A2D34" : "#E2E8F0";
                break;
            case 2:
                hexColor = dark ? "#11262C" : "#E6F6F9";
                break;
            case 1:
                hexColor = dark ? "#262016" : "#FFFBEB";
                break;
            default:
                hexColor = dark ? "#1C1F26" : "#F8FAFC";
                break;
        }
        return Color.parseColor(hexColor);
    }

    public void loadAppIcon(CardView cardView, ImageView view) {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Handler handler = new Handler(Looper.getMainLooper());
            executor.execute(() -> {

                PackageManager pm = view.getContext().getPackageManager();
                ApplicationInfo ai = null;

                try {
                    if (!removed) {
                        ai = pm.getApplicationInfo(mPackageName, 0);
                    } else if (mAPKPath != null) {
                        PackageInfo pi = pm.getPackageArchiveInfo(mAPKPath, 0);
                        if (pi != null) {
                            ai = pi.applicationInfo;
                            Objects.requireNonNull(ai).sourceDir = mAPKPath;
                            ai.publicSourceDir = mAPKPath;
                        }
                    }

                    if (ai != null) {
                        boolean enabled = ai.enabled;
                        boolean debuggable = (ai.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
                        mAppIcon = pm.getApplicationIcon(ai);
                        mSystemApp = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                        mUpdatedSystemApp = (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
                        mUserApp = !mSystemApp && !mUpdatedSystemApp;

                        if (removed) {
                            category = 4;
                        } else if (!enabled) {
                            category = 3;
                        } else if (debuggable) {
                            category = 2;
                        } else if (mSystemApp || mUpdatedSystemApp) {
                            category = 1;
                        } else {
                            category = 0;
                        }
                    }
                } catch (PackageManager.NameNotFoundException ignored) {
                }

                handler.post(() -> {
                    view.setImageDrawable(mAppIcon);
                    cardView.setCardBackgroundColor(getBackgroundColor(category, cardView.getContext()));
                    if (category == 2) {
                        cardView.setAlpha(0.6f);
                    } else {
                        cardView.setAlpha(1.0f);
                    }
                });
            });
        }
    }

}