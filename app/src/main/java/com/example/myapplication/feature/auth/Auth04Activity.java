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
import com.example.myapplication.core.security.OtpDispatcher;

/**
 * AUTH04 · Quên mật khẩu.
 *
 * <p>Tìm tài khoản theo Email / Tên đăng nhập / SĐT trong SQLite, sinh mã OTP 6 chữ số thật
 * qua hệ thống gửi ẩn và chuyển sang AUTH02 để xác thực trước khi đặt mật khẩu mới ở AUTH05.
 */
public class Auth04Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_forgot_password);

        Flow.bindCommon(this);
        Flow.bindBack(this, R.id.quayLaiDangNhap);

        String prefill = getIntent().getStringExtra("prefill_identifier");
        if (prefill != null && !prefill.trim().isEmpty()) {
            EditText et = findViewById(R.id.oNhapEmailDangKy);
            if (et != null) et.setText(prefill.trim());
        }

        bind(R.id.guiMaXacThuc, v -> sendOtpFlow("RESET_PASSWORD"));
        bind(R.id.dangNhapBangOtp, v -> sendOtpFlow("LOGIN"));

        TextView tvNote = findViewById(R.id.luuY);
        if (tvNote != null) {
            tvNote.setText("Mã xác thực OTP gồm 6 chữ số có hiệu lực trong 2 phút. Vui lòng không chia sẻ mã cho bất kỳ ai.");
        }
    }

    private void bind(int id, View.OnClickListener l) {
        View v = findViewById(id);
        if (v != null) v.setOnClickListener(l);
    }

    private String inputIdentifier() {
        View v = findViewById(R.id.oNhapEmailDangKy);
        return (v instanceof EditText) ? ((EditText) v).getText().toString().trim() : "";
    }

    private void sendOtpFlow(String purpose) {
        String identifier = inputIdentifier();
        EditText et = findViewById(R.id.oNhapEmailDangKy);
        if (identifier.isEmpty()) {
            if (et != null) {
                et.setError("Nhập email, tên đăng nhập hoặc số điện thoại đã đăng ký");
                et.requestFocus();
            }
            return;
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = db.getUserByLoginIdentifier(identifier);
        if (user == null) {
            if (et != null) et.setError("Không tìm thấy tài khoản phù hợp");
            Toast.makeText(this, "Tài khoản chưa đăng ký. Kiểm tra lại giúp nhé.", Toast.LENGTH_SHORT).show();
            return;
        }

        String st = db.getApprovalStatus(user.id);
        if ("LOCKED".equals(st) || "DELETED".equals(st)) {
            Toast.makeText(this,
                    "LOCKED".equals(st) ? "Tài khoản đang bị tạm khóa." : "Tài khoản đã bị xóa.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String target;
        String channel;
        if (identifier.contains("@") || (user.email != null && !user.email.trim().isEmpty())) {
            target = user.email.trim();
            channel = "EMAIL";
        } else {
            target = user.phone;
            channel = "PHONE";
        }

        OtpDispatcher.sendOtp(this, target, channel, purpose, user.id, res -> {
            Toast.makeText(this, res.statusMessage, Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, Auth02Activity.class);
            intent.putExtra("target", target);
            intent.putExtra("channel", channel);
            intent.putExtra("purpose", purpose);
            intent.putExtra("user_id", user.id);
            intent.putExtra("email_sent", res.emailSent);
            intent.putExtra("status_message", res.statusMessage);
            startActivity(intent);
        });
    }
}
