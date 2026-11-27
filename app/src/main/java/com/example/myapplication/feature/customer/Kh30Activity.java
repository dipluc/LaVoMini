package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Bạn chưa có đơn giặt.
 *
 * <p>Generated from the Figma frame 5:5183.
 */
public class Kh30Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_empty_orders);

        Flow.bindActions(this, R.id.khamPhaShopGanBan);
        Flow.bindBack(this, R.id.veTrangChu);
    }
}
