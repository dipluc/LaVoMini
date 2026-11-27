package com.example.myapplication.feature.staff;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopTask;

/**
 * NV05 · Bàn giao đồ.
 */
public class Nv05Activity extends AppCompatActivity {

    private boolean cashCollected = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_customer_handover);
        if (!Flow.requireRole(this, "STAFF", "SHOP", "ADMIN")) return;

        ShopTask.bindStep(this, R.id.xacNhanBanGiaoVaHoanTat, com.example.myapplication.core.database.OrderFlow.DONE);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.khachTuLay, R.id.giaoShipper},
                new int[]{R.id.khachTuLay2, R.id.giaoShipper2},
                0,
                idx -> {
                    if (idx == 1) {
                        Flow.openScreen(this, "NV06");
                    }
                }
        );

        View cashRow = findViewById(R.id.daThu70000dTaiQuay);
        TextView cashTitle = findViewById(R.id.daThu70000dTaiQuay2);
        if (cashRow != null && cashTitle != null) {
            cashRow.setOnClickListener(v -> {
                cashCollected = !cashCollected;
                cashTitle.setText(cashCollected
                        ? "✓ Đã thu 70.000đ tại quầy"
                        : "☐ Chưa xác nhận thu 70.000đ tại quầy");
                cashTitle.setTextColor(getColor(cashCollected ? R.color.text_primary : R.color.text_warning));
            });
        }
    }
}
