package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * AD12 · Nội dung và dịch vụ.
 */
public class Ad12Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_content_services);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindCommon(this);
        View saveBtn = findViewById(R.id.luuDanhMucDichVu);
        if (saveBtn != null) saveBtn.setOnClickListener(v -> {
            com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this)
                    .addAdminLog("CONFIG", "Lưu danh mục dịch vụ", "Admin lưu thay đổi tại màn AD12");
            android.widget.Toast.makeText(this, "Đã lưu và ghi vào nhật ký cấu hình", android.widget.Toast.LENGTH_SHORT).show();
        });
        Flow.bindToast(this, R.id.themDichVuChuan, "Sẵn sàng nhập danh mục dịch vụ chuẩn mới");

        EditText etName = findViewById(R.id.oNhapTenDichVuDonVi);
        EditText etPrice = findViewById(R.id.oNhapGiaToiThieuGiaToiDa);

        View c1 = findViewById(R.id.giatSay);
        View c2 = findViewById(R.id.giatHap);
        View c3 = findViewById(R.id.chanGa);

        if (c1 != null) {
            c1.setOnClickListener(v -> {
                if (etName != null) etName.setText("Giặt sấy · kg");
                if (etPrice != null) etPrice.setText("12.000đ · 30.000đ");
            });
        }
        if (c2 != null) {
            c2.setOnClickListener(v -> {
                if (etName != null) etName.setText("Giặt hấp · món");
                if (etPrice != null) etPrice.setText("25.000đ · 120.000đ");
            });
        }
        if (c3 != null) {
            c3.setOnClickListener(v -> {
                if (etName != null) etName.setText("Chăn, ga · món");
                if (etPrice != null) etPrice.setText("40.000đ · 150.000đ");
            });
        }

        Flow.bindSegmentedBar(this,
                new int[]{R.id.dichVuChuan, R.id.noiDung, R.id.banner},
                new int[]{R.id.dichVuChuan2, R.id.noiDung2, R.id.banner2},
                0,
                idx -> {
                    if (idx == 1 && etName != null) {
                        etName.setText("Hướng dẫn phân loại đồ · FAQ");
                    } else if (idx == 2 && etName != null) {
                        etName.setText("Banner ưu đãi tuần xanh 20%");
                    } else if (idx == 0 && etName != null) {
                        etName.setText("Giặt sấy · kg");
                    }
                });

        Flow.bindSegmentedBar(this,
                new int[]{R.id.dangBat, R.id.tamTat},
                new int[]{R.id.dangBat2, R.id.tamTat2},
                0,
                idx -> Toast.makeText(this,
                        idx == 0 ? "Danh mục ở trạng thái Đang bật" : "Đã chuyển sang Tạm tắt",
                        Toast.LENGTH_SHORT).show());
    }
}
