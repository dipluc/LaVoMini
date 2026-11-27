package com.example.myapplication.feature.customer;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.CheckoutState;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShopFilterPrefs;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * KH34 · Lấy–trả (gộp địa chỉ + lịch).
 * Một màn duy nhất cho bước "Lấy–trả": chọn cách lấy/trả, địa chỉ, ngày và khung giờ.
 */
public class Kh34Activity extends AppCompatActivity {
    private static final long DAY = 86400000L;
    private int[] PICKUP_START = {8, 10, 14, 18};
    private int[] RETURN_START = {14, 18};
    private com.example.myapplication.core.session.OperatingConfig config;
    private static final int[] PICKUP_DAYS = {R.id.n2311, R.id.n2411, R.id.n2511};
    private static final int[] PICKUP_LABELS = {R.id.n23112, R.id.n24112, R.id.n25112};
    private static final int[] RETURN_DAYS = {R.id.n2611, R.id.n2711, R.id.n2811};
    private static final int[] RETURN_LABELS = {R.id.n26112, R.id.n27112, R.id.n28112};
    private static final int[] PICKUP_SLOTS = {R.id.n08001000, R.id.n10001200, R.id.n14001600, R.id.n18002000};
    private static final int[] PICKUP_STATUS = {R.id.daQua, R.id.dangChon, R.id.conNhanDon, R.id.daDay};
    private static final int[] RETURN_SLOTS = {R.id.n140016003, R.id.n180020003};
    private static final int[] RETURN_STATUS = {R.id.conNhanDon2, R.id.dangChon2};

