package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Khung giờ vừa hết chỗ.
 *
 * <p>Generated from the Figma frame 7:288.
 */
public class Kh44Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_slot_full_error);

        Flow.bindActions(this, R.id.capNhatLichLay14001600);
        Flow.bindBack(this, R.id.quayLaiChonNgayKhac);
    }
}
