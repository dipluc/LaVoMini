package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * SP12 · Chuyến không còn mở.
 */
public class Sp12Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_trip_unavailable);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.quayLaiChuyenDangMo);
        Flow.bindScreen(this, R.id.lamMoiDanhSach, "SP03");

        View expandBtn = findViewById(R.id.moRongPhamViTimKiem);
        if (expandBtn != null) {
            expandBtn.setOnClickListener(v -> {
                Toast.makeText(this, "Đã mở rộng phạm vi tìm kiếm lên 5 km", Toast.LENGTH_SHORT).show();
                Flow.openScreen(this, "SP10");
            });
        }
    }
}
