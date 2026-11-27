package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Lịch sử chuyến.
 */
public class Sp16Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_trip_history);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.xemChiTietChuyenDaChon);
        Flow.bindScreen(this, R.id.moBaoCaoThuNhap, "SP08");

        View t1 = findViewById(R.id.gh23110041ChangGiaoTra);
        View t2 = findViewById(R.id.gh23110039ChangLay);
        View t3 = findViewById(R.id.gh22110036ChangLay);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.hoanTat, R.id.dangLam, R.id.daHuy},
                new int[]{R.id.hoanTat2, R.id.dangLam2, R.id.daHuy2},
                0,
                idx -> {
                    if (t1 != null) t1.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
                    if (t2 != null) t2.setVisibility(idx != 2 ? View.VISIBLE : View.GONE);
                    if (t3 != null) t3.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
                }
        );
    }
}
