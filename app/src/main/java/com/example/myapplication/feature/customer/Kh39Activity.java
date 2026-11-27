package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopFilterPrefs;

import java.util.Locale;

/**
 * KH39 · Đánh giá của khách.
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

        Shop shop = AppDatabaseHelper.getInstance(this).getShopById(ShopFilterPrefs.getSelectedShopId(this));
        if (shop != null) {
            TextView tvTitle = findViewById(R.id.danhGiaCuaKhach);
            if (tvTitle != null) {
                tvTitle.setText("Đánh giá · " + shop.name);
            }
            TextView tvScore = findViewById(R.id.n495);
            if (tvScore != null) {
                tvScore.setText(String.format(Locale.US, "%.1f", shop.rating).replace('.', ','));
            }
        }

        View r1 = findViewById(R.id.nguyenMinhAnh);
        View r2 = findViewById(R.id.hNam);
        View r3 = findViewById(R.id.ngocLinh);

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.tatCa, R.id.n5Sao, R.id.n13Sao},
                new int[]{R.id.tatCa2, R.id.n5Sao2, R.id.n13Sao2},
                0,
                idx -> {
                    if (r1 != null) r1.setVisibility(idx == 2 ? View.GONE : View.VISIBLE);
                    if (r2 != null) r2.setVisibility(idx == 1 ? View.GONE : View.VISIBLE);
                    if (r3 != null) r3.setVisibility(idx == 2 ? View.GONE : View.VISIBLE);
                }
        );

        View btnOrder = findViewById(R.id.chonDichVuTaiShop);
        if (btnOrder != null) {
            btnOrder.setOnClickListener(v -> Flow.openScreen(this, "KH31"));
        }

        View btnMore = findViewById(R.id.xemThemDanhGia);
        if (btnMore != null) {
            btnMore.setOnClickListener(v ->
                    Toast.makeText(this, "Đã hiển thị toàn bộ đánh giá nổi bật gần đây", Toast.LENGTH_SHORT).show());
        }
    }
}
