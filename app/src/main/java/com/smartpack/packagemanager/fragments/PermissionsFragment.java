/*
 * Copyright (C) 2021-2022 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.fragments;

import static com.smartpack.packagemanager.R.layout.fragment_permissions;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.apk.axml.APKParser;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.adapters.PermissionsAdapter;
import com.smartpack.packagemanager.utils.AppSettings;
import com.smartpack.packagemanager.utils.PackageDetails;
import com.smartpack.packagemanager.serializables.PermissionsEntry;
import com.smartpack.packagemanager.utils.Utils;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import in.sunilpaulmathew.sCommon.CommonUtils.sExecutor;
import in.sunilpaulmathew.sCommon.PermissionUtils.sPermissionUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on February 16, 2021
 */
public class PermissionsFragment extends Fragment {

    private boolean mAPKPicked;
    private PermissionsAdapter mRecycleViewAdapter;
    private RecyclerView mRecyclerView;
    private String mPackageName, mSearchTxt = null;
    private static final APKParser mAPKParser = new APKParser();

    public PermissionsFragment() {
    }

    public static PermissionsFragment newInstance(String packageName, boolean apkPicked) {
        PermissionsFragment fragment = new PermissionsFragment();

        Bundle args = new Bundle();
        args.putString("packageNameIntent", packageName);
        args.putBoolean("apkPickedIntent", apkPicked);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mPackageName = getArguments().getString("packageNameIntent");
            mAPKPicked = getArguments().getBoolean("apkPickedIntent");
        }
    }

    @SuppressLint("SetTextI18n")
    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View mRootView = inflater.inflate(fragment_permissions, container, false);

        MaterialAutoCompleteTextView mSearchWord = mRootView.findViewById(R.id.search_word);
        mRecyclerView = mRootView.findViewById(R.id.recycler_view);

        mRecyclerView.setLayoutManager(new GridLayoutManager(requireActivity(), AppSettings.getSpanCount(getResources().getConfiguration())));
        mRecyclerView.addItemDecoration(new DividerItemDecoration(requireActivity(), DividerItemDecoration.VERTICAL));
        mRecycleViewAdapter = new PermissionsAdapter(new CopyOnWriteArrayList<>(), mPackageName, mAPKPicked);
        mRecyclerView.setAdapter(mRecycleViewAdapter);

        loadUI(mSearchTxt);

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
                loadUI(s.toString().trim().toLowerCase());
            }
        });

        requireActivity().getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isAdded()) return;

                if (mSearchTxt != null && !mSearchTxt.trim().isEmpty()) {
                    mSearchTxt = null;
                    mSearchWord.setText(null);
                    return;
                }

                requireActivity().finish();
            }
        });

        return mRootView;
    }

    public void handleOrientationChange(@NonNull Configuration configuration) {
        if (!isAdded() || isDetached() || requireActivity().isFinishing() || requireActivity().isDestroyed()) return;
        AppSettings.updateSpanCount(configuration, mRecyclerView);
    }

    private void loadUI(String searchTxt) {
        new sExecutor() {
            private final Activity activity = requireActivity();
            private List<PermissionsEntry> data;
            @Override
            public void onPreExecute() {
            }

            private List<PermissionsEntry> getData() {
                List<PermissionsEntry> perms = new CopyOnWriteArrayList<>();
                for (PermissionsEntry permissions : PackageDetails.getPermissions(mPackageName, activity)) {
                    if (searchTxt == null || permissions.getTitle().toLowerCase().contains(searchTxt.toLowerCase())) {
                        perms.add(permissions);
                    }
                }
                return perms;
            }

            private List<PermissionsEntry> getPermissions() {
                List<PermissionsEntry> perms = new CopyOnWriteArrayList<>();
                try {
                    for (String permissions : mAPKParser.getPermissions()) {
                        if (searchTxt == null || permissions.toLowerCase().contains(searchTxt.toLowerCase())) {
                            perms.add(new PermissionsEntry(false, permissions, sPermissionUtils.getDescription(permissions
                                    .replace("android.permission.", ""), activity)));
                        }
                    }
                } catch (NullPointerException ignored) {
                }
                return perms;
            }

            @Override
            public void doInBackground() {
                data = mAPKParser.getPermissions() != null ? getPermissions()
                        : getData();
            }

            @Override
            public void onPostExecute() {
                if (!isAdded() || isDetached() || activity.isFinishing() || activity.isDestroyed()) return;
                mRecycleViewAdapter.updateData(data);
                mSearchTxt = searchTxt;
            }
        }.execute();
    }

}