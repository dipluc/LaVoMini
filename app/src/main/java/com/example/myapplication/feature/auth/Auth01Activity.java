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
import com.example.myapplication.core.session.SessionManager;

/**
 * Đăng nhập.
 *
 * <p>Đăng nhập chạy trên dữ liệu thật trong SQLite: nhập email (hoặc số điện
 * thoại) trùng với một tài khoản đã seed là vào thẳng dashboard đúng vai trò,
 * không cần mật khẩu hay OTP. Bỏ trống thì vào bằng tài khoản khách hàng mẫu.
 * Hàng chip "demo" vẫn cho vào nhanh từng vai trò.
 */
public class Auth01Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_login);

        Flow.bindCommon(this);

        bind(R.id.dangNhapBangEmail, v -> loginByEmail());
        bind(R.id.tiepTucVoiSoDienThoai, v -> loginByPhone());
        bind(R.id.quenMatKhau, v -> Flow.openScreen(this, "AUTH04"));
        bind(R.id.chuaCoTaiKhoanDangKy, v -> Flow.openScreen(this, "AUTH03"));

        // Chip chọn vai trò trải nghiệm (demo).
        bind(R.id.roleKhach, v -> loginAs("CUSTOMER"));
        bind(R.id.roleShipper, v -> loginAs("SHIPPER"));
        bind(R.id.roleShop, v -> loginAs("SHOP"));
        bind(R.id.roleNhanVien, v -> loginAs("STAFF"));
        bind(R.id.roleAdmin, v -> loginAs("ADMIN"));
    }

    private void bind(int id, View.OnClickListener l) {
        View v = findViewById(id);
        if (v != null) v.setOnClickListener(l);
    }

    private String textOf(int id) {
        View v = findViewById(id);
        return (v instanceof EditText) ? ((EditText) v).getText().toString().trim() : "";
    }

    /** Đăng nhập bằng email: tra SQLite, không cần mật khẩu/OTP. */
    private void loginByEmail() {
        String email = textOf(R.id.oNhapEmail);
        User user = AppDatabaseHelper.getInstance(this).getUserByEmail(email);
        if (user == null && !email.isEmpty()) {
            Toast.makeText(this, "Email chưa đăng ký. Thử email khác nhé.", Toast.LENGTH_SHORT).show();
            return;
        }
        signIn(user, "CUSTOMER");
    }

    /** Đăng nhập bằng số điện thoại: tra SQLite, bỏ qua bước OTP. */
    private void loginByPhone() {
        String phone = textOf(R.id.oNhapSoDienThoai);
        User user = AppDatabaseHelper.getInstance(this).getUserByPhone(phone);
        if (user == null && !phone.isEmpty()) {
            Toast.makeText(this, "Số điện thoại chưa đăng ký. Thử số khác nhé.", Toast.LENGTH_SHORT).show();
            return;
        }
        signIn(user, "CUSTOMER");
    }

    /** Vào nhanh theo vai trò bằng tài khoản seed đầu tiên của vai trò đó. */
    private void loginAs(String role) {
        User user = AppDatabaseHelper.getInstance(this).getUserByRole(role);
        signIn(user, role);
    }

    /**
     * Lưu phiên và mở đúng dashboard. Nếu không tìm thấy tài khoản khớp thì
     * dùng tài khoản khách hàng mẫu để vẫn vào được app.
     */
    private void signIn(User user, String fallbackRole) {
        if (user == null) {
            user = AppDatabaseHelper.getInstance(this).getUserByRole(fallbackRole);
        }
        String role = (user != null && user.role != null) ? user.role : fallbackRole;
        if (user != null) {
            SessionManager.setUserId(this, user.id);
            Toast.makeText(this, "Xin chào " + user.name, Toast.LENGTH_SHORT).show();
        }
        SessionManager.setRole(this, role);

        // Tài khoản bị Admin khóa / xóa (AD04) → không cho vào.
        if (user != null) {
            String st = AppDatabaseHelper.getInstance(this).getApprovalStatus(user.id);
            if ("LOCKED".equals(st) || "DELETED".equals(st)) {
                Toast.makeText(this,
                        "LOCKED".equals(st) ? "Tài khoản đang bị tạm khóa. Liên hệ hỗ trợ." : "Tài khoản đã bị xóa.",
                        Toast.LENGTH_LONG).show();
                SessionManager.setUserId(this, -1);
                return;
            }
        }

        // Đối tác (shipper/shop) chưa được duyệt → vào màn chờ duyệt, không vào dashboard.
        if (user != null && ("SHIPPER".equals(role) || "SHOP".equals(role))) {
            String approval = AppDatabaseHelper.getInstance(this).getApprovalStatus(user.id);
            if (!"APPROVED".equals(approval)) {
                Toast.makeText(this,
                        "REJECTED".equals(approval)
                                ? "Hồ sơ đối tác đã bị từ chối"
                                : "Hồ sơ đang chờ admin duyệt",
                        Toast.LENGTH_SHORT).show();
                Flow.openScreen(this, "SHIPPER".equals(role) ? "SP02" : "SHOP11");
                return;
            }
        }

        // Màn hạ cánh theo vai trò PHẢI khớp với Flow.openRole() — giữ một nguồn duy nhất.
        switch (role) {
            case "SHIPPER": Flow.openScreen(this, "SP03"); break;   // Trang chủ shipper
            case "SHOP":    Flow.openScreen(this, "SHOP02"); break; // Tổng quan cửa hàng
            case "STAFF":   Flow.openScreen(this, "NV01"); break;   // Hàng đợi công việc
            case "ADMIN":   Flow.openScreen(this, "AD01"); break;   // Tổng quan quản trị
            default:         Flow.openHome(this);                   // Khách hàng
        }
    }
}
