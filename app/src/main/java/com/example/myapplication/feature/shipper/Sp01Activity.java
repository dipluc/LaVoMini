package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;

/**
 * SP01 · Đăng ký shipper.
 * Cho phép nhập thông tin hồ sơ tài xế, đính kèm giấy tờ và gửi xét duyệt sang SP02.
 */
public class Sp01Activity extends AppCompatActivity {

    private boolean cccdAttached = false;
    private boolean licenseAttached = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_register);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN", "CUSTOMER", "ECO", "AUTH")) return;

        Flow.bindCommon(this);

        View backBtn = findViewById(R.id.back);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> Flow.navigateBack(this));
        }

        prefillUserData();
        setupDocumentUploads();
        setupSubmit();
    }

    private void prefillUserData() {
        int userId = SessionManager.getUserId(this);
        User user = AppDatabaseHelper.getInstance(this).getUser(userId);
        EditText etNamePhone = findViewById(R.id.oNhapHoTenSoDienThoai);
        EditText etVehicle = findViewById(R.id.oNhapPhuongTienBienSo);

        if (etNamePhone != null && user != null) {
            etNamePhone.setText(user.name + " · " + user.phone);
        }
        if (etVehicle != null && etVehicle.getText().toString().trim().isEmpty()) {
            etVehicle.setText("Xe máy điện · 59-G1 123.45");
        }
    }

    private void setupDocumentUploads() {
        View cccdRow = findViewById(R.id.cccdMatTruocVaMatSau);
        ImageView ivCccd = findViewById(R.id.ivCccdStatus);
        TextView badgeCccd = findViewById(R.id.tvCccdBadge);
        if (cccdRow != null) {
            cccdRow.setOnClickListener(v -> {
                cccdAttached = !cccdAttached;
                updateUploadState(cccdAttached, ivCccd, badgeCccd);
                Toast.makeText(this, cccdAttached
                        ? "Đã đính kèm ảnh CCCD mặt trước & sau"
                        : "Đã gỡ ảnh CCCD", Toast.LENGTH_SHORT).show();
            });
        }

        View licenseRow = findViewById(R.id.bangLaiVaAnhChanDung);
        ImageView ivLicense = findViewById(R.id.ivLicenseStatus);
        TextView badgeLicense = findViewById(R.id.tvLicenseBadge);
        if (licenseRow != null) {
            licenseRow.setOnClickListener(v -> {
                licenseAttached = !licenseAttached;
                updateUploadState(licenseAttached, ivLicense, badgeLicense);
                Toast.makeText(this, licenseAttached
                        ? "Đã đính kèm ảnh bằng lái & chân dung"
                        : "Đã gỡ ảnh bằng lái", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void updateUploadState(boolean attached, ImageView icon, TextView badge) {
        if (icon != null) {
            icon.setImageResource(attached ? R.drawable.ic_check_circle_outline_teal : R.drawable.ic_camera_add_outline);
            icon.setColorFilter(getColor(attached ? R.color.status_success : R.color.brand_800));
        }
        if (badge != null) {
            badge.setText(attached ? "Đã đính kèm ✓" : "Tải ảnh");
            badge.setTextColor(getColor(attached ? R.color.status_success : R.color.brand_800));
        }
    }

    private void setupSubmit() {
        View submitBtn = findViewById(R.id.guiHoSoXetDuyet);
        if (submitBtn == null) return;

        submitBtn.setOnClickListener(v -> {
            EditText etNamePhone = findViewById(R.id.oNhapHoTenSoDienThoai);
            EditText etVehicle = findViewById(R.id.oNhapPhuongTienBienSo);
            CheckBox cbTerms = findViewById(R.id.toiDongYDieuKhoanDoiTacVaXuLyDuLieuCaNha);

            if (etNamePhone != null && etNamePhone.getText().toString().trim().isEmpty()) {
                etNamePhone.setError("Vui lòng nhập họ tên và số điện thoại");
                etNamePhone.requestFocus();
                return;
            }
            if (etVehicle != null && etVehicle.getText().toString().trim().isEmpty()) {
                etVehicle.setError("Vui lòng nhập phương tiện và biển số");
                etVehicle.requestFocus();
                return;
            }
            if (cbTerms != null && !cbTerms.isChecked()) {
                Toast.makeText(this, "Vui lòng đồng ý điều khoản đối tác trước khi gửi", Toast.LENGTH_SHORT).show();
                return;
            }

            // Tạo hồ sơ đối tác THẬT ở trạng thái CHỜ DUYỆT để admin xét duyệt.
            String raw = etNamePhone != null ? etNamePhone.getText().toString().trim() : "";
            String name = raw, phone = "";
            int sep = raw.indexOf('·');
            if (sep >= 0) {
                name = raw.substring(0, sep).trim();
                phone = raw.substring(sep + 1).trim();
            }
            String vehicle = etVehicle != null ? etVehicle.getText().toString().trim() : "";
            if (phone.replaceAll("[^0-9]", "").length() < 9) {
                if (etNamePhone != null) {
                    etNamePhone.setError("Nhập theo dạng: Họ tên · Số điện thoại");
                    etNamePhone.requestFocus();
                }
                return;
            }
            AppDatabaseHelper.getInstance(this).submitPartnerApplication("SHIPPER", name, phone, vehicle);

            Toast.makeText(this, "Đã gửi hồ sơ · chờ admin duyệt", Toast.LENGTH_SHORT).show();
            if ("SHIPPER".equals(SessionManager.getRole(this))) Flow.openScreen(this, "SP02");
            else Flow.openScreen(this, "ECO01");
            finish();
        });
    }
}
