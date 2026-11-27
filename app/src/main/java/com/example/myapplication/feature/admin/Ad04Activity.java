package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * AD04 · Quản lý tài khoản.
 */
public class Ad04Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_account_management);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindActions(this, R.id.xemLaiVaXacNhanHanhDong);

        View vKh1 = findViewById(R.id.nguyenMinhAnh);
        View vSp = findViewById(R.id.tranQuocHuy);
        View vKh2 = findViewById(R.id.taiKhoanKhachKh0028);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.khachHang, R.id.shipper, R.id.cuaHang},
                new int[]{R.id.khachHang2, R.id.shipper2, R.id.cuaHang2},
                0,
                idx -> {
                    if (idx == 0) {
                        if (vKh1 != null) vKh1.setVisibility(View.VISIBLE);
                        if (vSp != null) vSp.setVisibility(View.GONE);
                        if (vKh2 != null) vKh2.setVisibility(View.VISIBLE);
                    } else if (idx == 1) {
                        if (vKh1 != null) vKh1.setVisibility(View.GONE);
                        if (vSp != null) vSp.setVisibility(View.VISIBLE);
                        if (vKh2 != null) vKh2.setVisibility(View.GONE);
                    } else {
                        if (vKh1 != null) vKh1.setVisibility(View.VISIBLE);
                        if (vSp != null) vSp.setVisibility(View.VISIBLE);
                        if (vKh2 != null) vKh2.setVisibility(View.GONE);
                    }
                });

        TextView cta = findViewById(R.id.xemLaiVaXacNhanHanhDong);
        Flow.bindSegmentedBar(this,
                new int[]{R.id.khoa, R.id.moKhoa, R.id.xoa},
                new int[]{R.id.khoa2, R.id.moKhoa2, R.id.xoa2},
                0,
                idx -> {
                    if (cta == null) return;
                    if (idx == 0) cta.setText("Xác nhận tạm khóa tài khoản");
                    else if (idx == 1) cta.setText("Xác nhận mở khóa tài khoản");
                    else cta.setText("Xem lại & xác nhận xóa tài khoản");
                });

        View logout = findViewById(R.id.dangXuatAdmin);
        if (logout != null) {
            logout.setOnClickListener(v -> {
                Toast.makeText(this, "Đã đăng xuất khỏi tài khoản quản trị", Toast.LENGTH_SHORT).show();
                Flow.logout(this);
            });
        }
    }
}
