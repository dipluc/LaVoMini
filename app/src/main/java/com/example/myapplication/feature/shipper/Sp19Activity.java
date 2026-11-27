package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * SP19 · Chưa có chuyến phù hợp.
 */
public class Sp19Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_no_matching_trips);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.lamMoiDanhSach);
        Flow.bindScreen(this, R.id.xemCaChuyenLayVaGiaoTra, "SP10");
        Flow.bindScreen(this, R.id.tamNghiNhanChuyen, "SP21");

        View expandBtn = findViewById(R.id.moRongPhamViLen5Km);
        if (expandBtn != null) {
            expandBtn.setOnClickListener(v -> {
                Toast.makeText(this, "Đã mở rộng bán kính nhận chuyến lên 5 km", Toast.LENGTH_SHORT).show();
                Flow.openScreen(this, "SP10");
            });
        }
    }
}
