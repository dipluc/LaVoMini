package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Đánh giá cửa hàng.
 */
public class Shop10Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_reviews);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.guiPhanHoiDanhGia);

        View r1 = findViewById(R.id.nguyenMinhAnh);
        View replyCard = findViewById(R.id.phanHoiCongKhai);
        View r2 = findViewById(R.id.khachHNam);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.tatCa, R.id.chuaTraLoi, R.id.n13Sao},
                new int[]{R.id.tatCa2, R.id.chuaTraLoi2, R.id.n13Sao2},
                0,
                idx -> {
                    if (r1 != null) r1.setVisibility(idx != 2 ? View.VISIBLE : View.GONE);
                    if (replyCard != null) replyCard.setVisibility(idx != 2 ? View.VISIBLE : View.GONE);
                    if (r2 != null) r2.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
                }
        );
    }
}
