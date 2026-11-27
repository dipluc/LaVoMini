package com.example.myapplication.feature.staff;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * NV01 · Hàng đợi công việc.
 */
public class Nv01Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_work_queue);

        if (!Flow.requireRole(this, "STAFF", "SHOP", "ADMIN")) return;
        Flow.bindActions(this, R.id.quetMaDeTiepNhan);
        SupportDispatcher.attachTopBarSupport(this, "STAFF", "Sự cố cửa hàng");

        Flow.bindScreen(this, R.id.gh231100495KgUocTinh, "NV02");
        Flow.bindScreen(this, R.id.gh2311004252Kg, "NV03");
        Flow.bindScreen(this, R.id.gh221100382Mon, "NV04");

        View t1 = findViewById(R.id.gh231100495KgUocTinh);
        View t2 = findViewById(R.id.gh2311004252Kg);
        View t3 = findViewById(R.id.gh221100382Mon);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.canNhan, R.id.dangGiat, R.id.choQc},
                new int[]{R.id.canNhan2, R.id.dangGiat2, R.id.choQc2},
                0,
                idx -> {
                    if (t1 != null) t1.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
                    if (t2 != null) t2.setVisibility(idx <= 1 ? View.VISIBLE : View.GONE);
                    if (t3 != null) t3.setVisibility(idx == 0 || idx == 2 ? View.VISIBLE : View.GONE);
                }
        );

        // Dòng đầu hàng đợi = đơn THẬT đang xử lý tại tiệm.
        Order o = AppDatabaseHelper.getInstance(this).getActiveShopOrder();
        TextView row1 = findViewById(R.id.gh231100495KgUocTinh2);
        TextView priority = findViewById(R.id.uuTienSapDen);
        if (o != null) {
            if (row1 != null) {
                row1.setText(o.orderCode + " · "
                        + String.format(java.util.Locale.US, "%.1f", o.weightKg) + " kg");
            }
            if (priority != null) priority.setText(o.statusLabel);
        }
    }
}
