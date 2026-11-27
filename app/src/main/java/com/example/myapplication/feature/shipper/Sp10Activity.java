package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Chuyến mở quanh bạn.
 */
public class Sp10Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_nearby_open_trips);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.xemChiTietChuyenDaChon);
        Flow.bindScreen(this, R.id.n12000dChuyenLayDo, "SP04");
        Flow.bindScreen(this, R.id.n12000dGiaoTraDoSach, "SP04");
        Flow.bindScreen(this, R.id.n20000dChuyenLayDo, "SP04");

        View c1 = findViewById(R.id.n12000dChuyenLayDo);
        View c2 = findViewById(R.id.n12000dGiaoTraDoSach);
        View c3 = findViewById(R.id.n20000dChuyenLayDo);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.ganNhat, R.id.layDo, R.id.giaoTra},
                new int[]{R.id.ganNhat2, R.id.layDo2, R.id.giaoTra2},
                0,
                idx -> {
                    if (c1 != null) c1.setVisibility(idx == 2 ? View.GONE : View.VISIBLE);
                    if (c2 != null) c2.setVisibility(idx == 1 ? View.GONE : View.VISIBLE);
                    if (c3 != null) c3.setVisibility(idx == 2 ? View.GONE : View.VISIBLE);
                }
        );
    }
}
