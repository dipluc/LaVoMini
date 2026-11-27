package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SHOP07 · Thiết lập cửa hàng.
 */
public class Shop07Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_settings);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.luuThietLap);
        SupportDispatcher.attachTopBarSupport(this, "SHOP", "Hỗ trợ đối tác");

        View acceptCard = findViewById(R.id.dangNhanDonMoi);
        android.widget.TextView badge = findViewById(R.id.dangBat);
        if (acceptCard != null && badge != null) {
            final boolean[] accepting = {true};
            acceptCard.setOnClickListener(v -> {
                accepting[0] = !accepting[0];
                badge.setText(accepting[0] ? "✓ ĐANG BẬT" : "TẠM NGƯNG");
                badge.setTextColor(getColor(accepting[0] ? R.color.status_success : R.color.status_warning));
            });
        }

        Flow.bindScreen(this, R.id.xemDanhGiaCuaHang, "SHOP10");

        View logout = findViewById(R.id.dangXuatCuaHang);
        if (logout != null) {
            logout.setOnClickListener(v -> Flow.logout(this));
        }
    }
}
