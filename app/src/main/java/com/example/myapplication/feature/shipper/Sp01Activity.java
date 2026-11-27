package com.example.myapplication.feature.shipper;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * SP01 · Đăng ký shipper.
 * Cho phép nhập thông tin hồ sơ tài xế, tải ảnh thật (thư viện / camera) và gửi xét duyệt sang SP02.
 */
public class Sp01Activity extends AppCompatActivity {

    private static final String PREFS_ONBOARDING = "shipper_onboarding_prefs";
    private static final int SLOT_CCCD = 1;
    private static final int SLOT_LICENSE = 2;

    private boolean cccdAttached = false;
    private boolean licenseAttached = false;
    private String cccdPath = "";
    private String licensePath = "";
    private boolean agreedTerms = true;
    private int activeUploadSlot = 0;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null || activeUploadSlot == 0) return;
                final int slot = activeUploadSlot;
                new Thread(() -> {
                    String savedPath = saveUriToInternalStorage(uri, slot);
                    runOnUiThread(() -> handleSavedPhoto(slot, savedPath));
                }).start();
            });

    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap == null || activeUploadSlot == 0) return;
                final int slot = activeUploadSlot;
                new Thread(() -> {
                    String savedPath = saveBitmapToInternalStorage(bitmap, slot);
                    runOnUiThread(() -> handleSavedPhoto(slot, savedPath));
                }).start();
            });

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
        setupTermsCheckbox();
        setupSubmit();
    }

    private void prefillUserData() {
        int userId = SessionManager.getUserId(this);
        User user = AppDatabaseHelper.getInstance(this).getUser(userId);
        EditText etNamePhone = findViewById(R.id.oNhapHoTenSoDienThoai);
        EditText etVehicle = findViewById(R.id.oNhapPhuongTienBienSo);
        EditText etDoc = findViewById(R.id.oNhapCccdGiayPhepLaiXe);
        EditText etBank = findViewById(R.id.oNhapTaiKhoanNhanTien);

        if (etNamePhone != null && user != null) {
            String name = user.name != null ? user.name.trim() : "";
            String phone = user.phone != null ? user.phone.trim() : "";
            if (!name.isEmpty() && !phone.isEmpty()) {
                etNamePhone.setText(name + " · " + phone);
            } else if (!name.isEmpty()) {
                etNamePhone.setText(name);
            }
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_ONBOARDING, MODE_PRIVATE);
        String keyPrefix = "u_" + userId + "_";
        String savedVehicle = prefs.getString(keyPrefix + "vehicle", "");
        if (savedVehicle.isEmpty() && user != null && user.defaultAddress != null) {
            savedVehicle = user.defaultAddress.trim();
        }
        if (etVehicle != null && !savedVehicle.isEmpty()) {
            etVehicle.setText(savedVehicle);
        }
        String savedDoc = prefs.getString(keyPrefix + "doc", "");
        if (etDoc != null && !savedDoc.isEmpty()) {
            etDoc.setText(savedDoc);
        }
        String savedBank = prefs.getString(keyPrefix + "bank", "");
        if (etBank != null && !savedBank.isEmpty()) {
            etBank.setText(savedBank);
        }

        cccdPath = prefs.getString(keyPrefix + "cccd_path", "");
        licensePath = prefs.getString(keyPrefix + "license_path", "");
        cccdAttached = prefs.getBoolean(keyPrefix + "cccd_img", false) || (!cccdPath.isEmpty() && new File(cccdPath).exists());
        licenseAttached = prefs.getBoolean(keyPrefix + "license_img", false) || (!licensePath.isEmpty() && new File(licensePath).exists());

        refreshUploadSlotUi(SLOT_CCCD);
        refreshUploadSlotUi(SLOT_LICENSE);
    }

    private void setupTermsCheckbox() {
        View termsRow = findViewById(R.id.toiDongYDieuKhoanDoiTacVaXuLyDuLieuCaNha);
        ImageView ivTerms = findViewById(R.id.icDongYDieuKhoanDoiTac);
        if (ivTerms != null) {
            ivTerms.setImageResource(agreedTerms ? R.drawable.check_on_teal : R.drawable.check_off_gray);
        }
        if (termsRow != null) {
            termsRow.setOnClickListener(v -> {
                agreedTerms = !agreedTerms;
                if (ivTerms != null) {
                    ivTerms.setImageResource(agreedTerms ? R.drawable.check_on_teal : R.drawable.check_off_gray);
                }
            });
        }
    }

    private void setupDocumentUploads() {
        View cccdRow = findViewById(R.id.cccdMatTruocVaMatSau);
        if (cccdRow != null) {
            cccdRow.setOnClickListener(v -> showUploadActionSheet(SLOT_CCCD));
        }

        View licenseRow = findViewById(R.id.bangLaiVaAnhChanDung);
        if (licenseRow != null) {
            licenseRow.setOnClickListener(v -> showUploadActionSheet(SLOT_LICENSE));
        }
    }

    private void showUploadActionSheet(int slot) {
        activeUploadSlot = slot;
        boolean isCccd = slot == SLOT_CCCD;
        String title = isCccd ? "CCCD mặt trước và mặt sau" : "Bằng lái và ảnh chân dung";
        String currentPath = isCccd ? cccdPath : licensePath;
        boolean hasRealFile = !TextUtils.isEmpty(currentPath) && new File(currentPath).exists();

        List<XanhModalSheet.OptionItem> options = new ArrayList<>();
        options.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_camera_add_outline,
                "Chọn ảnh từ thư viện",
                "Tải ảnh rõ nét có sẵn trên thiết bị"
        ));
        options.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_camera_outline_dark,
                "Chụp ảnh trực tiếp",
                "Mở camera để chụp giấy tờ ngay"
        ));
        if (hasRealFile) {
            options.add(new XanhModalSheet.OptionItem(
                    R.drawable.ic_info_circle_blue,
                    "Xem ảnh đã tải lên",
                    "Kiểm tra độ rõ nét của ảnh hiện tại"
            ));
            options.add(new XanhModalSheet.OptionItem(
                    R.drawable.ic_document_pencil_outline_gray,
                    "Gỡ ảnh đã tải",
                    "Xóa ảnh hiện tại để tải ảnh khác"
            ));
        }

        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_camera_add_outline,
                title,
                "Chọn nguồn ảnh thật để đính kèm vào hồ sơ đối tác",
                options,
                -1,
                idx -> {
                    if (idx == 0) {
                        pickImageLauncher.launch("image/*");
                    } else if (idx == 1) {
                        try {
                            takePhotoLauncher.launch(null);
                        } catch (Exception e) {
                            Toast.makeText(this, "Không mở được camera trên thiết bị này", Toast.LENGTH_SHORT).show();
                        }
                    } else if (idx == 2 && hasRealFile) {
                        showPhotoPreviewDialog(title, currentPath);
                    } else if (idx == 3 && hasRealFile) {
                        clearSlotPhoto(slot);
                    }
                }
        );
    }

    private void handleSavedPhoto(int slot, String savedPath) {
        if (TextUtils.isEmpty(savedPath)) {
            Toast.makeText(this, "Không đọc được ảnh đã chọn", Toast.LENGTH_SHORT).show();
            return;
        }
        int userId = SessionManager.getUserId(this);
        String keyPrefix = "u_" + userId + "_";
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_ONBOARDING, MODE_PRIVATE).edit();
        if (slot == SLOT_CCCD) {
            cccdPath = savedPath;
            cccdAttached = true;
            editor.putString(keyPrefix + "cccd_path", savedPath)
                    .putBoolean(keyPrefix + "cccd_img", true);
            Toast.makeText(this, "Đã tải ảnh CCCD thành công", Toast.LENGTH_SHORT).show();
        } else {
            licensePath = savedPath;
            licenseAttached = true;
            editor.putString(keyPrefix + "license_path", savedPath)
                    .putBoolean(keyPrefix + "license_img", true);
            Toast.makeText(this, "Đã tải ảnh bằng lái & chân dung", Toast.LENGTH_SHORT).show();
        }
        editor.apply();
        refreshUploadSlotUi(slot);
    }

    private void clearSlotPhoto(int slot) {
        int userId = SessionManager.getUserId(this);
        String keyPrefix = "u_" + userId + "_";
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_ONBOARDING, MODE_PRIVATE).edit();
        if (slot == SLOT_CCCD) {
            cccdPath = "";
            cccdAttached = false;
            editor.remove(keyPrefix + "cccd_path").putBoolean(keyPrefix + "cccd_img", false);
        } else {
            licensePath = "";
            licenseAttached = false;
            editor.remove(keyPrefix + "license_path").putBoolean(keyPrefix + "license_img", false);
        }
        editor.apply();
        refreshUploadSlotUi(slot);
        Toast.makeText(this, "Đã gỡ ảnh", Toast.LENGTH_SHORT).show();
    }

    private void refreshUploadSlotUi(int slot) {
        boolean isCccd = slot == SLOT_CCCD;
        ImageView icon = findViewById(isCccd ? R.id.ivCccdStatus : R.id.ivLicenseStatus);
        TextView badge = findViewById(isCccd ? R.id.tvCccdBadge : R.id.tvLicenseBadge);
        TextView sub = findViewById(isCccd ? R.id.tvCccdSub : R.id.tvLicenseSub);
        boolean attached = isCccd ? cccdAttached : licenseAttached;
        String path = isCccd ? cccdPath : licensePath;

        Bitmap thumb = (!TextUtils.isEmpty(path) && new File(path).exists())
                ? decodeSampledBitmap(path, 160) : null;

        if (icon != null) {
            if (thumb != null) {
                icon.setPadding(0, 0, 0, 0);
                icon.clearColorFilter();
                icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
                icon.setBackgroundResource(R.drawable.bg_icon_tile);
                icon.setClipToOutline(true);
                icon.setImageBitmap(thumb);
            } else if (attached) {
                int pad = dp(9);
                icon.setPadding(pad, pad, pad, pad);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                icon.setClipToOutline(false);
                icon.setImageResource(R.drawable.ic_check_circle_outline_teal);
                icon.setColorFilter(getColor(R.color.status_success));
            } else {
                int pad = dp(9);
                icon.setPadding(pad, pad, pad, pad);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                icon.setClipToOutline(false);
                icon.setImageResource(R.drawable.ic_camera_add_outline);
                icon.setColorFilter(getColor(R.color.brand_800));
            }
        }
        if (badge != null) {
            if (thumb != null) {
                badge.setText("Đã tải ảnh ✓");
                badge.setTextColor(getColor(R.color.status_success));
            } else if (attached) {
                badge.setText("Đã đính kèm ✓");
                badge.setTextColor(getColor(R.color.status_success));
            } else {
                badge.setText("Tải ảnh");
                badge.setTextColor(getColor(R.color.brand_800));
            }
        }
        if (sub != null) {
            if (thumb != null) {
                sub.setText("Đã lưu ảnh thật · Chạm để xem hoặc đổi ảnh");
                sub.setTextColor(getColor(R.color.status_success));
            } else if (attached) {
                sub.setText("Chạm để chọn ảnh thật từ thư viện hoặc chụp lại");
                sub.setTextColor(getColor(R.color.text_tertiary));
            } else {
                sub.setText("Chọn ảnh từ thư viện hoặc chụp trực tiếp");
                sub.setTextColor(getColor(R.color.text_tertiary));
            }
        }
    }

    private void showPhotoPreviewDialog(String title, String path) {
        Bitmap bm = decodeSampledBitmap(path, 1080);
        if (bm == null) {
            Toast.makeText(this, "Không mở được tệp ảnh", Toast.LENGTH_SHORT).show();
            return;
        }
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundResource(R.drawable.bg_white_r15);
        int pad = dp(16);
        container.setPadding(pad, pad, pad, pad);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(15f);
        tvTitle.setTextColor(getColor(R.color.text_strong));
        tvTitle.setPadding(0, 0, 0, dp(12));
        container.addView(tvTitle);

        ImageView imageView = new ImageView(this);
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(280));
        imageView.setLayoutParams(imgLp);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setBackgroundResource(R.drawable.bg_chip);
        imageView.setImageBitmap(bm);
        container.addView(imageView);

        TextView btnClose = new TextView(this);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        btnLp.topMargin = dp(14);
        btnClose.setLayoutParams(btnLp);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setText("Đóng");
        btnClose.setTextSize(14f);
        btnClose.setTextColor(getColor(R.color.brand_800));
        btnClose.setBackgroundResource(R.drawable.bg_cyan_primary_r13);
        btnClose.setOnClickListener(v -> dialog.dismiss());
        container.addView(btnClose);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private String saveUriToInternalStorage(Uri uri, int slot) {
        try {
            Bitmap decoded;
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                decoded = BitmapFactory.decodeStream(is);
            }
            if (decoded == null) return null;
            return saveBitmapToInternalStorage(decoded, slot);
        } catch (Exception e) {
            return null;
        }
    }

    private String saveBitmapToInternalStorage(Bitmap source, int slot) {
        try {
            File dir = new File(getFilesDir(), "shipper_docs");
            if (!dir.exists() && !dir.mkdirs()) return null;
            int userId = SessionManager.getUserId(this);
            String tag = slot == SLOT_CCCD ? "cccd" : "license";
            File out = new File(dir, "u_" + userId + "_" + tag + "_" + System.currentTimeMillis() + ".jpg");
            Bitmap scaled = scaleDown(source, 1080);
            try (FileOutputStream fos = new FileOutputStream(out)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            if (scaled != source) scaled.recycle();
            return out.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap scaleDown(Bitmap src, int maxDim) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxDim && h <= maxDim) return src;
        float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
        return Bitmap.createScaledBitmap(src, Math.round(w * ratio), Math.round(h * ratio), true);
    }

    private static Bitmap decodeSampledBitmap(String path, int reqSize) {
        if (TextUtils.isEmpty(path)) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, opts);
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null;
        int sample = 1;
        while (opts.outWidth / sample > reqSize * 2 || opts.outHeight / sample > reqSize * 2) {
            sample *= 2;
        }
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, opts);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setupSubmit() {
        View submitBtn = findViewById(R.id.guiHoSoXetDuyet);
        if (submitBtn == null) return;

        submitBtn.setOnClickListener(v -> {
            EditText etNamePhone = findViewById(R.id.oNhapHoTenSoDienThoai);
            EditText etVehicle = findViewById(R.id.oNhapPhuongTienBienSo);
            EditText etDoc = findViewById(R.id.oNhapCccdGiayPhepLaiXe);
            EditText etBank = findViewById(R.id.oNhapTaiKhoanNhanTien);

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
            if (!agreedTerms) {
                Toast.makeText(this, "Vui lòng đồng ý điều khoản đối tác trước khi gửi", Toast.LENGTH_SHORT).show();
                return;
            }

            String raw = etNamePhone != null ? etNamePhone.getText().toString().trim() : "";
            String name = raw, phone = "";
            int sep = raw.indexOf('·');
            if (sep < 0) sep = raw.indexOf('-');
            if (sep >= 0) {
                name = raw.substring(0, sep).trim();
                phone = raw.substring(sep + 1).trim();
            }
            String vehicle = etVehicle != null ? etVehicle.getText().toString().trim() : "";
            String doc = etDoc != null ? etDoc.getText().toString().trim() : "";
            String bank = etBank != null ? etBank.getText().toString().trim() : "";

            int userId = SessionManager.getUserId(this);
            if (phone.replaceAll("[^0-9]", "").length() < 9 && userId > 0) {
                User existing = AppDatabaseHelper.getInstance(this).getUser(userId);
                if (existing != null && existing.phone != null && existing.phone.replaceAll("[^0-9]", "").length() >= 9) {
                    phone = existing.phone.trim();
                }
            }
            if (phone.replaceAll("[^0-9]", "").length() < 9) {
                if (etNamePhone != null) {
                    etNamePhone.setError("Nhập theo dạng: Họ tên · Số điện thoại");
                    etNamePhone.requestFocus();
                }
                return;
            }

            long savedId = AppDatabaseHelper.getInstance(this)
                    .submitPartnerApplicationForUser(userId, "SHIPPER", name, phone, vehicle);

            String keyPrefix = "u_" + (userId > 0 ? userId : (int) savedId) + "_";
            getSharedPreferences(PREFS_ONBOARDING, MODE_PRIVATE).edit()
                    .putString(keyPrefix + "vehicle", vehicle)
                    .putString(keyPrefix + "doc", doc)
                    .putString(keyPrefix + "bank", bank)
                    .putString(keyPrefix + "cccd_path", cccdPath)
                    .putString(keyPrefix + "license_path", licensePath)
                    .putBoolean(keyPrefix + "cccd_img", cccdAttached)
                    .putBoolean(keyPrefix + "license_img", licenseAttached)
                    .putBoolean(keyPrefix + "submitted", true)
                    .apply();

            Toast.makeText(this, "Đã gửi hồ sơ · chờ admin duyệt", Toast.LENGTH_SHORT).show();
            if ("SHIPPER".equals(SessionManager.getRole(this))) Flow.openScreen(this, "SP02");
            else Flow.openScreen(this, "ECO01");
            finish();
        });
    }
}
