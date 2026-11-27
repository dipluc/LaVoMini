package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.OrderFlow;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShipperTrip;
import com.example.myapplication.core.session.ShopTask;
import com.example.myapplication.core.ui.XanhModalSheet;

/**
 * SHOP04 · Chi tiết đơn mới — hiển thị đơn NEW thật đang chờ tiệm xác nhận.
 */
public class Shop04Activity extends AppCompatActivity {

    private static final int CAPACITY_KG = 180;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_new_order_detail);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        if (AppDatabaseHelper.getInstance(this).getShopOfOwner(SessionManager.getUserId(this)) == null
                && !"ADMIN".equals(SessionManager.getRole(this))) {
            Toast.makeText(this, "Chưa xác định được tiệm của tài khoản này.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        renderDetail();

        ShopTask.bindStep(this, R.id.xacNhanNhanDon, com.example.myapplication.core.database.OrderFlow.ACCEPTED);

        View rejectBtn = findViewById(R.id.tuChoiDon);
        if (rejectBtn != null) {
            rejectBtn.setOnClickListener(v -> {
                com.example.myapplication.core.database.AppDatabaseHelper db =
                        com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
                com.example.myapplication.core.database.Shop shop = db.getShopOfOwner(
                        com.example.myapplication.core.session.SessionManager.getUserId(this));
                com.example.myapplication.core.database.Order o = db.findOrderForStep(
                        com.example.myapplication.core.database.OrderFlow.ACCEPTED, shop != null ? shop.id : 0, 0);
                if (o == null || !com.example.myapplication.core.database.OrderFlow.NEW.equals(o.stage)) {
                    Toast.makeText(this, "Không có đơn mới cần xác nhận", Toast.LENGTH_SHORT).show();
                    return;
                }
                XanhModalSheet.showConfirm(this, R.drawable.ic_warning_triangle_amber, true,
                        "Từ chối đơn " + o.orderCode + "?", "Khách sẽ được báo để đặt tiệm khác.",
                        "Xác nhận từ chối", () -> {
                            com.example.myapplication.core.database.AppDatabaseHelper.AdvanceResult r =
                                    db.advanceOrder(o.id, com.example.myapplication.core.database.OrderFlow.REJECTED, "SHOP");
                            Toast.makeText(this, r.ok ? "Đã từ chối " + o.orderCode : r.message, Toast.LENGTH_SHORT).show();
                            if (r.ok) Flow.navigateBack(this);
                        }, "Quay lại");
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderDetail();
    }

    private void renderDetail() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        Shop shop = db.getShopOfOwner(SessionManager.getUserId(this));
        int shopId = shop != null ? shop.id : 0;
        Order o = shop == null && !"ADMIN".equals(SessionManager.getRole(this)) ? null : db.findOrderForStep(OrderFlow.ACCEPTED, shopId, 0);
        if (o == null || !OrderFlow.NEW.equals(o.stage)) {
            setText(R.id.con12PhutDeXacNhan, "KHÔNG CÓ ĐƠN MỚI");
            setText(R.id.donMoiGh231100492, "Chưa có đơn mới cần xác nhận");
            setText(R.id.maiPhuong0906712, "Đơn mới sẽ hiện ở đây khi khách đặt tiệm của bạn.");
            return;
        }
        User cust = db.getUser(o.userId);
        String name = cust != null && cust.name != null ? cust.name : "Khách hàng";
        String phone = cust != null && cust.phone != null ? cust.phone : "";

        setText(R.id.con12PhutDeXacNhan, "ĐƠN MỚI CẦN XÁC NHẬN");
        setText(R.id.donMoiGh231100492, "Đơn mới · " + o.orderCode);
        setText(R.id.maiPhuong0906712, name + (phone.isEmpty() ? "" : " · " + phone));
        setText(R.id.giatSay24Gio, o.serviceType != null ? o.serviceType : "Giặt sấy");
        setText(R.id.n5Kg18000d, fmtKg(o.weightKg) + " kg");
        setText(R.id.n90000d, ShipperTrip.money(o.totalPrice) + "đ");
        setText(R.id.n231114001600, o.pickupAddress != null ? o.pickupAddress : "—");
        setText(R.id.n241118002000, o.deliveryAddress != null ? o.deliveryAddress : "—");

        // Công suất thật nếu nhận đơn này (các đơn đang mở + khối lượng đơn này).
        double used = 0;
        boolean counted = false;
        for (Order x : db.getOpenOrdersForShop(shopId)) {
            used += x.weightKg;
            if (x.id == o.id) counted = true;
        }
        if (!counted) used += o.weightKg; // đơn NEW chưa nằm trong danh sách mở thì cộng thêm
        int pct = (int) Math.round(Math.min(100.0, used / CAPACITY_KG * 100.0));
        setText(R.id.n125180Kg69CongSuat, fmtKg(used) + " / " + CAPACITY_KG + " kg · " + pct + "%");
        View bar = findViewById(R.id.congSuatDaDung);
        if (bar != null) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) bar.getLayoutParams();
            lp.weight = Math.max(0, Math.min(100, pct));
            bar.setLayoutParams(lp);
        }
    }

    private String fmtKg(double kg) {
        if (kg == Math.floor(kg)) return String.valueOf((int) kg);
        return String.format(java.util.Locale.US, "%.1f", kg).replace('.', ',');
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }
}
