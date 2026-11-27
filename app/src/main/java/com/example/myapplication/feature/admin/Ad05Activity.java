package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.SupportTicket;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.AdminList;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AD05 · Quản lý toàn bộ đơn.
 * Danh sách đơn THẬT, lọc theo tab + tìm kiếm; chạm đơn để đổi trạng thái / xác minh thanh toán.
 */
public class Ad05Activity extends AppCompatActivity {

    private LinearLayout list;
    private EditText search;
    private int tab = 1; // 0 Đang chạy, 1 Cần xử lý, 2 Tất cả

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_all_orders);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        Flow.bindScreen(this, R.id.dieuPhoiDonCanXuLy, "AD07");
        Flow.bindScreen(this, R.id.xemLichSuThayDoi, "AD06");
        ((TextView) findViewById(R.id.dieuPhoiDonCanXuLy)).setText("Mở hộp thư hỗ trợ & khiếu nại");

        list = AdminList.replaceSamples(
                findViewById(R.id.gh23110049GiatSach24h), findViewById(R.id.gh23110046GiatSach24h),
                findViewById(R.id.gh23110042GiatSach24h), findViewById(R.id.gh21110030AnNhien));
        search = findViewById(R.id.oNhapTimDonToanHeThong);
        if (search != null) search.setHint("Mã đơn, tiệm, địa chỉ...");
        AdminList.onSearch(search, this::render);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.dangChay, R.id.canXuLy, R.id.tatCa},
                new int[]{R.id.dangChay2, R.id.canXuLy2, R.id.tatCa2},
                1,
                idx -> { tab = idx; render(); });
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list != null) render();
    }

    private void render() {
        if (list == null) return;
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        Set<String> disputed = new HashSet<>();
        for (SupportTicket t : db.getAllSupportTickets()) {
            if (!SupportTicket.STATUS_RESOLVED.equals(t.status) && t.orderCode != null) disputed.add(t.orderCode);
        }
        String q = search != null ? search.getText().toString() : "";
        List<Order> rows = new ArrayList<>();
        int needCount = 0;
        for (Order o : db.getAllOrders()) {
            boolean need = needsAction(o, disputed);
            if (need) needCount++;
            boolean inTab = tab == 2 || (tab == 0 && "RUNNING".equals(o.status)) || (tab == 1 && need);
            if (inTab && AdminList.matches(q, o.orderCode, o.shopName, o.pickupAddress, o.serviceType)) rows.add(o);
        }
        ((TextView) findViewById(R.id.canXuLy2)).setText(needCount > 0 ? "Cần xử lý (" + needCount + ")" : "Cần xử lý");

        list.removeAllViews();
        if (rows.isEmpty()) {
            list.addView(AdminList.empty(this, tab == 1 ? "Không có đơn nào cần xử lý" : "Không có đơn phù hợp"));
            return;
        }
        for (Order o : rows) {
            String[] badge = badgeOf(o, disputed);
            int[] tone = "danger".equals(badge[1]) ? AdminList.TONE_DANGER
                    : "warn".equals(badge[1]) ? AdminList.TONE_WARN
                    : "muted".equals(badge[1]) ? AdminList.TONE_MUTED : AdminList.TONE_OK;
            String sub = (o.serviceType != null ? o.serviceType : "") + " · " + AdminList.money(o.totalPrice)
                    + "\n" + (o.paymentMethod != null ? o.paymentMethod : "") + " · "
                    + ("PAID".equals(o.paymentStatus) ? "Đã thanh toán" : "Chưa thanh toán")
                    + (o.createdAt != null ? " · " + o.createdAt : "");
            list.addView(AdminList.card(this, badge[0], tone, o.orderCode + " · " + o.shopName, sub, v -> showActions(o)));
        }
    }

    private boolean isTransferUnpaid(Order o) {
        return "UNPAID".equals(o.paymentStatus) && o.paymentMethod != null && o.paymentMethod.startsWith("Chuyển khoản");
    }

    private boolean needsAction(Order o, Set<String> disputed) {
        return "PENDING".equals(o.status) || disputed.contains(o.orderCode)
                || (isTransferUnpaid(o) && !"CANCELLED".equals(o.status));
    }

    /** {nhãn, tông}. */
    private String[] badgeOf(Order o, Set<String> disputed) {
        if (disputed.contains(o.orderCode)) return new String[]{"Đang khiếu nại", "danger"};
        if ("PENDING".equals(o.status)) return new String[]{"Chờ tiệm xác nhận", "warn"};
        if (isTransferUnpaid(o) && !"CANCELLED".equals(o.status)) return new String[]{"Chờ xác minh chuyển khoản", "warn"};
        if ("CANCELLED".equals(o.status)) return new String[]{"Đã huỷ", "muted"};
        if ("COMPLETED".equals(o.status)) return new String[]{"Hoàn tất", "ok"};
        return new String[]{o.statusLabel != null ? o.statusLabel : "Đang chạy", "ok"};
    }

    private void showActions(Order o) {
        List<XanhModalSheet.OptionItem> items = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if ("PENDING".equals(o.status)) {
            items.add(new XanhModalSheet.OptionItem(R.drawable.ic_shield_check_teal, "Xác nhận tiệm nhận đơn", "Chuyển sang Đang xử lý"));
            actions.add(() -> setStatus(o, "RUNNING", "Tiệm đang xử lý"));
        }
        if ("PENDING".equals(o.status) || "RUNNING".equals(o.status)) {
            items.add(new XanhModalSheet.OptionItem(R.drawable.ic_shield_check_teal, "Đánh dấu hoàn tất", "Đã giao trả cho khách"));
            actions.add(() -> setStatus(o, "COMPLETED", "Đã hoàn thành"));
            items.add(new XanhModalSheet.OptionItem(R.drawable.ic_warning_triangle_amber, "Huỷ đơn", "Thông báo cho khách"));
            actions.add(() -> XanhModalSheet.showConfirm(this, R.drawable.ic_warning_triangle_amber, true,
                    "Huỷ đơn " + o.orderCode + "?", "Khách sẽ nhận thông báo đơn đã bị huỷ.",
                    "Huỷ đơn", () -> setStatus(o, "CANCELLED", "Đã huỷ"), "Không"));
        }
        if (isTransferUnpaid(o)) {
            items.add(new XanhModalSheet.OptionItem(R.drawable.ic_receipt_filled_blue, "Xác minh chuyển khoản", "Đối chiếu số tiền & nội dung CK"));
            actions.add(() -> { Ad13Activity.selectedOrderId = o.id; Flow.openScreen(this, "AD13"); });
        }
        items.add(new XanhModalSheet.OptionItem(R.drawable.ic_support_3d, "Mở hộp thư hỗ trợ", "Xem khiếu nại / sự cố liên quan"));
        actions.add(() -> Flow.openScreen(this, "AD07"));

        XanhModalSheet.showOptions(this, R.drawable.ic_receipt_filled_blue, o.orderCode,
                o.shopName + " · " + AdminList.money(o.totalPrice), items, -1, idx -> actions.get(idx).run());
    }

    private void setStatus(Order o, String status, String label) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        if (!db.updateOrderStatus(o.id, status, label)) {
            Toast.makeText(this, "Không cập nhật được đơn", Toast.LENGTH_SHORT).show();
            return;
        }
        db.notifyUser(o.userId, "Đơn " + o.orderCode + " · " + label, "Admin đã cập nhật trạng thái đơn của bạn.");
        db.addAdminLog("ORDER", "Đổi trạng thái " + o.orderCode, o.status + " → " + status);
        Toast.makeText(this, o.orderCode + " · " + label, Toast.LENGTH_SHORT).show();
        render();
    }
}
