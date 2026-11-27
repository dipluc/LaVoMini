package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Shipper đang đến lấy.
 *
 * <p>Generated from the Figma frame 5:3581.
 */
public class Kh20Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_shipper_coming_pickup);

        Flow.bindActions(this, R.id.xemThongTinBanGiao);
        Flow.bindScreen(this, R.id.baoVanDeVoiChuyenLay, "KH10");
    }
}
