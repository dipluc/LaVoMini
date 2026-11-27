package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Chưa đạt đơn tối thiểu.
 *
 * <p>Generated from the Figma frame 7:244.
 */
public class Kh42Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_min_order_error);

        Flow.bindActions(this, R.id.tiepTucDatGiat);
        Flow.bindBack(this, R.id.chuaDuMucToiThieuDeXacNhan);
    }
}
