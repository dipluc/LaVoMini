package com.example.myapplication.feature.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.security.OtpDispatcher;

/**
 * AUTH03 · Tạo tài khoản thật, lưu SQLite và xác thực OTP.
 */
public class Auth03Activity extends AppCompatActivity {

    private boolean agreed = true;
    private String selectedRole = "CUSTOMER";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_register);

        Flow.bindCommon(this);
        Flow.bindBack(this, R.id.daCoTaiKhoanDangNhap);

        setupRolePicker();
        setupAgreement();

        View btnCreate = findViewById(R.id.taoTaiKhoan);
        if (btnCreate != null) {
            btnCreate.setOnClickListener(v -> submitRegistration());
        }
    }

    /** Checkbox đồng ý điều khoản. */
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
        String[] roles = {"CUSTOMER", "SHIPPER", "SHOP"};
        for (int i = 0; i < rows.length; i++) {
            final int idx = i;
            View container = findViewById(rows[i][0]);
            if (container != null) {
                container.setOnClickListener(v -> {
                    selectedRole = roles[idx];
                    selectRole(rows, rows[idx][1]);
                });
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

    private void submitRegistration() {
        if (!agreed) {
            Toast.makeText(this, "Vui lòng đồng ý Điều khoản sử dụng và Chính sách quyền riêng tư.", Toast.LENGTH_SHORT).show();
            return;
        }

        EditText etName = findViewById(R.id.oNhapHoVaTen);
        EditText etUser = findViewById(R.id.oNhapTenDangNhap);
        EditText etEmail = findViewById(R.id.oNhapEmailKhongBatBuoc);
        EditText etPhone = findViewById(R.id.oNhapSoDienThoaiDaXacThuc);
        EditText etPass = findViewById(R.id.oNhapMatKhau);
        EditText etConfirm = findViewById(R.id.oNhapNhapLaiMatKhau);

        String name = textOf(etName);
        String username = textOf(etUser);
        String email = textOf(etEmail);
        String phone = textOf(etPhone);
        String pass = etPass != null ? etPass.getText().toString() : "";
        String confirm = etConfirm != null ? etConfirm.getText().toString() : "";

        if (name.isEmpty()) {
            if (etName != null) { etName.setError("Nhập họ và tên"); etName.requestFocus(); }
            return;
        }
        if (username.length() < 4 || username.contains(" ")) {
            if (etUser != null) { etUser.setError("Tên đăng nhập từ 4 ký tự, không dấu cách"); etUser.requestFocus(); }
            return;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            if (etEmail != null) { etEmail.setError("Nhập email hợp lệ để nhận OTP khi quên mật khẩu"); etEmail.requestFocus(); }
            return;
        }
        String phoneDigits = phone.replaceAll("\\D", "");
        if (phoneDigits.length() < 9) {
            if (etPhone != null) { etPhone.setError("Nhập số điện thoại hợp lệ"); etPhone.requestFocus(); }
            return;
        }
        if (pass.length() < 6) {
            if (etPass != null) { etPass.setError("Mật khẩu tối thiểu 6 ký tự"); etPass.requestFocus(); }
            return;
        }
        if (!pass.equals(confirm)) {
            if (etConfirm != null) { etConfirm.setError("Mật khẩu nhập lại chưa khớp"); etConfirm.requestFocus(); }
            return;
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        long newId = db.registerUser(username, name, phone, email, pass, selectedRole, "");
        if (newId == -1) {
            if (etUser != null) { etUser.setError("Tên đăng nhập đã được sử dụng"); etUser.requestFocus(); }
            return;
        }
        if (newId == -2) {
            if (etEmail != null) { etEmail.setError("Email đã được đăng ký"); etEmail.requestFocus(); }
            return;
        }
        if (newId == -3) {
            if (etPhone != null) { etPhone.setError("Số điện thoại đã được đăng ký"); etPhone.requestFocus(); }
            return;
        }

        int uid = (int) newId;
        OtpDispatcher.sendOtp(this, email, "EMAIL", "REGISTER", uid, res -> {
            Toast.makeText(this, "Đã tạo tài khoản! " + res.statusMessage, Toast.LENGTH_LONG).show();
            Intent i = new Intent(this, Auth02Activity.class);
            i.putExtra("target", email);
            i.putExtra("channel", "EMAIL");
            i.putExtra("purpose", "REGISTER");
            i.putExtra("user_id", uid);
            startActivity(i);
            finish();
        });
    }

    private String textOf(EditText et) {
        return et != null ? et.getText().toString().trim() : "";
    }
}
