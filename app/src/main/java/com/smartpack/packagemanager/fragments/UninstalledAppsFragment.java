/*
 * Copyright (C) 2021-2022 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.fragments;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.activities.SettingsActivity;
import com.smartpack.packagemanager.adapters.UninstalledAppsAdapter;
import com.smartpack.packagemanager.dialogs.InfoDialog;
import com.smartpack.packagemanager.utils.AppSettings;
import com.smartpack.packagemanager.utils.PackageData;
import com.smartpack.packagemanager.utils.RecyclerViewSwipeListener;
import com.smartpack.packagemanager.utils.RootShell;
import com.smartpack.packagemanager.serializables.PackageEntry;
import com.smartpack.packagemanager.utils.ShizukuShell;
import com.smartpack.packagemanager.utils.Utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;

import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;
import in.sunilpaulmathew.sCommon.CommonUtils.sExecutor;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on September 10, 2021
 */
public class UninstalledAppsFragment extends Fragment {

    private MaterialAutoCompleteTextView mSearchWord;
    private MaterialButton mBatch, mSort;
    private ProgressBar mProgress;
    private UninstalledAppsAdapter mRecycleViewAdapter;
    private List<PackageEntry> mData;
    private final List<String> mRestoreList = new CopyOnWriteArrayList<>();
    private RecyclerView mRecyclerView;
    private RecyclerViewSwipeListener mRecyclerViewSwipeListener;
    private RootShell mRootShell = null;
    private ShizukuShell mShizukuShell = null;
    private String mSearchText = null;

    @SuppressLint("StringFormatInvalid")
    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View mRootView = inflater.inflate(R.layout.fragment_uninstalled_apps, container, false);

        mSearchWord = mRootView.findViewById(R.id.search_word);
        mBatch = mRootView.findViewById(R.id.batch);
        MaterialButton mSearch = mRootView.findViewById(R.id.search_icon);
        mSort = mRootView.findViewById(R.id.sort_icon);
        mProgress = mRootView.findViewById(R.id.progress);
        mRecyclerView = mRootView.findViewById(R.id.recycler_view);

        mRecyclerView.setLayoutManager(new GridLayoutManager(requireActivity(), AppSettings.getSpanCount(getResources().getConfiguration())));
        mRecyclerView.setHasFixedSize(true);

        mRecycleViewAdapter = new UninstalledAppsAdapter(
                new CopyOnWriteArrayList<>(),
                mRestoreList,
                mBatch
        );
        mRecyclerView.setAdapter(mRecycleViewAdapter);

        mRootShell = new RootShell();
        mShizukuShell = new ShizukuShell();

        loadUI(mSearchText);

        AppSettings.applyMargin(mRecyclerView, requireActivity());

        mSearch.setOnClickListener(v -> {
            if (mSearchWord.getVisibility() == View.VISIBLE) {
                mSearchWord.setVisibility(View.GONE);
                Utils.toggleKeyboard(0, mSearchWord, requireActivity());
            } else {
                mSearchWord.setVisibility(View.VISIBLE);
                Utils.toggleKeyboard(1, mSearchWord, requireActivity());
            }
        });

        mSearchWord.setOnEditorActionListener((v, actionId, event) -> {
            Utils.toggleKeyboard(0, mSearchWord, requireActivity());
            mSearchWord.clearFocus();
            return true;
        });

