package com.example.myapplication.feature.shipper;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * SP11 · Đã nhận chuyến thành công.
 */
public class Sp11Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_trip_accepted);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.batDauToiDiemLay);
        Flow.bindScreen(this, R.id.xemChuyenDangThucHien, "SP05");
        Flow.bindScreen(this, R.id.nhanTin, "ECO02");

        View btnDirections = findViewById(R.id.chiDuong);
        if (btnDirections != null) {
            btnDirections.setOnClickListener(v -> ShipperDirectionsActivity.openPickup(this));
        }

        View callBtn = findViewById(R.id.goiKhach);
        if (callBtn != null) {
            callBtn.setOnClickListener(v -> {
                Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:0901234567"));
                startActivity(dial);
            });
        }
    }
}
