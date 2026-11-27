package com.example.myapplication.feature.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * Xác thực OTP.
 */
public class Auth02Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_otp_verify);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        View btnVerify = findViewById(R.id.xacThuc);
        if (btnVerify != null) {
            btnVerify.setOnClickListener(v -> {
                com.example.myapplication.core.session.SessionManager.syncUserForRole(this, "CUSTOMER");
                Toast.makeText(this, "Xác thực OTP thành công. Chào mừng bạn!", Toast.LENGTH_SHORT).show();
                Flow.openHome(this);
            });
        }

        SupportDispatcher.bindTrigger(
                this,
                R.id.canHoTroLienHeGiathub,
                "AUTH",
                "Hỗ trợ đăng nhập & OTP",
                "Gửi vấn đề nhận mã OTP hoặc đăng nhập tới Admin GiặtHub.",
                "Tài khoản",
                ""
        );
    }
}
