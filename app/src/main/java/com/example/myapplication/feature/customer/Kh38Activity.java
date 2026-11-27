package com.example.myapplication.feature.customer;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopFilterPrefs;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * KH38 · Thông tin và ảnh shop.
 * Hiển thị đúng thông tin cửa hàng được chọn từ Trang chủ / Bản đồ shop (KH01),
 * ẩn toàn bộ ảnh/thông số mẫu khi chưa có cửa hàng nào.
 */
public class Kh38Activity extends AppCompatActivity {

    private Shop currentShop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_shop_detail);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        loadSelectedShop();
        setupActions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSelectedShop();
    }

    private void loadSelectedShop() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int shopId = ShopFilterPrefs.getSelectedShopId(this);
        currentShop = db.getShopById(shopId);
        if (currentShop == null) {
            List<Shop> shops = db.getAllShops();
            if (!shops.isEmpty()) currentShop = shops.get(0);
        }

        View actionsRow = findViewById(R.id.locDanhGia);
        View gallery = findViewById(R.id.thuVienAnhMinhHoa);
        View extraPhotos = findViewById(R.id.thietBiVaDongGoi);
        View specsCard = findViewById(R.id.thongTinCuaHang);
        View btnOrder = findViewById(R.id.chonDoVaDichVu);
        View btnCondition = findViewById(R.id.xemDieuKienNhanGiat);

        if (currentShop == null) {
            TextView tvStatus = findViewById(R.id.dangNhanDon);
            if (tvStatus != null) tvStatus.setText("CHƯA CÓ DỮ LIỆU");
            TextView tvName = findViewById(R.id.giatSach24h2);
            if (tvName != null) tvName.setText("Chưa có cửa hàng");
            TextView tvGalleryNote = findViewById(R.id.n3AnhMinhHoaDuocTaoChoCuaHangGiaDinhTron);
            if (tvGalleryNote != null) tvGalleryNote.setText("Hiện chưa có cửa hàng hoạt động");
            TextView tvServices = findViewById(R.id.anhNhamMinhHoaGiaoDienKhongXacNhanMotCua);
            if (tvServices != null) tvServices.setText("Vui lòng quay lại sau hoặc mở bản đồ để kiểm tra lại.");

            if (actionsRow != null) actionsRow.setVisibility(View.GONE);
            if (gallery != null) gallery.setVisibility(View.GONE);
            if (specsCard != null) specsCard.setVisibility(View.GONE);
            if (btnOrder != null) btnOrder.setVisibility(View.GONE);
            if (btnCondition != null) btnCondition.setVisibility(View.GONE);
            return;
        }

        if (actionsRow != null) actionsRow.setVisibility(View.VISIBLE);
        if (specsCard != null) specsCard.setVisibility(View.VISIBLE);
        if (btnOrder != null) btnOrder.setVisibility(View.VISIBLE);
        if (btnCondition != null) btnCondition.setVisibility(View.VISIBLE);

        TextView tvStatus = findViewById(R.id.dangNhanDon);
        if (tvStatus != null) {
            boolean open = "OPEN".equalsIgnoreCase(currentShop.status);
            tvStatus.setText(String.format(Locale.US,
                    "%s · ★ %.1f (%d) · %,dđ/kg",
                    open ? "ĐANG NHẬN ĐƠN" : "TẠM ĐÓNG",
                    currentShop.rating,
                    currentShop.reviewCount,
                    currentShop.pricePerKg));
        }

        TextView tvName = findViewById(R.id.giatSach24h2);
        if (tvName != null) {
            tvName.setText(currentShop.name);
        }

        TextView tvGalleryNote = findViewById(R.id.n3AnhMinhHoaDuocTaoChoCuaHangGiaDinhTron);
        if (tvGalleryNote != null) {
            String addr = currentShop.address != null && !currentShop.address.trim().isEmpty()
                    ? currentShop.address.trim() : "Chưa cập nhật địa chỉ";
            tvGalleryNote.setText(addr + " · Cách " + String.format(Locale.US, "%.1f km", currentShop.distanceKm));
        }

        TextView tvServices = findViewById(R.id.anhNhamMinhHoaGiaoDienKhongXacNhanMotCua);
        if (tvServices != null && currentShop.servicesList != null && !currentShop.servicesList.isEmpty()) {
            tvServices.setText("Dịch vụ nổi bật: " + currentShop.servicesList);
        }

        // Đọc thông tin thật của chủ shop từ shop_onboarding_prefs (giờ mở, bán kính, ảnh thật)
        User owner = db.findPartnerByPhone("SHOP", currentShop.phone);
        String hoursText = "07:00 – 21:00 hằng ngày";
        String radiusText = "Tối đa 5 km mỗi chiều";
        String realPhotoPath = "";
        if (owner != null) {
            SharedPreferences prefs = getSharedPreferences("shop_onboarding_prefs", MODE_PRIVATE);
            String prefix = "u_" + owner.id + "_";
            String savedHours = prefs.getString(prefix + "hours", "");
            int radiusKm = prefs.getInt(prefix + "radius_km", 0);
            if (!savedHours.isEmpty()) {
                int dotIdx = savedHours.indexOf('·');
                hoursText = dotIdx > 0 ? savedHours.substring(0, dotIdx).trim() : savedHours;
            }
            if (radiusKm > 0) {
                radiusText = "Tối đa " + radiusKm + " km mỗi chiều";
            }
            realPhotoPath = prefs.getString(prefix + "photo_path", "");
        }

        TextView tvHours = findViewById(R.id.n07002100HangNgay);
        if (tvHours != null) tvHours.setText(hoursText);
        TextView tvRadius = findViewById(R.id.toiDa5KmMoiChieu);
        if (tvRadius != null) tvRadius.setText(radiusText);

        ImageView ivStorefront = findViewById(R.id.matTienCuaHangMinhHoa);
        Bitmap realBm = (!TextUtils.isEmpty(realPhotoPath) && new File(realPhotoPath).exists())
                ? BitmapFactory.decodeFile(realPhotoPath) : null;
        if (realBm != null && ivStorefront != null) {
            if (gallery != null) gallery.setVisibility(View.VISIBLE);
            ivStorefront.setImageBitmap(realBm);
            if (extraPhotos != null) extraPhotos.setVisibility(View.GONE);
        } else {
            if (gallery != null) gallery.setVisibility(View.GONE);
        }
    }

    private void setupActions() {
        View btnCall = findViewById(R.id.goiShop);
        if (btnCall != null) {
            btnCall.setOnClickListener(v -> {
                if (currentShop == null) return;
                String phone = currentShop.phone != null ? currentShop.phone : "";
                String name = currentShop.name;
                XanhModalSheet.showInfo(
                        this,
                        R.drawable.ic_phone_outline_dark,
                        "Liên hệ " + name,
                        "Hotline cửa hàng: " + phone + "\nĐịa chỉ: " + currentShop.address,
                        "Gọi ngay",
                        () -> {
                            try {
                                Intent intent = new Intent(Intent.ACTION_DIAL,
                                        Uri.parse("tel:" + phone.replace(" ", "")));
                                startActivity(intent);
                            } catch (Exception ignored) {}
                        },
                        "Đóng",
                        null
                );
            });
        }

        View btnDirections = findViewById(R.id.chiDuong);
        if (btnDirections != null) {
            btnDirections.setOnClickListener(v -> Flow.openScreen(this, "KH01"));
        }

        View btnOrder = findViewById(R.id.chonDoVaDichVu);
        if (btnOrder != null) {
            btnOrder.setOnClickListener(v -> {
                if (currentShop != null) {
                    ShopFilterPrefs.setSelectedShopId(this, currentShop.id);
                }
                ShopFilterPrefs.setSelectedServicePreset(this, "");
                Flow.openScreen(this, "KH31");
            });
        }

        View btnCondition = findViewById(R.id.xemDieuKienNhanGiat);
        if (btnCondition != null) {
            btnCondition.setOnClickListener(v -> Flow.openScreen(this, "KH40"));
        }

        View btnReviews = findViewById(R.id.danhGia);
        if (btnReviews != null) {
            btnReviews.setOnClickListener(v -> Flow.openScreen(this, "KH39"));
        }
    }
}
