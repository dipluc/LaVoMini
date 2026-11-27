package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Xác nhận giá thực tế.
 *
 * <p>Generated from the Figma frame 5:398.
 */
public class Kh14Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_confirm_actual_price);

        Flow.bindActions(this, R.id.dongYGiaMoi138000d);
    }
}
