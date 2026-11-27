package com.example.myapplication.feature.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopFilterPrefs;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.List;
import java.util.Locale;

/**
 * KH38 · Thông tin và ảnh shop.
 * Hiển thị đúng thông tin cửa hàng được chọn từ Trang chủ / Bản đồ shop (KH01).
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
        if (currentShop == null) return;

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
            tvGalleryNote.setText(currentShop.address + " · Cách " + String.format(Locale.US, "%.1f km", currentShop.distanceKm));
        }

        TextView tvServices = findViewById(R.id.anhNhamMinhHoaGiaoDienKhongXacNhanMotCua);
        if (tvServices != null && currentShop.servicesList != null && !currentShop.servicesList.isEmpty()) {
            tvServices.setText("Dịch vụ nổi bật: " + currentShop.servicesList);
        }
    }

    private void setupActions() {
        View btnCall = findViewById(R.id.goiShop);
        if (btnCall != null) {
            btnCall.setOnClickListener(v -> {
                String phone = currentShop != null && currentShop.phone != null ? currentShop.phone : "028 3899 9999";
                String name = currentShop != null ? currentShop.name : "Giặt Sạch 24h";
                XanhModalSheet.showInfo(
                        this,
                        R.drawable.ic_phone_outline_dark,
                        "Liên hệ " + name,
                        "Hotline cửa hàng: " + phone + "\nĐịa chỉ: " + (currentShop != null ? currentShop.address : ""),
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
