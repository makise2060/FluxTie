package com.dawn.aurora.utils

import android.content.IntentFilter

fun newIntentFilter(action: String) =
    IntentFilter().apply {
        addAction(action)
    }