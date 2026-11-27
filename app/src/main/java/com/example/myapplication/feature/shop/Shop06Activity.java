package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Dịch vụ và bảng giá.
 */
public class Shop06Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_services_pricing);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.luuDichVu);
        Flow.bindToast(this, R.id.themDichVuMoi, "Đã thêm dịch vụ mẫu mới vào danh sách bảng giá");

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.dangBat, R.id.tamTat},
                new int[]{R.id.dangBat2, R.id.tamTat2},
                0,
                idx -> {}
        );

        TextView editHeader = findViewById(R.id.chinhSuaGiatSay);
        EditText etPrice = findViewById(R.id.oNhapDonGiaDKg);
        EditText etMin = findViewById(R.id.oNhapThoiGianXuLyToiThieu);
        bindServicePick(R.id.giatSay18000dKg, "Chỉnh sửa giặt sấy", "18.000", "24 giờ · 3 kg", editHeader, etPrice, etMin);
        bindServicePick(R.id.giatHap35000dMon, "Chỉnh sửa giặt hấp", "35.000", "48 giờ · 1 món", editHeader, etPrice, etMin);
        bindServicePick(R.id.chanGa60000dMon, "Chỉnh sửa chăn, ga", "60.000", "48 giờ · 1 món", editHeader, etPrice, etMin);
    }

    private void bindServicePick(int cardId, String title, String price, String minSpec,
                                 TextView editHeader, EditText etPrice, EditText etMin) {
        View card = findViewById(cardId);
        if (card != null) {
            card.setOnClickListener(v -> {
                if (editHeader != null) editHeader.setText(title);
                if (etPrice != null) etPrice.setText(price);
                if (etMin != null) etMin.setText(minSpec);
            });
        }
    }
}
