package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.AdminList;
import com.example.myapplication.core.ui.XanhModalSheet;

/**
 * AD04 · Quản lý tài khoản.
 * Danh sách tài khoản THẬT theo vai trò; chọn một tài khoản rồi Khóa / Mở khóa / Xóa (bắt buộc lý do).
 * Trạng thái lưu ở cột approval_status: APPROVED, PENDING, REJECTED, LOCKED, DELETED.
 */
public class Ad04Activity extends AppCompatActivity {

    private static final String[] ROLES = {"CUSTOMER", "SHIPPER", "SHOP"};

    private LinearLayout list;
    private EditText search;
    private int roleTab = 0;
    private int action = 0; // 0 khóa, 1 mở khóa, 2 xóa
    private User selected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_account_management);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        list = AdminList.replaceSamples(findViewById(R.id.nguyenMinhAnh), findViewById(R.id.tranQuocHuy),
                findViewById(R.id.taiKhoanKhachKh0028));
        search = findViewById(R.id.oNhapTimTaiKhoan);
        if (search != null) search.setHint("Tên, số điện thoại, email...");
        AdminList.onSearch(search, this::render);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.khachHang, R.id.shipper, R.id.cuaHang},
                new int[]{R.id.khachHang2, R.id.shipper2, R.id.cuaHang2},
                0,
                idx -> { roleTab = idx; selected = null; render(); });

        Flow.bindSegmentedBar(this,
                new int[]{R.id.khoa, R.id.moKhoa, R.id.xoa},
                new int[]{R.id.khoa2, R.id.moKhoa2, R.id.xoa2},
                0,
                idx -> { action = idx; bindCta(); });

        findViewById(R.id.xemLaiVaXacNhanHanhDong).setOnClickListener(v -> confirm());
        findViewById(R.id.dangXuatAdmin).setOnClickListener(v -> {
            Toast.makeText(this, "Đã đăng xuất tài khoản quản trị", Toast.LENGTH_SHORT).show();
            Flow.logout(this);
        });
        render();
    }

    private void render() {
        if (list == null) return;
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        String q = search != null ? search.getText().toString() : "";
        list.removeAllViews();
        int shown = 0;
        for (User u : db.getUsersByRole(ROLES[roleTab])) {
            if (!AdminList.matches(q, u.name, u.phone, u.email)) continue;
            String status = db.getApprovalStatus(u.id);
            int[] tone = toneOf(status);
            String sub = (u.phone != null ? u.phone : "") + (u.email != null && !u.email.isEmpty() ? " · " + u.email : "")
                    + "\n" + u.totalOrders + " đơn" + (u.rating > 0 ? " · ★ " + u.rating : "");
            View card = AdminList.card(this, labelOf(status), tone, u.name + "  #" + u.id, sub, v -> { selected = u; render(); });
            if (selected != null && selected.id == u.id) card.setBackgroundResource(R.drawable.bg_mint_soft_r15);
            list.addView(card);
            shown++;
        }
        if (shown == 0) list.addView(AdminList.empty(this, "Không có tài khoản phù hợp"));
        bindCta();
    }

    private void bindCta() {
        TextView cta = findViewById(R.id.xemLaiVaXacNhanHanhDong);
        TextView header = findViewById(R.id.hanhDongVoiTaiKhoanDaChon);
        String who = selected != null ? selected.name : "chưa chọn tài khoản";
        header.setText("Hành động với: " + who);
        String[] verbs = {"Tạm khóa", "Mở khóa", "Xóa"};
        cta.setText(selected == null ? "Chọn một tài khoản ở trên" : verbs[action] + " · " + selected.name);
    }

    private void confirm() {
        if (selected == null) {
            Toast.makeText(this, "Chọn một tài khoản trước", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selected.id == SessionManager.getUserId(this)) {
            Toast.makeText(this, "Không thể thao tác trên chính tài khoản Admin đang dùng", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText etReason = findViewById(R.id.oNhapLyDoBatBuoc);
        String reason = etReason != null ? etReason.getText().toString().trim() : "";
        if (reason.isEmpty()) {
            Toast.makeText(this, "Nhập lý do (bắt buộc)", Toast.LENGTH_SHORT).show();
            if (etReason != null) etReason.requestFocus();
            return;
        }
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        String current = db.getApprovalStatus(selected.id);
        String target = action == 0 ? "LOCKED" : action == 1 ? "APPROVED" : "DELETED";
        if (target.equals(current)) {
            Toast.makeText(this, "Tài khoản đã ở trạng thái " + labelOf(current), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] verbs = {"tạm khóa", "mở khóa", "xóa"};
        User u = selected;
        XanhModalSheet.showConfirm(this, R.drawable.ic_warning_triangle_amber, action != 1,
                "Xác nhận " + verbs[action] + " " + u.name + "?",
                "Lý do: " + reason + "\nThao tác được lưu vào nhật ký hệ thống.",
                "Xác nhận", () -> {
                    db.setUserApproval(u.id, target);
                    db.notifyUser(u.id, "Tài khoản đã được " + verbs[action], "Lý do: " + reason);
                    db.addAdminLog("ACCOUNT", "Đã " + verbs[action] + " " + u.name + " #" + u.id, reason);
                    if (etReason != null) etReason.setText("");
                    Toast.makeText(this, "Đã " + verbs[action] + " " + u.name, Toast.LENGTH_SHORT).show();
                    render();
                }, "Huỷ");
    }

    static String labelOf(String status) {
        if (status == null) return "Đang hoạt động";
        switch (status) {
            case "PENDING": return "Chờ duyệt";
            case "REJECTED": return "Bị từ chối";
            case "LOCKED": return "Tạm khóa";
            case "DELETED": return "Đã xóa";
            default: return "Đang hoạt động";
        }
    }

    private static int[] toneOf(String status) {
        if ("LOCKED".equals(status) || "REJECTED".equals(status)) return AdminList.TONE_DANGER;
        if ("PENDING".equals(status)) return AdminList.TONE_WARN;
        if ("DELETED".equals(status)) return AdminList.TONE_MUTED;
        return AdminList.TONE_OK;
    }
}
