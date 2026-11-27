package com.example.myapplication.feature.shop;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * SHOP11 · Theo dõi duyệt cửa hàng.
 * Hiển thị đúng thông tin tài khoản cửa hàng hiện tại, tiến độ nộp hồ sơ thực tế,
 * hỗ trợ tải lại ảnh giấy tờ thật và điều hướng tài khoản an toàn.
 */
public class Shop11Activity extends AppCompatActivity {

    private static final String PREFS_SHOP_ONBOARDING = "shop_onboarding_prefs";

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                new Thread(() -> {
                    String savedPath = saveUriToInternalStorage(uri);
                    runOnUiThread(() -> onDocPhotoUploaded(savedPath));
                }).start();
            });

    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap == null) return;
                new Thread(() -> {
                    String savedPath = saveBitmapToInternalStorage(bitmap);
                    runOnUiThread(() -> onDocPhotoUploaded(savedPath));
                }).start();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_approval_tracking);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindCommon(this);
        bindAccountActionButton();

        TextView reuploadBtn = findViewById(R.id.taiLaiGiayToKinhDoanh);
        if (reuploadBtn != null) {
            reuploadBtn.setOnClickListener(v -> showDocUploadSheet());
        }

        SupportDispatcher.bindTrigger(
                this,
                R.id.lienHeBoPhanDoiTac,
                "SHOP",
                "Liên hệ bộ phận đối tác (Admin)",
                "Gửi thắc mắc hoặc bổ sung hồ sơ mở cửa hàng tới Admin Lavo Mini.",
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
        if ("APPROVED".equals(approval) && "SHOP".equals(SessionManager.getRole(this))) {
            Flow.openScreen(this, "SHOP02");
            finish();
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_SHOP_ONBOARDING, MODE_PRIVATE);
        int effectiveId = user != null ? user.id : userId;
        String keyPrefix = "u_" + effectiveId + "_";

        String savedShopName = prefs.getString(keyPrefix + "shop_name", "");
        String savedAddress = prefs.getString(keyPrefix + "address", "");
        String savedCapacity = prefs.getString(keyPrefix + "capacity", "");
        String docPath = prefs.getString(keyPrefix + "doc_path", "");
        String photoPath = prefs.getString(keyPrefix + "photo_path", "");
        boolean hasDoc = prefs.getBoolean(keyPrefix + "doc_img", false)
                || (!TextUtils.isEmpty(docPath) && new File(docPath).exists());
        boolean hasStorePhoto = prefs.getBoolean(keyPrefix + "photo_img", false)
                || (!TextUtils.isEmpty(photoPath) && new File(photoPath).exists());

        String displayTitle = !savedShopName.trim().isEmpty()
                ? savedShopName.trim()
                : ((user != null && user.name != null && !user.name.trim().isEmpty())
                ? user.name.trim()
                : ((user != null && user.username != null && !user.username.trim().isEmpty())
                ? user.username.trim() : "Cửa hàng đối tác"));

        String effectiveAddress = !savedAddress.trim().isEmpty()
                ? savedAddress.trim()
                : (user != null && user.defaultAddress != null ? user.defaultAddress.trim() : "");

        boolean hasShopInfo = user != null
                && !displayTitle.isEmpty()
                && user.phone != null && !user.phone.trim().isEmpty();
        boolean hasAddress = !effectiveAddress.isEmpty();
        boolean hasSubmitted = prefs.getBoolean(keyPrefix + "submitted", false) || hasAddress;

        TextView tvChip = findViewById(R.id.canBoSungHoSo);
        TextView tvName = findViewById(R.id.giatMaySh00062);
        TextView tvSubtitle = findViewById(R.id.moTaDuyetCuaHang);
        TextView tvShopInfo = findViewById(R.id.daKiemTra);
        TextView tvAddrStatus = findViewById(R.id.daKiemTra2);
        TextView tvDocStatus = findViewById(R.id.canAnhRoHon);
        TextView tvEquipStatus = findViewById(R.id.daKiemTra3);
        TextView tvNotice = findViewById(R.id.thongTinTrangThai);
        TextView tvReuploadBtn = findViewById(R.id.taiLaiGiayToKinhDoanh);
        TextView tvPrimaryBtn = findViewById(R.id.guiLaiHoSoCuaHang);
        EditText etNote = findViewById(R.id.oNhapGhiChuBoSung);

        if (tvName != null) tvName.setText(displayTitle);

        int colorOk = ContextCompat.getColor(this, R.color.status_success);
        int colorWarn = ContextCompat.getColor(this, R.color.text_warning);
        int colorBrand = ContextCompat.getColor(this, R.color.brand_800);
        int colorDanger = ContextCompat.getColor(this, R.color.status_error);

        if (tvChip != null && tvSubtitle != null) {
            if ("REJECTED".equals(approval)) {
                tvChip.setText("HỒ SƠ BỊ TỪ CHỐI");
                tvChip.setTextColor(colorDanger);
                tvSubtitle.setText("Hồ sơ cửa hàng chưa đạt yêu cầu. Vui lòng cập nhật thông tin & giấy tờ rồi gửi lại.");
            } else if ("NEED_INFO".equals(approval)) {
                tvChip.setText("CẦN BỔ SUNG HỒ SƠ");
                tvChip.setTextColor(colorWarn);
                tvSubtitle.setText("Vui lòng tải lại ảnh giấy tờ kinh doanh rõ nét để hoàn tất xét duyệt.");
            } else if (!hasSubmitted) {
                tvChip.setText("CHƯA HOÀN TẤT HỒ SƠ");
                tvChip.setTextColor(colorWarn);
                tvSubtitle.setText("Tài khoản đã xác thực. Vui lòng điền thông tin cửa hàng & giấy tờ kinh doanh.");
            } else {
                tvChip.setText("CHỜ ADMIN DUYỆT");
                tvChip.setTextColor(colorBrand);
                tvSubtitle.setText("Hồ sơ đang được xem xét (" + effectiveAddress + ") · Phản hồi trong 24 giờ.");
            }
        }

        if (tvShopInfo != null) {
            tvShopInfo.setText(hasShopInfo ? "✓ Đã có" : "Chưa nhập");
            tvShopInfo.setTextColor(hasShopInfo ? colorOk : colorWarn);
        }
        if (tvAddrStatus != null) {
            tvAddrStatus.setText(hasAddress ? "✓ Đã nộp" : "Chưa nộp");
            tvAddrStatus.setTextColor(hasAddress ? colorOk : colorWarn);
        }
        if (tvDocStatus != null) {
            if (!TextUtils.isEmpty(docPath) && new File(docPath).exists()) {
                tvDocStatus.setText("✓ Đã tải ảnh");
                tvDocStatus.setTextColor(colorOk);
            } else if (hasDoc) {
                tvDocStatus.setText("✓ Đã nộp");
                tvDocStatus.setTextColor(colorOk);
            } else {
                tvDocStatus.setText("Chưa tải ảnh");
                tvDocStatus.setTextColor(colorWarn);
            }
        }
        if (tvEquipStatus != null) {
            boolean hasEquip = !savedCapacity.trim().isEmpty() || hasStorePhoto;
            tvEquipStatus.setText(hasEquip ? "✓ Đã nộp" : "Chưa nộp");
            tvEquipStatus.setTextColor(hasEquip ? colorOk : colorWarn);
        }

        if (tvNotice != null) {
            if ("NEED_INFO".equals(approval)) {
                tvNotice.setText("Admin yêu cầu bổ sung ảnh giấy tờ kinh doanh hoặc thông tin cửa hàng rõ ràng hơn.");
            } else if ("REJECTED".equals(approval)) {
                tvNotice.setText("Hồ sơ đã bị từ chối. Hãy chỉnh sửa thông tin cửa hàng và gửi lại để Admin xét duyệt.");
            } else if (!hasSubmitted) {
                tvNotice.setText("Chạm nút bên dưới để hoàn tất thông tin cửa hàng trước khi Admin phê duyệt.");
            } else {
                tvNotice.setText("Hồ sơ đang được Admin kiểm tra. Shop chưa nhận đơn trước khi được phê duyệt.");
            }
        }

        if (tvReuploadBtn != null) {
            boolean hasRealDoc = !TextUtils.isEmpty(docPath) && new File(docPath).exists();
            tvReuploadBtn.setText(hasRealDoc
                    ? "✓ Đã tải ảnh giấy tờ kinh doanh (Chạm để đổi)"
                    : "＋  Tải ảnh giấy tờ kinh doanh");
            tvReuploadBtn.setTextColor(hasRealDoc ? colorOk : colorBrand);
        }

        if (etNote != null && etNote.getText().toString().trim().isEmpty()) {
            String savedNote = prefs.getString(keyPrefix + "note", "");
            if (!savedNote.isEmpty()) etNote.setText(savedNote);
        }

        if (tvPrimaryBtn != null) {
            if (!hasSubmitted) {
                tvPrimaryBtn.setText("Điền & gửi hồ sơ cửa hàng");
                tvPrimaryBtn.setOnClickListener(v -> Flow.openScreen(this, "SHOP01"));
            } else if ("NEED_INFO".equals(approval) || "REJECTED".equals(approval)) {
                tvPrimaryBtn.setText("Gửi lại hồ sơ cửa hàng");
                tvPrimaryBtn.setOnClickListener(v -> resubmitForApproval(user, db, prefs, keyPrefix, displayTitle, effectiveAddress));
            } else {
                tvPrimaryBtn.setText("Xem hoặc chỉnh sửa hồ sơ");
                tvPrimaryBtn.setOnClickListener(v -> Flow.openScreen(this, "SHOP01"));
            }
        }
    }

    private void resubmitForApproval(
            User user,
            AppDatabaseHelper db,
            SharedPreferences prefs,
            String keyPrefix,
            String displayTitle,
            String effectiveAddress) {
        if (user == null) {
            Flow.openScreen(this, "SHOP01");
            return;
        }
        EditText etNote = findViewById(R.id.oNhapGhiChuBoSung);
        String note = etNote != null ? etNote.getText().toString().trim() : "";
        prefs.edit()
                .putString(keyPrefix + "note", note)
                .putBoolean(keyPrefix + "submitted", true)
                .apply();

        String phone = user.phone != null ? user.phone.trim() : "";
        db.submitPartnerApplicationForUser(user.id, "SHOP", displayTitle, phone, effectiveAddress);
        Toast.makeText(this, "Đã gửi lại hồ sơ cửa hàng · chờ Admin duyệt", Toast.LENGTH_SHORT).show();
        bindRealStatus();
    }

    private void showDocUploadSheet() {
        List<XanhModalSheet.OptionItem> options = new ArrayList<>();
        options.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_camera_add_outline,
                "Chọn ảnh từ thư viện",
                "Tải ảnh giấy tờ kinh doanh rõ nét"
        ));
        options.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_camera_outline_dark,
                "Chụp ảnh trực tiếp",
                "Mở camera để chụp giấy tờ ngay"
        ));
        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_camera_add_outline,
                "Giấy tờ kinh doanh",
                "Chọn nguồn ảnh thật để bổ sung hồ sơ cửa hàng",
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
                    }
                }
        );
    }

    private void onDocPhotoUploaded(String savedPath) {
        if (TextUtils.isEmpty(savedPath)) {
            Toast.makeText(this, "Không đọc được ảnh đã chọn", Toast.LENGTH_SHORT).show();
            return;
        }
        int userId = SessionManager.getUserId(this);
        String keyPrefix = "u_" + userId + "_";
        getSharedPreferences(PREFS_SHOP_ONBOARDING, MODE_PRIVATE).edit()
                .putString(keyPrefix + "doc_path", savedPath)
                .putBoolean(keyPrefix + "doc_img", true)
                .apply();
        Toast.makeText(this, "Đã tải ảnh giấy tờ kinh doanh mới ✓", Toast.LENGTH_SHORT).show();
        bindRealStatus();
    }

    private String saveUriToInternalStorage(Uri uri) {
        try {
            Bitmap decoded;
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                decoded = BitmapFactory.decodeStream(is);
            }
            if (decoded == null) return null;
            return saveBitmapToInternalStorage(decoded);
        } catch (Exception e) {
            return null;
        }
    }

    private String saveBitmapToInternalStorage(Bitmap source) {
        try {
            File dir = new File(getFilesDir(), "shop_docs");
            if (!dir.exists() && !dir.mkdirs()) return null;
            int userId = SessionManager.getUserId(this);
            File out = new File(dir, "u_" + userId + "_doc_" + System.currentTimeMillis() + ".jpg");
            int w = source.getWidth();
            int h = source.getHeight();
            Bitmap scaled = source;
            if (w > 1080 || h > 1080) {
                float ratio = Math.min(1080f / w, 1080f / h);
                scaled = Bitmap.createScaledBitmap(source, Math.round(w * ratio), Math.round(h * ratio), true);
            }
            try (FileOutputStream fos = new FileOutputStream(out)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            if (scaled != source) scaled.recycle();
            return out.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }
}
