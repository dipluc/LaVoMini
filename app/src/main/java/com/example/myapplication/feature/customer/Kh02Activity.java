package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopFilterPrefs;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Arrays;
import java.util.List;

/**
 * KH02 · Bộ lọc tìm kiếm.
 * Đồng bộ trực tiếp với ShopFilterPrefs và cơ sở dữ liệu cửa hàng SQLite.
 */
public class Kh02Activity extends AppCompatActivity {

    private ShopFilterPrefs.FilterState working;
    private List<Shop> allShops;

    private View chipWashDry, chipIron, chipBedding;
    private TextView txtWashDry, txtIron, txtBedding;

    private View chipUnder20k, chip20to30k, chipPriceAll;
    private TextView txtUnder20k, txt20to30k, txtPriceAll;

    private View chipDist1, chipDist3, chipDist5;
    private TextView txtDist1, txtDist3, txtDist5;

    private View chipRate40, chipRate45, chipRateAll;
    private TextView txtRate40, txtRate45, txtRateAll;

    private TextView tvOpenBadge, tvOpenSub, tvSortValue, tvResultCount, btnApply;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_shop_filter);

        Flow.bindCommon(this);
        View back = findViewById(R.id.back);
        if (back != null) back.setOnClickListener(v -> Flow.navigateBack(this));

        allShops = AppDatabaseHelper.getInstance(this).getAllShops();
        working = ShopFilterPrefs.load(this);

        bindViews();
        setupInteractions();
        refreshUi();
    }

    private void bindViews() {
        chipWashDry = findViewById(R.id.giatSay);
        chipIron = findViewById(R.id.giatHap);
        chipBedding = findViewById(R.id.chanGa);
        txtWashDry = findViewById(R.id.giatSay2);
        txtIron = findViewById(R.id.giatHap2);
        txtBedding = findViewById(R.id.chanGa2);

        chipUnder20k = findViewById(R.id.duoi20k);
        chip20to30k = findViewById(R.id.n2030k);
        chipPriceAll = findViewById(R.id.tatCa);
        txtUnder20k = findViewById(R.id.duoi20k2);
        txt20to30k = findViewById(R.id.n2030k2);
        txtPriceAll = findViewById(R.id.tatCa2);

        chipDist1 = findViewById(R.id.duoi1Km);
        chipDist3 = findViewById(R.id.duoi3Km);
        chipDist5 = findViewById(R.id.duoi5Km);
        txtDist1 = findViewById(R.id.duoi1Km2);
        txtDist3 = findViewById(R.id.duoi3Km2);
        txtDist5 = findViewById(R.id.duoi5Km2);

        chipRate40 = findViewById(R.id.n40);
        chipRate45 = findViewById(R.id.n45);
        chipRateAll = findViewById(R.id.tatCa3);
        txtRate40 = findViewById(R.id.n402);
        txtRate45 = findViewById(R.id.n452);
        txtRateAll = findViewById(R.id.tatCa4);

        tvOpenBadge = findViewById(R.id.daBat);
        tvOpenSub = findViewById(R.id.chiHienShopDangNhanDon);
        tvSortValue = findViewById(R.id.ganNhat);
        tvResultCount = findViewById(R.id.n3Shop);
        btnApply = findViewById(R.id.apDung3KetQua);
    }

    private void setupInteractions() {
        if (chipWashDry != null) {
            chipWashDry.setOnClickListener(v -> toggleService(ShopFilterPrefs.SERVICE_WASH_DRY));
        }
        if (chipIron != null) {
            chipIron.setOnClickListener(v -> toggleService(ShopFilterPrefs.SERVICE_IRON));
        }
        if (chipBedding != null) {
            chipBedding.setOnClickListener(v -> toggleService(ShopFilterPrefs.SERVICE_BEDDING));
        }

        if (chipUnder20k != null) {
            chipUnder20k.setOnClickListener(v -> {
                working.priceRange = ShopFilterPrefs.PRICE_UNDER_20K;
                refreshUi();
            });
        }
        if (chip20to30k != null) {
            chip20to30k.setOnClickListener(v -> {
                working.priceRange = ShopFilterPrefs.PRICE_20_30K;
                refreshUi();
            });
        }
        if (chipPriceAll != null) {
            chipPriceAll.setOnClickListener(v -> {
                working.priceRange = ShopFilterPrefs.PRICE_ALL;
                refreshUi();
            });
        }

        if (chipDist1 != null) chipDist1.setOnClickListener(v -> toggleDistance(1f));
        if (chipDist3 != null) chipDist3.setOnClickListener(v -> toggleDistance(3f));
        if (chipDist5 != null) chipDist5.setOnClickListener(v -> toggleDistance(5f));

        if (chipRate40 != null) {
            chipRate40.setOnClickListener(v -> {
                working.minRating = 4.0f;
                refreshUi();
            });
        }
        if (chipRate45 != null) {
            chipRate45.setOnClickListener(v -> {
                working.minRating = 4.5f;
                refreshUi();
            });
        }
        if (chipRateAll != null) {
            chipRateAll.setOnClickListener(v -> {
                working.minRating = 0f;
                refreshUi();
            });
        }

        View openToggleCard = findViewById(R.id.dangMoCua);
        if (openToggleCard != null) {
            openToggleCard.setOnClickListener(v -> {
                working.onlyOpen = !working.onlyOpen;
                refreshUi();
            });
        }

        View sortRow = findViewById(R.id.sapXep);
        if (sortRow != null) {
            sortRow.setOnClickListener(v -> showSortPicker());
        }

        View btnReset = findViewById(R.id.datLaiBoLoc);
        if (btnReset != null) {
            btnReset.setOnClickListener(v -> {
                working = new ShopFilterPrefs.FilterState();
                ShopFilterPrefs.reset(this);
                refreshUi();
                Toast.makeText(this, "Đã đặt lại bộ lọc mặc định", Toast.LENGTH_SHORT).show();
            });
        }

        if (btnApply != null) {
            btnApply.setOnClickListener(v -> {
                ShopFilterPrefs.save(this, working);
                int count = ShopFilterPrefs.apply(allShops, working).size();
                Toast.makeText(this, "Đã áp dụng bộ lọc (" + count + " shop)", Toast.LENGTH_SHORT).show();
                finish();
            });
        }
    }

    private void toggleService(String serviceKey) {
        working.service = serviceKey.equals(working.service)
                ? ShopFilterPrefs.SERVICE_ALL : serviceKey;
        refreshUi();
    }

    private void toggleDistance(float km) {
        working.maxDistanceKm = Math.abs(working.maxDistanceKm - km) < 0.01f ? 0f : km;
        refreshUi();
    }

    private void showSortPicker() {
        String[] keys = {
                ShopFilterPrefs.SORT_NEAREST,
                ShopFilterPrefs.SORT_TOP_RATED,
                ShopFilterPrefs.SORT_LOWEST_PRICE
        };
        int selected = 0;
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(working.sortMode)) {
                selected = i;
                break;
            }
        }
        List<XanhModalSheet.OptionItem> options = Arrays.asList(
                new XanhModalSheet.OptionItem(R.drawable.ic_map_lollipop_pin, "Gần nhất", "Ưu tiên shop có khoảng cách gần điểm lấy đồ"),
                new XanhModalSheet.OptionItem(R.drawable.ic_star_filled_amber, "Đánh giá cao nhất", "Ưu tiên shop có điểm sao và lượt đánh giá cao"),
                new XanhModalSheet.OptionItem(R.drawable.ic_receipt_filled_dark, "Giá thấp nhất", "Ưu tiên shop có đơn giá mỗi kg tiết kiệm nhất")
        );
        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_filter_bars,
                "Sắp xếp kết quả shop",
                "Chọn thứ tự ưu tiên hiển thị trên Trang chủ và Khám phá shop.",
                options,
                selected,
                idx -> {
                    working.sortMode = keys[idx];
                    refreshUi();
                }
        );
    }

    private void refreshUi() {
        styleFilterCard(chipWashDry, txtWashDry, ShopFilterPrefs.SERVICE_WASH_DRY.equals(working.service));
        styleFilterCard(chipIron, txtIron, ShopFilterPrefs.SERVICE_IRON.equals(working.service));
        styleFilterCard(chipBedding, txtBedding, ShopFilterPrefs.SERVICE_BEDDING.equals(working.service));

        styleFilterCard(chipUnder20k, txtUnder20k, ShopFilterPrefs.PRICE_UNDER_20K.equals(working.priceRange));
        styleFilterCard(chip20to30k, txt20to30k, ShopFilterPrefs.PRICE_20_30K.equals(working.priceRange));
        styleFilterCard(chipPriceAll, txtPriceAll, ShopFilterPrefs.PRICE_ALL.equals(working.priceRange));

        styleFilterCard(chipDist1, txtDist1, Math.abs(working.maxDistanceKm - 1f) < 0.01f);
        styleFilterCard(chipDist3, txtDist3, Math.abs(working.maxDistanceKm - 3f) < 0.01f);
        styleFilterCard(chipDist5, txtDist5, Math.abs(working.maxDistanceKm - 5f) < 0.01f);

        styleFilterCard(chipRate40, txtRate40, Math.abs(working.minRating - 4.0f) < 0.01f);
        styleFilterCard(chipRate45, txtRate45, Math.abs(working.minRating - 4.5f) < 0.01f);
        styleFilterCard(chipRateAll, txtRateAll, working.minRating <= 0f);

        if (tvOpenBadge != null) {
            tvOpenBadge.setText(working.onlyOpen ? "✓ Đang bật" : "Tất cả");
            tvOpenBadge.setBackgroundResource(working.onlyOpen
                    ? R.drawable.bg_mint_soft_r12 : R.drawable.bg_segmented_unselected);
            tvOpenBadge.setTextColor(getColor(working.onlyOpen ? R.color.brand_800 : R.color.text_tertiary));
        }
        if (tvOpenSub != null) {
            tvOpenSub.setText(working.onlyOpen
                    ? "Chỉ hiện shop đang nhận đơn"
                    : "Hiển thị cả shop đang tạm ngưng nhận đơn");
        }

        if (tvSortValue != null) {
            if (ShopFilterPrefs.SORT_TOP_RATED.equals(working.sortMode)) {
                tvSortValue.setText("Đánh giá cao ›");
            } else if (ShopFilterPrefs.SORT_LOWEST_PRICE.equals(working.sortMode)) {
                tvSortValue.setText("Giá thấp nhất ›");
            } else {
                tvSortValue.setText("Gần nhất ›");
            }
        }

        int matched = ShopFilterPrefs.apply(allShops, working).size();
        if (tvResultCount != null) {
            tvResultCount.setText(matched + " shop");
        }
        if (btnApply != null) {
            btnApply.setText("Áp dụng · " + matched + " kết quả");
        }
    }

    private void styleFilterCard(View card, TextView label, boolean selected) {
        if (card != null) {
            card.setBackgroundResource(selected ? R.drawable.bg_teal_dark_r15 : R.drawable.bg_chip);
        }
        if (label != null) {
            label.setTextColor(getColor(selected ? R.color.surface_card : R.color.text_primary));
        }
    }
}
