package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Hủy đơn.
 *
 * <p>Generated from the Figma frame 5:442.
 */
public class Kh16Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_cancel_order);

        Flow.bindActions(this, R.id.xacNhanHuyDon);
    }
}
