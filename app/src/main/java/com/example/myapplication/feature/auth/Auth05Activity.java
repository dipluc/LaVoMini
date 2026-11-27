package com.example.myapplication.feature.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;

/**
 * AUTH05 · Tạo mật khẩu mới.
 */
public class Auth05Activity extends AppCompatActivity {

    private String target;
    private int userId;
    private boolean otpAlreadyVerified;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_reset_password);

        Flow.bindCommon(this);
        Flow.bindBack(this, R.id.quayLaiDangNhap);

        target = getIntent().getStringExtra("target");
        userId = getIntent().getIntExtra("user_id", -1);
        otpAlreadyVerified = getIntent().getBooleanExtra("verified_otp", false);
        String otpCode = getIntent().getStringExtra("otp_code");

        TextView tvSub = findViewById(R.id.xacMinhEmailVaDatMatKhauManhChoTaiKhoan);
        if (tvSub != null && target != null && !target.trim().isEmpty()) {
            tvSub.setText("Đặt mật khẩu mới cho tài khoản: " + target);
        }

        EditText etOtp = findViewById(R.id.oNhapMaXacThucEmail);
        if (etOtp != null && otpAlreadyVerified && otpCode != null) {
            etOtp.setText("✓ Đã xác thực (" + otpCode + ")");
            etOtp.setEnabled(false);
        }

        View btnSave = findViewById(R.id.luuMatKhauMoi);
        if (btnSave != null) {
            btnSave.setOnClickListener(v -> saveNewPassword());
        }
    }

    private void saveNewPassword() {
        EditText etOtp = findViewById(R.id.oNhapMaXacThucEmail);
        EditText etNewPass = findViewById(R.id.oNhapMatKhauMoi);
        EditText etConfirm = findViewById(R.id.oNhapNhapLaiMatKhau);

        String newPass = etNewPass != null ? etNewPass.getText().toString() : "";
        String confirm = etConfirm != null ? etConfirm.getText().toString() : "";

        if (newPass.length() < 6) {
            if (etNewPass != null) {
                etNewPass.setError("Mật khẩu mới tối thiểu 6 ký tự");
                etNewPass.requestFocus();
            }
            return;
        }
        if (!newPass.equals(confirm)) {
            if (etConfirm != null) {
                etConfirm.setError("Mật khẩu nhập lại chưa khớp");
                etConfirm.requestFocus();
            }
            return;
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        if (!otpAlreadyVerified) {
            String code = etOtp != null ? etOtp.getText().toString().trim() : "";
            int st = db.verifyOtp(target, "RESET_PASSWORD", code);
            if (st != AppDatabaseHelper.OTP_VALID) {
                if (etOtp != null) {
                    etOtp.setError("Mã OTP không hợp lệ hoặc đã hết hạn");
                    etOtp.requestFocus();
                }
                Toast.makeText(this, "Vui lòng xác thực mã OTP hợp lệ trước khi đổi mật khẩu.", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        User user = userId > 0 ? db.getUser(userId) : db.getUserByLoginIdentifier(target);
        if (user == null) {
            Toast.makeText(this, "Không tìm thấy tài khoản để cập nhật mật khẩu.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!db.updatePassword(user.id, newPass)) {
            Toast.makeText(this, "Không thể cập nhật mật khẩu. Thử lại nhé.", Toast.LENGTH_SHORT).show();
            return;
        }

        SessionManager.clear(this);
        Toast.makeText(this, "Đã đổi mật khẩu thành công! Hãy đăng nhập bằng mật khẩu mới.", Toast.LENGTH_LONG).show();
        Intent login = new Intent(this, Auth01Activity.class);
        login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        login.putExtra("prefill_identifier", user.username != null && !user.username.isEmpty() ? user.username : user.email);
        startActivity(login);
        finish();
    }
}
