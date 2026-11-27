package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Đánh giá của khách.
 */
public class Kh39Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_shop_reviews);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        View btnOrder = findViewById(R.id.chonDichVuTaiShop);
        if (btnOrder != null) {
            btnOrder.setOnClickListener(v -> Flow.openScreen(this, "KH31"));
        }
    }
}
