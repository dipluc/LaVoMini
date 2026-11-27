package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Báo cáo doanh thu.
 */
public class Shop09Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_revenue_report);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.xuatBaoCaoDoanhThu);
        Flow.bindScreen(this, R.id.xemChiTietCacDonDaDoiSoat, "SHOP03");

        TextView rev = findViewById(R.id.n7560000d);
        TextView sub = findViewById(R.id.n72DonHoanTat172311);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.homNay, R.id.n7Ngay, R.id.thangNay},
                new int[]{R.id.homNay2, R.id.n7Ngay2, R.id.thangNay2},
                1,
                idx -> {
                    String[][] stats = {
                            {"1.260.000đ", "12 đơn hoàn tất · Hôm nay"},
                            {"7.560.000đ", "72 đơn hoàn tất · 17–23/11"},
                            {"31.420.000đ", "298 đơn hoàn tất · Tháng 11"}
                    };
                    if (rev != null) rev.setText(stats[idx][0]);
                    if (sub != null) sub.setText(stats[idx][1]);
                }
        );
    }
}
