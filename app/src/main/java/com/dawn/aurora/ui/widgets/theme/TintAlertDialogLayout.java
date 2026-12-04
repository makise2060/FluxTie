package com.dawn.aurora.ui.widgets.theme;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AlertDialogLayout;

import com.dawn.aurora.R;
import com.dawn.aurora.ui.common.theme.interfaces.Tintable;
import com.dawn.aurora.ui.common.theme.utils.ThemeUtils;
import com.dawn.aurora.utils.ThemeUtil;

@SuppressLint("RestrictedApi")
public class TintAlertDialogLayout extends AlertDialogLayout implements Tintable {
    private int mBackgroundTintResId;

    public TintAlertDialogLayout(@Nullable Context context) {
        this(context, null);
    }

    public TintAlertDialogLayout(@Nullable Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        if (isInEditMode()) {
            return;
        }
        if (attrs == null) {
            mBackgroundTintResId = R.color.default_color_background;
            applyTintColor();
            return;
        }
        @SuppressLint("CustomViewStyleable") TypedArray array = getContext().obtainStyledAttributes(attrs, R.styleable.TintView, 0, 0);
        mBackgroundTintResId = array.getResourceId(R.styleable.TintView_backgroundTint, R.color.default_color_background);
        array.recycle();
        applyTintColor();
    }

    @Override
    public void tint() {
        applyTintColor();
    }

    private void applyTintColor() {
        if (getBackground() == null) {
            setBackgroundColor(ThemeUtils.getColorById(getContext(), mBackgroundTintResId));
        } else {
            setBackground(ThemeUtils.tintDrawable(getBackground(), ThemeUtils.getColorById(getContext(), mBackgroundTintResId)));
        }
        ThemeUtil.setTranslucentDialogBackground(this);
    }
}
