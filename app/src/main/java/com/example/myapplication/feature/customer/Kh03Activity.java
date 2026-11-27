package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Đặt đơn thành công.
 */
public class Kh03Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_order_created);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.openHome(this));
        }

        View btnTrack = findViewById(R.id.theoDoiDon);
        if (btnTrack != null) {
            btnTrack.setOnClickListener(v -> Flow.openScreen(this, "KH22"));
        }

        View btnHome = findViewById(R.id.veTrangChu);
        if (btnHome != null) {
            btnHome.setOnClickListener(v -> Flow.openHome(this));
        }
    }
}
