package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Địa chỉ ngoài vùng phục vụ.
 *
 * <p>Generated from the Figma frame 7:266.
 */
public class Kh43Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_out_of_area_error);

        Flow.bindActions(this, R.id.chonLaiDiaChiTra);
        Flow.bindBack(this, R.id.giuDiaChiLayHienTai);
    }
}
