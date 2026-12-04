package com.dawn.aurora.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.dawn.aurora.utils.TiebaUtil;

public class OKSignActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TiebaUtil.startSign(this);
        finish();
    }
}
