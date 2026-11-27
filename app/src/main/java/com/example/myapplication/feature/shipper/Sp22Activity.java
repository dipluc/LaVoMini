package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SP22 · Giao trả không thành công.
 */
public class Sp22Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_delivery_failed);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindCommon(this);
        View btnToShop = findViewById(R.id.xemDuongVeShop);
        if (btnToShop != null) {
            btnToShop.setOnClickListener(v -> ShipperDirectionsActivity.openToShop(this));
        }
        Flow.bindBack(this, R.id.capNhatKhiShopNhanLaiTui);
        SupportDispatcher.bindTrigger(
                this,
                R.id.lienHeHoTroKhachHang,
                "SHIPPER",
                "Hỗ trợ giao trả không thành công",
                "Báo tình huống giao trả thất bại để Admin ghi nhận và hỗ trợ xử lý.",
                "Sự cố chuyến",
                ""
        );
    }
}
