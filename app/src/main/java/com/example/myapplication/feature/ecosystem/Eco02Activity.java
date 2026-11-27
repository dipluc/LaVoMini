package com.example.myapplication.feature.ecosystem;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Trao đổi trong đơn.
 *
 * <p>Generated from the Figma frame 5:5073.
 */
public class Eco02Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ecosystem_order_chat);

        Flow.bindActions(this, R.id.guiTinNhan);
        Flow.bindBack(this, R.id.baoNoiDungKhongPhuHop);
    }
}
