package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Đổi lịch lấy đồ.
 *
 * <p>Generated from the Figma frame 5:420.
 */
public class Kh15Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_reschedule_pickup);

        Flow.bindActions(this, R.id.xacNhanDoiLich);
    }
}
