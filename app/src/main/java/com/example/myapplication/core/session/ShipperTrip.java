package com.example.myapplication.core.session;

import android.app.Activity;
import android.view.View;
import android.widget.Toast;

import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;

/**
 * Điều phối chuyến của shipper trên DỮ LIỆU THẬT trong SQLite.
 *
 * <p>Mỗi bước trong luồng shipper (lấy đồ → bàn giao shop → nhận đồ sạch → giao)
 * gọi {@link #advance} để đổi trạng thái đơn đang giao của chính shipper này,
 * nên vòng đời đơn thực sự chạy chứ không còn là bấm-xem.
 */
public final class ShipperTrip {

    private ShipperTrip() {
    }

    /** Tên shipper đang đăng nhập (dùng để khớp đơn được gán). */
    public static String currentShipperName(Activity activity) {
        User u = AppDatabaseHelper.getInstance(activity).getUser(SessionManager.getUserId(activity));
        return u != null ? u.name : null;
    }

    /** Đơn RUNNING đang được gán cho shipper hiện tại (null nếu không có). Khớp theo id. */
    public static Order active(Activity activity) {
        return AppDatabaseHelper.getInstance(activity)
                .getActiveTripForShipper(SessionManager.getUserId(activity));
    }

    /** Đẩy đơn đang giao sang trạng thái mới. Trả về true nếu cập nhật được. */
    public static boolean advance(Activity activity, String status, String label) {
        Order o = active(activity);
        if (o == null) return false;
        return AppDatabaseHelper.getInstance(activity).updateOrderStatus(o.id, status, label);
    }

    /**
     * Gắn nút xác nhận một bước trong luồng: cập nhật trạng thái đơn thật, báo
     * nhẹ, rồi điều hướng tiếp theo đúng bảng ROUTES (giữ nguyên luồng cũ).
     */
    public static void bindConfirm(Activity activity, int actionId, String status, String label) {
        Flow.bindCommon(activity);
        View v = activity.findViewById(actionId);
        if (v == null) return;
        String next = Flow.nextScreen(Flow.screenKeyOf(activity));
        v.setOnClickListener(x -> {
            boolean ok = advance(activity, status, label);
            if (ok) {
                Toast.makeText(activity, label, Toast.LENGTH_SHORT).show();
            }
            if (next != null) {
                Flow.openScreen(activity, next);
            }
        });
    }

    /** Số liệu tổng hợp của shipper hiện tại. */
    public static AppDatabaseHelper.ShipperStats stats(Activity activity) {
        return AppDatabaseHelper.getInstance(activity).getShipperStats(SessionManager.getUserId(activity));
    }

    /** Định dạng tiền VND: 97000 -> "97.000". */
    public static String money(int amount) {
        return String.format(java.util.Locale.US, "%,d", amount).replace(',', '.');
    }

    /**
     * Gắn nút cho MỘT bước của shipper trong OrderFlow. Lấy đúng chuyến của shipper đang
     * đăng nhập; với bước nhận chuyến, nhận cả đơn chưa có ai nhận và gán cho mình.
     */
    public static void bindStep(Activity activity, int actionId, String stage) {
        Flow.bindCommon(activity);
        View v = activity.findViewById(actionId);
        if (v == null) return;
        String next = Flow.nextScreen(Flow.screenKeyOf(activity));
        v.setOnClickListener(x -> {
            AppDatabaseHelper db = AppDatabaseHelper.getInstance(activity);
            int meId = SessionManager.getUserId(activity);
            Order o = db.findOrderForStep(stage, 0, meId);
            if (o == null && com.example.myapplication.core.database.OrderFlow.PICKING_UP.equals(stage)) {
                o = db.findOrderForStep(stage, 0, 0);
                if (o != null && meId > 0) {
                    User u = db.getUser(meId);
                    db.assignShipper(o.id, meId, u != null ? u.name : "", u != null ? u.phone : "");
                }
            }
            if (o == null) {
                Toast.makeText(activity, "Không có chuyến nào đang chờ bước \"" +
                        com.example.myapplication.core.database.OrderFlow.shortLabel(stage) + "\"", Toast.LENGTH_SHORT).show();
                return;
            }
            AppDatabaseHelper.AdvanceResult r = db.advanceOrder(o.id, stage, "SHIPPER");
            Toast.makeText(activity, r.ok ? o.orderCode + " · " + r.message : r.message, Toast.LENGTH_SHORT).show();
            if (r.ok && next != null) Flow.openScreen(activity, next);
        });
    }
}
