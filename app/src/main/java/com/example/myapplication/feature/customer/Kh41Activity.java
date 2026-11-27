package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Thông tin còn thiếu.
 *
 * <p>Generated from the Figma frame 7:222.
 */
public class Kh41Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_missing_info_error);

        Flow.bindActions(this, R.id.kiemTraVaTiepTuc);
        Flow.bindBack(this, R.id.hoanTatCacTruongDuocDanhDau);
    }
}