    private CheckoutState state;
    private String homeAddress = "";
    private String workAddress = "";
    private String customLabel = "";
    private String customAddress = "";
    private String defaultAddress = "";
    private String pendingAddressTarget = "";
    private long firstPickupDay;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_pickup_return_address);
        Flow.bindCommon(this);
        findViewById(R.id.back).setOnClickListener(v -> Flow.navigateBack(this));

        loadConfig();
        state = CheckoutState.load(this);
        reloadSavedAddresses();

        // --- Địa chỉ lấy / trả ---
        findViewById(R.id.shipperDenLay2).setOnClickListener(v -> { state.pickupByShipper = true; update(); });
        findViewById(R.id.toiTuMang2).setOnClickListener(v -> { state.pickupByShipper = false; update(); });
        findViewById(R.id.giaoTraTanNoi2).setOnClickListener(v -> { state.deliveryByShipper = true; update(); });
        findViewById(R.id.toiTuLay2).setOnClickListener(v -> { state.deliveryByShipper = false; update(); });
        findViewById(R.id.doiDiaChiHoacNguoiGiaoDo).setOnClickListener(v -> chooseAddress(true));
        findViewById(R.id.doiDiaChiHoacNguoiNhan).setOnClickListener(v -> chooseAddress(false));

        // --- Lịch lấy / trả ---
        firstPickupDay = midnight(System.currentTimeMillis());
        if (state.pickupDay < firstPickupDay || state.pickupDay > firstPickupDay + 2 * DAY)
            state.pickupDay = firstPickupDay;
        if (state.pickupSlot < 0 || !validPickup(state.pickupDay, state.pickupSlot))
            state.pickupSlot = firstValidPickup(state.pickupDay);
        enforceReturnDay();
        for (int i = 0; i < PICKUP_DAYS.length; i++) {
            final int index = i;
            findViewById(PICKUP_DAYS[i]).setOnClickListener(v -> {
                state.pickupDay = firstPickupDay + index * DAY;
                state.pickupSlot = firstValidPickup(state.pickupDay);
                enforceReturnDay();
                update();
            });
        }
        for (int i = 0; i < RETURN_DAYS.length; i++) {
            final int index = i;
            findViewById(RETURN_DAYS[i]).setOnClickListener(v -> {
                state.returnDay = earliestReturnDay() + index * DAY;
                enforceReturnDay();
                update();
            });
        }
        for (int i = 0; i < PICKUP_SLOTS.length; i++) {
            final int index = i;
            findViewById(PICKUP_SLOTS[i]).setOnClickListener(v -> {
                if (!validPickup(state.pickupDay, index)) {
                    Toast.makeText(this, "Khung giờ này đã qua", Toast.LENGTH_SHORT).show();
                    return;
                }
                state.pickupSlot = index;
                enforceReturnDay();
                update();
            });
        }
        for (int i = 0; i < RETURN_SLOTS.length; i++) {
            final int index = i;
            findViewById(RETURN_SLOTS[i]).setOnClickListener(v -> {
                if (!validReturn(state.returnDay, index)) {
                    Toast.makeText(this, "Thời gian xử lý chưa đủ", Toast.LENGTH_SHORT).show();
                    return;
                }
                state.returnSlot = index;
                update();
            });
        }

        findViewById(R.id.tiepTucChonLich).setOnClickListener(v -> {
            if ((state.pickupByShipper && state.pickupAddress.trim().isEmpty())
                    || (state.deliveryByShipper && state.resolvedReturnAddress().trim().isEmpty())) {
                Toast.makeText(this, "Vui lòng thêm địa chỉ giao nhận", Toast.LENGTH_SHORT).show();
                Flow.openScreen(this, "KH06");
                return;
            }
            if (state.pickupSlot < 0 || state.returnSlot < 0
                    || !validPickup(state.pickupDay, state.pickupSlot)
                    || !validReturn(state.returnDay, state.returnSlot)) {
                Toast.makeText(this, "Vui lòng chọn giờ lấy và trả hợp lệ", Toast.LENGTH_SHORT).show();
                return;
            }
            String error = state.deliveryValidationError();
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                return;
            }
            state.save(this);
            Flow.openScreen(this, "KH36");
        });

        update();
    }

    @Override protected void onResume() {
        super.onResume();
        if (state != null) {
            loadConfig();
            state = CheckoutState.load(this);
            reloadSavedAddresses();
            enforceReturnDay();
            update();
        }
    }

    private void reloadSavedAddresses() {
        int userId = SessionManager.ensureCustomerSession(this);
        SharedPreferences p = getSharedPreferences("giathub_addresses", MODE_PRIVATE);
        User user = AppDatabaseHelper.getInstance(this).getUser(userId);
        String dbDefault = (user != null && user.defaultAddress != null) ? user.defaultAddress.trim() : "";

        homeAddress = p.getString("home_addr_" + userId, dbDefault).trim();
        boolean workDeleted = p.getBoolean("work_deleted_" + userId, false);
        workAddress = workDeleted ? "" : p.getString("work_addr_" + userId, "").trim();
        boolean customDeleted = p.getBoolean("custom_deleted_" + userId, true);
        String rawCustomAddr = p.getString("custom_addr_" + userId, "").trim();
        customAddress = customDeleted ? "" : rawCustomAddr;
        customLabel = p.getString("custom_label_" + userId, "Địa chỉ mới").trim();
        if (customLabel.isEmpty()) customLabel = "Địa chỉ mới";

        String defaultKey = p.getString("default_key_" + userId, "HOME");
        if ("WORK".equals(defaultKey) && !workAddress.isEmpty()) {
            defaultAddress = workAddress;
        } else if ("CUSTOM".equals(defaultKey) && !customAddress.isEmpty()) {
            defaultAddress = customAddress;
        } else if (!homeAddress.isEmpty()) {
            defaultAddress = homeAddress;
        } else if (!workAddress.isEmpty()) {
            defaultAddress = workAddress;
        } else {
            defaultAddress = customAddress;
        }

        String lastSavedAddr = p.getString("last_saved_addr_" + userId, "").trim();
        long lastSavedTs = p.getLong("last_saved_ts_" + userId, 0L);

        if (lastSavedTs > state.addressSyncTs) {
            String updatedAddr = !lastSavedAddr.isEmpty() ? lastSavedAddr : defaultAddress;
            if (!updatedAddr.isEmpty()) {
                if ("DELIVERY".equals(pendingAddressTarget)) {
                    state.returnToPickup = false;
                    state.deliveryAddress = updatedAddr;
                } else {
                    state.pickupAddress = updatedAddr;
                }
            }
            pendingAddressTarget = "";
        } else {
            if (state.pickupAddress == null || state.pickupAddress.trim().isEmpty()
                    || !isKnownSavedAddress(state.pickupAddress)) {
                state.pickupAddress = (!lastSavedAddr.isEmpty() && isKnownSavedAddress(lastSavedAddr))
                        ? lastSavedAddr : defaultAddress;
            }
            if (!state.returnToPickup && (state.deliveryAddress == null
                    || state.deliveryAddress.trim().isEmpty()
                    || !isKnownSavedAddress(state.deliveryAddress))) {
                state.deliveryAddress = state.pickupAddress;
            }
        }
        state.addressSyncTs = lastSavedTs;
    }

    private boolean isKnownSavedAddress(String address) {
        if (address == null || address.trim().isEmpty()) return false;
        String trimmed = address.trim();
        return trimmed.equals(homeAddress)
                || trimmed.equals(workAddress)
                || trimmed.equals(customAddress);
    }

    private void loadConfig() {
        config = com.example.myapplication.core.session.OperatingConfigStore.load(this);
        int[][] slots = config.parseSlots();
        for (int i = 0; i < 4; i++) PICKUP_START[i] = slots[i][0];
        RETURN_START[0] = slots[2][0]; RETURN_START[1] = slots[3][0];
        for (int i = 0; i < PICKUP_SLOTS.length; i++) slotTitle(findViewById(PICKUP_SLOTS[i]), config.slotLabel(i));
        for (int i = 0; i < RETURN_SLOTS.length; i++) slotTitle(findViewById(RETURN_SLOTS[i]), config.slotLabel(i + 2));
    }
    private void slotTitle(View view, String value) {
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            if (group.getChildCount() > 0 && group.getChildAt(0) instanceof TextView)
                ((TextView) group.getChildAt(0)).setText(value);
        }
    }
    private void chooseAddress(boolean pickup) {
        List<String> labels = new ArrayList<>();
        List<String> values = new ArrayList<>();
        if (!pickup) {
            labels.add("Trả cùng nơi lấy");
            values.add("__SAME__");
        }
        if (!homeAddress.isEmpty()) {
            labels.add("Nhà · " + homeAddress);
            values.add(homeAddress);
        }
        if (!workAddress.isEmpty()) {
            labels.add("Công ty · " + workAddress);
            values.add(workAddress);
        }
        if (!customAddress.isEmpty()) {
            labels.add(customLabel + " · " + customAddress);
            values.add(customAddress);
        }

        if ((pickup && values.isEmpty()) || (!pickup && values.size() == 1)) {
            pendingAddressTarget = pickup ? "PICKUP" : "DELIVERY";
            Toast.makeText(this, "Vui lòng ghim hoặc thêm địa chỉ", Toast.LENGTH_SHORT).show();
            Flow.openScreen(this, "KH07");
            return;
        }

        labels.add("+ Ghim / thêm địa chỉ mới");
        values.add("__ADD_NEW__");
        labels.add("Quản lý sổ địa chỉ");
        values.add("__MANAGE__");

        new AlertDialog.Builder(this).setTitle(pickup ? "Địa chỉ lấy đồ" : "Địa chỉ trả đồ")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    String selected = values.get(which);
                    if ("__ADD_NEW__".equals(selected)) {
                        pendingAddressTarget = pickup ? "PICKUP" : "DELIVERY";
                        Flow.openScreen(this, "KH07");
                        return;
                    }
                    if ("__MANAGE__".equals(selected)) {
                        pendingAddressTarget = pickup ? "PICKUP" : "DELIVERY";
                        Flow.openScreen(this, "KH06");
                        return;
                    }
                    if (pickup) {
                        state.pickupAddress = selected;
                    } else if ("__SAME__".equals(selected)) {
                        state.returnToPickup = true;
                    } else {
                        state.returnToPickup = false;
                        state.deliveryAddress = selected;
                    }
                    update();
                }).show();
    }

    // ----- Lịch: ràng buộc thời gian -----
    private long midnight(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
    private long earliestReturnDay() {
        ShopFilterPrefs.DraftOrder draft = ShopFilterPrefs.loadDraftOrder(this);
        return state.pickupDay + (draft.ironCount > 0 || draft.beddingCount > 0 ? 2 : 1) * DAY;
    }
    private void enforceReturnDay() {
        long earliest = earliestReturnDay();
        if (state.returnDay < earliest || state.returnDay > earliest + 2 * DAY)
            state.returnDay = earliest;
        if (!validReturn(state.returnDay, state.returnSlot)) {
            state.returnSlot = -1;
            for (int i = 0; i < RETURN_START.length; i++) {
                if (validReturn(state.returnDay, i)) { state.returnSlot = i; break; }
            }
            if (state.returnSlot < 0) { state.returnDay += DAY; state.returnSlot = 0; }
        }
    }
    private boolean validReturn(long day, int slot) {
        if (slot < 0 || slot >= RETURN_START.length || state.pickupSlot < 0) return false;
        ShopFilterPrefs.DraftOrder draft = ShopFilterPrefs.loadDraftOrder(this);
        long required = (draft.ironCount > 0 || draft.beddingCount > 0 ? 2 : 1) * DAY;
        return day + RETURN_START[slot] * 3600000L >= state.pickupDay + PICKUP_START[state.pickupSlot] * 3600000L + required;
    }
    private boolean validPickup(long day, int slot) {
        if (slot < 0 || slot >= PICKUP_START.length || day < firstPickupDay) return false;
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(day);
        c.set(Calendar.HOUR_OF_DAY, PICKUP_START[slot]);
        return c.getTimeInMillis() > System.currentTimeMillis() + 30 * 60000L;
    }
    private int firstValidPickup(long day) {
        for (int i = 0; i < PICKUP_START.length; i++) if (validPickup(day, i)) return i;
        return -1;
    }
    private String date(long day) { return new SimpleDateFormat("dd/MM", new Locale("vi", "VN")).format(new Date(day)); }
    private String fullDate(long day) { return new SimpleDateFormat("EEEE, dd/MM", new Locale("vi", "VN")).format(new Date(day)); }

    // ----- UI helpers -----
    private void update() {
        state.save(this);
        // Địa chỉ
        style(R.id.shipperDenLay2, state.pickupByShipper);
        style(R.id.toiTuMang2, !state.pickupByShipper);
        style(R.id.giaoTraTanNoi2, state.deliveryByShipper);
        style(R.id.toiTuLay2, !state.deliveryByShipper);
        text(R.id.nha12NguyenGiaTri2, label(state.pickupAddress));
        text(R.id.congTy123DienBienPhu2, label(state.resolvedReturnAddress()));
        text(R.id.layONhaTraTaiCongTy, "Chọn cách lấy và trả đồ");
        text(R.id.n02DiaChiTraKhacNoiLay, state.returnToPickup ? "02 · ĐỊA CHỈ TRẢ CÙNG NƠI LẤY" : "02 · ĐỊA CHỈ TRẢ");
        text(R.id.phiLay08Km2, "Phí lấy");
        text(R.id.phiTra40Km2, "Phí trả");
        text(R.id.n15000d, money(state.pickupFee()));
        text(R.id.n19000d, money(state.returnFee()));
        text(R.id.n34000d, money(state.deliveryFee()));
        text(R.id.cuLyDuKien08KmPhiLay15000d, state.pickupByShipper
                ? (Double.isNaN(state.distanceKm(state.pickupAddress)) ? "Chưa ghim vị trí · Phí tạm tính từ " : "Phí lấy dự kiến ") + money(state.pickupFee()) : "Tự mang đến tiệm · Miễn phí lấy");
        text(R.id.cuLyDuKien40KmPhiTra19000d, state.deliveryByShipper
                ? (Double.isNaN(state.distanceKm(state.resolvedReturnAddress())) ? "Chưa ghim vị trí · Phí tạm tính từ " : "Phí trả dự kiến ") + money(state.returnFee()) : "Tự lấy tại tiệm · Miễn phí trả");
        findViewById(R.id.luuY).setVisibility(state.returnToPickup ? View.GONE : View.VISIBLE);

        // Lịch
        if (state.pickupSlot < 0) {
            state.pickupDay = firstPickupDay + DAY;
            state.pickupSlot = firstValidPickup(state.pickupDay);
            enforceReturnDay();
        }
        text(R.id.layDoThuHai2311, "Lấy đồ · " + fullDate(state.pickupDay));
        text(R.id.traDoThuSau2711, "Trả đồ · " + fullDate(state.returnDay));
        ShopFilterPrefs.DraftOrder draft = ShopFilterPrefs.loadDraftOrder(this);
        text(R.id.gioCoGiatHap48GioXuLyTheoGioHoatDong0700,
                draft.ironCount > 0 || draft.beddingCount > 0 ? "Giặt hấp hoặc chăn ga cần ít nhất 48 giờ trước khi trả đồ."
                        : "Chọn giờ lấy và trả phù hợp. Lịch trả là dự kiến.");
        for (int i = 0; i < 3; i++) {
            long p = firstPickupDay + i * DAY;
            long r = earliestReturnDay() + i * DAY;
            text(PICKUP_LABELS[i], date(p));
            text(RETURN_LABELS[i], date(r));
            selected(PICKUP_DAYS[i], PICKUP_LABELS[i], state.pickupDay == p);
            selected(RETURN_DAYS[i], RETURN_LABELS[i], state.returnDay == r);
        }
        for (int i = 0; i < PICKUP_SLOTS.length; i++) {
            boolean valid = validPickup(state.pickupDay, i);
            boolean active = valid && state.pickupSlot == i;
            findViewById(PICKUP_SLOTS[i]).setBackgroundResource(active ? R.drawable.bg_mint_soft_r15 : R.drawable.bg_white_r15);
            findViewById(PICKUP_SLOTS[i]).setAlpha(valid ? 1f : 0.45f);
            text(PICKUP_STATUS[i], valid ? (active ? "Đang chọn" : "Còn nhận đơn") : "Đã qua");
        }
        for (int i = 0; i < RETURN_SLOTS.length; i++) {
            boolean valid = validReturn(state.returnDay, i);
            boolean active = valid && state.returnSlot == i;
            findViewById(RETURN_SLOTS[i]).setAlpha(valid ? 1f : 0.45f);
            findViewById(RETURN_SLOTS[i]).setBackgroundResource(active ? R.drawable.bg_mint_soft_r15 : R.drawable.bg_white_r15);
            text(RETURN_STATUS[i], !valid ? "Chưa đủ thời gian" : active ? "Đang chọn" : "Còn nhận đơn");
        }
        text(R.id.giaoVeCongTy2, state.deliveryByShipper
                ? "Giao về " + state.resolvedReturnAddress() : "Tôi tự lấy tại tiệm");
        state.save(this);
    }

    private String label(String address) {
        if (address == null || address.trim().isEmpty()) return "Chưa chọn địa chỉ";
        String trimmed = address.trim();
        String prefix = trimmed.equals(homeAddress) ? "Nhà"
                : trimmed.equals(workAddress) ? "Công ty"
                : trimmed.equals(customAddress) ? customLabel
                : "Địa chỉ";
        return prefix + " · " + trimmed;
    }
    private void text(int id, String value) { ((TextView) findViewById(id)).setText(value); }
    private String money(int value) { return String.format(Locale.US, "%,dđ", value).replace(',', '.'); }
    private void style(int id, boolean selected) {
        TextView view = findViewById(id);
        view.setBackgroundResource(selected ? R.drawable.bg_teal_dark_r15 : R.drawable.bg_segmented_unselected);
        view.setTextColor(getColor(selected ? R.color.surface_card : R.color.text_secondary));
    }
    private void selected(int id, int labelId, boolean active) {
        findViewById(id).setBackgroundResource(active ? R.drawable.bg_teal_dark_r15 : R.drawable.bg_white_r15);
        ((TextView) findViewById(labelId)).setTextColor(getColor(active ? R.color.surface_card : R.color.text_secondary));
    }
}
