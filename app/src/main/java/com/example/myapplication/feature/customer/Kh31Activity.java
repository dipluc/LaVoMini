package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopFilterPrefs;
import com.example.myapplication.core.session.SessionManager;
import android.content.SharedPreferences;
import android.location.Location;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * KH31 · Chọn nhiều dịch vụ.
 * Đồng bộ tiệm giặt được chọn, preset dịch vụ từ Trang chủ và bộ đếm số lượng trực tiếp.
 */
public class Kh31Activity extends AppCompatActivity {

    private static final int IRON_PRICE = 35000;
    private static final int BEDDING_PRICE = 60000;

    private Shop currentShop;
    private int washPricePerKg = 18000;
    private int washKg = 5;
    private int ironCount = 1;
    private int beddingCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_select_services);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        resolveShopAndPreset();
        View shopSelector = findViewById(R.id.giatSach24hChonNhieuDichVuCungMotShop);
        if (shopSelector != null) {
            shopSelector.setOnClickListener(v -> chooseShop());
            shopSelector.setClickable(true);
        }
        View btnChangeShop = findViewById(R.id.nutDoiTiem);
        if (btnChangeShop != null) {
            btnChangeShop.setOnClickListener(v -> chooseShop());
        }
        setupSteppers();
        updateSummaryUi();

        View btnCart = findViewById(R.id.xemGio2Loai125000d);
        if (btnCart != null) {
            btnCart.setOnClickListener(v -> {
                if (currentShop == null) {
                    Toast.makeText(this, "Vui lòng chọn tiệm giặt", Toast.LENGTH_SHORT).show();
                    chooseShop();
                    return;
                }
                if (washKg <= 0 && ironCount <= 0 && beddingCount <= 0) {
                    Toast.makeText(this, "Vui lòng chọn ít nhất 1 dịch vụ giặt", Toast.LENGTH_SHORT).show();
                    return;
                }
                persistDraft();
                Flow.openScreen(this, "KH34");
            });
        }
    }

    @Override protected void onResume() {
        super.onResume();
        ShopFilterPrefs.DraftOrder draft = ShopFilterPrefs.loadDraftOrder(this);
        washKg = draft.washKg;
        ironCount = draft.ironCount;
        beddingCount = draft.beddingCount;
        washPricePerKg = draft.washPricePerKg;
        bindShopCard(currentShop);
        updateSummaryUi();
    }

    private void resolveShopAndPreset() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        String preset = ShopFilterPrefs.getSelectedServicePreset(this);
        int selectedShopId = ShopFilterPrefs.getSelectedShopId(this);

        currentShop = db.getShopById(selectedShopId);
        List<Shop> allShops = db.getAllShops();
        if (currentShop == null && !allShops.isEmpty()) {
            currentShop = allShops.get(0);
            ShopFilterPrefs.setSelectedShopId(this, currentShop.id);
        }

        if (preset != null && !preset.isEmpty() && !allShops.isEmpty()) {
            if (currentShop == null || !ShopFilterPrefs.matchesService(currentShop, preset)) {
                for (Shop s : allShops) {
                    if ("OPEN".equalsIgnoreCase(s.status) && ShopFilterPrefs.matchesService(s, preset)) {
                        currentShop = s;
                        ShopFilterPrefs.setSelectedShopId(this, s.id);
                        break;
                    }
                }
            }
        }

        if (currentShop != null) {
            washPricePerKg = currentShop.pricePerKg > 0 ? currentShop.pricePerKg : 18000;
            bindShopCard(currentShop);
            TextView tvWashUnit = findViewById(R.id.n18000dKg);
            if (tvWashUnit != null) {
                tvWashUnit.setText(formatVnd(washPricePerKg) + "/kg");
            }
        }

        if (ShopFilterPrefs.SERVICE_WASH_DRY.equals(preset)) {
            washKg = 5;
            ironCount = 0;
            beddingCount = 0;
        } else if (ShopFilterPrefs.SERVICE_IRON.equals(preset)) {
            washKg = 0;
            ironCount = 2;
            beddingCount = 0;
        } else if (ShopFilterPrefs.SERVICE_BEDDING.equals(preset)) {
            washKg = 0;
            ironCount = 0;
            beddingCount = 1;
        } else {
            ShopFilterPrefs.DraftOrder savedDraft = ShopFilterPrefs.loadDraftOrder(this);
            washKg = savedDraft.washKg;
            ironCount = savedDraft.ironCount;
            beddingCount = savedDraft.beddingCount;
        }

        persistDraft();
    }

    private void chooseShop() {
        List<Shop> shops = new ArrayList<>(AppDatabaseHelper.getInstance(this).getAllShops());
        double[] origin = savedLocation();
        if (origin != null) {
            java.util.Collections.sort(shops, (a, b) -> {
                boolean aOpen = "OPEN".equalsIgnoreCase(a.status), bOpen = "OPEN".equalsIgnoreCase(b.status);
                if (aOpen != bOpen) return aOpen ? -1 : 1;
                return Double.compare(distanceKm(origin, a), distanceKm(origin, b));
            });
        }
        if (shops.isEmpty()) { Toast.makeText(this, "Chưa có tiệm giặt", Toast.LENGTH_SHORT).show(); return; }
        List<XanhModalSheet.OptionItem> options = new ArrayList<>();
        int selected = -1;
        for (int i = 0; i < shops.size(); i++) {
            Shop shop = shops.get(i);
            double distance = distanceKm(origin, shop);
            String detail = (shop.address == null ? "" : shop.address)
                    + (Double.isFinite(distance) ? String.format(new Locale("vi", "VN"), " · %.1f km đường chim bay", distance) : "")
                    + ("OPEN".equalsIgnoreCase(shop.status) ? " · Đang mở" : " · Đang đóng");
            options.add(new XanhModalSheet.OptionItem(R.drawable.ic_support_shop, shop.name, detail));
            if (currentShop != null && shop.id == currentShop.id) selected = i;
        }
        XanhModalSheet.showOptions(this, R.drawable.ic_support_shop, "Chọn tiệm tiếp nhận",
                origin == null ? "Hãy lưu vị trí lấy đồ để sắp xếp theo khoảng cách." : "Tiệm đang mở được xếp theo khoảng cách đường chim bay.", options, selected, index -> {
                    if (index < 0 || index >= shops.size()) return;
                    if (!"OPEN".equalsIgnoreCase(shops.get(index).status)) {
                        Toast.makeText(this, "Tiệm đang đóng cửa", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    currentShop = shops.get(index);
                    ShopFilterPrefs.setSelectedShopId(this, currentShop.id);
                    washPricePerKg = currentShop.pricePerKg > 0 ? currentShop.pricePerKg : 18000;
                    bindShopCard(currentShop);
                    TextView tvWashUnit = findViewById(R.id.n18000dKg);
                    if (tvWashUnit != null) {
                        tvWashUnit.setText(formatVnd(washPricePerKg) + "/kg");
                    }
                    persistDraft();
                    updateSummaryUi();
                });
    }

    private double[] savedLocation() {
        int user = SessionManager.ensureCustomerSession(this);
        SharedPreferences p = getSharedPreferences("giathub_addresses", MODE_PRIVATE);
        String slot = p.getString("default_key_" + user, "HOME").toLowerCase(Locale.ROOT);
        String lat = slot + "_lat_" + user, lon = slot + "_lon_" + user;
        if (!p.contains(lat) || !p.contains(lon)) return null;
        double a = p.getFloat(lat, 0f), b = p.getFloat(lon, 0f);
        return a >= -90 && a <= 90 && b >= -180 && b <= 180 && (a != 0 || b != 0) ? new double[]{a, b} : null;
    }

    private double distanceKm(double[] origin, Shop shop) {
        if (origin == null || !Double.isFinite(shop.latitude) || !Double.isFinite(shop.longitude)
                || Math.abs(shop.latitude) > 90 || Math.abs(shop.longitude) > 180
                || (shop.latitude == 0 && shop.longitude == 0)) return Double.POSITIVE_INFINITY;
        float[] result = new float[1];
        Location.distanceBetween(origin[0], origin[1], shop.latitude, shop.longitude, result);
        return result[0] / 1000.0;
    }

    private void bindShopCard(Shop shop) {
        TextView tvName = findViewById(R.id.tvTenTiemTiepNhan);
        TextView tvMeta = findViewById(R.id.tvThongTinTiemTiepNhan);
        TextView tvAddress = findViewById(R.id.tvDiaChiTiemTiepNhan);
        View dotStatus = findViewById(R.id.dotTrangThaiTiem);
        if (shop == null) {
            if (tvName != null) tvName.setText("Chưa có cửa hàng");
            if (tvMeta != null) tvMeta.setText("Hiện chưa có tiệm giặt nào hoạt động");
            if (tvAddress != null) tvAddress.setText("");
            return;
        }

        if (tvName != null) {
            tvName.setText(shop.name != null && !shop.name.trim().isEmpty() ? shop.name : "Tiệm giặt đối tác");
        }

        boolean isOpen = "OPEN".equalsIgnoreCase(shop.status);
        if (dotStatus != null) {
            dotStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    getColor(isOpen ? R.color.status_success : R.color.status_error)));
        }

        double distance = distanceKm(savedLocation(), shop);
        String ratingPart = String.format(new Locale("vi", "VN"), "★ %.1f", shop.rating > 0 ? shop.rating : 5.0);
        if (shop.reviewCount > 0) {
            ratingPart += " (" + shop.reviewCount + ")";
        }
        String middlePart = Double.isFinite(distance)
                ? String.format(new Locale("vi", "VN"), "%.1f km", distance)
                : (isOpen ? "Đang nhận đơn" : "Tạm đóng cửa");
        String pricePart = formatVnd(shop.pricePerKg > 0 ? shop.pricePerKg : 18000) + "/kg";

        if (tvMeta != null) {
            tvMeta.setText(ratingPart + " · " + middlePart + " · " + pricePart);
        }

        if (tvAddress != null) {
            String addr = (shop.address == null || shop.address.trim().isEmpty())
                    ? "Chưa cập nhật địa chỉ cửa hàng"
                    : shop.address.trim();
            tvAddress.setText(addr);
        }
    }

    private void setupSteppers() {
        View washMinus = findViewById(R.id.node);
        View washPlus = findViewById(R.id.node3);
        if (washMinus != null) {
            washMinus.setOnClickListener(v -> {
                if (washKg > 0) {
                    washKg--;
                    persistDraft();
                    updateSummaryUi();
                }
            });
        }
        if (washPlus != null) {
            washPlus.setOnClickListener(v -> {
                washKg++;
                persistDraft();
                updateSummaryUi();
            });
        }

        View ironMinus = findViewById(R.id.node5);
        View ironPlus = findViewById(R.id.node7);
        if (ironMinus != null) {
            ironMinus.setOnClickListener(v -> {
                if (ironCount > 0) {
                    ironCount--;
                    persistDraft();
                    updateSummaryUi();
                }
            });
        }
        if (ironPlus != null) {
            ironPlus.setOnClickListener(v -> {
                ironCount++;
                persistDraft();
                updateSummaryUi();
            });
        }

        View btnBedding = findViewById(R.id.themDichVu);
        if (btnBedding != null) {
            btnBedding.setOnClickListener(v -> {
                if (beddingCount == 0) {
                    beddingCount = 1;
                    persistDraft();
                    updateSummaryUi();
                } else {
                    showBeddingQtySheet();
                }
            });
        }
    }

    private void showBeddingQtySheet() {
        List<XanhModalSheet.OptionItem> items = new ArrayList<>();
        items.add(new XanhModalSheet.OptionItem(R.drawable.ic_service_bedding, "1 món · " + formatVnd(BEDDING_PRICE), "Chăn mền / bộ ga giường"));
        items.add(new XanhModalSheet.OptionItem(R.drawable.ic_service_bedding, "2 món · " + formatVnd(BEDDING_PRICE * 2), "Giặt xả chuyên sâu"));
        items.add(new XanhModalSheet.OptionItem(R.drawable.ic_service_bedding, "3 món · " + formatVnd(BEDDING_PRICE * 3), "Gói gia đình"));
        items.add(new XanhModalSheet.OptionItem(R.drawable.ic_close_dark, "Bỏ chọn dịch vụ này", "Đặt số lượng về 0"));

        int selected = Math.min(Math.max(beddingCount - 1, 0), 2);
        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_service_bedding,
                "Số lượng chăn, ga",
                "Chọn số lượng chăn, ga cần giặt hấp và sấy khô.",
                items,
                selected,
                which -> {
                    if (which == 0) beddingCount = 1;
                    else if (which == 1) beddingCount = 2;
                    else if (which == 2) beddingCount = 3;
                    else beddingCount = 0;
                    persistDraft();
                    updateSummaryUi();
                }
        );
    }

    private void updateSummaryUi() {
        TextView tvWashStatus = findViewById(R.id.daChon2);
        TextView tvWashQty = findViewById(R.id.n5Kg);
        if (tvWashQty != null) tvWashQty.setText(washKg + " kg");
        if (tvWashStatus != null) {
            tvWashStatus.setText(washKg > 0 ? "✓ Đã chọn" : "Chưa chọn");
            tvWashStatus.setTextColor(getColor(washKg > 0 ? R.color.brand_800 : R.color.text_tertiary));
        }

        TextView tvIronStatus = findViewById(R.id.daChon4);
        TextView tvIronQty = findViewById(R.id.n1Mon);
        if (tvIronQty != null) tvIronQty.setText(ironCount + " món");
        if (tvIronStatus != null) {
            tvIronStatus.setText(ironCount > 0 ? "✓ Đã chọn" : "Chưa chọn");
            tvIronStatus.setTextColor(getColor(ironCount > 0 ? R.color.brand_800 : R.color.text_tertiary));
        }

        TextView tvBeddingStatus = findViewById(R.id.chuaChon2);
        TextView tvBeddingBtn = findViewById(R.id.themDichVu);
        if (tvBeddingStatus != null) {
            tvBeddingStatus.setText(beddingCount > 0 ? ("✓ Đã chọn · " + beddingCount + " món") : "Chưa chọn");
            tvBeddingStatus.setTextColor(getColor(beddingCount > 0 ? R.color.brand_800 : R.color.text_tertiary));
        }
        if (tvBeddingBtn != null) {
            if (beddingCount > 0) {
                tvBeddingBtn.setText("✓ Đã thêm " + beddingCount + " món · Chỉnh số lượng");
                tvBeddingBtn.setBackgroundResource(R.drawable.bg_chip_selected);
                tvBeddingBtn.setTextColor(getColor(R.color.text_inverse));
            } else {
                tvBeddingBtn.setText("Thêm dịch vụ");
                tvBeddingBtn.setBackgroundResource(R.drawable.bg_chip);
                tvBeddingBtn.setTextColor(getColor(R.color.brand_800));
            }
        }

        int types = (washKg > 0 ? 1 : 0) + (ironCount > 0 ? 1 : 0) + (beddingCount > 0 ? 1 : 0);
        int subtotal = (washKg * washPricePerKg) + (ironCount * IRON_PRICE) + (beddingCount * BEDDING_PRICE);

        TextView tvCartBtn = findViewById(R.id.xemGio2Loai125000d);
        if (tvCartBtn != null) {
            tvCartBtn.setText(String.format(Locale.US, "Tiếp tục · %d loại · %s", types, formatVnd(subtotal)));
        }

        TextView noteText = findFirstTextView(findViewById(R.id.luuY));
        if (noteText != null) {
            noteText.setText("Tiền giặt đang chọn " + formatVnd(subtotal)
                    + ". Cân nặng là ước tính; tiệm sẽ cân và kiểm đếm chính xác trước khi giặt.");
        }
    }

    private TextView findFirstTextView(View root) {
        if (root instanceof TextView) return (TextView) root;
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                TextView found = findFirstTextView(vg.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void persistDraft() {
        ShopFilterPrefs.saveDraftOrder(this, washKg, ironCount, beddingCount, washPricePerKg);
    }

    private String formatVnd(int amount) {
        return String.format(Locale.US, "%,dđ", amount).replace(',', '.');
    }
}
