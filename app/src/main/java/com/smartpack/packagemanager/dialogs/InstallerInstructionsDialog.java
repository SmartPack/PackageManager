package com.smartpack.packagemanager.dialogs;

import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.appcompat.widget.LinearLayoutCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.smartpack.packagemanager.R;

import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on October 25, 2025
 */
public abstract class InstallerInstructionsDialog extends BottomSheetDialog {

    public InstallerInstructionsDialog(Context context) {
        super(context);

        View rootView = View.inflate(context, R.layout.layout_installer_instructions, null);
        MaterialButton add = rootView.findViewById(R.id.add_button);
        LinearLayoutCompat hideLayout = rootView.findViewById(R.id.hide_layout);
        SwitchMaterial hideSwitch = rootView.findViewById(R.id.hide_switch);

        hideSwitch.setChecked(sCommonUtils.getBoolean("neverShow", false, context));

        hideLayout.setOnClickListener(v -> {
            if (hideSwitch.isChecked()) {
                sCommonUtils.saveBoolean("neverShow",false, context);
                hideSwitch.setChecked(false);
            } else {
                sCommonUtils.saveBoolean("neverShow",true, context);
                hideSwitch.setChecked(true);
            }
        });

        add.setOnClickListener(v -> {
            onMenuItemClicked();
            dismiss();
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

        setContentView(rootView);
        setOnDismissListener(DialogInterface::dismiss);
        show();
    }

    public abstract void onMenuItemClicked();

}