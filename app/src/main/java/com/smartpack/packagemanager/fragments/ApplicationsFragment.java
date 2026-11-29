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

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.activities.PackageDetailsActivity;
import com.smartpack.packagemanager.adapters.ApplicationsAdapter;
import com.smartpack.packagemanager.dialogs.BatchOptionsDialog;
import com.smartpack.packagemanager.dialogs.BatchResultsDialog;
import com.smartpack.packagemanager.dialogs.BatchSelectionDialog;
import com.smartpack.packagemanager.dialogs.InfoDialog;
import com.smartpack.packagemanager.dialogs.ProgressDialog;
import com.smartpack.packagemanager.dialogs.UninstallImpossibleDialog;
import com.smartpack.packagemanager.utils.AppSettings;
import com.smartpack.packagemanager.utils.PackageData;
import com.smartpack.packagemanager.utils.PackageDetails;
import com.smartpack.packagemanager.utils.RootShell;
import com.smartpack.packagemanager.serializables.BatchOptionsEntry;
import com.smartpack.packagemanager.serializables.MenuEntry;
import com.smartpack.packagemanager.serializables.PackageEntry;
import com.smartpack.packagemanager.utils.ShizukuShell;
import com.smartpack.packagemanager.utils.SplitAPKInstaller;
import com.smartpack.packagemanager.utils.Utils;
import com.smartpack.packagemanager.utils.ZipFileUtils;
import com.smartpack.packagemanager.viewModels.ApplicationsViewModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CopyOnWriteArrayList;

import in.sunilpaulmathew.sCommon.APKUtils.sAPKUtils;
import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;
import in.sunilpaulmathew.sCommon.CommonUtils.sExecutor;
import in.sunilpaulmathew.sCommon.FileUtils.sFileUtils;
import in.sunilpaulmathew.sCommon.PackageUtils.sPackageUtils;
import in.sunilpaulmathew.sCommon.PermissionUtils.sPermissionUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on October 08, 2020
 */
public class ApplicationsFragment extends Fragment {

    private ApplicationsAdapter mRecycleViewAdapter;
    private boolean mExit;
    private int mTabPosition = 2;
    private List<PackageEntry> mData;
    private final Queue<PackageEntry> mBatchList = new LinkedList<>();
    private MaterialAutoCompleteTextView mSearchWord;
    private MaterialButton mBatchOptions, mFAB;
    private ProgressBar mProgress;
    private RecyclerView mRecyclerView;
    private RootShell mRootShell = null;
    private ShizukuShell mShizukuShell = null;
    private String mCurrentUninstallingPackage = null, mPackageToUninstall = null, mSearchText = null;

    public ApplicationsFragment() {
    }

    public static ApplicationsFragment newInstance(int position) {
        ApplicationsFragment fragment = new ApplicationsFragment();

        Bundle args = new Bundle();
        args.putInt("tabPosition", position);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mTabPosition = getArguments().getInt("tabPosition");
        }
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View mRootView = inflater.inflate(R.layout.fragment_applications, container, false);

        mProgress = mRootView.findViewById(R.id.progress);
        mBatchOptions = mRootView.findViewById(R.id.batch);
        mRecyclerView = mRootView.findViewById(R.id.recycler_view);
        mSearchWord = mRootView.findViewById(R.id.search_word);
        mFAB = mRootView.findViewById(R.id.fab);

        mSearchWord.setHintTextColor(Color.GRAY);

        mRecyclerView.setLayoutManager(new GridLayoutManager(requireActivity(), AppSettings.getSpanCount(getResources().getConfiguration())));
        mRecyclerView.setHasFixedSize(false);

        mRecycleViewAdapter = new ApplicationsAdapter(
                new CopyOnWriteArrayList<>(),
                mBatchList,
                mBatchOptions,
                clickListener()
        );
        mRecyclerView.setAdapter(mRecycleViewAdapter);

        mRootShell = new RootShell();
        mShizukuShell = new ShizukuShell();

