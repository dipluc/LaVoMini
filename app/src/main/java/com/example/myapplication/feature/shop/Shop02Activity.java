package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SHOP02 · Tổng quan cửa hàng.
 */
public class Shop02Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_dashboard);

        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;
        Flow.bindActions(this, R.id.quanLyDonCuaHang);
        SupportDispatcher.attachTopBarSupport(this, "SHOP", "Hỗ trợ đối tác");

        TextView statusText = findViewById(R.id.dangNhanDon23112026);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.dangMo, R.id.tamNgung},
                new int[]{R.id.dangMo2, R.id.tamNgung2},
                0,
                idx -> {
                    if (statusText != null) {
                        statusText.setText(idx == 0
                                ? "● Đang nhận đơn · 23/11/2026"
                                : "○ Tạm ngưng nhận đơn mới · 23/11/2026");
                    }
                }
        );

        // Số liệu thật của tiệm.
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int total = db.getAllOrders().size();
        int running = db.getOrdersByStatus("RUNNING").size();
        TextView tToday = findViewById(R.id.n12Don);
        if (tToday != null) tToday.setText(total + " đơn");
        TextView tNew = findViewById(R.id.n4Don);
        if (tNew != null) tNew.setText(running + " đơn");

        Flow.bindScreen(this, R.id.lichGiat, "SHOP05");
        Flow.bindScreen(this, R.id.dichVu, "SHOP06");
        Flow.bindScreen(this, R.id.nhanVien, "SHOP08");
        Flow.bindScreen(this, R.id.donMoiGh23110049, "SHOP04");
        Flow.bindScreen(this, R.id.donMoiCanXacNhan, "SHOP03");
        Flow.bindScreen(this, R.id.doanhThuTienGiat, "SHOP09");
        Flow.bindScreen(this, R.id.danhGiaCuaHangRow, "SHOP10");
    }

    @Override
    protected void onResume() {
        super.onResume();
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        java.util.List<com.example.myapplication.core.database.Shop> shops = db.getAllShops();
        if (!shops.isEmpty()) {
            com.example.myapplication.core.database.Shop s = shops.get(0);
            int reviews = db.getReviewsForShop(s.name).size();
            int count = Math.max(s.reviewCount, reviews);
            TextView tvRating = findViewById(R.id.tvShopRatingValue);
            if (tvRating != null) {
                tvRating.setText(String.format(java.util.Locale.US, "★ %.1f (%d)  ›", s.rating, count).replace('.', ','));
            }
        }
    }
}
