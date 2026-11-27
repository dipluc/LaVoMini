package com.example.myapplication.feature.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * AUTH07 · Đăng nhập chưa thành công — cho phép thử lại bằng mật khẩu thật hoặc khôi phục qua OTP.
 */
public class Auth07Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_login_failed);

        Flow.bindCommon(this);

        EditText etId = findViewById(R.id.oNhapEmail);
        EditText etPass = findViewById(R.id.oNhapMatKhau);

        String prefill = getIntent().getStringExtra("identifier");
        if (etId != null && prefill != null && !prefill.trim().isEmpty()) {
            etId.setText(prefill.trim());
        }

        View btnRetry = findViewById(R.id.thuDangNhapLai);
        if (btnRetry != null) {
            btnRetry.setOnClickListener(v -> {
                String id = etId != null ? etId.getText().toString().trim() : "";
                String pass = etPass != null ? etPass.getText().toString() : "";
                if (id.isEmpty() || pass.isEmpty()) {
                    Toast.makeText(this, "Nhập tài khoản và mật khẩu để thử lại", Toast.LENGTH_SHORT).show();
                    return;
                }
                User user = AppDatabaseHelper.getInstance(this).authenticate(id, pass);
                if (user == null) {
                    if (etPass != null) etPass.setError("Mật khẩu vẫn chưa chính xác");
                    Toast.makeText(this, "Sai thông tin đăng nhập. Hãy chọn Quên mật khẩu?", Toast.LENGTH_SHORT).show();
                    return;
                }
                Auth01Activity.completeSignIn(this, user, user.role);
                finish();
            });
        }

        View forgot = findViewById(R.id.quenMatKhau);
        if (forgot != null) {
            forgot.setOnClickListener(v -> {
                Intent i = new Intent(this, Auth04Activity.class);
                String id = etId != null ? etId.getText().toString().trim() : "";
                if (!id.isEmpty()) i.putExtra("prefill_identifier", id);
                startActivity(i);
            });
        }

        View otpBtn = findViewById(R.id.dangNhapBangSoDienThoaiOtp);
        if (otpBtn != null) {
            otpBtn.setOnClickListener(v -> {
                Intent i = new Intent(this, Auth04Activity.class);
                String id = etId != null ? etId.getText().toString().trim() : "";
                if (!id.isEmpty()) i.putExtra("prefill_identifier", id);
                startActivity(i);
            });
        }

        SupportDispatcher.bindTrigger(
                this,
                R.id.canHoTroTruyCapTaiKhoan,
                "AUTH",
                "Hỗ trợ truy cập tài khoản",
                "Gửi thông tin lỗi đăng nhập tới Admin để được kiểm tra mở quyền.",
                "Tài khoản",
                ""
        );
    }
}
