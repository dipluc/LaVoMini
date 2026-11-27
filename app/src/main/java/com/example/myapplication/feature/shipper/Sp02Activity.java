package com.example.myapplication.feature.shipper;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SP02 · Chờ duyệt hồ sơ.
 * Hiển thị đúng thông tin tài khoản shipper hiện tại và tiến độ nộp hồ sơ thực tế.
 */
public class Sp02Activity extends AppCompatActivity {

    private static final String PREFS_ONBOARDING = "shipper_onboarding_prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_pending_approval);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindCommon(this);
        bindAccountActionButton();
        Flow.bindScreen(this, R.id.xemHoacChinhSuaHoSo, "SP01");
        SupportDispatcher.bindTrigger(
                this,
                R.id.lienHeHoTroDoiTac,
                "SHIPPER",
                "Hỗ trợ hồ sơ đối tác Shipper",
                "Gửi câu hỏi xét duyệt hồ sơ trực tiếp tới Admin.",
                "Hỗ trợ đối tác",
                ""
        );

        bindRealStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindAccountActionButton();
        bindRealStatus();
    }

    private void bindAccountActionButton() {
        TextView toAccount = findViewById(R.id.veTaiKhoan);
        if (toAccount == null) return;
        if (SessionManager.hasHomeCustomer(this)) {
            toAccount.setText("Về tài khoản khách");
            toAccount.setOnClickListener(v -> Flow.openRoleScreen(this, "CUSTOMER", "KH12"));
        } else {
            toAccount.setText("Đăng xuất / Đổi tài khoản");
            toAccount.setOnClickListener(v -> {
                Toast.makeText(this, "Đã đăng xuất tài khoản", Toast.LENGTH_SHORT).show();
                Flow.logout(this);
            });
        }
    }

    private void bindRealStatus() {
        int userId = SessionManager.getUserId(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = userId > 0 ? db.getUser(userId) : null;

        String approval = user != null ? db.getApprovalStatus(user.id) : "PENDING";
        if ("APPROVED".equals(approval) && "SHIPPER".equals(SessionManager.getRole(this))) {
            Flow.openScreen(this, "SP03");
            finish();
            return;
        }

        String displayName = (user != null && user.name != null && !user.name.trim().isEmpty())
                ? user.name.trim()
                : ((user != null && user.username != null && !user.username.trim().isEmpty())
                ? user.username.trim() : "Đối tác Shipper");

        SharedPreferences prefs = getSharedPreferences(PREFS_ONBOARDING, MODE_PRIVATE);
        String keyPrefix = "u_" + (user != null ? user.id : userId) + "_";
        String savedVehicle = prefs.getString(keyPrefix + "vehicle", "");
        String savedDoc = prefs.getString(keyPrefix + "doc", "");
        String savedBank = prefs.getString(keyPrefix + "bank", "");
        boolean cccdImg = prefs.getBoolean(keyPrefix + "cccd_img", false);
        boolean licenseImg = prefs.getBoolean(keyPrefix + "license_img", false);

        boolean hasBasicInfo = user != null
                && user.name != null && !user.name.trim().isEmpty()
                && user.phone != null && !user.phone.trim().isEmpty();
        boolean hasVehicle = !savedVehicle.trim().isEmpty()
                || (user != null && user.defaultAddress != null && !user.defaultAddress.trim().isEmpty());
        boolean hasDocs = !savedDoc.trim().isEmpty() || cccdImg || licenseImg;
        boolean hasBank = !savedBank.trim().isEmpty();
        boolean hasSubmitted = prefs.getBoolean(keyPrefix + "submitted", false) || hasVehicle;

        TextView tvChip = findViewById(R.id.choAdminDuyet);
        TextView tvName = findViewById(R.id.tranQuocHuy2);
        TextView tvSubtitle = findViewById(R.id.hoSoDangDuocXemXet);
        TextView tvPersonal = findViewById(R.id.daNop);
        TextView tvDocsVehicle = findViewById(R.id.daNop2);
        TextView tvBank = findViewById(R.id.daNop3);
        TextView tvAdminCheck = findViewById(R.id.dangKiemTra);
        TextView tvEditBtn = findViewById(R.id.xemHoacChinhSuaHoSo);

        if (tvName != null) tvName.setText(displayName);

        if (tvChip != null && tvSubtitle != null) {
            if ("REJECTED".equals(approval)) {
                tvChip.setText("HỒ SƠ BỊ TỪ CHỐI");
                tvChip.setTextColor(ContextCompat.getColor(this, R.color.status_error));
                tvSubtitle.setText("Hồ sơ chưa đạt yêu cầu. Chạm nút bên dưới để chỉnh sửa và gửi lại.");
            } else if ("NEED_INFO".equals(approval)) {
                tvChip.setText("CẦN BỔ SUNG HỒ SƠ");
                tvChip.setTextColor(ContextCompat.getColor(this, R.color.text_warning));
                tvSubtitle.setText("Admin yêu cầu bổ sung thông tin hoặc ảnh giấy tờ rõ nét hơn.");
            } else if (!hasSubmitted) {
                tvChip.setText("CHƯA HOÀN TẤT HỒ SƠ");
                tvChip.setTextColor(ContextCompat.getColor(this, R.color.text_warning));
                tvSubtitle.setText("Tài khoản đã xác thực. Vui lòng điền thông tin phương tiện & giấy tờ để gửi Admin duyệt.");
            } else {
                tvChip.setText("CHỜ ADMIN DUYỆT");
                tvChip.setTextColor(ContextCompat.getColor(this, R.color.brand_800));
                String vehiclePreview = !savedVehicle.trim().isEmpty()
                        ? savedVehicle.trim()
                        : (user != null && user.defaultAddress != null ? user.defaultAddress.trim() : "");
                tvSubtitle.setText(vehiclePreview.isEmpty()
                        ? "Hồ sơ đang được xem xét · Dự kiến phản hồi trong 24 giờ"
                        : "Hồ sơ đang được xem xét (" + vehiclePreview + ") · Phản hồi trong 24 giờ");
            }
        }

        int colorOk = ContextCompat.getColor(this, R.color.status_success);
        int colorWarn = ContextCompat.getColor(this, R.color.text_warning);
        int colorBrand = ContextCompat.getColor(this, R.color.brand_800);
        int colorDanger = ContextCompat.getColor(this, R.color.status_error);

        if (tvPersonal != null) {
            tvPersonal.setText(hasBasicInfo ? "✓ Đã có" : "Chưa nhập");
            tvPersonal.setTextColor(hasBasicInfo ? colorOk : colorWarn);
        }
        if (tvDocsVehicle != null) {
            if (hasVehicle && hasDocs) {
                tvDocsVehicle.setText("✓ Đã nộp");
                tvDocsVehicle.setTextColor(colorOk);
            } else if (hasVehicle) {
                tvDocsVehicle.setText("Đã có xe · thiếu giấy tờ");
                tvDocsVehicle.setTextColor(colorWarn);
            } else {
                tvDocsVehicle.setText("Chưa nộp");
                tvDocsVehicle.setTextColor(colorWarn);
            }
        }
        if (tvBank != null) {
            tvBank.setText(hasBank ? "✓ Đã nộp" : "Chưa nộp");
            tvBank.setTextColor(hasBank ? colorOk : colorWarn);
        }
        if (tvAdminCheck != null) {
            if ("REJECTED".equals(approval)) {
                tvAdminCheck.setText("Đã từ chối");
                tvAdminCheck.setTextColor(colorDanger);
            } else if ("NEED_INFO".equals(approval)) {
                tvAdminCheck.setText("Cần bổ sung");
                tvAdminCheck.setTextColor(colorWarn);
            } else if (!hasSubmitted) {
                tvAdminCheck.setText("Chờ gửi hồ sơ");
                tvAdminCheck.setTextColor(colorWarn);
            } else {
                tvAdminCheck.setText("Đang kiểm tra");
                tvAdminCheck.setTextColor(colorBrand);
            }
        }
        if (tvEditBtn != null) {
            tvEditBtn.setText(hasSubmitted ? "Xem hoặc chỉnh sửa hồ sơ" : "Điền & gửi hồ sơ shipper");
        }
    }
}
