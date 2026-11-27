package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;

/**
 * AD05 · Quản lý toàn bộ đơn.
 */
public class Ad05Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_all_orders);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindActions(this, R.id.dieuPhoiDonCanXuLy);
        Flow.bindScreen(this, R.id.xemLichSuThayDoi, "AD06");
        Flow.bindScreen(this, R.id.gh23110049GiatSach24h, "AD06");
        Flow.bindScreen(this, R.id.gh23110046GiatSach24h, "AD15");
        Flow.bindScreen(this, R.id.gh23110042GiatSach24h, "AD13");
        Flow.bindScreen(this, R.id.gh21110030AnNhien, "AD08");

        // Thẻ đầu = đơn THẬT trong hệ thống.
        Order o = AppDatabaseHelper.getInstance(this).getActiveShopOrder();
        if (o == null) o = AppDatabaseHelper.getInstance(this).getOrderById(1);
        if (o != null) {
            TextView card1 = findViewById(R.id.gh23110049GiatSach24h2);
            if (card1 != null) card1.setText(o.orderCode + " · " + o.shopName);
            TextView badge = findViewById(R.id.chuyenMoQua10Phut);
            if (badge != null) badge.setText(o.statusLabel);
        }

        View c1 = findViewById(R.id.gh23110049GiatSach24h);
        View c2 = findViewById(R.id.gh23110046GiatSach24h);
        View c3 = findViewById(R.id.gh23110042GiatSach24h);
        View c4 = findViewById(R.id.gh21110030AnNhien);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.dangChay, R.id.canXuLy, R.id.tatCa},
                new int[]{R.id.dangChay2, R.id.canXuLy2, R.id.tatCa2},
                1,
                idx -> {
                    if (idx == 0) {
                        if (c1 != null) c1.setVisibility(View.GONE);
                        if (c2 != null) c2.setVisibility(View.VISIBLE);
                        if (c3 != null) c3.setVisibility(View.VISIBLE);
                        if (c4 != null) c4.setVisibility(View.GONE);
                    } else if (idx == 1) {
                        if (c1 != null) c1.setVisibility(View.VISIBLE);
                        if (c2 != null) c2.setVisibility(View.VISIBLE);
                        if (c3 != null) c3.setVisibility(View.GONE);
                        if (c4 != null) c4.setVisibility(View.VISIBLE);
                    } else {
                        if (c1 != null) c1.setVisibility(View.VISIBLE);
                        if (c2 != null) c2.setVisibility(View.VISIBLE);
                        if (c3 != null) c3.setVisibility(View.VISIBLE);
                        if (c4 != null) c4.setVisibility(View.VISIBLE);
                    }
                });
    }
}
