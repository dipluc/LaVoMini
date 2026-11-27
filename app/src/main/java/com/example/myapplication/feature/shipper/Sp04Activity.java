package com.example.myapplication.feature.shipper;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * Chi tiết chuyến mở.
 *
 * <p>Generated from the Figma frame 5:574.
 */
public class Sp04Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_open_trip_detail);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        ShipperTrip.bindStep(this, R.id.nhanChuyen, com.example.myapplication.core.database.OrderFlow.PICKING_UP);
        Flow.bindBack(this, R.id.boQuaVeDanhSachChuyen);
    }
}
