/*
 * Copyright (C) 2020-2025 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.dialogs;

import android.app.Activity;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.adapters.BatchOptionsAdapter;
import com.smartpack.packagemanager.serializables.BatchOptionsEntry;
import com.smartpack.packagemanager.serializables.PackageEntry;

import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import in.sunilpaulmathew.sCommon.PackageUtils.sPackageUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on July 13, 2025
 */
public abstract class BatchSelectionDialog extends BottomSheetDialog {

    boolean empty = true;
    private Queue<BatchOptionsEntry> mBatchOptionsItems;

    public BatchSelectionDialog(Queue<PackageEntry> packageNames, Activity activity) {
        super(activity);
        View rootView = View.inflate(activity, R.layout.layout_batch_selection, null);
        MaterialButton action = rootView.findViewById(R.id.action);
        MaterialButton cancel = rootView.findViewById(R.id.cancel);

        RecyclerView recyclerView = rootView.findViewById(R.id.recycler_view);

        recyclerView.addItemDecoration(new DividerItemDecoration(activity, DividerItemDecoration.VERTICAL));
        recyclerView.setLayoutManager(new LinearLayoutManager(activity));

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Handler handler = new Handler(Looper.getMainLooper());

            executor.execute(() -> {
                BatchOptionsAdapter adapter = new BatchOptionsAdapter(getData(packageNames, activity));

                handler.post(() -> recyclerView.setAdapter(adapter));
            });
        }

        cancel.setOnClickListener(v -> dismiss());

        action.setOnClickListener(v -> {
            try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
                Handler handler = new Handler(Looper.getMainLooper());

                executor.execute(() -> {
                    Queue<BatchOptionsEntry> selectedItems = new LinkedList<>();
                    for (BatchOptionsEntry items : mBatchOptionsItems) {
                        if (items.isChecked()) {
                            selectedItems.add(items);
                            if (empty) empty = false;
                        }
                    }

                    handler.post(() -> {
                        if (empty) return;
                        apply(selectedItems);
                        dismiss();
                    });
                });
            }
        });

        rootView.post(() -> {
            FrameLayout bottomSheet = findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;

                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
                behavior.setFitToContents(true);
            }
        });

        setOnDismissListener(DialogInterface::dismiss);
        setContentView(rootView);

        show();
    }

    private Queue<BatchOptionsEntry> getData(Queue<PackageEntry> packageNames, Activity activity) {
        mBatchOptionsItems = new LinkedList<>();
        for (PackageEntry packageID : packageNames) {
            if (packageID.getPackageName().contains(".") && sPackageUtils.isPackageInstalled(packageID.getPackageName(), activity)) {
                mBatchOptionsItems.add(new BatchOptionsEntry(sPackageUtils.getAppName(packageID.getPackageName(), activity), packageID.getPackageName(), sPackageUtils.getAppIcon(packageID.getPackageName(), activity), true, Integer.MIN_VALUE));
            }
        }
        return mBatchOptionsItems;
    }

    public abstract void apply(Queue<BatchOptionsEntry> data);

}