        if (!mRootShell.rootAccess() && mShizukuShell.isSupported() && sCommonUtils.getBoolean("request_shizuku", true, requireActivity())) {
            if (mShizukuShell.isPermissionDenied()) {
                new MaterialAlertDialogBuilder(requireActivity())
                        .setCancelable(false)
                        .setIcon(R.mipmap.ic_launcher)
                        .setTitle(getString(R.string.app_name))
                        .setMessage(getString(R.string.shizuku_integration_message))
                        .setNegativeButton(getString(R.string.never_show), (dialogInterface, i) -> sCommonUtils.saveBoolean(
                                "request_shizuku", false, requireActivity()))
                        .setPositiveButton(getString(R.string.request), (dialogInterface, i) -> mShizukuShell.requestPermission()
                        ).show();
            } else {
                // Activate Shizuku on app launch for supported and enabled devices;
                mShizukuShell.ensureUserService();
            }
        }

        loadUI(mSearchText);

        AppSettings.applyMargin(mRecyclerView, requireActivity());

        mFAB.setOnClickListener(v -> AppSettings.launchInstaller(requireActivity()));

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

        ApplicationsViewModel viewModel = new ViewModelProvider(requireActivity()).get(ApplicationsViewModel.class);

        viewModel.getSearchTrigger().observe(getViewLifecycleOwner(), isVisible -> {
            if (isVisible) {
                mSearchWord.setVisibility(View.VISIBLE);
                if (!mSearchWord.hasFocus()) {
                    mSearchWord.requestFocus();
                    Utils.toggleKeyboard(1, mSearchWord, requireActivity());
                }
            } else {
                mSearchWord.setVisibility(View.GONE);
                Utils.toggleKeyboard(0, mSearchWord, requireActivity());
            }
        });

        viewModel.getSortTrigger().observe(getViewLifecycleOwner(), timestamp -> loadUI(mSearchText));

        viewModel.getReloadTrigger().observe(getViewLifecycleOwner(), timestamp -> new sExecutor() {
            private final Activity activity = requireActivity();
            @Override
            public void onPreExecute() {
                mProgress.setVisibility(VISIBLE);
                mBatchOptions.setVisibility(GONE);
                mRecyclerView.setVisibility(GONE);

                mData = new CopyOnWriteArrayList<>();

                if (mSearchText != null) {
                    mSearchWord.setText(null);
                }
                if (mSearchWord.getVisibility() == VISIBLE) {
                    mSearchWord.setVisibility(GONE);
                    Utils.toggleKeyboard(0, mSearchWord, activity);
                }

                mBatchList.clear();
            }

            @Override
            public void doInBackground() {
                mData = PackageData.getData(mSearchText, mTabPosition, activity);
            }

            @Override
            public void onPostExecute() {
                if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;

                mRecycleViewAdapter.updateData(mData, activity);
                mProgress.setVisibility(GONE);
                mFAB.setVisibility(VISIBLE);
                mProgress.setIndeterminate(true);
                mRecyclerView.setVisibility(VISIBLE);
            }
        }.execute());

        mBatchOptions.setOnClickListener(v -> batchOptionsMenu());

        mRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);

                mFAB.setVisibility(newState == RecyclerView.SCROLL_STATE_IDLE ? VISIBLE : View.GONE);
            }
        });

        requireActivity().getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mProgress.getVisibility() == VISIBLE) {
                    return;
                }
                if (mSearchWord.getVisibility() == VISIBLE) {
                    if (mSearchText != null) {
                        mSearchText = null;
                        mSearchWord.setText(null);
                    }
                    mSearchWord.setVisibility(View.GONE);
                    return;
                }
                if (!mBatchList.isEmpty()) {
                    new MaterialAlertDialogBuilder(requireActivity())
                            .setIcon(R.mipmap.ic_launcher)
                            .setTitle(R.string.batch_warning)
                            .setCancelable(false)
                            .setNegativeButton(getString(R.string.cancel), (dialogInterface, i) -> {
                            })
                            .setPositiveButton(getString(R.string.yes), (dialogInterface, i) -> {
                                mBatchList.clear();
                                mRecycleViewAdapter.refreshData();
                            }).show();
                } else if (sCommonUtils.getBoolean("exit_confirmation", true, requireActivity())) {
                    if (mExit) {
                        mExit = false;
                        exit(requireActivity());
                    } else {
                        sCommonUtils.toast(getString(R.string.press_back), requireActivity()).show();
                        mExit = true;
                        new Handler(Looper.getMainLooper()).postDelayed(() -> mExit = false, 2000);
                    }
                } else {
                    exit(requireActivity());
                }
            }
        });

        return mRootView;
    }

    private ApplicationsAdapter.OnItemClickListener clickListener() {
        return item -> {
            Intent details = new Intent(requireActivity(), PackageDetailsActivity.class);
            details.putExtra(PackageDetailsActivity.APP_NAME_INTENT, item.getAppName());
            details.putExtra(PackageDetailsActivity.PACKAGE_NAME_INTENT, item.getPackageName());
            details.putExtra(PackageDetailsActivity.SYSTEM_APP, item.isSystemApp());
            details.putExtra(PackageDetailsActivity.UPDATED_SYSTEM_APP, item.isUpdatedSystemApp());
            details.putExtra(PackageDetailsActivity.LAUNCHER_INTENT, item.launchIntent(requireActivity()) != null);
            details.putExtra(PackageDetailsActivity.APK_PICKED, false);
            packageDetailsLauncher.launch(details);
        };
    }

    private void exit(Activity activity) {
        if (mRootShell.rootAccess() && mRootShell != null) mRootShell.closeSU();
        activity.finish();
    }

    private void uninstallUserApp(String packageName) {
        this.mPackageToUninstall = packageName;
        Intent remove = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + packageName));
        remove.putExtra(Intent.EXTRA_RETURN_RESULT, true);
        uninstallLauncher.launch(remove);
    }

    @SuppressLint("StringFormatInvalid")
    private void batchOptionsMenu() {
        new BatchSelectionDialog(mBatchList, requireActivity()) {
            @Override
            public void apply(Queue<BatchOptionsEntry> data) {
                List<MenuEntry> menuItems = new ArrayList<>();
                if (mRootShell.rootAccess() || mShizukuShell.isReady()) {
                    menuItems.add(new MenuEntry(getString(R.string.turn_on_off_selected_question), R.drawable.ic_disable, 0));
                }
                menuItems.add(new MenuEntry(getString(R.string.uninstall_selected_question), R.drawable.ic_delete, 1));
                if (mRootShell.rootAccess() || mShizukuShell.isReady()) {
                    menuItems.add(new MenuEntry(getString(R.string.reset_selected_question), R.drawable.ic_reset, 2));
                }
                menuItems.add(new MenuEntry(getString(R.string.export_selected_question), R.drawable.ic_download, 3));
                menuItems.add(new MenuEntry(getString(R.string.export_details_selected_question), R.drawable.ic_rate,  4));
                menuItems.add(new MenuEntry(getString(R.string.select_all), mData.size() != mBatchList.size() ? R.drawable.ic_select_unchecked : R.drawable.ic_select, 5));

                new BatchOptionsDialog(menuItems, null, requireActivity()) {
                    @Override
                    public void onMenuItemClicked(int menuID) {
                        switch (menuID) {
                            case 0:
                                new sExecutor() {
                                    private boolean mEmpty = true;
                                    private final Activity activity = requireActivity();
                                    private final Queue<BatchOptionsEntry> newData = new LinkedList<>();
                                    private ProgressDialog mProgressDialog;

                                    @Override
                                    public void onPreExecute() {
                                        mProgressDialog = new ProgressDialog(activity);
                                        mProgressDialog.setIcon(R.mipmap.ic_launcher);
                                        mProgressDialog.setTitle(getString(R.string.disabling, "..."));
                                        mProgressDialog.show();

                                        if (mRootShell == null) {
                                            mRootShell = new RootShell();
                                        }
                                        if (mShizukuShell == null) {
                                            mShizukuShell = new ShizukuShell();
                                        }
                                    }

                                    @Override
                                    public void doInBackground() {
                                        mProgressDialog.setMax(data.size());
                                        for (BatchOptionsEntry batchOptionsItems : data) {
                                            if (batchOptionsItems.getPackageName().equals(activity.getPackageName())) {
                                                newData.add(new BatchOptionsEntry(batchOptionsItems.getName(), batchOptionsItems.getPackageName(), batchOptionsItems.getIcon(), false, 0));
                                            } else {
                                                String result;
                                                if (mRootShell.rootAccess()) {
                                                    result = mRootShell.runAndGetError((sPackageUtils.isEnabled(batchOptionsItems.getPackageName(), activity) ? "pm disable-user --user " : "pm enable --user ") + Utils.getUserID() + " " + batchOptionsItems.getPackageName());
                                                } else {
                                                    result = mShizukuShell.runAndGetOutput((sPackageUtils.isEnabled(batchOptionsItems.getPackageName(), activity) ? "pm disable-user --user " : "pm enable --user ") + Utils.getUserID() + " " + batchOptionsItems.getPackageName());
                                                }
                                                if (result != null && (!result.contains("new state: disabled") && !result.contains("new state: enabled"))) {
                                                    newData.add(new BatchOptionsEntry(batchOptionsItems.getName(), batchOptionsItems.getPackageName(), batchOptionsItems.getIcon(), false, 1));
                                                }
                                                for (int i = 0; i < PackageData.getRawData().size(); i++) {
                                                    if (PackageData.getRawData().get(i).getPackageName().equals(batchOptionsItems.getPackageName())) {
                                                        PackageEntry itemOld = PackageData.getRawData().get(i);
                                                        PackageEntry itemNew = new PackageEntry(
                                                                itemOld.getPackageName(),
                                                                sPackageUtils.getAppName(batchOptionsItems.getPackageName(), activity).toString() + (sPackageUtils.isEnabled(itemOld.getPackageName(), activity) ? "" : " (Disabled)"),
                                                                itemOld.getSourceDir(),
                                                                itemOld.isRemoved()
                                                        );
                                                        PackageData.getRawData().set(i, itemNew);
                                                        int index = mData.indexOf(itemOld);
                                                        if (index != -1) {
                                                            mData.set(index, itemNew);
                                                        }
                                                    }
                                                }
                                            }
                                            mEmpty = false;
                                            mProgressDialog.updateProgress(1);
                                        }
                                    }

                                    @Override
                                    public void onPostExecute() {
                                        if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;

                                        if (mProgressDialog.isShowing()) {
                                            mProgressDialog.dismiss();
                                        }
                                        if (!mEmpty) {
                                            mRecycleViewAdapter.updateData(mData, activity);
                                            mRecycleViewAdapter.refreshData();
                                            if (!newData.isEmpty()) {
                                                new BatchResultsDialog(newData, activity);
                                            } else {
                                                sCommonUtils.toast(R.string.batch_processing_success_message, activity).show();
                                            }
                                        }
                                    }
                                }.execute();
                                break;
                            case 1:
                                if (mRootShell.rootAccess() || mShizukuShell.isReady()) {
                                    new sExecutor() {
                                        private boolean mEmpty = true;
                                        private final Activity activity = requireActivity();
                                        private final Queue<BatchOptionsEntry> mNewData = new LinkedList<>();
                                        private ProgressDialog mProgressDialog;
                                        @Override
                                        public void onPreExecute() {
                                            mProgressDialog = new ProgressDialog(activity);
                                            mProgressDialog.setIcon(R.mipmap.ic_launcher);
                                            mProgressDialog.setTitle(getString(R.string.uninstall_summary, "..."));
                                            mProgressDialog.show();

                                            if (mRootShell == null) {
                                                mRootShell = new RootShell();
                                            }
                                            if (mShizukuShell == null) {
                                                mShizukuShell = new ShizukuShell();
                                            }
                                        }

                                        @Override
                                        public void doInBackground() {
                                            mProgressDialog.setMax(data.size());
                                            for (BatchOptionsEntry batchOptionsItems : data) {
                                                if (batchOptionsItems.getPackageName().equals(activity.getPackageName())) {
                                                    mNewData.add(new BatchOptionsEntry(batchOptionsItems.getName(), batchOptionsItems.getPackageName(), batchOptionsItems.getIcon(), false, 0));
                                                } else {
                                                    String result;
                                                    String cmd = "pm uninstall --user " + Utils.getUserID() + " " + batchOptionsItems.getPackageName();
                                                    if (mRootShell.rootAccess()) {
                                                        result = mRootShell.runAndGetError(cmd);
                                                    } else {
                                                        result = mShizukuShell.runAndGetOutput(cmd);
                                                    }
                                                    if (result != null && result.trim().equals("Success")) {
                                                        for (int i = 0; i < PackageData.getRawData().size(); i++) {
                                                            if (PackageData.getRawData().get(i).getPackageName().equals(batchOptionsItems.getPackageName())) {
                                                                PackageEntry packageItems = PackageData.getRawData().get(i);
                                                                PackageData.getRawData().remove(packageItems);
                                                                if (!packageItems.isUserApp()) {
                                                                    PackageData.getRemovedPackagesData().add(new PackageEntry(packageItems.getPackageName(), packageItems.getAppName(), packageItems.getSourceDir(), true));
                                                                }
                                                                int index = mData.indexOf(packageItems);
                                                                if (index != -1) {
                                                                    mData.remove(packageItems);
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        mNewData.add(new BatchOptionsEntry(batchOptionsItems.getName(), batchOptionsItems.getPackageName(), batchOptionsItems.getIcon(), false, 1));
                                                    }
                                                }
                                                mEmpty = false;
                                                mProgressDialog.updateProgress(1);
                                            }
                                        }

                                        @Override
                                        public void onPostExecute() {
                                            if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;

                                            if (mProgressDialog.isShowing()) {
                                                mProgressDialog.dismiss();
                                            }
                                            if (!mEmpty) {
                                                mRecycleViewAdapter.updateData(mData, activity);
                                                mBatchList.clear();
                                                mBatchOptions.setVisibility(GONE);
                                                if (!mNewData.isEmpty()) {
                                                    new BatchResultsDialog(mNewData, activity);
                                                } else {
                                                    sCommonUtils.toast(R.string.batch_processing_success_message, activity).show();
                                                }
                                            }
                                        }
                                    }.execute();
                                } else {
                                    processBatchUninstall();
                                }
                                break;
                            case 2:
                                new sExecutor() {
                                    private boolean mEmpty = true;
                                    private final Activity activity = requireActivity();
                                    private final Queue<BatchOptionsEntry> newData = new LinkedList<>();
                                    private ProgressDialog mProgressDialog;
                                    @Override
                                    public void onPreExecute() {
                                        mProgressDialog = new ProgressDialog(activity);
                                        mProgressDialog.setIcon(R.mipmap.ic_launcher);
                                        mProgressDialog.setTitle(getString(R.string.reset_summary, "..."));
                                        mProgressDialog.show();

                                        if (mRootShell == null) {
                                            mRootShell = new RootShell();
                                        }
                                        if (mShizukuShell == null) {
                                            mShizukuShell = new ShizukuShell();
                                        }
                                    }

                                    @Override
                                    public void doInBackground() {
                                        mProgressDialog.setMax(data.size());
                                        for (BatchOptionsEntry batchOptionsItems : data) {
                                            if (batchOptionsItems.getPackageName().equals(activity.getPackageName())) {
                                                newData.add(new BatchOptionsEntry(batchOptionsItems.getName(), batchOptionsItems.getPackageName(), batchOptionsItems.getIcon(), false, 0));
                                            } else {
                                                if (mRootShell.rootAccess()) {
                                                    mRootShell.runCommand("pm clear " + batchOptionsItems.getPackageName());
                                                } else {
                                                    mShizukuShell.runCommand("pm clear " + batchOptionsItems.getPackageName());
                                                }
                                            }
                                            mEmpty = false;
                                            mProgressDialog.updateProgress(1);
                                        }
                                    }

                                    @Override
                                    public void onPostExecute() {
                                        if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;

                                        if (mProgressDialog.isShowing()) {
                                            mProgressDialog.dismiss();
                                        }
                                        if (!mEmpty) {
                                            if (newData.isEmpty()) {
                                                sCommonUtils.toast(R.string.batch_processing_success_message, activity).show();
                                            } else {
                                                new BatchResultsDialog(newData, activity);
                                            }
                                        }
                                    }
                                }.execute();
                                break;
                            case 3:
                                if (Build.VERSION.SDK_INT < 29 && sPermissionUtils.isPermissionDenied(Manifest.permission.WRITE_EXTERNAL_STORAGE, requireActivity())) {
                                    sPermissionUtils.requestPermission(new String[]{
                                                    Manifest.permission.WRITE_EXTERNAL_STORAGE},
                                            requireActivity());
                                    sCommonUtils.toast(getString(R.string.permission_denied_write_storage), requireActivity()).show();
                                } else {
                                    new sExecutor() {
                                        private boolean mEmpty = true;
                                        private final Activity activity = requireActivity();
                                        private ProgressDialog mProgressDialog;
                                        @Override
                                        public void onPreExecute() {
                                            mProgressDialog = new ProgressDialog(activity);
                                            mProgressDialog.setIcon(R.mipmap.ic_launcher);
                                            mProgressDialog.setTitle(activity.getString(R.string.exporting, "..."));
                                            mProgressDialog.show();
                                        }

                                        @Override
                                        public void doInBackground() {
                                            PackageData.makePackageFolder(activity);
                                            mProgressDialog.setMax(data.size());
                                            File outputFile;
                                            for (BatchOptionsEntry batchOptionsItems : data) {
                                                if (SplitAPKInstaller.isAppBundle(sPackageUtils.getParentDir(batchOptionsItems.getPackageName(), activity))) {
                                                    List<File> mFiles = new ArrayList<>();
                                                    for (final String splitApps : SplitAPKInstaller.splitApks(sPackageUtils.getParentDir(batchOptionsItems.getPackageName(), activity))) {
                                                        mFiles.add(new File(sPackageUtils.getParentDir(batchOptionsItems.getPackageName(), activity) + "/" + splitApps));
                                                    }
                                                    outputFile = new File(PackageData.getPackageDir(activity), AppSettings.generateExportedAPKName(batchOptionsItems.getName(),
                                                            batchOptionsItems.getPackageName(), sAPKUtils.getVersionName(sPackageUtils.getSourceDir(batchOptionsItems.getPackageName(),
                                                                    activity), activity), ".apkm", activity));
                                                    try (ZipFileUtils zipFileUtils = new ZipFileUtils(outputFile.getAbsolutePath())) {
                                                        zipFileUtils.zip(mFiles);
                                                    } catch (IOException ignored) {
                                                    }
                                                } else {
                                                    outputFile = new File(PackageData.getPackageDir(activity), AppSettings.generateExportedAPKName(batchOptionsItems.getName(),
                                                            batchOptionsItems.getPackageName(), sAPKUtils.getVersionName(sPackageUtils.getSourceDir(batchOptionsItems.getPackageName(),
                                                                    activity), activity), ".apk", activity));
                                                    sFileUtils.copy(new File(sPackageUtils.getSourceDir(batchOptionsItems.getPackageName(), activity)), outputFile);
                                                }
                                                mEmpty = false;
                                                activity.runOnUiThread(() -> mProgressDialog.updateProgress(1));
                                            }
                                        }

                                        @Override
                                        public void onPostExecute() {
                                            if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;

                                            if (mProgressDialog.isShowing()) {
                                                mProgressDialog.dismiss();
                                            }
                                            if (!mEmpty) {
                                                new InfoDialog(sCommonUtils.getDrawable(R.mipmap.ic_launcher, activity), getString(R.string.export_message_summary, "Downloads -> " + getString(R.string.app_name)), requireActivity());
                                            }
                                        }
                                    }.execute();
                                }
                                break;
                            case 4:
                                if (Build.VERSION.SDK_INT < 29 && sPermissionUtils.isPermissionDenied(Manifest.permission.WRITE_EXTERNAL_STORAGE, requireActivity())) {
                                    sPermissionUtils.requestPermission(new String[]{
                                                    Manifest.permission.WRITE_EXTERNAL_STORAGE},
                                            requireActivity());
                                    sCommonUtils.toast(getString(R.string.permission_denied_write_storage), requireContext()).show();
                                } else {
                                    new sExecutor() {
                                        private boolean mEmpty = true;
                                        private File mJSON;
                                        private final Activity activity = requireActivity();
                                        private ProgressDialog mProgressDialog;
                                        @Override
                                        public void onPreExecute() {
                                            mProgressDialog = new ProgressDialog(activity);
                                            mProgressDialog.setIcon(R.mipmap.ic_launcher);
                                            mProgressDialog.setTitle(activity.getString(R.string.exporting, "..."));
                                            mProgressDialog.show();
                                        }

                                        @Override
                                        public void doInBackground() {
                                            PackageData.makePackageFolder(activity);
                                            mProgressDialog.setMax(data.size());
                                            mJSON = new File(PackageData.getPackageDir(activity), "package_details" + System.currentTimeMillis() + " .json");
                                            JSONObject obj = new JSONObject();
                                            JSONArray apps = new JSONArray();
                                            for (BatchOptionsEntry batchOptionsItems : data) {
                                                if (batchOptionsItems.isChecked() && sPackageUtils.isPackageInstalled(batchOptionsItems.getPackageName(), activity)) {
                                                    try {
                                                        apps.put(PackageDetails.getPackageDetails(batchOptionsItems.getPackageName(), activity));
                                                        obj.put("applications", apps);
                                                    } catch (JSONException ignored) {
                                                    }
                                                    mEmpty = false;
                                                }
                                                mProgressDialog.updateProgress(1);
                                            }
                                            sFileUtils.create(obj.toString(), mJSON);
                                        }

                                        @Override
                                        public void onPostExecute() {
                                            if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;

                                            mProgressDialog.dismiss();

                                            if (!mEmpty) {
                                                new InfoDialog(sCommonUtils.getDrawable(R.mipmap.ic_launcher, activity), getString(R.string.export_details_message, "Downloads -> " + getString(R.string.app_name) + " -> " + mJSON.getName()), requireActivity());
                                            }
                                        }
                                    }.execute();
                                }
                                break;
                            case 5:
                                if (mData.size() != mBatchList.size()) {
                                    for (PackageEntry mPackage : mData) {
                                        if (!mBatchList.contains(mPackage)) {
                                            mBatchList.add(mPackage);
                                        }
                                    }
                                } else {
                                    mBatchList.clear();
                                }
                                mRecycleViewAdapter.refreshData();
                                break;
                        }
                    }
                };
            }
        };
    }

    public void handleOrientationChange(@NonNull Configuration configuration) {
        if (!isAdded() || isDetached() || requireActivity().isFinishing() || requireActivity().isDestroyed()) return;
        AppSettings.updateSpanCount(configuration, mRecyclerView);
    }

    private void processBatchUninstall() {
        if (mBatchList.isEmpty()) {
            mCurrentUninstallingPackage = null;
            mRecycleViewAdapter.refreshData();
            return;
        }

        PackageEntry packageItems = mBatchList.poll();
        if (packageItems == null) {
            processBatchUninstall();
            return;
        }

        if (packageItems.isUserApp()) {
            mCurrentUninstallingPackage = packageItems.getPackageName();

            if (mCurrentUninstallingPackage != null) {
                Intent remove = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + mCurrentUninstallingPackage));
                remove.putExtra(Intent.EXTRA_RETURN_RESULT, true);
                batchUninstallLauncher.launch(remove);
            }
        } else {
            new UninstallImpossibleDialog(packageItems.getAppIcon(), packageItems.getAppName(), requireActivity()) {
                @Override
                public void onDismiss() {
                    processBatchUninstall();
                }
            };
        }
    }

    private void loadUI(String searchTxt) {
        new sExecutor() {
            private final Activity activity = requireActivity();
            @Override
            public void onPreExecute() {
                mProgress.setVisibility(VISIBLE);
                mFAB.setVisibility(GONE);
            }

            @Override
            public void doInBackground() {
                mData = PackageData.getData(searchTxt, mTabPosition, activity);
            }

            @SuppressLint("StringFormatInvalid")
            @Override
            public void onPostExecute() {
                if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;

                mRecycleViewAdapter.updateData(mData, activity);

                mSearchText = searchTxt;
                mSearchWord.setHint(getString(R.string.search_market_message, mRecycleViewAdapter.getItemCount() + " " + getString(R.string.applications)));
                mBatchOptions.setVisibility(!mBatchList.isEmpty() ? VISIBLE : GONE);
                mBatchOptions.setText(activity.getString(R.string.batch_options, mBatchList.size()));
                mFAB.setVisibility(VISIBLE);
                mProgress.setVisibility(GONE);
            }
        }.execute();
    }

    private sExecutor removeItem(String packageName) {
        return new sExecutor() {
            private final Activity activity = requireActivity();
            @Override
            public void onPreExecute() {
                mProgress.setVisibility(VISIBLE);
            }

            @Override
            public void doInBackground() {
                for (int i=0; i<mData.size(); i++) {
                    if (mData.get(i).getPackageName().equals(packageName)) {
                        PackageData.getRawData().remove(mData.get(i));
                        mData.remove(i);
                        return;
                    }
                }
            }

            @Override
            public void onPostExecute() {
                if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;
                mRecycleViewAdapter.updateData(mData, activity);
                mProgress.setVisibility(GONE);
            }
        };
    }

    @SuppressLint("StringFormatInvalid")
    private final ActivityResultLauncher<Intent> batchUninstallLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (mCurrentUninstallingPackage != null) {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        removeItem(mCurrentUninstallingPackage).execute();
                    } else {
                        sCommonUtils.toast(getString(R.string.uninstall_status_failed, mCurrentUninstallingPackage), requireActivity()).show();
                    }
                    mCurrentUninstallingPackage = null;
                }
                processBatchUninstall();
            }
    );

    private final ActivityResultLauncher<Intent> packageDetailsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    String packageName = data.getStringExtra("packageName");
                    String packageNameDisabled = data.getStringExtra("packageNameDisabled");
                    boolean packageRemoved = data.getBooleanExtra("packageRemoved", false);

                    if (packageRemoved && packageName != null) {
                        removeItem(packageName).execute();
                    } else if (packageName != null) {
                        uninstallUserApp(packageName);
                    } else if (packageNameDisabled != null) {
                        new sExecutor() {
                            private final Activity activity = requireActivity();
                            @Override
                            public void onPreExecute() {
                                mProgress.setVisibility(VISIBLE);
                            }

                            @Override
                            public void doInBackground() {
                                for (int i=0; i<mData.size(); i++) {
                                    if (mData.get(i).getPackageName().equals(packageNameDisabled)) {
                                        PackageEntry itemOld = mData.get(i);
                                        PackageEntry itemNew = new PackageEntry(
                                                itemOld.getPackageName(),
                                                sPackageUtils.getAppName(itemOld.getPackageName(), activity).toString() + (sPackageUtils.isEnabled(itemOld.getPackageName(), activity) ? "" : " (Disabled)"),
                                                itemOld.getSourceDir(),
                                                itemOld.isRemoved()
                                        );
                                        int index = PackageData.getRawData().indexOf(itemOld);
                                        if (index != -1) {
                                            PackageData.getRawData().set(index, itemNew);
                                        }
                                        mData.set(i, itemNew);
                                        return;
                                    }
                                }
                            }

                            @Override
                            public void onPostExecute() {
                                if (!isAdded() || isDetached() || getView() == null || activity.isFinishing() || activity.isDestroyed()) return;

                                mProgress.setVisibility(GONE);

                                mRecycleViewAdapter.updateData(mData, activity);
                                mRecycleViewAdapter.refreshData();
                            }
                        }.execute();
                    }
                }
            }
    );

    private final ActivityResultLauncher<Intent> uninstallLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && mPackageToUninstall != null) {
                    removeItem(mPackageToUninstall).execute();
                }
                mPackageToUninstall = null;
            }
    );

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (mSearchText != null) {
            mSearchWord.setText(null);
            mSearchWord.setVisibility(GONE);
        }

        mBatchList.clear();

        if (mRootShell.rootAccess() && mRootShell != null) mRootShell.closeSU();
    }

}