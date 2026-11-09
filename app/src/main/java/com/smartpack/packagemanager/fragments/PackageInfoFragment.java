/*
 * Copyright (C) 2021-2022 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.fragments;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.apk.axml.APKParser;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smartpack.packagemanager.BuildConfig;
import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.adapters.PackageInfoAdapter;
import com.smartpack.packagemanager.adapters.PackageOptionsAdapter;
import com.smartpack.packagemanager.dialogs.BottomMenuDialog;
import com.smartpack.packagemanager.dialogs.InfoDialog;
import com.smartpack.packagemanager.utils.AppSettings;
import com.smartpack.packagemanager.utils.PackageData;
import com.smartpack.packagemanager.utils.PackageDetails;
import com.smartpack.packagemanager.serializables.MenuEntry;
import com.smartpack.packagemanager.serializables.PackageInfoEntry;
import com.smartpack.packagemanager.serializables.PackageOptionsEntry;
import com.smartpack.packagemanager.utils.RootShell;
import com.smartpack.packagemanager.utils.ShizukuShell;
import com.smartpack.packagemanager.utils.SplitAPKInstaller;
import com.smartpack.packagemanager.utils.tasks.DisableAppTasks;
import com.smartpack.packagemanager.utils.tasks.ExploreAPKTasks;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import in.sunilpaulmathew.sCommon.APKUtils.sAPKUtils;
import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;
import in.sunilpaulmathew.sCommon.FileUtils.sFileUtils;
import in.sunilpaulmathew.sCommon.PackageUtils.sPackageUtils;
import in.sunilpaulmathew.sCommon.PermissionUtils.sPermissionUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on February 16, 2021
 */
public class PackageInfoFragment extends Fragment {

    private boolean mLaunchIntent = false, mRootOrShizuku = false, mSystemApp = false, mUpdatedSystemApp = false;
    private RecyclerView mPackageInfo;
    private String mAppName, mPackageName;

    public PackageInfoFragment() {
    }

