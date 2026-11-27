package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Bằng chứng đơn giặt.
 *
 * <p>Generated from the Figma frame 5:3647.
 */
public class Kh23Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_order_evidence);

        Flow.bindActions(this, R.id.xemLichSuTrangThai);
        Flow.bindScreen(this, R.id.dungMinhChungDeGuiKhieuNai, "KH10");
    }
}
