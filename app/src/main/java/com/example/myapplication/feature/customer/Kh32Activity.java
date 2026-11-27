package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Ghi chú cho từng loại đồ.
 *
 * <p>Generated from the Figma frame 7:24.
 */
public class Kh32Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_item_note);

        Flow.bindActions(this, R.id.luuGhiChuChoAoSoMi);
        Flow.bindBack(this, R.id.quayLaiGioDoGiat);
    }
}
