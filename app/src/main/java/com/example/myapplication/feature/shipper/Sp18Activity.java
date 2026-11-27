package com.example.myapplication.feature.shipper;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Bàn giao tiền thu hộ.
 *
 * <p>Generated from the Figma frame 5:3911.
 */
public class Sp18Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_cod_settlement);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.guiYeuCauXacNhanBanGiao);
        Flow.bindBack(this, R.id.xemLichSuDoiSoat);
    }
}
