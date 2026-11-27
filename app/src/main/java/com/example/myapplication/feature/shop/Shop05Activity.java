package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Lịch giặt và công suất.
 */
public class Shop05Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_schedule_capacity);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.dieuChinhLichGiat);
        Flow.bindScreen(this, R.id.xemHangDoiUuTien, "SHOP03");

        TextView capTitle = findViewById(R.id.congSuatNgay23112);
        TextView capSub = findViewById(R.id.n120180Kg67CongSuat);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.n2211, R.id.n2311, R.id.n2411},
                new int[]{R.id.n22112, R.id.n23112, R.id.n24112},
                1,
                idx -> {
                    String[][] vals = {
                            {"Công suất ngày 22/11", "162 / 180 kg · 90%"},
                            {"Công suất ngày 23/11", "120 / 180 kg · 67%"},
                            {"Công suất ngày 24/11", "48 / 180 kg · 27%"}
                    };
                    if (capTitle != null) capTitle.setText(vals[idx][0]);
                    if (capSub != null) capSub.setText(vals[idx][1]);
                }
        );

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.doiKhungGio, R.id.phanCong},
                new int[]{R.id.doiKhungGio2, R.id.phanCong2},
                0,
                idx -> {}
        );
    }
}
