package com.example.myapplication.feature.customer;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.NotificationItem;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.List;

/**
 * Tài khoản cá nhân khách hàng (KH12).
 */
public class Kh12Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_account);

        Flow.bindBottomNav(this, "ACCOUNT");

        View backBtn = findViewById(R.id.back);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> Flow.navigateBack(this));
        }

        loadUserData();

        bindMenu(R.id.donGiatCuaToi, "KH04");
        bindMenu(R.id.diaChiDaLuu, "KH06");
        bindMenu(R.id.thanhToan, "KH08");
        bindMenu(R.id.thongBao, "KH11");
        bindMenu(R.id.chinhSuaHoSo, "KH13");
        bindMenu(R.id.xemKhongGianVaQuyenCuaToi, "ECO01");
        bindMenu(R.id.trungTamHoTro, "KH17");
        bindMenu(R.id.dangKyShipper, "SP01");
        bindMenu(R.id.dangKyCuaHang, "SHOP01");

        // Giao diện (Sáng / Tối / Theo hệ thống) — mở SettingsActivity (host Fragment)
        View themeRow = findViewById(R.id.giaoDienHienThi);
        if (themeRow != null) {
            themeRow.setOnClickListener(v ->
                    startActivity(new android.content.Intent(this, SettingsActivity.class)));
        }

        // Bảo mật & quyền riêng tư
        View securityRow = findViewById(R.id.baoMatVaQuyenRiengTu);
        if (securityRow != null) {
            securityRow.setOnClickListener(v -> showSecurityPrivacyDialog());
        }

        // Thông tin ứng dụng
        View appInfoRow = findViewById(R.id.thongTinUngDung);
        if (appInfoRow != null) {
            appInfoRow.setOnClickListener(v -> XanhModalSheet.showInfo(
                    this,
                    R.drawable.ic_info_circle_blue,
                    "Thông tin ứng dụng",
                    "Lavo Mini (Phiên bản 0.1)\n\n"
                            + "• Nền tảng kết nối dịch vụ giặt ủi & giao nhận thông minh.\n"
                            + "• Thanh toán hỗ trợ Tiền mặt (COD) và Chuyển khoản VietQR.\n"
                            + "• Tổng đài CSKH: 1900 1234 (07:00 – 22:00 hằng ngày).",
                    "Đóng",
                    null,
                    "Trung tâm hỗ trợ",
                    () -> Flow.openScreen(this, "KH17")
            ));
        }

        // Đăng xuất / Đăng nhập
        TextView dangXuatBtn = findViewById(R.id.dangXuat);
        if (dangXuatBtn != null) {
            dangXuatBtn.setOnClickListener(v -> {
                if (SessionManager.ensureCustomerSession(this) > 0) {
                    Toast.makeText(this, "Đã đăng xuất khỏi tài khoản", Toast.LENGTH_SHORT).show();
                }
                Flow.logout(this);
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        TextView themeLabel = findViewById(R.id.cheDoHienThi);
        if (themeLabel != null) {
            int mode = com.example.myapplication.core.session.ThemePrefs.getMode(this);
            themeLabel.setText(mode == com.example.myapplication.core.session.ThemePrefs.MODE_DARK ? "Tối"
                    : mode == com.example.myapplication.core.session.ThemePrefs.MODE_LIGHT ? "Sáng"
                    : "Theo hệ thống");
        }
        TextView payLabel = findViewById(R.id.codChuyenKhoan);
        if (payLabel != null) {
            int uid = com.example.myapplication.core.session.SessionManager.ensureCustomerSession(this);
            boolean transfer = com.example.myapplication.core.session.PaymentPrefs.METHOD_TRANSFER.equals(
                    com.example.myapplication.core.session.PaymentPrefs.getDefaultMethod(this, uid));
            int n = com.example.myapplication.core.session.PaymentPrefs.getAccounts(this, uid).size();
            payLabel.setText((transfer ? "Chuyển khoản" : "Tiền mặt") + (n > 0 ? " · " + n + " TK" : ""));
        }
        loadUserData();
    }

    private void loadUserData() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int userId = SessionManager.ensureCustomerSession(this);
        User user = db.getUser(userId);
        TextView nameTv = findViewById(R.id.nguyenMinhAnh);
        TextView phoneTv = findViewById(R.id.n0901234567);
        TextView dangXuatBtn = findViewById(R.id.dangXuat);
        if (user != null) {
            if (nameTv != null) nameTv.setText(user.name);
            if (phoneTv != null) phoneTv.setText(user.phone);
            if (dangXuatBtn != null) {
                dangXuatBtn.setText("Đăng xuất");
                dangXuatBtn.setTextColor(getColor(R.color.status_error));
            }
        } else {
            if (nameTv != null) nameTv.setText("Chưa đăng nhập");
            if (phoneTv != null) phoneTv.setText("Chạm nút bên dưới để đăng nhập hoặc đăng ký");
            if (dangXuatBtn != null) {
                dangXuatBtn.setText("Đăng nhập / Đăng ký tài khoản");
                dangXuatBtn.setTextColor(getColor(R.color.brand_800));
            }
        }

        TextView unreadTv = findViewById(R.id.n1TinMoi);
        if (unreadTv != null) {
            List<NotificationItem> notifications = db.getNotificationsForUser(userId);
            int unreadCount = 0;
            for (NotificationItem item : notifications) {
                if (!item.isRead) {
                    unreadCount++;
                }
            }
            if (unreadCount > 0) {
                unreadTv.setText(unreadCount + " tin mới");
                unreadTv.setVisibility(View.VISIBLE);
            } else {
                unreadTv.setText("Đã đọc hết");
            }
        }

        TextView addressCountTv = findViewById(R.id.n2DiaChi);
        if (addressCountTv != null) {
            if (user == null) {
                addressCountTv.setText("0 địa chỉ");
            } else {
                android.content.SharedPreferences addrPrefs = getSharedPreferences("giathub_addresses", MODE_PRIVATE);
                boolean hasHome = (user.defaultAddress != null && !user.defaultAddress.trim().isEmpty())
                        || !addrPrefs.getString("home_addr_" + userId, "").trim().isEmpty();
                boolean hasWork = !addrPrefs.getBoolean("work_deleted_" + userId, false)
                        && !addrPrefs.getString("work_addr_" + userId, "").trim().isEmpty();
                boolean customPresent = !addrPrefs.getBoolean("custom_deleted_" + userId, true)
                        && !addrPrefs.getString("custom_addr_" + userId, "").trim().isEmpty();
                int count = (hasHome ? 1 : 0) + (hasWork ? 1 : 0) + (customPresent ? 1 : 0);
                addressCountTv.setText(count + " địa chỉ");
            }
        }
    }

    private void showSecurityPrivacyDialog() {
        int userId = SessionManager.ensureCustomerSession(this);
        SharedPreferences prefs = getSharedPreferences("giathub_privacy", MODE_PRIVATE);
        boolean[] checked = new boolean[]{
                prefs.getBoolean("share_location_" + userId, true),
                prefs.getBoolean("biometric_pay_" + userId, false),
                prefs.getBoolean("security_alerts_" + userId, true)
        };
        String[] labels = new String[]{
                "Chỉ chia sẻ vị trí khi đơn đang lấy / giao",
                "Yêu cầu xác thực khi xác nhận thanh toán",
                "Nhận cảnh báo đăng nhập & bảo mật"
        };

        XanhModalSheet.showMultiChoice(
                this,
                R.drawable.ic_shield_check_outline_gray,
                "Bảo mật và quyền riêng tư",
                "Quản lý quyền chia sẻ vị trí và bảo vệ tài khoản của bạn.",
                labels,
                checked,
                "Lưu thiết lập",
                saved -> {
                    prefs.edit()
                            .putBoolean("share_location_" + userId, saved[0])
                            .putBoolean("biometric_pay_" + userId, saved[1])
                            .putBoolean("security_alerts_" + userId, saved[2])
                            .apply();
                    Toast.makeText(this, "Đã lưu cài đặt bảo mật & quyền riêng tư", Toast.LENGTH_SHORT).show();
                }
        );
    }

    private void bindMenu(int viewId, String targetScreen) {
        View v = findViewById(viewId);
        if (v != null) {
            v.setOnClickListener(view -> Flow.openScreen(this, targetScreen));
        }
    }
}
