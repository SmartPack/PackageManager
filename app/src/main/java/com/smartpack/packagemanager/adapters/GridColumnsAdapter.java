package com.smartpack.packagemanager.adapters;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageButton;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.DynamicColors;
import com.smartpack.packagemanager.R;

import java.util.List;

import in.sunilpaulmathew.sCommon.CommonUtils.sCommonUtils;
import in.sunilpaulmathew.sCommon.ThemeUtils.sThemeUtils;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on December 08, 2026
 */
public class GridColumnsAdapter extends RecyclerView.Adapter<GridColumnsAdapter.ViewHolder> {

    private final int mode;
    private final List<Integer> data;
    private final OnItemClickListener listener;
    private int currentPosition = -1;

    public GridColumnsAdapter(List<Integer> items, int mode, OnItemClickListener listener) {
        this.data = items;
        this.mode = mode;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View rowItem = LayoutInflater.from(parent.getContext()).inflate(R.layout.recycle_view_grid_columns, parent, false);
        return new ViewHolder(rowItem);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        if (currentPosition == -1) {
            currentPosition = getCurrentValue(holder.itemView.getContext());
        }
        holder.icon.setImageBitmap(generateAlphabetIcon(String.valueOf(this.data.get(position)), currentPosition == this.data.get(position), holder.itemView.getContext()));
    }

    private Bitmap generateAlphabetIcon(String alphabet, boolean active, Context context) {
        float scale = context.getResources().getDisplayMetrics().density;
        int sizePx = (int) (36 * scale + 0.5f);

        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        boolean isDarkMode = sThemeUtils.isDarkTheme(context);

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (active) {
            bgPaint.setColor(getMaterial3Colors(sCommonUtils.getColor(R.color.colorSelectedDefault, context), context));
        } else {
            bgPaint.setColor(Color.parseColor(isDarkMode ? "#3A3A3C" : "#E4E4E6"));
        }

        RectF rect = new RectF(0, 0, sizePx, sizePx);
        canvas.drawRoundRect(rect, sizePx * 0.25f, sizePx * 0.25f, bgPaint);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        String textHex;
        if (active) {
            textHex = isDarkMode ? "#381E72" : "#FFFFFF";
        } else {
            textHex = isDarkMode ? "#8E8E93" : "#6E6E73";
        }
        textPaint.setColor(Color.parseColor(textHex));

        textPaint.setTextSize(sizePx * 0.45f);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextAlign(Paint.Align.CENTER);

        float xPos = sizePx / 2f;
        float yPos = (sizePx / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f);

        canvas.drawText(alphabet, xPos, yPos, textPaint);

        return bitmap;
    }

    private int getCurrentValue(Context context) {
        Configuration configuration = context.getResources().getConfiguration();
        boolean tablet = (configuration.screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK) >= Configuration.SCREENLAYOUT_SIZE_LARGE;

        if (mode == 1) {
            return sCommonUtils.getInt("landscapeSpan", tablet ? 3 : 2, context);
        } else {
            return sCommonUtils.getInt("portraitSpan", tablet ? 2 : 1, context);
        }
    }

    private static int getMaterial3Colors(int defaultColor, Context context) {
        int color = defaultColor;
        if (DynamicColors.isDynamicColorAvailable()) {
            Context dynamicClrCtx = DynamicColors.wrapContextIfAvailable(context, com.google.android.material.R.style.MaterialAlertDialog_Material3);
            TypedArray ta = dynamicClrCtx.obtainStyledAttributes(new int[] {
                    androidx.appcompat.R.attr.colorPrimary
            });
            color = ta.getColor(0, defaultColor);
            ta.recycle();
        }
        return color;
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        private final AppCompatImageButton icon;
        ViewHolder(@NonNull View view) {
            super(view);
            icon = view.findViewById(R.id.icon);

            view.setOnClickListener(v -> {
                currentPosition = data.get(getBindingAdapterPosition());
                listener.onItemClick(currentPosition);
                notifyItemRangeChanged(0, getItemCount());
            });
        }
    }

    public interface OnItemClickListener {
        void onItemClick(int newValue);
    }

}