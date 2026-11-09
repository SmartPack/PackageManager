package navView;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import bottomNavView.R;
import navView.adapters.NavViewAdapter;
import navView.serializables.NavViewEntry;
import navView.utils.NavViewUtils;

import java.util.List;

/*
 * Created by sunilpaulmathew <sunil.kde@gmail.com> on July 13, 2026
 */
public class NavView extends FrameLayout {

    private final LinearLayoutCompat layoutMain;
    private final MaterialButton extraButton;
    private final RecyclerView recyclerView;
    private NavViewAdapter adapter;
    private OnItemSelectedListener itemSelectedListener;

    public NavView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        View view = inflate(context, R.layout.layout_navview, this);

        layoutMain = view.findViewById(R.id.layout_main);
        recyclerView = view.findViewById(R.id.recycler_view);
        extraButton = view.findViewById(R.id.button);

        setOrientation(getResources().getConfiguration(), context);
    }

    private Fragment getOrCreateFragment(NavViewEntry.FragmentSupplier supplier, int position) {
        if (!(getContext() instanceof FragmentActivity) || supplier == null) {
            return null;
        }

        FragmentManager fm = ((FragmentActivity) getContext()).getSupportFragmentManager();
        String tag = "nav_tab_" + position;

        Fragment fragment = fm.findFragmentByTag(tag);

        if (fragment == null || fragment.isDetached()) {
            fragment = supplier.create();
        }

        return fragment;
    }

    public void setNavigationItems(List<NavViewEntry> entries) {
        adapter = new NavViewAdapter(entries, (fragmentSupplier, position) -> {
            if (itemSelectedListener != null) {
                Fragment fragment = getOrCreateFragment(fragmentSupplier, position);

                if (fragment != null) {
                    itemSelectedListener.onItemSelected(fragment, position);
                }
            }
        });
        recyclerView.setAdapter(adapter);
    }

    public void setOrientation(Configuration configuration, Context context) {
        boolean landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;

        if (layoutMain != null) {
            layoutMain.setOrientation(landscape ? LinearLayoutCompat.VERTICAL : LinearLayoutCompat.HORIZONTAL);
        }

        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(context, landscape ? LinearLayoutManager.VERTICAL : LinearLayoutManager.HORIZONTAL, false));
            LinearLayoutCompat.LayoutParams rvParams = (LinearLayoutCompat.LayoutParams) recyclerView.getLayoutParams();
            if (rvParams == null) {
                rvParams = new LinearLayoutCompat.LayoutParams(0, 0);
            }

            if (landscape) {
                rvParams.width = LinearLayoutCompat.LayoutParams.WRAP_CONTENT;
                rvParams.height = 0;
            } else {
                rvParams.width = 0;
                rvParams.height = LinearLayoutCompat.LayoutParams.WRAP_CONTENT;
            }
            rvParams.weight = 1.0f;
            recyclerView.setLayoutParams(rvParams);
        }
        requestLayout();
    }

    public interface OnItemSelectedListener {
        void onItemSelected(Fragment fragment, int position);
    }

    public interface OnMenuButtonClickedListener {
        void onMenuClicked();
    }

    public void setOnItemSelectedListener(OnItemSelectedListener listener) {
        this.itemSelectedListener = listener;
    }

    public void setOnMenuButtonClicked(int iconRes, OnMenuButtonClickedListener listener) {
        extraButton.setIconResource(iconRes);
        extraButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMenuClicked();
            }
        });
        extraButton.setIconTint(ColorStateList.valueOf(NavViewUtils.getMaterialColorInactive(extraButton.getContext())));
        extraButton.setVisibility(VISIBLE);
        extraButton.setCheckable(false);
    }

    public void setSelectedPosition(int position) {
        if (adapter != null) {
            adapter.setSelectedPosition(position);

            NavViewEntry entry = adapter.getNavViewEntry(position);
            if (entry != null && itemSelectedListener != null) {
                Fragment fragment = getOrCreateFragment(entry.getSupplier(), position);
                if (fragment != null) {
                    itemSelectedListener.onItemSelected(fragment, position);
                }
            }
        }
    }

}