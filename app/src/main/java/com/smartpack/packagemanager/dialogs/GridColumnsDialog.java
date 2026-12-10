/*
 * Copyright (C) 2020-2025 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.dialogs;

import android.app.Activity;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textview.MaterialTextView;
import com.smartpack.packagemanager.R;
import com.smartpack.packagemanager.adapters.GridColumnsAdapter;
import com.smartpack.packagemanager.utils.Utils;

import java.util.ArrayList;
import java.util.List;

import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on December 08, 2026
 */
public class GridColumnsDialog extends MaterialAlertDialogBuilder {

    private AlertDialog alertDialog = null;
    private int portraitGrid = -1, landScapeGrid = -1;

    public GridColumnsDialog(Activity context) {
        super(context);

        View rootView = View.inflate(context, R.layout.layout_grid_columns, null);

        MaterialTextView portraitTitle = rootView.findViewById(R.id.title_portrait);
        MaterialTextView landscapeTitle = rootView.findViewById(R.id.title_landscape);
        RecyclerView recyclerViewPortrait = rootView.findViewById(R.id.recycler_view_portrait);
        RecyclerView recyclerViewLandscaper = rootView.findViewById(R.id.recycler_view_landscape);

        portraitTitle.setText(context.getString(R.string.grid_columns_count, context.getString(R.string.mode_portrait)));
        landscapeTitle.setText(context.getString(R.string.grid_columns_count, context.getString(R.string.mode_landscape)));

        recyclerViewPortrait.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        recyclerViewLandscaper.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));

        recyclerViewLandscaper.setAdapter(new GridColumnsAdapter(getData(), 1, newValue -> landScapeGrid = newValue));
        recyclerViewPortrait.setAdapter(new GridColumnsAdapter(getData(), 0, newValue -> portraitGrid = newValue));

        setIcon(R.drawable.ic_rows);
        setTitle(R.string.grid_columns);
        setView(rootView);
        setOnDismissListener(dialogInterface -> alertDialog.dismiss());
        setNeutralButton(R.string.cancel, (dialog, which) -> {
        });
        setPositiveButton(R.string.apply, (dialog, which) -> {
            if (portraitGrid == -1 && landScapeGrid == -1) return;
            if (portraitGrid != -1) {
                sCommonUtils.saveInt("portraitSpan", portraitGrid, context);
            }
            if (landScapeGrid != -1) {
                sCommonUtils.saveInt("landscapeSpan", landScapeGrid, context);
            }
            Utils.restartApp(context);
        });

        alertDialog = create();
        alertDialog.show();
    }

    private static List<Integer> getData() {
        List<Integer> data = new ArrayList<>();
        for (int i=1; i<8; i++) {
            data.add(i);
        }
        return data;
    }

}