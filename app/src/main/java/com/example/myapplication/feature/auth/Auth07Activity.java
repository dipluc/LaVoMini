package com.example.myapplication.feature.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * AUTH07 · Đăng nhập chưa thành công.
 */
public class Auth07Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_login_failed);

        Flow.bindActions(this, R.id.thuDangNhapLai);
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
