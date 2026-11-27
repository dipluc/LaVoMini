package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Tùy chọn lấy và trả.
 *
 * <p>Generated from the Figma frame 5:486.
 */
public class Kh18Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_pickup_delivery_options);

        Flow.bindActions(this, R.id.tiepTucChonDiaChiVaGio);
    }
}