        mSearchWord.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                loadUI(s.toString().trim());
            }
        });

        mSort.setOnClickListener(v -> {
            PopupMenu popupMenu = new PopupMenu(requireActivity(), mSort);
            Menu menu = popupMenu.getMenu();
            if (!mData.isEmpty()) {
                menu.add(Menu.NONE, 0, Menu.NONE, getString(R.string.reverse_order)).setCheckable(true)
                        .setChecked(sCommonUtils.getBoolean("reverse_order", false, requireActivity()));
            }
            popupMenu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 0) {
                    sCommonUtils.saveBoolean("reverse_order", !sCommonUtils.getBoolean("reverse_order", false, requireActivity()), requireActivity());
                    loadUI(mSearchText);
                }
                return false;
            });
            popupMenu.show();
        });

        mBatch.setOnClickListener(v -> {
            if (!mRootShell.rootAccess() && !mShizukuShell.isReady()) {
                sCommonUtils.toast(v.getContext().getString(R.string.feature_unavailable_message), v.getContext()).show();
                return;
            }
            restore().execute();
        });

        mRecyclerViewSwipeListener = new RecyclerViewSwipeListener(mRecyclerView) {
            @Override
            public void onSwipeLeft() {
                AppSettings.navigateToFragment(requireActivity(), 1);
            }

            @Override
            public void onSwipeRight() {
                startActivity(new Intent(requireActivity(), SettingsActivity.class));
            }
        };

        requireActivity().getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mProgress.getVisibility() == View.VISIBLE) {
                    return;
                }
                if (mSearchWord.getVisibility() == View.VISIBLE) {
                    if (mSearchText != null) {
                        mSearchText = null;
                        mSearchWord.setText(null);
                    }
                    mSearchWord.setVisibility(View.GONE);
                    return;
                }

                AppSettings.navigateToFragment(requireActivity(), 0);
            }
        });

        return mRootView;
    }

    private void loadUI(String searchTxt) {
        new sExecutor() {
            private final Activity activity = requireActivity();

            @Override
            public void onPreExecute() {
                if (mProgress != null) {
                    mProgress.setVisibility(VISIBLE);
                }
            }

            private List<PackageEntry> getData(String searchTxt) {
                mData = new ArrayList<>();
                List<PackageEntry> removedPackages = PackageData.getRemovedPackagesData();

                if (removedPackages != null) {
                    for (PackageEntry item : new ArrayList<>(removedPackages)) {
                        String pkgName = item.getPackageName();
                        if (searchTxt == null || (pkgName != null && pkgName.contains(searchTxt))) {
                            mData.add(item);
                        }
                    }
                }

                if (sCommonUtils.getBoolean("reverse_order", false, activity)) {
                    Collections.reverse(mData);
                }
                return mData;
            }

            @Override
            public void doInBackground() {
                List<PackageEntry> data = getData(searchTxt);
                if (data != null) {
                    mData = data;
                }
            }

            @SuppressLint("StringFormatInvalid")
            @Override
            public void onPostExecute() {
                if (!isAdded() || isDetached() || activity.isFinishing() || activity.isDestroyed()) return;

                if (mData != null && !mData.isEmpty()) {
                    mRecycleViewAdapter.updateData(mData);
                }

                mSearchText = searchTxt;
                mSearchWord.setHint(getString(R.string.search_market_message, mRecycleViewAdapter.getItemCount() + " " + getString(R.string.uninstalled_apps)));
                mBatch.setVisibility(mRestoreList.isEmpty() ? GONE : VISIBLE);
                mProgress.setVisibility(GONE);
            }
        }.execute();
    }

    private sExecutor restore() {
        return new sExecutor() {
            private final Activity activity = requireActivity();
            @Override
            public void onPreExecute() {
                mProgress.setVisibility(View.VISIBLE);
            }

            @Override
            public void doInBackground() {
                for (String packageName : mRestoreList) {
                    PackageEntry packageItems = PackageData.getRemovedPackagesData().stream()
                            .filter(item -> packageName.equals(item.getPackageName()))
                            .findFirst()
                            .orElse(null);
                    int index = IntStream.range(0, mData.size())
                            .filter(i -> packageName.equals(mData.get(i).getPackageName()))
                            .findFirst()
                            .orElse(-1);
                    if (index != -1) {
                        mData.remove(packageItems);
                    }
                    if (mRootShell.rootAccess()) {
                        mRootShell.runCommand("cmd package install-existing " + packageName);
                    } else {
                        mShizukuShell.runCommand("cmd package install-existing " + packageName);
                    }
                    if (packageItems != null) {
                        PackageData.getRemovedPackagesData().remove(packageItems);
                        PackageData.getRawData().add(new PackageEntry(packageItems.getPackageName(), packageItems.getAppName(), packageItems.getSourceDir(), false));
                    }
                }
            }

            @Override
            public void onPostExecute() {
                if (!isAdded() || isDetached() || activity.isFinishing() || activity.isDestroyed()) return;
                mRestoreList.clear();
                mRecycleViewAdapter.updateData(mData);
                mProgress.setVisibility(GONE);
                new InfoDialog(sCommonUtils.getDrawable(R.mipmap.ic_launcher, activity), getString(R.string.restore_success_message), activity);
            }
        };
    }

    public void handleOrientationChange(@NonNull Configuration configuration) {
        if (!isAdded() || isDetached() || requireActivity().isFinishing() || requireActivity().isDestroyed()) return;
        AppSettings.updateSpanCount(configuration, mRecyclerView);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        mRestoreList.clear();

        if (mRecyclerViewSwipeListener != null) {
            mRecyclerViewSwipeListener.detach();
            mRecyclerViewSwipeListener = null;
        }
    }

}