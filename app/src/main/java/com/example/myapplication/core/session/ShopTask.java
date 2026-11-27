package com.example.myapplication.core.session;

import android.app.Activity;
import android.view.View;
import android.widget.Toast;

import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;

/**
 * Điều phối xử lý đơn phía TIỆM và NHÂN VIÊN trên dữ liệu thật trong SQLite.
 *
 * <p>Các bước (nhận đơn → kiểm đếm → giặt sấy → xong chờ giao → giao cho shipper)
 * gọi {@link #advance} để đổi trạng thái đơn đang xử lý tại tiệm, khép kín vòng
 * đời cùng với {@link ShipperTrip}.
 */
public final class ShopTask {

    private ShopTask() {
    }

    /** Đơn RUNNING đang được tiệm xử lý (null nếu không có). */
    public static Order active(Activity activity) {
        return AppDatabaseHelper.getInstance(activity).getActiveShopOrder();
    }

    /** Đẩy đơn đang xử lý sang trạng thái mới. Trả về true nếu cập nhật được. */
    public static boolean advance(Activity activity, String status, String label) {
        Order o = active(activity);
        if (o == null) return false;
        return AppDatabaseHelper.getInstance(activity).updateOrderStatus(o.id, status, label);
    }

    /** Gắn nút xác nhận một bước: cập nhật trạng thái đơn thật rồi điều hướng tiếp. */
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

    /**
     * Gắn nút cho MỘT bước trong OrderFlow: chọn đúng đơn của tiệm đang chờ bước này,
     * kiểm tra thứ tự/quyền rồi mới chuyển màn. Không còn đẩy nhầm "đơn RUNNING đầu tiên".
     */
    public static void bindStep(Activity activity, int actionId, String stage) {
        Flow.bindCommon(activity);
        View v = activity.findViewById(actionId);
        if (v == null) return;
        String next = Flow.nextScreen(Flow.screenKeyOf(activity));
        v.setOnClickListener(x -> {
            AppDatabaseHelper db = AppDatabaseHelper.getInstance(activity);
            String role = SessionManager.getRole(activity);
            com.example.myapplication.core.database.Shop shop =
                    "SHOP".equals(role) ? db.getShopOfOwner(SessionManager.getUserId(activity)) : null;
            if (shop == null && !"ADMIN".equals(role)) {
                Toast.makeText(activity, "Chưa xác định được tiệm của tài khoản này.", Toast.LENGTH_LONG).show();
                return;
            }
            Order o = db.findOrderForStep(stage, shop != null ? shop.id : 0, 0);
            if (o == null) {
                Toast.makeText(activity, "Không có đơn nào đang chờ bước \"" +
                        com.example.myapplication.core.database.OrderFlow.shortLabel(stage) + "\"", Toast.LENGTH_SHORT).show();
                return;
            }
            AppDatabaseHelper.AdvanceResult r = db.advanceOrder(o.id, stage, "SHOP".equals(role) ? role : "SHOP");
            Toast.makeText(activity, r.ok ? o.orderCode + " · " + r.message : r.message, Toast.LENGTH_SHORT).show();
            if (r.ok && next != null) Flow.openScreen(activity, next);
        });
    }
}
