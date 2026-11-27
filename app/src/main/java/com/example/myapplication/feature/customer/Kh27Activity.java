package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Thanh toán đã xác nhận.
 */
public class Kh27Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_payment_confirmed);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        View btnBackTrack = findViewById(R.id.quayLaiTheoDoiDon);
        if (btnBackTrack != null) {
            btnBackTrack.setOnClickListener(v -> Flow.openScreen(this, "KH22"));
        }
    }
}
