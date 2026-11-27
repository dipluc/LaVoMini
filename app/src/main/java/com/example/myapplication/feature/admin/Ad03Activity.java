package com.example.myapplication.feature.admin;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;

import java.io.File;
import java.util.List;

/**
 * AD03 · Chi tiết hồ sơ duyệt — duyệt/từ chối đối tác THẬT trong SQLite
 * và xem ảnh giấy tờ thật (nếu shipper đã tải lên).
 */
public class Ad03Activity extends AppCompatActivity {

    private static final String PREFS_ONBOARDING = "shipper_onboarding_prefs";

    /** Id đối tác được chọn từ AD02 (-1 = lấy đối tác chờ duyệt đầu tiên). */
    public static int selectedPartnerId = -1;

    private int decision = 0; // 0 = duyệt, 1 = bổ sung, 2 = từ chối

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_partner_application_detail);
        if (!Flow.requireRole(this, "ADMIN")) return;

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        final User partner = resolvePartner(db);

        TextView badge = findViewById(R.id.choDuyet);
        TextView title = findViewById(R.id.tranQuocHuySp00182);
        TextView desc = findViewById(R.id.moTaHoSoDoiTac);
        TextView cta = findViewById(R.id.xacNhanQuyetDinhDuyet);

        if (partner == null) {
            if (badge != null) badge.setText("TRỐNG");
            if (title != null) title.setText("Không có hồ sơ chờ duyệt");
            if (desc != null) desc.setText("Hiện chưa có đối tác nào đang chờ xét duyệt.");
            for (int id : new int[]{R.id.chiTiet, R.id.xemGiayToVaAnhDaNop,
                    R.id.danhSachKiemTraXetDuyet, R.id.ghiChuXetDuyet, R.id.boChon}) {
                View v = findViewById(id);
                if (v != null) v.setVisibility(View.GONE);
            }
            if (cta != null) {
                cta.setText("Quay lại danh sách");
                cta.setOnClickListener(v -> finish());
            }
            return;
        }

        SharedPreferences shipperPrefs = getSharedPreferences(PREFS_ONBOARDING, MODE_PRIVATE);
        SharedPreferences shopPrefs = getSharedPreferences("shop_onboarding_prefs", MODE_PRIVATE);
        String keyPrefix = "u_" + partner.id + "_";
        final String doc1Path;
        final String doc2Path;
        final String doc1Label;
        final String doc2Label;

        String roleLabel = "SHIPPER".equals(partner.role) ? "Shipper" : "Cửa hàng";
        if (badge != null) badge.setText(db.getApprovalStatus(partner.id));
        if (title != null) title.setText(partner.name + " · " + roleLabel);
        if (desc != null) {
            String p = partner.phone != null && !partner.phone.isEmpty() ? partner.phone : "Chưa có SĐT";
            String e = partner.email != null && !partner.email.isEmpty() ? " · " + partner.email : "";
            desc.setText(p + e);
        }

        if ("SHIPPER".equals(partner.role)) {
            String savedVehicle = shipperPrefs.getString(keyPrefix + "vehicle", "");
            String savedDoc = shipperPrefs.getString(keyPrefix + "doc", "");
            String savedBank = shipperPrefs.getString(keyPrefix + "bank", "");
            doc1Path = shipperPrefs.getString(keyPrefix + "cccd_path", "");
            doc2Path = shipperPrefs.getString(keyPrefix + "license_path", "");
            doc1Label = "CCCD mặt trước & sau";
            doc2Label = "Bằng lái & ảnh chân dung";

            setRow(R.id.cccd2, R.id.n1234, "CCCD / GPLX",
                    !savedDoc.isEmpty() ? savedDoc : (partner.username != null ? partner.username : "Chưa cập nhật"));
            String vehicleOrAddr = !savedVehicle.isEmpty() ? savedVehicle
                    : (partner.defaultAddress != null && !partner.defaultAddress.isEmpty() ? partner.defaultAddress : "Chưa cập nhật");
            setRow(R.id.phuongTien2, R.id.xeMay59G112345, "Phương tiện & biển số", vehicleOrAddr);
            boolean hasPhotos = hasExistingFile(doc1Path) || hasExistingFile(doc2Path);
            setRow(R.id.bangLai2, R.id.daTaiTep, "Ảnh giấy tờ",
                    hasPhotos ? "Đã tải ảnh thật ✓" : "Chưa tải ảnh");
            setRow(R.id.taiKhoanNhanTien2, R.id.n6789, "Tài khoản nhận tiền",
                    !savedBank.isEmpty() ? savedBank : "Chưa cập nhật");
        } else {
            String savedShopName = shopPrefs.getString(keyPrefix + "shop_name", "");
            String savedAddress = shopPrefs.getString(keyPrefix + "address", "");
            String savedHours = shopPrefs.getString(keyPrefix + "hours", "");
            String savedCapacity = shopPrefs.getString(keyPrefix + "capacity", "");
            boolean pinned = shopPrefs.getBoolean(keyPrefix + "pinned", false);
            doc1Path = shopPrefs.getString(keyPrefix + "doc_path", "");
            doc2Path = shopPrefs.getString(keyPrefix + "photo_path", "");
            doc1Label = "Giấy tờ kinh doanh";
            doc2Label = "Ảnh mặt tiền & thiết bị giặt";

            setRow(R.id.cccd2, R.id.n1234, "Tên cửa hàng",
                    !savedShopName.isEmpty() ? savedShopName : partner.name);
            String addr = !savedAddress.isEmpty() ? savedAddress
                    : (partner.defaultAddress != null && !partner.defaultAddress.isEmpty() ? partner.defaultAddress : "Chưa cập nhật");
            if (pinned) {
                addr = addr + " (Đã ghim bản đồ ✓)";
            }
            setRow(R.id.phuongTien2, R.id.xeMay59G112345, "Địa chỉ cửa hàng", addr);
            boolean hasPhotos = hasExistingFile(doc1Path) || hasExistingFile(doc2Path);
            setRow(R.id.bangLai2, R.id.daTaiTep, "Ảnh giấy tờ & mặt tiền",
                    hasPhotos ? "Đã tải ảnh thật ✓" : "Chưa tải ảnh");
            String hoursAndCap = !savedHours.isEmpty() && !savedCapacity.isEmpty()
                    ? savedHours + " · " + savedCapacity
                    : (!savedHours.isEmpty() ? savedHours : (!savedCapacity.isEmpty() ? savedCapacity : "Chưa cập nhật"));
            setRow(R.id.taiKhoanNhanTien2, R.id.n6789, "Giờ mở & công suất", hoursAndCap);
        }

        View btnViewDocs = findViewById(R.id.xemGiayToVaAnhDaNop);
        if (btnViewDocs != null) {
            btnViewDocs.setOnClickListener(v -> showSubmittedDocsDialog(partner.name, doc1Label, doc1Path, doc2Label, doc2Path));
        }

        Flow.bindSegmentedBar(this,
                new int[]{R.id.duyet, R.id.boSung, R.id.tuChoi},
                new int[]{R.id.duyet2, R.id.boSung2, R.id.tuChoi2},
                0,
                idx -> {
                    decision = idx;
                    if (cta == null) return;
                    if (idx == 0) cta.setText("Xác nhận duyệt đối tác");
                    else if (idx == 1) cta.setText("Yêu cầu bổ sung hồ sơ");
                    else cta.setText("Xác nhận từ chối hồ sơ");
                });

        if (cta != null) {
            cta.setOnClickListener(v -> {
                String msg;
                String status;
                if (decision == 0) {
                    status = "APPROVED";
                    msg = "Đã duyệt · " + partner.name;
                } else if (decision == 2) {
                    status = "REJECTED";
                    msg = "Đã từ chối · " + partner.name;
                } else {
                    status = "NEED_INFO";
                    msg = "Đã yêu cầu " + partner.name + " bổ sung hồ sơ";
                }
                db.setUserApproval(partner.id, status);
                if (decision == 0 && "SHOP".equals(partner.role)) {
                    String shopName = shopPrefs.getString(keyPrefix + "shop_name", partner.name);
                    String shopAddr = shopPrefs.getString(keyPrefix + "address", partner.defaultAddress);
                    double lat = shopPrefs.getFloat(keyPrefix + "lat", (float) com.example.myapplication.core.geo.GeoCenter.LAT);
                    double lon = shopPrefs.getFloat(keyPrefix + "lon", (float) com.example.myapplication.core.geo.GeoCenter.LON);
                    db.upsertShopForApprovedOwner(shopName, shopAddr, partner.phone, lat, lon);
                }
                db.notifyUser(partner.id,
                        decision == 0 ? "Hồ sơ đối tác đã được duyệt" : decision == 2 ? "Hồ sơ đối tác bị từ chối" : "Cần bổ sung hồ sơ đối tác",
                        decision == 0 ? "Bạn có thể đăng nhập và bắt đầu nhận việc." : "Vui lòng kiểm tra và cập nhật giấy tờ theo yêu cầu của Admin.");
                db.addAdminLog("PARTNER", msg, partner.role + " #" + partner.id);
                selectedPartnerId = -1;
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                Flow.openScreen(this, "AD02");
            });
        }
    }

    private void showSubmittedDocsDialog(String partnerName, String label1, String path1, String label2, String path2) {
        boolean has1 = hasExistingFile(path1);
        boolean has2 = hasExistingFile(path2);
        if (!has1 && !has2) {
            Toast.makeText(this, partnerName + " chưa tải lên ảnh giấy tờ", Toast.LENGTH_SHORT).show();
            return;
        }
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_white_r15);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Giấy tờ đã nộp · " + partnerName);
        tvTitle.setTextSize(15f);
        tvTitle.setTextColor(getColor(R.color.text_strong));
        tvTitle.setPadding(0, 0, 0, dp(10));
        root.addView(tvTitle);

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(340));
        root.addView(scroll, scrollLp);

        if (has1) {
            addDocImageSection(body, label1, path1);
        }
        if (has2) {
            addDocImageSection(body, label2, path2);
        }

        TextView btnClose = new TextView(this);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        btnLp.topMargin = dp(12);
        btnClose.setLayoutParams(btnLp);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setText("Đóng");
        btnClose.setTextSize(14f);
        btnClose.setTextColor(getColor(R.color.brand_800));
        btnClose.setBackgroundResource(R.drawable.bg_cyan_primary_r13);
        btnClose.setOnClickListener(v -> dialog.dismiss());
        root.addView(btnClose);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void addDocImageSection(LinearLayout parent, String label, String path) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(12.5f);
        tv.setTextColor(getColor(R.color.text_secondary));
        tv.setPadding(0, dp(6), 0, dp(6));
        parent.addView(tv);

        Bitmap bm = decodeSampledBitmap(path, 900);
        ImageView iv = new ImageView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(190));
        lp.bottomMargin = dp(10);
        iv.setLayoutParams(lp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackgroundResource(R.drawable.bg_chip);
        if (bm != null) iv.setImageBitmap(bm);
        parent.addView(iv);
    }

    private boolean hasExistingFile(String path) {
        return !TextUtils.isEmpty(path) && new File(path).exists();
    }

    private static Bitmap decodeSampledBitmap(String path, int reqSize) {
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

    private void setRow(int labelId, int valueId, String label, String value) {
        TextView tvLabel = findViewById(labelId);
        if (tvLabel != null) tvLabel.setText(label);
        TextView tvValue = findViewById(valueId);
        if (tvValue != null) tvValue.setText(value);
    }

    private User resolvePartner(AppDatabaseHelper db) {
        if (selectedPartnerId > 0) {
            User u = db.getUser(selectedPartnerId);
            if (u != null) return u;
        }
        List<User> pending = db.getPendingPartners();
        return pending.isEmpty() ? null : pending.get(0);
    }
}
