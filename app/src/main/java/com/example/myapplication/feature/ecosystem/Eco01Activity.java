package com.example.myapplication.feature.ecosystem;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.List;

/**
 * ECO01 · Không gian GiặtHub.
 * Một người – nhiều không gian. Hồ sơ đối tác (shipper / cửa hàng) được gắn với tài khoản khách
 * qua số điện thoại; nhãn mỗi thẻ phản ánh trạng thái duyệt THẬT và chỉ vào được khi đã duyệt.
 */
public class Eco01Activity extends AppCompatActivity {

    private static final int OK_TEXT = 0xFF075058, OK_BG = 0xFFE5F9F6;
    private static final int WARN_TEXT = 0xFF8A5A00, WARN_BG = 0xFFFFF4DD;
    private static final int BAD_TEXT = 0xFFB3261E, BAD_BG = 0xFFFDECEA;
    private static final int MUTED_TEXT = 0xFF5F6B6A, MUTED_BG = 0xFFEEF2F1;

    private User customer;
    private User shipperProfile;
    private User shopProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ecosystem_hub);
        Flow.bindCommon(this);
        findViewById(R.id.back).setOnClickListener(v -> Flow.navigateBack(this));

        findViewById(R.id.khachHang).setOnClickListener(v -> Flow.openRole(this, "CUSTOMER"));
        findViewById(R.id.tiepTucVoiVaiTroKhachHang).setOnClickListener(v -> Flow.openRole(this, "CUSTOMER"));
        findViewById(R.id.doiTacGiaoNhan).setOnClickListener(v -> onSpaceTapped("SHIPPER"));
        findViewById(R.id.chuCuaHang).setOnClickListener(v -> onSpaceTapped("SHOP"));
        findViewById(R.id.dangKyCuaHangGiat).setOnClickListener(v -> onRegisterButton());
        findViewById(R.id.vaoKhongGianDoiTac).setOnClickListener(v -> enterPartnerSpace());
        findViewById(R.id.dangXuatTaiKhoan).setOnClickListener(v -> {
            Toast.makeText(this, "Đã đăng xuất khỏi tài khoản", Toast.LENGTH_SHORT).show();
            Flow.logout(this);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        int userId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        customer = db.getUser(userId);
        if (customer == null) return;

        String[] parts = customer.name == null ? new String[0] : customer.name.trim().split("\\s+");
        String shortName = parts.length >= 2 ? parts[parts.length - 2] + " " + parts[parts.length - 1]
                : (parts.length == 1 ? parts[0] : "bạn");
        text(R.id.giathubCuaHuy, "Lavo Mini của " + shortName);
        text(R.id.tranQuocHuy0902345678, customer.name + " · " + customer.phone);

        shipperProfile = db.findPartnerByPhone("SHIPPER", customer.phone);
        shopProfile = db.findPartnerByPhone("SHOP", customer.phone);

        bindSpace(R.id.daDuocCapQuyen, R.id.doiTacGiaoNhan2, shipperProfile, "SHIPPER");
        bindSpace(R.id.dangKyThemVaiTro, R.id.chuCuaHang2, shopProfile, "SHOP");

        // Nút phụ: đăng ký cửa hàng chỉ hiện khi chưa có hồ sơ cửa hàng hoặc bị từ chối.
        String shopSt = status(shopProfile);
        TextView regBtn = findViewById(R.id.dangKyCuaHangGiat);
        boolean canRegisterShop = shopProfile == null || "REJECTED".equals(shopSt) || "NEED_INFO".equals(shopSt);
        regBtn.setVisibility(canRegisterShop ? View.VISIBLE : View.GONE);
        regBtn.setText(shopProfile == null ? "Đăng ký cửa hàng giặt" : "Cập nhật hồ sơ cửa hàng");

        TextView enterBtn = findViewById(R.id.vaoKhongGianDoiTac);
        int approved = approvedSpaces().size();
        enterBtn.setText(approved > 0 ? "Vào không gian đối tác" : "Đăng ký làm đối tác");
    }

    private void bindSpace(int badgeId, int titleId, User profile, String role) {
        TextView badge = findViewById(badgeId);
        TextView sub = subtitleOf(findViewById(titleId));
        String st = status(profile);
        boolean ship = "SHIPPER".equals(role);
        String label, desc;
        int fg, bg;
        switch (st) {
            case "APPROVED":
                label = "ĐÃ ĐƯỢC CẤP QUYỀN"; fg = OK_TEXT; bg = OK_BG;
                desc = ship ? "Nhận chuyến lấy, giao đồ và theo dõi thu nhập." : "Quản lý đơn nhận, cân ký và doanh thu tiệm.";
                break;
            case "PENDING":
                label = "ĐANG CHỜ DUYỆT"; fg = WARN_TEXT; bg = WARN_BG;
                desc = "Hồ sơ đã gửi, Admin sẽ phản hồi qua thông báo.";
                break;
            case "NEED_INFO":
                label = "CẦN BỔ SUNG HỒ SƠ"; fg = WARN_TEXT; bg = WARN_BG;
                desc = "Admin yêu cầu bổ sung giấy tờ. Chạm để cập nhật.";
                break;
            case "REJECTED":
                label = "HỒ SƠ BỊ TỪ CHỐI"; fg = BAD_TEXT; bg = BAD_BG;
                desc = "Chạm để xem lý do và gửi lại hồ sơ.";
                break;
            case "LOCKED":
                label = "TẠM KHÓA"; fg = BAD_TEXT; bg = BAD_BG;
                desc = "Không gian đang bị khóa. Liên hệ hỗ trợ.";
                break;
            default:
                label = "CHƯA ĐĂNG KÝ"; fg = MUTED_TEXT; bg = MUTED_BG;
                desc = ship ? "Đăng ký để nhận chuyến giao nhận đồ giặt." : "Bạn chưa có cửa hàng. Gửi đăng ký để được xét duyệt.";
        }
        if (badge != null) {
            badge.setText(label);
            badge.setTextColor(fg);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setColor(bg);
            g.setCornerRadius(8 * getResources().getDisplayMetrics().density);
            badge.setBackground(g);
        }
        if (sub != null) sub.setText(desc);
    }

    /** TextView mô tả nằm ngay sau tiêu đề trong cùng nhóm. */
    private TextView subtitleOf(View title) {
        if (title == null || !(title.getParent() instanceof ViewGroup)) return null;
        ViewGroup g = (ViewGroup) title.getParent();
        int i = g.indexOfChild(title);
        for (int k = i + 1; k < g.getChildCount(); k++) {
            if (g.getChildAt(k) instanceof TextView) return (TextView) g.getChildAt(k);
        }
        return null;
    }

    private void onSpaceTapped(String role) {
        User profile = "SHIPPER".equals(role) ? shipperProfile : shopProfile;
        String st = status(profile);
        String name = "SHIPPER".equals(role) ? "đối tác giao nhận" : "chủ cửa hàng";
        switch (st) {
            case "APPROVED":
                open(profile);
                break;
            case "PENDING":
                XanhModalSheet.showInfo(this, R.drawable.ic_clock_outline_amber, "Hồ sơ đang chờ duyệt",
                        "Hồ sơ " + name + " của bạn đã gửi tới Admin. Bạn sẽ nhận thông báo khi có kết quả.",
                        "Đã hiểu", null);
                break;
            case "LOCKED":
                XanhModalSheet.showInfo(this, R.drawable.ic_warning_triangle_amber, "Không gian đang tạm khóa",
                        "Liên hệ bộ phận hỗ trợ để được mở lại.", "Đã hiểu", null);
                break;
            case "NEED_INFO":
            case "REJECTED":
                XanhModalSheet.showInfo(this, R.drawable.ic_warning_triangle_amber,
                        "NEED_INFO".equals(st) ? "Cần bổ sung hồ sơ" : "Hồ sơ bị từ chối",
                        "Xem thông báo từ Admin để biết lý do, sau đó cập nhật và gửi lại hồ sơ.",
                        "Cập nhật hồ sơ", () -> register(role), "Để sau", null);
                break;
            default:
                XanhModalSheet.showInfo(this, R.drawable.ic_people_three_outline, "Trở thành " + name,
                        "SHIPPER".equals(role)
                                ? "Cần CCCD, bằng lái và thông tin phương tiện. Admin duyệt trong 1–2 ngày làm việc."
                                : "Cần giấy phép kinh doanh, ảnh mặt tiền và địa chỉ tiệm. Admin duyệt trong 1–2 ngày làm việc.",
                        "Bắt đầu đăng ký", () -> register(role), "Để sau", null);
        }
    }

    private void onRegisterButton() {
        register("SHOP");
    }

    private void register(String role) {
        Flow.openScreen(this, "SHIPPER".equals(role) ? "SP01" : "SHOP01");
    }

    private List<User> approvedSpaces() {
        List<User> list = new ArrayList<>();
        if ("APPROVED".equals(status(shipperProfile))) list.add(shipperProfile);
        if ("APPROVED".equals(status(shopProfile))) list.add(shopProfile);
        return list;
    }

    private void enterPartnerSpace() {
        List<User> spaces = approvedSpaces();
        if (spaces.isEmpty()) {
            List<XanhModalSheet.OptionItem> items = new ArrayList<>();
            items.add(new XanhModalSheet.OptionItem(R.drawable.ic_support_shipper, "Đăng ký shipper", "Nhận chuyến lấy & giao đồ"));
            items.add(new XanhModalSheet.OptionItem(R.drawable.ic_support_shop, "Đăng ký cửa hàng giặt", "Mở gian hàng đối tác"));
            XanhModalSheet.showOptions(this, R.drawable.ic_people_three_outline, "Bạn chưa có không gian đối tác",
                    "Chọn vai trò muốn đăng ký.", items, -1, which -> onSpaceTapped(which == 0 ? "SHIPPER" : "SHOP"));
            return;
        }
        if (spaces.size() == 1) {
            open(spaces.get(0));
            return;
        }
        List<XanhModalSheet.OptionItem> items = new ArrayList<>();
        for (User u : spaces) {
            boolean ship = "SHIPPER".equals(u.role);
            items.add(new XanhModalSheet.OptionItem(ship ? R.drawable.ic_support_shipper : R.drawable.ic_support_shop,
                    ship ? "Đối tác giao nhận" : "Quản lý cửa hàng", u.name));
        }
        XanhModalSheet.showOptions(this, R.drawable.ic_people_three_outline, "Chọn không gian đối tác", null,
                items, -1, which -> open(spaces.get(which)));
    }

    /** Vào không gian bằng CHÍNH hồ sơ đối tác của người dùng (không mượn tài khoản mẫu). */
    private void open(User partner) {
        SessionManager.enterPartner(this, partner);
        Flow.openScreen(this, "SHIPPER".equals(partner.role) ? "SP03" : "SHOP02");
    }

    private String status(User profile) {
        if (profile == null) return "NONE";
        String st = AppDatabaseHelper.getInstance(this).getApprovalStatus(profile.id);
        return st == null ? "APPROVED" : st;
    }

    private void text(int id, String v) {
        TextView t = findViewById(id);
        if (t != null) t.setText(v);
    }
}
