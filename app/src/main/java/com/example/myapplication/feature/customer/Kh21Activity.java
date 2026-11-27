package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Đồ sẵn sàng · Mã nhận.
 *
 * <p>Generated from the Figma frame 5:3603.
 */
public class Kh21Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_laundry_ready_pickup_code);

        Flow.bindActions(this, R.id.xemChiTietDon);
        Flow.bindScreen(this, R.id.canDoiSangGiaoTanNoiLienHeShop, "ECO02");
    }
}
