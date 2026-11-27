package com.example.myapplication.feature.shop;

import android.content.ContentValues;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.NestedScrollView;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.OrderFlow;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.AdminList;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * SHOP03 · Quản lý đơn của tiệm — theo đúng luồng OrderFlow.
 * Đơn chia theo giai đoạn; mỗi thẻ có tiến trình 9 bước và một hành động tiếp theo rõ ràng
 * (hoặc ghi rõ đang chờ shipper).
 */
public class Shop03Activity extends AppCompatActivity {

    /** Tab mở sẵn khi vào màn (đặt từ SHOP02). */
    public static int initialTab = 0;

    private static final String[] TAB_NAMES = {"Mới", "Lấy đồ", "Tại tiệm", "Giao trả", "Đã xong"};
    private static final String[][] TAB_STAGES = {
            {OrderFlow.NEW},
            {OrderFlow.ACCEPTED, OrderFlow.PICKING_UP, OrderFlow.PICKED_UP},
            {OrderFlow.AT_SHOP, OrderFlow.WASHING, OrderFlow.READY},
            {OrderFlow.DELIVERING},
            {OrderFlow.DONE, OrderFlow.REJECTED, OrderFlow.CANCELLED},
    };

    private AppDatabaseHelper db;
    private Shop shop;
    private LinearLayout list;
    private LinearLayout tabs;
    private int tab;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_shop_order_management);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;
        Flow.bindCommon(this);
        SupportDispatcher.attachTopBarSupport(this, "SHOP", "Hỗ trợ đơn hàng");
        findViewById(R.id.back).setOnClickListener(v -> Flow.navigateBack(this));
        View a = findViewById(R.id.moDonMoiCanXacNhan);
        if (a != null) a.setVisibility(View.GONE);
        View b = findViewById(R.id.locThemDaXongTreHenDaHuy);
        if (b != null) b.setVisibility(View.GONE);

        db = AppDatabaseHelper.getInstance(this);
        shop = db.getShopOfOwner(SessionManager.getUserId(this));
        tab = initialTab;
        initialTab = 0;

        NestedScrollView scroll = findViewById(R.id.contentScroll);
        scroll.removeAllViews();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(24));
        scroll.addView(root);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        tabs = new LinearLayout(this);
        hs.addView(tabs);
        root.addView(hs);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) render();
    }


    private List<Order> ordersOfShop() {
        List<Order> out = new ArrayList<>();
        for (Order o : db.getAllOrders()) {
            if (shop == null || o.shopId == shop.id) out.add(o);
        }
        return out;
    }

    private int tabOf(Order o) {
        for (int t = 0; t < TAB_STAGES.length; t++) {
            if (Arrays.asList(TAB_STAGES[t]).contains(o.stage)) return t;
        }
        return 1;
    }

    private void render() {
        List<Order> all = ordersOfShop();
        int[] counts = new int[TAB_NAMES.length];
        for (Order o : all) counts[tabOf(o)]++;

        tabs.removeAllViews();
        for (int t = 0; t < TAB_NAMES.length; t++) {
            final int idx = t;
            TextView chip = new TextView(this);
            chip.setText(counts[t] > 0 && t < 4 ? TAB_NAMES[t] + " · " + counts[t] : TAB_NAMES[t]);
            chip.setTextSize(13);
            chip.setTypeface(font(t == tab ? R.font.inter_semibold : R.font.inter_medium));
            chip.setTextColor(getColor(t == tab ? R.color.surface_card : R.color.text_secondary));
            chip.setBackgroundResource(t == tab ? R.drawable.bg_teal_dark_r15 : R.drawable.bg_segmented_unselected);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), dp(9), dp(14), dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (t > 0) lp.leftMargin = dp(8);
            chip.setOnClickListener(v -> { tab = idx; render(); });
            tabs.addView(chip, lp);
        }

        list.removeAllViews();
        if (shop == null && !"ADMIN".equals(SessionManager.getRole(this))) {
            list.addView(AdminList.empty(this, "Không xác định được cửa hàng của tài khoản này."));
            return;
        }
        List<Order> rows = new ArrayList<>();
        for (Order o : all) if (tabOf(o) == tab) rows.add(o);
        // Mới & đang làm: cũ nhất lên trước (làm trước); đã xong: mới nhất trước.
        if (tab == 4) Collections.reverse(rows); else rows.sort((x, y) -> Integer.compare(x.id, y.id));
        if (rows.isEmpty()) {
            list.addView(AdminList.empty(this, new String[]{
                    "Không có đơn mới cần xác nhận", "Không có đơn đang chờ lấy đồ",
                    "Không có đơn đang ở tiệm", "Không có đơn đang giao trả", "Chưa có đơn hoàn tất"}[tab]));
            return;
        }
        for (Order o : rows) list.addView(card(o));
    }

    private View card(Order o) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_white_r15);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        card.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView code = tv(o.orderCode, 15, R.font.inter_semibold, R.color.text_primary);
        head.addView(code, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(tv(o.createdAt == null ? "" : o.createdAt, 12, R.font.inter_medium, R.color.text_tertiary));
        card.addView(head);

        TextView info = tv((o.serviceType == null ? "" : o.serviceType) + " · " + AdminList.money(o.totalPrice)
                + "\n" + (o.paymentMethod == null ? "" : o.paymentMethod.split("·")[0].trim())
                + ("PAID".equals(o.paymentStatus) ? " · đã thanh toán" : " · chưa thanh toán"), 12.5f, R.font.inter_medium, R.color.text_tertiary);
        info.setPadding(0, dp(6), 0, 0);
        card.addView(info);

        card.addView(progress(o.stage));

        TextView step = tv(stepCaption(o.stage), 13, R.font.inter_semibold,
                OrderFlow.REJECTED.equals(o.stage) || OrderFlow.CANCELLED.equals(o.stage) ? R.color.text_tertiary : R.color.brand_800);
        step.setPadding(0, dp(8), 0, 0);
        card.addView(step);

        int si = OrderFlow.index(o.stage);
        boolean shipperPhase = si >= OrderFlow.index(OrderFlow.ACCEPTED) && si <= OrderFlow.index(OrderFlow.DONE);
        AppDatabaseHelper.ShipperCandidate sc = shipperPhase ? db.assignedShipperInfo(o) : null;
        if (shipperPhase) card.addView(shipperRow(o, sc));

        String action = OrderFlow.shopActionLabel(o.stage);
        String waiting = OrderFlow.waitingText(o.stage);
        if (sc != null && OrderFlow.ACCEPTED.equals(o.stage)) waiting = "Đã gửi chuyến · chờ " + sc.shipper.name + " nhận";
        if (sc != null && OrderFlow.PICKING_UP.equals(o.stage)) waiting = sc.shipper.name + " đang đến lấy đồ của khách";
        if (sc != null && OrderFlow.DELIVERING.equals(o.stage)) waiting = sc.shipper.name + " đang giao trả cho khách";
        if (action != null) {
            card.addView(button(action, true, v -> doNext(o)));
            if (OrderFlow.NEW.equals(o.stage)) card.addView(button("Từ chối đơn", false, v -> reject(o)));
            if (OrderFlow.READY.equals(o.stage)) card.addView(button("Khách tự lấy tại tiệm · hoàn tất", false, v -> customerPickup(o)));
        } else if (waiting != null) {
            TextView w = tv("⏳  " + waiting, 12.5f, R.font.inter_medium, R.color.text_secondary);
            w.setBackgroundResource(R.drawable.bg_segmented_unselected);
            w.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-1, -2);
            wl.topMargin = dp(10);
            card.addView(w, wl);
        }
        return card;
    }

    private String stepCaption(String stage) {
        int i = OrderFlow.index(stage);
        if (i < 0) return OrderFlow.label(stage);
        return "Bước " + (i + 1) + "/" + OrderFlow.STEPS.length + " · " + OrderFlow.label(stage);
    }

    /** Thanh 9 đoạn: đã qua = đậm, hiện tại = mint, chưa tới = xám. */
    private View progress(String stage) {
        LinearLayout bar = new LinearLayout(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(6));
        blp.topMargin = dp(12);
        bar.setLayoutParams(blp);
        int cur = OrderFlow.index(stage);
        boolean closedBad = OrderFlow.REJECTED.equals(stage) || OrderFlow.CANCELLED.equals(stage);
        for (int i = 0; i < OrderFlow.STEPS.length; i++) {
            View seg = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(3));
            int color = closedBad ? 0xFFE0E4E3 : i < cur || OrderFlow.DONE.equals(stage) ? 0xFF075058 : i == cur ? 0xFF3CC5C0 : 0xFFE0E4E3;
            g.setColor(color);
            seg.setBackground(g);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, -1, 1);
            if (i > 0) sl.leftMargin = dp(3);
            bar.addView(seg, sl);
        }
        return bar;
    }

    private void doNext(Order o) {
        String to = OrderFlow.next(o.stage);
        if (to == null) return;
        if (OrderFlow.WASHING.equals(to)) {
            // Kiểm đếm & chốt cân thực tế trước khi giặt.
            XanhModalSheet.showForm(this, R.drawable.ic_support_shop, "Kiểm đếm & chốt cân · " + o.orderCode,
                    "Nhập khối lượng thực tế. Khách được báo ngay khi bắt đầu giặt.",
                    Collections.singletonList(new XanhModalSheet.FormField("Khối lượng thực tế (kg)", "VD: 5.2",
                            String.format(Locale.US, "%.1f", o.weightKg), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, 1)),
                    "Chốt cân & bắt đầu giặt",
                    (values, inputs) -> {
                        double kg;
                        try { kg = Double.parseDouble(values.get(0).replace(',', '.')); } catch (Exception e) { kg = -1; }
                        if (kg <= 0 || kg > 100) { inputs.get(0).setError("Khối lượng không hợp lệ"); return false; }
                        ContentValues cv = new ContentValues();
                        cv.put("weight_kg", kg);
                        db.getWritableDatabase().update("orders", cv, "id = ?", new String[]{String.valueOf(o.id)});
                        db.notifyLocalMutation();
                        move(o, to);
                        return true;
                    }, null, null);
            return;
        }
        move(o, to);
    }

    private void reject(Order o) {
        XanhModalSheet.showConfirm(this, R.drawable.ic_warning_triangle_amber, true,
                "Từ chối đơn " + o.orderCode + "?", "Khách sẽ được báo để đặt tiệm khác.",
                "Từ chối", () -> move(o, OrderFlow.REJECTED), "Quay lại");
    }

    private void customerPickup(Order o) {
        XanhModalSheet.showConfirm(this, R.drawable.ic_support_shop, false,
                "Khách đã nhận đồ tại tiệm?", o.orderCode + " sẽ chuyển sang Hoàn tất.",
                "Xác nhận", () -> move(o, OrderFlow.DONE), "Huỷ");
    }

    private void move(Order o, String to) {
        AppDatabaseHelper.AdvanceResult r = db.advanceOrder(o.id, to, "SHOP");
        Toast.makeText(this, r.ok ? o.orderCode + " · " + OrderFlow.shortLabel(to) : r.message, Toast.LENGTH_SHORT).show();
        render();
    }

    private TextView button(String text, boolean primary, View.OnClickListener l) {
        TextView b = tv(text, 14, R.font.inter_semibold, primary ? R.color.brand_800 : R.color.text_secondary);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundResource(primary ? R.drawable.bg_cyan_primary_r13 : R.drawable.bg_segmented_unselected);
        b.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    private TextView tv(String text, float size, int font, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTypeface(font(font));
        t.setTextColor(getColor(color));
        return t;
    }

    private Typeface font(int res) {
        try { return ResourcesCompat.getFont(this, res); } catch (Exception e) { return Typeface.DEFAULT; }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** Khối thông tin shipper được điều phối cho đơn. */
    private View shipperRow(Order o, AppDatabaseHelper.ShipperCandidate sc) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_mint_soft_r14);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        box.setLayoutParams(lp);
        boolean canChange = OrderFlow.ACCEPTED.equals(o.stage);
        if (sc == null) {
            box.addView(tv("🛵  Chưa có shipper trực tuyến", 13.5f, R.font.inter_semibold, R.color.brand_800));
            TextView hint = tv("Đã mời tất cả shipper — ai bật Trực tuyến sẽ nhận được chuyến.", 12f, R.font.inter_medium, R.color.text_tertiary);
            hint.setPadding(0, dp(4), 0, 0);
            box.addView(hint);
            if (canChange) box.addView(button("Tìm lại shipper trực tuyến", true, v -> redispatch(o, null)));
            return box;
        }
        String phone = sc.shipper.phone == null || sc.shipper.phone.isEmpty() ? "" : " · " + sc.shipper.phone;
        box.addView(tv("🛵  " + sc.shipper.name + phone, 13.5f, R.font.inter_semibold, R.color.brand_800));
        StringBuilder meta = new StringBuilder();
        meta.append(sc.online ? "● Đang trực tuyến" : "○ Ngoại tuyến");
        if (sc.km >= 0) {
            meta.append(" · cách tiệm ").append(String.format(Locale.US, "%.1f", sc.km).replace('.', ',')).append(" km");
        } else {
            meta.append(" · chưa có vị trí GPS");
        }
        if (sc.activeTrips > 0) meta.append(" · ").append(sc.activeTrips).append(" chuyến đang chạy");
        TextView m = tv(meta.toString(), 12f, R.font.inter_medium, sc.online ? R.color.brand_800 : R.color.text_tertiary);
        m.setPadding(0, dp(4), 0, 0);
        box.addView(m);
        if (canChange) {
            TextView change = tv("Đổi shipper khác ›", 12.5f, R.font.inter_semibold, R.color.brand_800);
            change.setPadding(0, dp(8), 0, 0);
            change.setOnClickListener(v -> redispatch(o, sc.shipper.name));
            box.addView(change);
        }
        return box;
    }

    private void redispatch(Order o, String excludeName) {
        AppDatabaseHelper.Dispatch d = db.dispatchShipper(o.id, excludeName);
        if (d == null) {
            Toast.makeText(this, "Chưa có shipper nào khác đang trực tuyến · đã gửi lời mời", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Đã gửi chuyến cho " + d.shipper.name,
                    Toast.LENGTH_SHORT).show();
        }
        render();
    }
}
