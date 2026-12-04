package com.dawn.aurora.interfaces;

import android.view.View;

public interface OnItemClickListener<T> {
    void onClick(View itemView, T t, int position, int viewType);
}