    public static PackageInfoFragment newInstance(String appName, String packageName, boolean systemApp, boolean updatedSystemApp, boolean launchIntent) {
        PackageInfoFragment fragment = new PackageInfoFragment();

        Bundle args = new Bundle();
        args.putString("appNameIntent", appName);
        args.putString("packageNameIntent", packageName);
        args.putBoolean("isSystemApp", systemApp);
        args.putBoolean("isUpdatedSystemApp", updatedSystemApp);
        args.putBoolean("launchIntent", launchIntent);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mAppName = getArguments().getString("appNameIntent");
            mPackageName = getArguments().getString("packageNameIntent");
            mSystemApp = getArguments().getBoolean("isSystemApp");
            mUpdatedSystemApp = getArguments().getBoolean("isUpdatedSystemApp");
            mLaunchIntent = getArguments().getBoolean("launchIntent");
            mRootOrShizuku = new RootShell().rootAccess() || new ShizukuShell().isReady();
        }
    }

    @SuppressLint("StringFormatInvalid")
    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View mRootView = inflater.inflate(R.layout.fragment_packageinfo, container, false);

        RecyclerView mPackageOptions = mRootView.findViewById(R.id.package_options);
        mPackageInfo = mRootView.findViewById(R.id.recycler_view);

        List<PackageInfoEntry> packageInfo = getPackageInfoData();

        PackageOptionsAdapter mPackageOptionsAdapter;
        PackageInfoAdapter mPackageInfoAdapter;
        mPackageOptions.setLayoutManager(new LinearLayoutManager(requireActivity(), LinearLayoutManager.HORIZONTAL, false));

        GridLayoutManager layoutManager = new GridLayoutManager(requireActivity(), AppSettings.getSpanCount(getResources().getConfiguration()));
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                int currentSpanCount = layoutManager.getSpanCount();
                int requestedSpan = (Objects.equals(packageInfo.get(position).getTitle(), getString(R.string.certificate))) ? currentSpanCount : 1;
                return Math.min(requestedSpan, currentSpanCount);
            }
        });

        mPackageInfo.setLayoutManager(layoutManager);

        Drawable appIcon = sPackageUtils.getAppIcon(mPackageName, requireActivity());

        mPackageOptionsAdapter = new PackageOptionsAdapter(getPackageOptionsData(), (position, v) -> {
            switch (getPackageOptionsData().get(position).getPosition()) {
                case 0:
                    if (mPackageName.equals(BuildConfig.APPLICATION_ID)) {
                        sCommonUtils.toast(getString(R.string.open_message), requireActivity()).show();
                    } else {
                        Intent launchIntent = requireActivity().getPackageManager().getLaunchIntentForPackage(mPackageName);
                        if (launchIntent != null) {
                            startActivity(launchIntent);
                        } else {
                            sCommonUtils.toast(getString(R.string.open_failed, mAppName), requireActivity()).show();
                        }
                    }
                    break;
                case 1:
                    new ExploreAPKTasks(mPackageName, sPackageUtils.getSourceDir(mPackageName, requireActivity()), requireActivity()).execute();
                    break;
                case 2:
                    new MaterialAlertDialogBuilder(requireActivity())
                            .setIcon(appIcon)
                            .setTitle(mAppName)
                            .setMessage(mAppName + " " + getString(R.string.disable_message,
                                    sPackageUtils.isEnabled(mPackageName, requireActivity()) ?
                                            getString(R.string.disabled) : getString(R.string.enabled)))
                            .setCancelable(false)
                            .setNegativeButton(getString(R.string.cancel), (dialog, id) -> {
                            })
                            .setPositiveButton(getString(R.string.yes), (dialog, id) -> new DisableAppTasks(mAppName, mPackageName, requireActivity()).execute())
                            .show();
                    break;
                case 3:
                    if (mPackageName.equals(BuildConfig.APPLICATION_ID)) {
                        sCommonUtils.toast(getString(R.string.uninstall_nope), requireActivity()).show();
                    } else {
                        if (mSystemApp || mUpdatedSystemApp) {
                            PackageDetails.uninstallSystemApp(mPackageName, mAppName, appIcon, requireActivity());
                        } else {
                            Intent intent = new Intent();
                            intent.putExtra("packageName", mPackageName);
                            requireActivity().setResult(Activity.RESULT_OK, intent);
                            requireActivity().finish();
                        }
                    }
                    break;
                default:
                    Intent settings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    Uri uri = Uri.fromParts("package", mPackageName, null);
                    settings.setData(uri);
                    startActivity(settings);
                    requireActivity().finish();
                    break;
            }
        });

        mPackageInfoAdapter = new PackageInfoAdapter(packageInfo, (position, v) -> {
            if (position == 0) {
                List<MenuEntry> menuItems = new ArrayList<>();
                menuItems.add(new MenuEntry(v.getContext().getString(R.string.search_market_message, v.getContext().getString(R.string.playstore)), R.drawable.ic_playstore, 0));
                menuItems.add(new MenuEntry(v.getContext().getString(R.string.search_market_message, v.getContext().getString(R.string.fdroid)), R.drawable.ic_fdroid,1));
                menuItems.add(new MenuEntry(v.getContext().getString(R.string.export_details), R.drawable.ic_rate, 2));

                new BottomMenuDialog(menuItems, appIcon, null, mAppName, mPackageName, v.getContext()) {
                    @Override
                    public void onMenuItemClicked(int menuID) {
                        switch (menuID) {
                            case 0:
                                sCommonUtils.launchUrl("https://play.google.com/store/apps/details?id=" + mPackageName, requireActivity());
                                break;
                            case 1:
                                sCommonUtils.launchUrl("https://f-droid.org/packages/" + mPackageName, requireActivity());
                                break;
                            case 2:
                                if (Build.VERSION.SDK_INT < 29 && sPermissionUtils.isPermissionDenied(android.Manifest.permission.WRITE_EXTERNAL_STORAGE, requireActivity())) {
                                    requestPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
                                } else {
                                    PackageData.makePackageFolder(requireActivity());
                                    File mJSON = new File(PackageData.getPackageDir(requireActivity()), mPackageName + "_" + sAPKUtils.getVersionCode(
                                            sPackageUtils.getSourceDir(mPackageName, requireActivity()), requireActivity()) + ".json");
                                    sFileUtils.create(Objects.requireNonNull(PackageDetails.getPackageDetails(mPackageName, requireActivity())).toString(), mJSON);

                                    new InfoDialog(appIcon, getString(R.string.export_details_message, "Downloads -> " + getString(R.string.app_name) + " -> " + mJSON.getName()), requireActivity());
                                }
                                break;
                        }
                    }
                };
            } else if (position == 1) {
                if (Build.VERSION.SDK_INT < 29 && sPermissionUtils.isPermissionDenied(android.Manifest.permission.WRITE_EXTERNAL_STORAGE, requireActivity())) {
                    requestPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
                } else {
                    PackageDetails.exportApp(mAppName, mPackageName, sPackageUtils.getSourceDir(mPackageName, requireActivity()), appIcon, requireActivity());
                }
            } else if (position == 2) {
                new MaterialAlertDialogBuilder(requireActivity())
                        .setIcon(appIcon)
                        .setTitle(mAppName)
                        .setMessage(getString(R.string.reset_message, mAppName))
                        .setNegativeButton(R.string.cancel, (dialog, id) -> {
                        })
                        .setPositiveButton(R.string.yes, (dialog, id) ->
                                PackageData.clearAppSettings(mPackageName)
                        ).show();
            }
        });

        mPackageOptions.setAdapter(mPackageOptionsAdapter);
        mPackageInfo.setAdapter(mPackageInfoAdapter);

        requireActivity().getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isAdded()) return;
                requireActivity().finish();
            }
        });

        return mRootView;
    }

    @SuppressLint("StringFormatInvalid")
    private List<PackageInfoEntry> getPackageInfoData() {
        List<PackageInfoEntry> mPackageInfoItems = new ArrayList<>();
        boolean mAppBundle = new File(sPackageUtils.getSourceDir(mPackageName, requireActivity())).getName().equals("base.apk") && SplitAPKInstaller
                .splitApks(sPackageUtils.getParentDir(mPackageName, requireActivity())).size() > 1;
        mPackageInfoItems.add(new PackageInfoEntry(getString(R.string.package_id), mPackageName, null, null,
                getString(R.string.more), sCommonUtils.getDrawable(R.drawable.ic_dots, requireActivity())));
        mPackageInfoItems.add(new PackageInfoEntry(getString(mAppBundle ? R.string.bundle_path : R.string.apk_path), sPackageUtils.getParentDir(
                mPackageName, requireActivity()), null, mAppBundle ? getString(R.string.size_bundle, sAPKUtils.getAPKSize(PackageData
                .getBundleSize(sPackageUtils.getParentDir(mPackageName, requireActivity())))) : getString(R.string.size_apk,
                sAPKUtils.getAPKSize(new File(sPackageUtils.getSourceDir(mPackageName, requireActivity())).length())), getString(R.string.export), sCommonUtils.getDrawable(
                R.drawable.ic_download, requireActivity())));
        if (mRootOrShizuku) {
            mPackageInfoItems.add(new PackageInfoEntry(getString(R.string.data_dir), sPackageUtils.getDataDir(mPackageName, requireActivity()), null, null,
                    getString(R.string.reset), sCommonUtils.getDrawable(R.drawable.ic_reset, requireActivity())));
        } else {
            mPackageInfoItems.add(new PackageInfoEntry(getString(R.string.data_dir), sPackageUtils.getDataDir(mPackageName, requireActivity()), null));
        }
        mPackageInfoItems.add(new PackageInfoEntry(getString(R.string.native_lib), null, sPackageUtils.getNativeLibDir(mPackageName, requireActivity())));
        mPackageInfoItems.add(new PackageInfoEntry(getString(R.string.date_installation), null, getString(R.string.date_installed, sPackageUtils.getInstalledDate(
                mPackageName, requireActivity())) + "\n" + getString(R.string.date_updated, sPackageUtils.getUpdatedDate(mPackageName,
                requireActivity()))));
        try {
            mPackageInfoItems.add(new PackageInfoEntry(getString(R.string.certificate), null, APKParser.getCertificateDetails(sPackageUtils.getSourceDir(
                    mPackageName, requireActivity()), requireActivity()).trim()));
        } catch (Exception ignored) {
        }
        return mPackageInfoItems;
    }

    private List<PackageOptionsEntry> getPackageOptionsData() {
        List<PackageOptionsEntry> mPackageOptionsItems = new ArrayList<>();
        if (mLaunchIntent && sPackageUtils.isEnabled(mPackageName, requireActivity())) {
            mPackageOptionsItems.add(new PackageOptionsEntry(sCommonUtils.getDrawable(R.drawable.ic_open, requireActivity()), getString(R.string.open), 0));
        }
        mPackageOptionsItems.add(new PackageOptionsEntry(sCommonUtils.getDrawable(R.drawable.ic_explore, requireActivity()), getString(R.string.explore), 1));
        if (mRootOrShizuku) {
            mPackageOptionsItems.add(new PackageOptionsEntry(sCommonUtils.getDrawable(R.drawable.ic_disable, requireActivity()), getString(sPackageUtils.isEnabled(
                    mPackageName, requireActivity()) ? R.string.disable : R.string.enable), 2));
        }
        mPackageOptionsItems.add(new PackageOptionsEntry(sCommonUtils.getDrawable(R.drawable.ic_delete, requireActivity()), getString(R.string.uninstall), 3));
        mPackageOptionsItems.add(new PackageOptionsEntry(sCommonUtils.getDrawable(R.drawable.ic_doubledots, requireActivity()), getString(R.string.app_info), 4));
        return mPackageOptionsItems;
    }

    private final ActivityResultLauncher<String> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            result -> {
                if (result) {
                    sCommonUtils.toast(getString(R.string.permission_granted_write_storage), requireActivity()).show();
                } else {
                    sCommonUtils.toast(getString(R.string.permission_denied_write_storage), requireActivity()).show();
                }
            }
    );

    public void handleOrientationChange(@NonNull Configuration configuration) {
        if (!isAdded() || isDetached() || requireActivity().isFinishing() || requireActivity().isDestroyed()) return;
        AppSettings.updateSpanCount(configuration, mPackageInfo);
    }

}