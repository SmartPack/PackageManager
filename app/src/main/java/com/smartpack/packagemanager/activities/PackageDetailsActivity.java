/*
 * Copyright (C) 2021-2022 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.activities;

import android.annotation.SuppressLint;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.android.material.textview.MaterialTextView;
import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.adapters.PagerAdapter;
import com.smartpack.packagemanager.fragments.ActivitiesFragment;
import com.smartpack.packagemanager.fragments.AppOpsFragment;
import com.smartpack.packagemanager.fragments.ManifestFragment;
import com.smartpack.packagemanager.fragments.PackageInfoFragment;
import com.smartpack.packagemanager.fragments.PermissionsFragment;
import com.smartpack.packagemanager.fragments.SplitApksFragment;
import com.smartpack.packagemanager.utils.AppOps;
import com.smartpack.packagemanager.utils.PackageDetails;
import com.smartpack.packagemanager.utils.RootShell;
import com.smartpack.packagemanager.utils.ShizukuShell;
import com.smartpack.packagemanager.utils.SplitAPKInstaller;

import java.io.File;

import in.sunilpaulmathew.sCommon.APKUtils.sAPKUtils;
import in.sunilpaulmathew.sCommon.PackageUtils.sPackageUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on September 22, 2020
 */
public class PackageDetailsActivity extends BaseActivity {

    public static final String APP_NAME_INTENT = "app_name", SYSTEM_APP = "systemApp", UPDATED_SYSTEM_APP = "systemAppUpdated", LAUNCHER_INTENT = "launcher", PACKAGE_NAME_INTENT = "package_name", APK_PICKED = "apk_picked";
    private TabLayout mTabLayout;

    @SuppressLint("StringFormatInvalid")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentViewWithInsets(R.layout.activity_package_details, R.id.layout_root);

        AppCompatImageView mAppIcon = findViewById(R.id.app_image);
        MaterialTextView mAppName = findViewById(R.id.app_title);
        MaterialTextView mVersion = findViewById(R.id.version_text);
        mTabLayout = findViewById(R.id.tab_Layout);
        ViewPager2 mViewPager = findViewById(R.id.view_pager);

        String packageName = getIntent().getStringExtra(PACKAGE_NAME_INTENT);
        String appName = getIntent().getStringExtra(APP_NAME_INTENT);
        boolean systemApp = getIntent().getBooleanExtra(SYSTEM_APP, false);
        boolean updatedSystemApp = getIntent().getBooleanExtra(UPDATED_SYSTEM_APP, false);
        boolean launchable = getIntent().getBooleanExtra(LAUNCHER_INTENT, false);
        boolean apkPicked = getIntent().getBooleanExtra(APK_PICKED, false);

        mAppIcon.setImageDrawable(sPackageUtils.getAppIcon(packageName, this));
        mAppName.setText(appName);
        mVersion.setText(getString(R.string.version, sAPKUtils.getVersionName(sPackageUtils.getSourceDir(packageName, this), this)));

        PagerAdapter adapter = new PagerAdapter(this);
        adapter.addFragment(PackageInfoFragment.newInstance(appName, packageName, systemApp, updatedSystemApp, launchable), getString(R.string.app_info));
        if (new File(sPackageUtils.getSourceDir(packageName, this)).getName().equals("base.apk") && SplitAPKInstaller.splitApks(sPackageUtils.getParentDir(packageName, this)).size() > 1) {
            adapter.addFragment(SplitApksFragment.newInstance(packageName), getString(R.string.split_apk));
        }
        if (!PackageDetails.getPermissions(packageName, this).isEmpty()) {
            adapter.addFragment(PermissionsFragment.newInstance(packageName, apkPicked), getString(R.string.permissions));
        }
        if ((new RootShell().rootAccess() || new ShizukuShell().isReady()) && !AppOps.getOps(packageName).isEmpty()) {
            adapter.addFragment(AppOpsFragment.newInstance(packageName), getString(R.string.operations));
        }
        if (!PackageDetails.getActivities(packageName, this).isEmpty()) {
            adapter.addFragment(ActivitiesFragment.newInstance(packageName), getString(R.string.activities));
        }
        adapter.addFragment(ManifestFragment.newInstance(packageName, apkPicked), getString(R.string.manifest));

        mViewPager.setAdapter(adapter);
        new TabLayoutMediator(mTabLayout, mViewPager,
                (tab, position) -> tab.setText(adapter.getPageTitle(position))
        ).attach();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration configuration) {
        super.onConfigurationChanged(configuration);

        for (int i=0; i<mTabLayout.getTabCount(); i++) {
            Fragment fragment = getSupportFragmentManager().findFragmentByTag("f" + i);
            if (fragment != null) {
                if (fragment instanceof PackageInfoFragment) {
                    ((PackageInfoFragment) fragment).handleOrientationChange(configuration);
                } else if (fragment instanceof SplitApksFragment) {
                    ((SplitApksFragment) fragment).handleOrientationChange(configuration);
                } else if (fragment instanceof PermissionsFragment) {
                    ((PermissionsFragment) fragment).handleOrientationChange(configuration);
                } else if (fragment instanceof ActivitiesFragment) {
                    ((ActivitiesFragment) fragment).handleOrientationChange(configuration);
                } else if (fragment instanceof AppOpsFragment) {
                    ((AppOpsFragment) fragment).handleOrientationChange(configuration);
                }
            }
        }
    }

}