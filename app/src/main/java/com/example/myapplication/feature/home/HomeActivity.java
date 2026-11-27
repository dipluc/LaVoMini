package com.example.myapplication.feature.home;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.NotificationItem;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShopFilterPrefs;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Màn hình Trang chủ Khách hàng · Lavo Mini.
 * Kết nối trực tiếp SQLite, bộ lọc shop, địa chỉ giao nhận, thông báo chưa đọc và đơn hàng đang chạy.
 */
public class HomeActivity extends AppCompatActivity {

    private static final String PREF_ADDRESSES = "giathub_addresses";
    private static final String DEFAULT_HOME_ADDR = "";
    private static final String DEFAULT_WORK_ADDR = "";

    /** Đang chuyển sang màn đăng nhập — bỏ qua mọi thao tác dựng giao diện. */
    private boolean redirectingToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Mở app khi CHƯA đăng nhập → vào thẳng màn đăng nhập (AUTH01).
        if (redirectToLoginIfSignedOut()) return;

        setContentView(R.layout.activity_customer_home);

        setupFilterChips();
        setupQuickActions();
        setupServices();
        setupNavigation();
        setupExtraHeaderActions();
        refreshDynamicHomeData();
    }

    /**
     * Nếu phiên hiện tại không ứng với người dùng nào trong SQLite thì mở màn đăng nhập
     * và đóng trang chủ. Trả về true khi đã chuyển hướng.
     */
    private boolean redirectToLoginIfSignedOut() {
        int userId = SessionManager.getUserId(this);
        User signedIn = userId > 0 ? AppDatabaseHelper.getInstance(this).getUser(userId) : null;
        if (signedIn != null) return false;
        redirectingToLogin = true;
        Flow.openScreen(this, "AUTH01");
        finish();
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (redirectingToLogin) return;
        refreshDynamicHomeData();
    }


    private void refreshDynamicHomeData() {
        int userId = SessionManager.ensureCustomerSession(this);
        refreshHeaderState(userId);
        refreshFilterChipVisuals();
        setupShopCards();
        refreshActiveOrder(userId);
    }

    private void refreshHeaderState(int userId) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);

        // 1. Badge thông báo chưa đọc trên icon chuông
        TextView bellBadge = findViewById(R.id.bellBadge);
        if (bellBadge != null) {
            int unread = 0;
            for (NotificationItem item : db.getNotificationsForUser(userId)) {
                if (!item.isRead) unread++;
            }
            if (unread > 0) {
                bellBadge.setVisibility(View.VISIBLE);
                bellBadge.setText(unread > 9 ? "9+" : String.valueOf(unread));
            } else {
                bellBadge.setVisibility(View.GONE);
            }
        }

        // 2. Địa chỉ lấy/trả đồ mặc định đồng bộ từ KH06 & SQLite
        String activeAddr = resolveActiveAddress(userId, db);
        TextView addressText = findViewById(R.id.addressText);
        if (addressText != null) {
            addressText.setText(activeAddr.trim().isEmpty() ? "Chọn địa chỉ lấy đồ" : "Lấy đồ tại: " + shortenAddress(activeAddr));
        }

        TextView brandLocation = findViewById(R.id.brandLocation);
        if (brandLocation != null) {
            brandLocation.setText(extractAreaLabel(activeAddr));
        }
    }

    private String resolveActiveAddress(int userId, AppDatabaseHelper db) {
        User user = db.getUser(userId);
        String dbAddr = (user != null && user.defaultAddress != null && !user.defaultAddress.trim().isEmpty())
                ? user.defaultAddress.trim() : DEFAULT_HOME_ADDR;

        SharedPreferences p = getSharedPreferences(PREF_ADDRESSES, MODE_PRIVATE);
        String workAddr = p.getString("work_addr_" + userId, DEFAULT_WORK_ADDR);
        String fallbackHome = dbAddr.equalsIgnoreCase(workAddr) ? DEFAULT_HOME_ADDR : dbAddr;
        String homeAddr = p.getString("home_addr_" + userId, fallbackHome);
        boolean workDeleted = p.getBoolean("work_deleted_" + userId, false);
        String customAddr = p.getString("custom_addr_" + userId, "");
        boolean customDeleted = p.getBoolean("custom_deleted_" + userId, true) || customAddr.trim().isEmpty();
        String defaultKey = p.getString("default_key_" + userId, "HOME");

        if ("WORK".equals(defaultKey) && !workDeleted) {
            return workAddr;
        }
        if ("CUSTOM".equals(defaultKey) && !customDeleted) {
            return customAddr;
        }
        return homeAddr;
    }

    private String shortenAddress(String full) {
        if (full == null || full.trim().isEmpty()) return "Chưa có địa chỉ";
        int comma = full.indexOf(',');
        return comma > 0 ? full.substring(0, comma).trim() : full.trim();
    }

    private String extractAreaLabel(String full) {
        if (full == null) return "TP. HỒ CHÍ MINH";
        String upper = full.toUpperCase(Locale.ROOT);
        if (upper.contains("BÌNH THẠNH")) return "BÌNH THẠNH · TP.HCM";
        if (upper.contains("QUẬN 1")) return "QUẬN 1 · TP.HCM";
        if (upper.contains("THỦ ĐỨC")) return "THỦ ĐỨC · TP.HCM";
        return "TP. HỒ CHÍ MINH";
    }

    private void showAddressPickerSheet() {
        int userId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = db.getUser(userId);
        String dbAddr = (user != null && user.defaultAddress != null && !user.defaultAddress.trim().isEmpty())
                ? user.defaultAddress.trim() : DEFAULT_HOME_ADDR;

        SharedPreferences p = getSharedPreferences(PREF_ADDRESSES, MODE_PRIVATE);
        String workAddr = p.getString("work_addr_" + userId, DEFAULT_WORK_ADDR);
        String fallbackHome = dbAddr.equalsIgnoreCase(workAddr) ? DEFAULT_HOME_ADDR : dbAddr;
        String homeAddr = p.getString("home_addr_" + userId, fallbackHome);
        boolean workDeleted = p.getBoolean("work_deleted_" + userId, false);
        String customLabel = p.getString("custom_label_" + userId, "Địa chỉ khác");
        String customAddr = p.getString("custom_addr_" + userId, "");
        boolean customDeleted = p.getBoolean("custom_deleted_" + userId, true) || customAddr.trim().isEmpty();
        String defaultKey = p.getString("default_key_" + userId, "HOME");

        List<XanhModalSheet.OptionItem> items = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        int selectedIdx = -1;

        if (!homeAddr.trim().isEmpty()) {
        if ("HOME".equals(defaultKey)) selectedIdx = items.size();
        items.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_address_home,
                "Nhà · " + shortenAddress(homeAddr),
                homeAddr));
        actions.add(() -> selectSavedAddress(userId, "HOME", homeAddr, homeAddr));
        }

        if (!workDeleted && !workAddr.trim().isEmpty()) {
            if ("WORK".equals(defaultKey)) selectedIdx = items.size();
            items.add(new XanhModalSheet.OptionItem(
                    R.drawable.ic_address_work,
                    "Công ty · " + shortenAddress(workAddr),
                    workAddr));
            actions.add(() -> selectSavedAddress(userId, "WORK", workAddr, homeAddr));
        }

        if (!customDeleted) {
            if ("CUSTOM".equals(defaultKey)) selectedIdx = items.size();
            items.add(new XanhModalSheet.OptionItem(
                    R.drawable.ic_account_address,
                    customLabel + " · " + shortenAddress(customAddr),
                    customAddr));
            actions.add(() -> selectSavedAddress(userId, "CUSTOM", customAddr, homeAddr));
        }

        items.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_account_address,
                "Chọn vị trí trên bản đồ Lavo Mini",
                "Ghim và lưu địa chỉ lấy, trả đồ"));
        actions.add(() -> Flow.openScreen(this, "KH07"));

        items.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_account_address,
                "Quản lý địa chỉ đã lưu",
                "Thêm, sửa hoặc xóa địa chỉ nhận trả đồ"));
        actions.add(() -> Flow.openScreen(this, "KH06"));

        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_account_address,
                "Điểm lấy & trả đồ",
                "Chọn địa chỉ mặc định để tìm shop gần nhất và đặt giao nhận.",
                items,
                selectedIdx,
                which -> {
                    if (which >= 0 && which < actions.size()) {
                        actions.get(which).run();
                    }
                }
        );
    }

    private void selectSavedAddress(int userId, String key, String address, String homeAddrToPreserve) {
        SharedPreferences p = getSharedPreferences(PREF_ADDRESSES, MODE_PRIVATE);
        SharedPreferences.Editor ed = p.edit().putString("default_key_" + userId, key);
        if (!p.contains("home_addr_" + userId) && homeAddrToPreserve != null) {
            ed.putString("home_addr_" + userId, homeAddrToPreserve);
        }
        ed.apply();
        AppDatabaseHelper.getInstance(this).updateUserDefaultAddress(userId, address);
        refreshHeaderState(userId);
        Toast.makeText(this, "Đã đổi điểm lấy đồ: " + shortenAddress(address), Toast.LENGTH_SHORT).show();
    }

    private void setupShopCards() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        List<Shop> allShops = db.getAllShops();
        ShopFilterPrefs.FilterState filter = ShopFilterPrefs.load(this);
        List<Shop> shops = ShopFilterPrefs.apply(allShops, filter);

        TextView tvSection = findViewById(R.id.shopsTitle);
        if (tvSection != null) {
            tvSection.setText(shops.isEmpty()
                    ? "Shop quanh đây"
                    : "Shop quanh đây (" + shops.size() + ")");
        }

        View cardOne = findViewById(R.id.shopCardOne);
        View cardTwo = findViewById(R.id.shopCardTwo);

        if (allShops.isEmpty()) {
            if (cardOne != null) {
                cardOne.setVisibility(View.VISIBLE);
                boolean signedIn = SessionManager.getUserId(this) > 0;
                String role = SessionManager.getRole(this);
                ((TextView) cardOne.findViewById(R.id.shopBadge)).setText("Trống");
                ((TextView) cardOne.findViewById(R.id.shopName)).setText("Chưa có cửa hàng nào");
                if (signedIn) {
                    if ("SHOP".equalsIgnoreCase(role)) {
                        ((TextView) cardOne.findViewById(R.id.shopRating)).setText("Chạm để hoàn tất / mở cửa hàng của bạn");
                        ((TextView) cardOne.findViewById(R.id.shopPrice)).setText("Mở cửa hàng");
                        cardOne.setOnClickListener(v -> Flow.openScreen(this, "SHOP02"));
                    } else {
                        ((TextView) cardOne.findViewById(R.id.shopRating)).setText("Chưa có tiệm đang hoạt động gần bạn");
                        ((TextView) cardOne.findViewById(R.id.shopPrice)).setText("Khám phá");
                        cardOne.setOnClickListener(v -> Flow.openScreen(this, "KH01"));
                    }
                } else {
                    ((TextView) cardOne.findViewById(R.id.shopRating)).setText("Đăng ký chủ tiệm để tạo cửa hàng");
                    ((TextView) cardOne.findViewById(R.id.shopPrice)).setText("Đăng nhập");
                    cardOne.setOnClickListener(v -> Flow.openScreen(this, "AUTH01"));
                }
                View unit = cardOne.findViewById(R.id.shopPriceUnit);
                if (unit != null) unit.setVisibility(View.GONE);
            }
            if (cardTwo != null) cardTwo.setVisibility(View.GONE);
        } else if (shops.isEmpty()) {
            if (cardOne != null) {
                cardOne.setVisibility(View.VISIBLE);
                ((TextView) cardOne.findViewById(R.id.shopBadge)).setText("Bộ lọc");
                ((TextView) cardOne.findViewById(R.id.shopName)).setText("Không có shop phù hợp");
                ((TextView) cardOne.findViewById(R.id.shopRating)).setText("Chạm để đặt lại bộ lọc");
                ((TextView) cardOne.findViewById(R.id.shopPrice)).setText("Xem tất cả");
                View unit = cardOne.findViewById(R.id.shopPriceUnit);
                if (unit != null) unit.setVisibility(View.GONE);
                cardOne.setOnClickListener(v -> {
                    ShopFilterPrefs.reset(this);
                    refreshDynamicHomeData();
                    Toast.makeText(this, "Đã đặt lại bộ lọc mặc định", Toast.LENGTH_SHORT).show();
                });
            }
            if (cardTwo != null) cardTwo.setVisibility(View.GONE);
        } else if (shops.size() == 1) {
            bindShopCard(R.id.shopCardOne, shops.get(0));
            if (cardTwo != null) cardTwo.setVisibility(View.GONE);
        } else {
            bindShopCard(R.id.shopCardOne, shops.get(0));
            bindShopCard(R.id.shopCardTwo, shops.get(1));
        }

        View seeAll = findViewById(R.id.shopsSeeAll);
        if (seeAll != null) {
            seeAll.setOnClickListener(v -> Flow.openScreen(this, "KH01"));
        }
    }

    private void setupQuickActions() {
        bindQuickAction(R.id.actionOrder,
                getString(R.string.home_action_order_title),
                getString(R.string.home_action_order_subtitle),
                R.drawable.ic_washing_machine_lg, R.drawable.bg_hero_mint,
                () -> {
                    ShopFilterPrefs.setSelectedServicePreset(this, "");
                    Flow.openScreen(this, "KH31");
                });

        bindQuickAction(R.id.actionFindShop,
                getString(R.string.home_action_find_title),
                getString(R.string.home_action_find_subtitle),
                R.drawable.img_shop_new_mint, R.drawable.bg_hero_sand,
                () -> Flow.openScreen(this, "KH01"));
    }

    private void setupServices() {
        bindService(R.id.serviceWashDry, getString(R.string.home_service_wash_dry),
                R.drawable.ic_service_wash_dry,
                () -> {
                    ShopFilterPrefs.setSelectedServicePreset(this, ShopFilterPrefs.SERVICE_WASH_DRY);
                    Flow.openScreen(this, "KH31");
                });
        bindService(R.id.serviceIron, getString(R.string.home_service_iron),
                R.drawable.ic_service_iron,
                () -> {
                    ShopFilterPrefs.setSelectedServicePreset(this, ShopFilterPrefs.SERVICE_IRON);
                    Flow.openScreen(this, "KH31");
                });
        bindService(R.id.serviceBedding, getString(R.string.home_service_bedding),
                R.drawable.ic_service_bedding,
                () -> {
                    ShopFilterPrefs.setSelectedServicePreset(this, ShopFilterPrefs.SERVICE_BEDDING);
                    Flow.openScreen(this, "KH31");
                });
        bindService(R.id.serviceDelivery, getString(R.string.home_service_delivery),
                R.drawable.ic_service_delivery,
                () -> Flow.openScreen(this, "XANH_MAP"));
    }

    private void refreshActiveOrder(int userId) {
        View activeOrder = findViewById(R.id.activeOrder);
        if (activeOrder == null) return;

        List<Order> running = AppDatabaseHelper.getInstance(this)
                .getOrdersByUserAndStatus(userId, "RUNNING");
        TextView tvTitle = activeOrder.findViewById(R.id.orderTitle);
        TextView tvSub = activeOrder.findViewById(R.id.orderSubtitle);

        if (!running.isEmpty()) {
            Order o = running.get(0);
            if (tvTitle != null) tvTitle.setText(o.statusLabel + " · " + o.shopName);
            if (tvSub != null) {
                String extra = running.size() > 1 ? (" · +" + (running.size() - 1) + " đơn khác") : "";
                tvSub.setText("Dự kiến nhận: " + o.estimatedDelivery + extra);
            }
            activeOrder.setOnClickListener(v -> Flow.openScreen(this, "KH22"));
        } else {
            if (tvTitle != null) tvTitle.setText("Chưa có đơn đang chạy");
            if (tvSub != null) tvSub.setText("Chạm để đặt giặt mới hoặc xem lịch sử đơn");
            activeOrder.setOnClickListener(v -> Flow.openScreen(this, "KH04"));
        }
    }

    private void setupNavigation() {
        Flow.bindBottomNav(this, "HOME");
    }

    private void setupExtraHeaderActions() {
        View brand = findViewById(R.id.brandName);
        if (brand != null) {
            brand.setOnClickListener(v -> showRoleSwitcherDialog());
        }

        View location = findViewById(R.id.brandLocation);
        if (location != null) {
            location.setOnClickListener(v -> showAddressPickerSheet());
        }

        View addressBar = findViewById(R.id.addressBar);
        if (addressBar != null) {
            addressBar.setOnClickListener(v -> showAddressPickerSheet());
        }

        View bellIcon = findViewById(R.id.bellIcon);
        if (bellIcon != null) {
            bellIcon.setOnClickListener(v -> Flow.openScreen(this, "KH11"));
        }
    }

    private void showRoleSwitcherDialog() {
        String[][] entries = {
                {"Lavo Mini - Bản đồ đặt giao xe điện (XanhMap)", "CUSTOMER", "XANH_MAP"},
                {"Lavo Mini - Theo dõi shipper đang giao (KH22)", "CUSTOMER", "KH22"},
                {"Khách hàng - Tìm shop (KH01)", "CUSTOMER", "KH01"},
                {"Khách hàng - Đặt giặt tạo đơn (KH31)", "CUSTOMER", "KH31"},
                {"Shipper - Trang chủ nhận chuyến (SP03)", "SHIPPER", "SP03"},
                {"Shipper - Đăng ký đối tác (SP01)", "SHIPPER", "SP01"},
                {"Shipper - Bàn giao đồ tại shop (SP13)", "SHIPPER", "SP13"},
                {"Chủ tiệm - Tổng quan cửa hàng (SHOP02)", "SHOP", "SHOP02"},
                {"Chủ tiệm - Đăng ký cửa hàng (SHOP01)", "SHOP", "SHOP01"},
                {"Chủ tiệm - Hàng đợi xử lý (NV01)", "SHOP", "NV01"},
                {"Quản trị - Bảng điều khiển Admin (AD01)", "ADMIN", "AD01"},
                {"Tài khoản - Đăng nhập / Đăng ký (AUTH01)", "AUTH", "AUTH01"},
                {"Hệ sinh thái - Mạng lưới sống xanh (ECO01)", "ECO", "ECO01"}
        };
        int[] icons = {
                R.drawable.ic_account_address,
                R.drawable.ic_support_shipper,
                R.drawable.ic_support_shop,
                R.drawable.ic_service_wash_dry,
                R.drawable.ic_support_shipper,
                R.drawable.ic_support_shipper,
                R.drawable.ic_support_shipper,
                R.drawable.ic_support_shop,
                R.drawable.ic_support_shop,
                R.drawable.ic_people_three_outline,
                R.drawable.ic_shield_check_outline_gray,
                R.drawable.ic_person_heart_outline,
                R.drawable.ic_people_three_outline
        };
        List<XanhModalSheet.OptionItem> items = new ArrayList<>();
        for (int i = 0; i < entries.length; i++) {
            items.add(new XanhModalSheet.OptionItem(
                    icons[i],
                    entries[i][0],
                    "Mở không gian " + entries[i][1] + " · " + entries[i][2]
            ));
        }

        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_people_three_outline,
                "Chuyển vai trò trải nghiệm",
                "Chọn nhanh luồng màn hình để kiểm thử theo từng vai trò Lavo Mini.",
                items,
                -1,
                which -> Flow.openRoleScreen(this, entries[which][1], entries[which][2])
        );
    }

    private void setupFilterChips() {
        TextView chipOpen = findViewById(R.id.chipOpen);
        TextView chipNearby = findViewById(R.id.chipNearby);
        TextView chipFilter = findViewById(R.id.chipFilter);

        if (chipOpen == null || chipNearby == null || chipFilter == null) return;

        chipOpen.setOnClickListener(v -> {
            ShopFilterPrefs.setSortAndOpen(this, true, ShopFilterPrefs.SORT_TOP_RATED);
            refreshFilterChipVisuals();
            setupShopCards();
        });

        chipNearby.setOnClickListener(v -> {
            ShopFilterPrefs.FilterState cur = ShopFilterPrefs.load(this);
            ShopFilterPrefs.setSortAndOpen(this, cur.onlyOpen, ShopFilterPrefs.SORT_NEAREST);
            refreshFilterChipVisuals();
            setupShopCards();
        });

        chipFilter.setOnClickListener(v -> Flow.openScreen(this, "KH02"));
    }

    private void refreshFilterChipVisuals() {
        TextView chipOpen = findViewById(R.id.chipOpen);
        TextView chipNearby = findViewById(R.id.chipNearby);
        TextView chipFilter = findViewById(R.id.chipFilter);
        if (chipOpen == null || chipNearby == null || chipFilter == null) return;

        ShopFilterPrefs.FilterState filter = ShopFilterPrefs.load(this);
        boolean nearbySelected = ShopFilterPrefs.SORT_NEAREST.equals(filter.sortMode);
        boolean openSelected = !nearbySelected && filter.onlyOpen;

        styleChip(chipOpen, openSelected);
        styleChip(chipNearby, nearbySelected);

        int rules = filter.activeRuleCount();
        chipFilter.setText(rules > 0 ? ("Bộ lọc (" + rules + ")") : "Bộ lọc");
        styleChip(chipFilter, filter.hasCustomFilter());
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        chip.setTextColor(getColor(selected ? R.color.text_inverse : R.color.text_primary));
    }

    private void bindShopCard(int includeId, Shop shop) {
        View card = findViewById(includeId);
        if (card == null) return;
        card.setVisibility(View.VISIBLE);

        TextView badge = card.findViewById(R.id.shopBadge);
        if (badge != null) {
            boolean open = "OPEN".equalsIgnoreCase(shop.status);
            badge.setText(open ? "Nhận đơn" : "Tạm đóng");
            badge.setTextColor(getColor(open ? R.color.brand_800 : R.color.text_tertiary));
        }

        ((TextView) card.findViewById(R.id.shopName)).setText(shop.name);
        ((TextView) card.findViewById(R.id.shopRating)).setText(
                String.format(Locale.US, "★ %.1f (%d) · %.1f km", shop.rating, shop.reviewCount, shop.distanceKm));
        ((TextView) card.findViewById(R.id.shopPrice)).setText(
                String.format(Locale.US, "%,dđ", shop.pricePerKg));
        View unit = card.findViewById(R.id.shopPriceUnit);
        if (unit != null) unit.setVisibility(View.VISIBLE);

        card.setOnClickListener(v -> {
            ShopFilterPrefs.setSelectedShopId(this, shop.id);
            Flow.openScreen(this, "KH38");
        });
    }

    private void bindQuickAction(int includeId, String title, String subtitle,
                                 int illustrationRes, int backgroundRes, Runnable onClick) {
        View action = findViewById(includeId);
        if (action == null) return;
        ((TextView) action.findViewById(R.id.actionTitle)).setText(title);
        ((TextView) action.findViewById(R.id.actionSubtitle)).setText(subtitle);
        ImageView illustration = action.findViewById(R.id.actionIllustration);
        illustration.setImageResource(illustrationRes);
        action.setBackgroundResource(backgroundRes);
        action.setOnClickListener(v -> onClick.run());
    }

    private void bindService(int includeId, String label, int iconRes, Runnable onClick) {
        View tile = findViewById(includeId);
        if (tile == null) return;
        ((TextView) tile.findViewById(R.id.serviceLabel)).setText(label);
        ((ImageView) tile.findViewById(R.id.serviceIcon)).setImageResource(iconRes);
        tile.setOnClickListener(v -> onClick.run());
    }
}
