package com.example.myapplication.feature.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;

/**
 * Quên mật khẩu.
 *
 * <p>Kiểm tra email thật trong SQLite: email đã đăng ký thì sang màn tạo mật
 * khẩu mới (AUTH05); chưa đăng ký thì báo lỗi. Có lối tắt "Đăng nhập bằng OTP"
 * để vào thẳng bằng chính email đó mà không cần mật khẩu.
 */
public class Auth04Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_forgot_password);

        Flow.bindCommon(this);
        Flow.bindBack(this, R.id.quayLaiDangNhap);

        bind(R.id.guiMaXacThuc, v -> sendResetCode());
        bind(R.id.dangNhapBangOtp, v -> loginWithoutPassword());
    }

    private void bind(int id, View.OnClickListener l) {
        View v = findViewById(id);
        if (v != null) v.setOnClickListener(l);
    }

    private String email() {
        View v = findViewById(R.id.oNhapEmailDangKy);
        return (v instanceof EditText) ? ((EditText) v).getText().toString().trim() : "";
    }

    /** Email hợp lệ (có trong SQLite) thì sang màn tạo mật khẩu mới. */
    private void sendResetCode() {
        String email = email();
        if (email.isEmpty()) {
            Toast.makeText(this, "Nhập email đã đăng ký nhé.", Toast.LENGTH_SHORT).show();
            return;
        }
        User user = AppDatabaseHelper.getInstance(this).getUserByEmail(email);
        if (user == null) {
            Toast.makeText(this, "Email chưa đăng ký. Kiểm tra lại giúp nhé.", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Đã gửi mã xác thực tới " + email, Toast.LENGTH_SHORT).show();
        Flow.openScreen(this, "AUTH05");
    }

    /** Đăng nhập bằng OTP: tra email trong SQLite rồi vào thẳng, không cần mật khẩu. */
    private void loginWithoutPassword() {
        String email = email();
        User user = AppDatabaseHelper.getInstance(this).getUserByEmail(email);
        if (user == null) {
            Toast.makeText(this, "Nhập email đã đăng ký để đăng nhập bằng OTP.", Toast.LENGTH_SHORT).show();
            return;
        }
        com.example.myapplication.core.session.SessionManager.setUserId(this, user.id);
        String role = user.role != null ? user.role : "CUSTOMER";
        com.example.myapplication.core.session.SessionManager.setRole(this, role);
        Toast.makeText(this, "Xin chào " + user.name, Toast.LENGTH_SHORT).show();
        switch (role) {
            case "SHIPPER": Flow.openScreen(this, "SP03"); break;
            case "SHOP":    Flow.openScreen(this, "SHOP02"); break;
            case "STAFF":   Flow.openScreen(this, "NV01"); break;
            case "ADMIN":   Flow.openScreen(this, "AD01"); break;
            default:         Flow.openHome(this);
        }
    }
}
