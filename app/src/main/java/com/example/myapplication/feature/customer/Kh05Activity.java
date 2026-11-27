package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Chi tiết đơn đã xong.
 */
public class Kh05Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_order_completed_detail);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        View rateBtn = findViewById(R.id.danhGiaShopVaShipper);
        if (rateBtn != null) {
            rateBtn.setOnClickListener(v -> Flow.openScreen(this, "KH09"));
        }

        View complaintBtn = findViewById(R.id.guiKhieuNai);
        if (complaintBtn != null) {
            complaintBtn.setOnClickListener(v -> Flow.openScreen(this, "KH10"));
        }

        View reorderBtn = findViewById(R.id.datLaiDonNay);
        if (reorderBtn != null) {
            reorderBtn.setOnClickListener(v -> Flow.openScreen(this, "KH31"));
        }

        View receiptBtn = findViewById(R.id.xemBienNhanThanhToan);
        if (receiptBtn != null) {
            receiptBtn.setOnClickListener(v -> Flow.openScreen(this, "KH27"));
        }
    }
}
