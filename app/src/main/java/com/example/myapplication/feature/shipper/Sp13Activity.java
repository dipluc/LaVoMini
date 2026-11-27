package com.example.myapplication.feature.shipper;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * SP13 · Bàn giao đồ tại shop.
 */
public class Sp13Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_handoff_to_shop);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        ShipperTrip.bindStep(this, R.id.hoanTatChangLay, com.example.myapplication.core.database.OrderFlow.AT_SHOP);
        Flow.bindScreen(this, R.id.veBangChuyenDangMo, "SP03");
        Flow.bindScreen(this, R.id.xemAnhVaBienBanBanGiao, "KH23");
    }
}
