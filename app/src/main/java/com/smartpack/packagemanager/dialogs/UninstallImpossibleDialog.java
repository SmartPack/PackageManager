/*
 * Copyright (C) 2020-2025 sunilpaulmathew <sunil.kde@gmail.com>
 *
 * This file is part of Package Manager, a simple, yet powerful application
 * to manage other application installed on an android device.
 *
 */

package com.smartpack.packagemanager.dialogs;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatImageButton;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textview.MaterialTextView;
import com.smartpack.packagemanager.R;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on November 08, 2026
 */
public abstract class UninstallImpossibleDialog extends MaterialAlertDialogBuilder {

    private AlertDialog alertDialog = null;

    public UninstallImpossibleDialog(Drawable drawable, String appName, Context context) {
        super(context);

        View rootView = View.inflate(context, R.layout.layout_info_dialog, null);

        AppCompatImageButton icon = rootView.findViewById(R.id.icon);
        MaterialButton cancel = rootView.findViewById(R.id.cancel);
        MaterialTextView text = rootView.findViewById(R.id.text);

        icon.setImageDrawable(drawable);
        String titleText = context.getString(R.string.uninstall_impossible_message, appName);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, getTextSize(titleText.length()));
        text.setText(titleText);

        setView(rootView);

        cancel.setOnClickListener(v -> {
            onDismiss();
            alertDialog.dismiss();
        });

        setOnDismissListener(dialogInterface -> {
            onDismiss();
            alertDialog.dismiss();
        });

        alertDialog = create();
        alertDialog.show();
    }

    private int getTextSize(int length) {
        if (length >= 100) {
            return 15;
        } else if (length >= 50) {
            return 17;
        } else {
            return 20;
        }
    }

    public abstract void onDismiss();

}