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
import com.example.myapplication.core.security.OtpDispatcher;
import com.example.myapplication.core.security.PasswordHasher;
import com.example.myapplication.core.session.SessionManager;

/**
 * AUTH01 · Đăng nhập.
 *
 * <p>Hỗ trợ đăng nhập thật bằng:
 * 1) Tên đăng nhập / Email / SĐT + Mật khẩu (kiểm tra hash trong SQLite).
 * 2) Số điện thoại + mã OTP 6 chữ số (AUTH02).
 */
public class Auth01Activity extends AppCompatActivity {

    private int failedPasswordAttempts = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_login);

        Flow.bindCommon(this);

        String prefill = getIntent().getStringExtra("prefill_identifier");
        if (prefill != null && !prefill.trim().isEmpty()) {
            EditText etEmail = findViewById(R.id.oNhapEmail);
            if (etEmail != null) etEmail.setText(prefill.trim());
        }

        bind(R.id.dangNhapBangEmail, v -> loginWithCredentials());
        bind(R.id.tiepTucVoiSoDienThoai, v -> loginByPhoneOtp());
        bind(R.id.quenMatKhau, v -> {
            Intent i = new Intent(this, Auth04Activity.class);
            String typed = textOf(R.id.oNhapEmail);
            if (!typed.isEmpty()) i.putExtra("prefill_identifier", typed);
            startActivity(i);
        });
        bind(R.id.chuaCoTaiKhoanDangKy, v -> Flow.openScreen(this, "AUTH03"));
    }

    private void bind(int id, View.OnClickListener l) {
        View v = findViewById(id);
        if (v != null) v.setOnClickListener(l);
    }

    private String textOf(int id) {
        View v = findViewById(id);
        return (v instanceof EditText) ? ((EditText) v).getText().toString().trim() : "";
    }

    /** Đăng nhập thật bằng tên đăng nhập / email + mật khẩu. */
    private void loginWithCredentials() {
        EditText etId = findViewById(R.id.oNhapEmail);
        EditText etPass = findViewById(R.id.oNhapMatKhau);
        String identifier = textOf(R.id.oNhapEmail);
        String password = etPass != null ? etPass.getText().toString() : "";

        if (identifier.isEmpty()) {
            if (etId != null) {
                etId.setError("Nhập tên đăng nhập hoặc email");
                etId.requestFocus();
            }
            return;
        }
        if (password.isEmpty()) {
            if (etPass != null) {
                etPass.setError("Nhập mật khẩu");
                etPass.requestFocus();
            }
            return;
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = db.getUserByLoginIdentifier(identifier);
        if (user == null) {
            Toast.makeText(this, "Tài khoản chưa tồn tại. Kiểm tra lại hoặc bấm Đăng ký.", Toast.LENGTH_SHORT).show();
            if (etId != null) etId.setError("Không tìm thấy tài khoản");
            return;
        }

        if (!PasswordHasher.verify(password, user.passwordHash)) {
            failedPasswordAttempts++;
            if (failedPasswordAttempts >= 2) {
                Intent fail = new Intent(this, Auth07Activity.class);
                fail.putExtra("identifier", identifier);
                startActivity(fail);
            } else {
                if (etPass != null) {
                    etPass.setError("Mật khẩu không đúng");
                    etPass.requestFocus();
                }
                Toast.makeText(this, "Mật khẩu chưa đúng. Thử lại hoặc chọn Quên mật khẩu?", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        failedPasswordAttempts = 0;
        signIn(user, user.role);
    }

    /** Đăng nhập bằng số điện thoại: tạo và gửi mã OTP thật rồi chuyển sang AUTH02. */
    private void loginByPhoneOtp() {
        EditText etPhone = findViewById(R.id.oNhapSoDienThoai);
        String phone = textOf(R.id.oNhapSoDienThoai);
        if (phone.isEmpty()) {
            if (etPhone != null) {
                etPhone.setError("Nhập số điện thoại đã đăng ký");
                etPhone.requestFocus();
            }
            return;
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = db.getUserByPhone(phone);
        if (user == null) {
            Toast.makeText(this, "Số điện thoại chưa đăng ký. Bấm Đăng ký để tạo tài khoản.", Toast.LENGTH_SHORT).show();
            if (etPhone != null) etPhone.setError("Số điện thoại chưa đăng ký");
            return;
        }

        String st = db.getApprovalStatus(user.id);
        if ("LOCKED".equals(st) || "DELETED".equals(st)) {
            Toast.makeText(this,
                    "LOCKED".equals(st) ? "Tài khoản đang bị tạm khóa. Liên hệ hỗ trợ." : "Tài khoản đã bị xóa.",
                    Toast.LENGTH_LONG).show();
            if ("LOCKED".equals(st)) Flow.openScreen(this, "AUTH08");
            return;
        }

        OtpDispatcher.sendOtp(this, user.phone, "PHONE", "LOGIN", user.id, res -> {
            Toast.makeText(this, res.statusMessage, Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, Auth02Activity.class);
            intent.putExtra("target", user.phone);
            intent.putExtra("channel", "PHONE");
            intent.putExtra("purpose", "LOGIN");
            intent.putExtra("user_id", user.id);
            startActivity(intent);
        });
    }

    /** Lưu phiên và mở đúng dashboard theo vai trò. */
    public static void completeSignIn(AppCompatActivity activity, User user, String fallbackRole) {
        if (user == null) {
            Toast.makeText(activity, "Chưa có tài khoản nào. Vui lòng đăng ký tài khoản mới.", Toast.LENGTH_SHORT).show();
            return;
        }
        String role = user.role != null ? user.role : fallbackRole;
        if (user != null) {
            String st = AppDatabaseHelper.getInstance(activity).getApprovalStatus(user.id);
            if ("LOCKED".equals(st) || "DELETED".equals(st)) {
                Toast.makeText(activity,
                        "LOCKED".equals(st) ? "Tài khoản đang bị tạm khóa. Liên hệ hỗ trợ." : "Tài khoản đã bị xóa.",
                        Toast.LENGTH_LONG).show();
                SessionManager.setUserId(activity, -1);
                if ("LOCKED".equals(st)) Flow.openScreen(activity, "AUTH08");
                return;
            }
            SessionManager.setUserId(activity, user.id);
            Toast.makeText(activity, "Xin chào " + user.name, Toast.LENGTH_SHORT).show();
        }
        SessionManager.setRole(activity, role);

        // Đối tác (shipper/shop) chưa được duyệt → hoàn tất hồ sơ (nếu còn trống) hoặc vào màn chờ duyệt.
        if (user != null && ("SHIPPER".equals(role) || "SHOP".equals(role))) {
            String approval = AppDatabaseHelper.getInstance(activity).getApprovalStatus(user.id);
            if (!"APPROVED".equals(approval)) {
                boolean hasProfile = user.defaultAddress != null && !user.defaultAddress.trim().isEmpty();
                if ("PENDING".equals(approval) && !hasProfile) {
                    Toast.makeText(activity,
                            "SHIPPER".equals(role)
                                    ? "Vui lòng hoàn tất thông tin phương tiện & giấy tờ shipper để gửi duyệt."
                                    : "Vui lòng hoàn tất thông tin cửa hàng & giấy tờ kinh doanh để gửi duyệt.",
                            Toast.LENGTH_LONG).show();
                    Flow.openScreen(activity, "SHIPPER".equals(role) ? "SP01" : "SHOP01");
                    return;
                }
                Toast.makeText(activity,
                        "REJECTED".equals(approval)
                                ? "Hồ sơ đối tác đã bị từ chối"
                                : "NEED_INFO".equals(approval)
                                ? "Hồ sơ cần bổ sung thông tin"
                                : "Hồ sơ đang chờ admin duyệt",
                        Toast.LENGTH_SHORT).show();
                Flow.openScreen(activity, "SHIPPER".equals(role) ? "SP02" : "SHOP11");
                return;
            }
        }

        switch (role) {
            case "SHIPPER": Flow.openScreen(activity, "SP03"); break;
            case "SHOP":    Flow.openScreen(activity, "SHOP02"); break;
            case "ADMIN":   Flow.openScreen(activity, "AD01"); break;
            default:        Flow.openHome(activity);
        }
    }

    private void signIn(User user, String fallbackRole) {
        completeSignIn(this, user, fallbackRole);
    }
}
