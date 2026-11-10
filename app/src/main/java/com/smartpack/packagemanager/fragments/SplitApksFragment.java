/*
 * Copyright (C) 2021-2022 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.fragments;

import static android.view.View.GONE;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.Configuration;
import android.os.Bundle;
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

import com.google.android.material.button.MaterialButton;
import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.adapters.SplitAPKsAdapter;
import com.smartpack.packagemanager.dialogs.InfoDialog;
import com.smartpack.packagemanager.dialogs.ProgressDialog;
import com.smartpack.packagemanager.utils.AppSettings;
import com.smartpack.packagemanager.utils.PackageData;
import com.smartpack.packagemanager.utils.SplitAPKInstaller;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;
import in.sunilpaulmathew.sCommon.CommonUtils.sExecutor;
import in.sunilpaulmathew.sCommon.FileUtils.sFileUtils;
import in.sunilpaulmathew.sCommon.PackageUtils.sPackageUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on February 16, 2021
 */
public class SplitApksFragment extends Fragment {

    private final List<String> mBatchList = new ArrayList<>();
    private RecyclerView mRecyclerView;
    private String mPackageName;

    public SplitApksFragment() {
    }

    public static SplitApksFragment newInstance(String packageName) {
        SplitApksFragment fragment = new SplitApksFragment();

        Bundle args = new Bundle();
        args.putString("packageNameIntent", packageName);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mPackageName = getArguments().getString("packageNameIntent");
        }
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View mRootView = inflater.inflate(R.layout.fragment_split_apks, container, false);

        MaterialButton mBatch = mRootView.findViewById(R.id.batch);
        mRecyclerView = mRootView.findViewById(R.id.recycler_view);
        mRecyclerView.setLayoutManager(new GridLayoutManager(requireActivity(), AppSettings.getSpanCount(getResources().getConfiguration())));
        mRecyclerView.addItemDecoration(new DividerItemDecoration(requireActivity(), DividerItemDecoration.VERTICAL));
        SplitAPKsAdapter mRecycleViewAdapter = new SplitAPKsAdapter(SplitAPKInstaller.splitApks(sPackageUtils.getParentDir(mPackageName, requireActivity())), mBatchList, mPackageName, mBatch, requireActivity());
        mRecyclerView.setAdapter(mRecycleViewAdapter);

        mBatch.setOnClickListener(v ->
                new sExecutor() {
                    private final Activity activity = requireActivity();
                    private ProgressDialog mProgressDialog;
                    @SuppressLint("StringFormatInvalid")
                    @Override
                    public void onPreExecute() {
                        mProgressDialog = new ProgressDialog(activity);
                        mProgressDialog.setIcon(R.mipmap.ic_launcher);
                        mProgressDialog.setTitle(getString(R.string.exporting, "..."));
                        mProgressDialog.show();
                    }

                    @Override
                    public void doInBackground() {
                        mProgressDialog.setMax(mBatchList.size());
                        PackageData.makePackageFolder(activity);
                        File mParentFile = new File(PackageData.getPackageDir(activity), mPackageName);
                        if (!mParentFile.exists()) {
                            sFileUtils.mkdir(mParentFile);
                        }

                        for (String apkNAme : mBatchList) {
                            sFileUtils.copy(new File(sPackageUtils.getParentDir(mPackageName, activity), apkNAme), new File(mParentFile, apkNAme));
                            mProgressDialog.updateProgress(1);
                        }
                    }

                    @SuppressLint("StringFormatInvalid")
                    @Override
                    public void onPostExecute() {
                        if (!isAdded() || isDetached() || activity.isFinishing() || activity.isDestroyed()) return;
                        mProgressDialog.dismiss();
                        mBatch.setVisibility(GONE);
                        new InfoDialog(sCommonUtils.getDrawable(R.mipmap.ic_launcher, activity), getString(R.string.export_success_message, "Downloads -> " + getString(R.string.app_name) + " -> " + mPackageName), activity);
                    }
                }.execute()
        );

        requireActivity().getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isAdded()) return;

                requireActivity().finish();
            }
        });

        return mRootView;
    }

    public void handleOrientationChange(@NonNull Configuration configuration) {
        if (!isAdded() || isDetached() || requireActivity().isFinishing() || requireActivity().isDestroyed()) return;
        AppSettings.updateSpanCount(configuration, mRecyclerView);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mBatchList.clear();
    }

}