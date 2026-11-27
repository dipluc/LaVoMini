package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;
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
 * SHOP01 · Đăng ký cửa hàng.
 * Cho phép nhập thông tin cửa hàng, đính kèm giấy tờ kinh doanh / ảnh thiết bị và gửi xét duyệt sang SHOP11.
 */
public class Shop01Activity extends AppCompatActivity {

    private boolean businessDocAttached = false;
    private boolean storePhotoAttached = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_register);
        if (!Flow.requireRole(this, "SHOP", "ADMIN", "CUSTOMER", "ECO", "AUTH")) return;

        Flow.bindCommon(this);

        View backBtn = findViewById(R.id.back);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> Flow.navigateBack(this));
        }

        prefillOwnerData();
        setupDocumentUploads();
        setupSubmit();
    }

    private void prefillOwnerData() {
        int userId = SessionManager.getUserId(this);
        User user = AppDatabaseHelper.getInstance(this).getUser(userId);
        EditText etOwnerPhone = findViewById(R.id.oNhapChuCuaHangDienThoai);
        if (etOwnerPhone != null && user != null) {
            etOwnerPhone.setText(user.name + " · " + user.phone);
        }
    }

    private void setupDocumentUploads() {
        View docRow = findViewById(R.id.giayToKinhDoanh);
        ImageView ivDoc = findViewById(R.id.ivBusinessDocStatus);
        TextView badgeDoc = findViewById(R.id.tvBusinessDocBadge);
        if (docRow != null) {
            docRow.setOnClickListener(v -> {
                businessDocAttached = !businessDocAttached;
                updateUploadState(businessDocAttached, ivDoc, badgeDoc);
                Toast.makeText(this, businessDocAttached
                        ? "Đã đính kèm giấy phép kinh doanh"
                        : "Đã gỡ giấy phép kinh doanh", Toast.LENGTH_SHORT).show();
            });
        }

        View photoRow = findViewById(R.id.anhMatTienVaThietBiGiat);
        ImageView ivPhoto = findViewById(R.id.ivStorePhotoStatus);
        TextView badgePhoto = findViewById(R.id.tvStorePhotoBadge);
        if (photoRow != null) {
            photoRow.setOnClickListener(v -> {
                storePhotoAttached = !storePhotoAttached;
                updateUploadState(storePhotoAttached, ivPhoto, badgePhoto);
                Toast.makeText(this, storePhotoAttached
                        ? "Đã đính kèm ảnh mặt tiền & thiết bị"
                        : "Đã gỡ ảnh mặt tiền & thiết bị", Toast.LENGTH_SHORT).show();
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
        View submitBtn = findViewById(R.id.guiDangKyCuaHang);
        if (submitBtn == null) return;

        submitBtn.setOnClickListener(v -> {
            EditText etShopName = findViewById(R.id.oNhapTenCuaHang);
            EditText etOwnerPhone = findViewById(R.id.oNhapChuCuaHangDienThoai);
            EditText etAddress = findViewById(R.id.oNhapDiaChiGhimViTri);

            if (etShopName != null && etShopName.getText().toString().trim().isEmpty()) {
                etShopName.setError("Vui lòng nhập tên cửa hàng");
                etShopName.requestFocus();
                return;
            }
            if (etOwnerPhone != null && etOwnerPhone.getText().toString().trim().isEmpty()) {
                etOwnerPhone.setError("Vui lòng nhập thông tin chủ cửa hàng");
                etOwnerPhone.requestFocus();
                return;
            }
            if (etAddress != null && etAddress.getText().toString().trim().isEmpty()) {
                etAddress.setError("Vui lòng nhập địa chỉ cửa hàng");
                etAddress.requestFocus();
                return;
            }

            // Tạo hồ sơ đối tác cửa hàng THẬT ở trạng thái CHỜ DUYỆT.
            String shopName = etShopName != null ? etShopName.getText().toString().trim() : "";
            String ownerRaw = etOwnerPhone != null ? etOwnerPhone.getText().toString().trim() : "";
            int sep = ownerRaw.indexOf('·');
            String ownerPhone = sep >= 0 ? ownerRaw.substring(sep + 1).trim() : ownerRaw;
            if (ownerPhone.replaceAll("[^0-9]", "").length() < 9) {
                if (etOwnerPhone != null) {
                    etOwnerPhone.setError("Nhập theo dạng: Chủ cửa hàng · Số điện thoại");
                    etOwnerPhone.requestFocus();
                }
                return;
            }
            String address = etAddress != null ? etAddress.getText().toString().trim() : "";
            AppDatabaseHelper.getInstance(this).submitPartnerApplication("SHOP", shopName, ownerPhone, address);

            Toast.makeText(this, "Đã gửi hồ sơ · chờ admin duyệt", Toast.LENGTH_SHORT).show();
            if ("SHOP".equals(SessionManager.getRole(this))) Flow.openScreen(this, "SHOP11");
            else Flow.openScreen(this, "ECO01");
            finish();
        });
    }
}
