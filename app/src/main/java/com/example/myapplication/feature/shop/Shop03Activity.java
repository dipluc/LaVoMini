package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SHOP03 · Quản lý đơn giặt.
 */
public class Shop03Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_order_management);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.moDonMoiCanXacNhan);
        Flow.bindScreen(this, R.id.gh23110049MaiPhuong, "SHOP04");
        Flow.bindScreen(this, R.id.locThemDaXongTreHenDaHuy, "SHOP09");
        SupportDispatcher.attachTopBarSupport(this, "SHOP", "Hỗ trợ đơn hàng");

        View c1 = findViewById(R.id.gh23110049MaiPhuong);
        View c2 = findViewById(R.id.gh23110046MinhAnh);
        View c3 = findViewById(R.id.gh23110042MinhAnh);
        View c4 = findViewById(R.id.gh22110038HaiNam);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.moi4, R.id.dangXuLy, R.id.sanSang},
                new int[]{R.id.moi42, R.id.dangXuLy2, R.id.sanSang2},
                0,
                idx -> {
                    if (c1 != null) c1.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
                    if (c2 != null) c2.setVisibility(idx != 2 ? View.VISIBLE : View.GONE);
                    if (c3 != null) c3.setVisibility(idx == 1 ? View.VISIBLE : (idx == 0 ? View.VISIBLE : View.GONE));
                    if (c4 != null) c4.setVisibility(idx != 1 ? View.VISIBLE : View.GONE);
                }
        );
    }
}
