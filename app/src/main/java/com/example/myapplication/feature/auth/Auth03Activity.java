package com.example.myapplication.feature.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Tạo tài khoản.
 */
public class Auth03Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_register);

        Flow.bindActions(this, R.id.taoTaiKhoan);
        Flow.bindBack(this, R.id.daCoTaiKhoanDangNhap);

        setupRolePicker();
        setupAgreement();
    }

    private boolean agreed = true;

    /** Checkbox đồng ý điều khoản (tự vẽ để hiện rõ dấu tick trắng). */
    private void setupAgreement() {
        View row = findViewById(R.id.toiDongYDieuKhoanSuDungVaChinhSachQuyenR);
        ImageView icon = findViewById(R.id.icDongY);
        if (row == null || icon == null) return;
        row.setOnClickListener(v -> {
            agreed = !agreed;
            icon.setImageResource(agreed ? R.drawable.check_on_teal : R.drawable.check_off_gray);
        });
    }

    /** 3 hàng vai trò tự vẽ: bấm hàng nào thì hàng đó hiện chấm teal. */
    private void setupRolePicker() {
        int[][] rows = {
                {R.id.khachHang, R.id.icKhachHang},
                {R.id.doiTacShipper, R.id.icDoiTacShipper},
                {R.id.chuCuaHangGiat, R.id.icChuCuaHangGiat},
        };
        for (int[] row : rows) {
            View container = findViewById(row[0]);
            if (container != null) {
                container.setOnClickListener(v -> selectRole(rows, row[1]));
            }
        }
    }

    private void selectRole(int[][] rows, int selectedIconId) {
        for (int[] row : rows) {
            ImageView icon = findViewById(row[1]);
            if (icon != null) {
                icon.setImageResource(row[1] == selectedIconId
                        ? R.drawable.radio_on_teal : R.drawable.radio_off_gray);
            }
        }
    }
}
