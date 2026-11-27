package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.OrderFlow;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShipperTrip;

import java.util.ArrayList;
import java.util.List;

/**
 * SP10 · Chuyến mở quanh bạn — danh sách chuyến THẬT có thể nhận.
 */
public class Sp10Activity extends AppCompatActivity {

    private final int[] cardIds = {R.id.n12000dChuyenLayDo, R.id.n12000dGiaoTraDoSach, R.id.n20000dChuyenLayDo};
    private final int[] chipIds = {R.id.dangMoGanBan, R.id.dangMoGiaoTra, R.id.dangMoThuNhapCaoHon};
    private final int[] titleIds = {R.id.n12000dChuyenLayDo2, R.id.n12000dGiaoTraDoSach2, R.id.n20000dChuyenLayDo2};
    private final int[] subIds = {R.id.trip1Sub, R.id.trip2Sub, R.id.trip3Sub};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_nearby_open_trips);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.xemChiTietChuyenDaChon);
        Flow.bindScreen(this, R.id.n12000dChuyenLayDo, "SP04");
        Flow.bindScreen(this, R.id.n12000dGiaoTraDoSach, "SP04");
        Flow.bindScreen(this, R.id.n20000dChuyenLayDo, "SP04");

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.ganNhat, R.id.layDo, R.id.giaoTra},
                new int[]{R.id.ganNhat2, R.id.layDo2, R.id.giaoTra2},
                0,
                idx -> render(idx)
        );
        render(0);
    }

    /** idx: 0 = tất cả, 1 = lấy đồ, 2 = giao trả. */
    private void render(int idx) {
        int meId = SessionManager.getUserId(this);
        List<Order> all = AppDatabaseHelper.getInstance(this).getOpenTripsForShipper(meId);
        List<Order> trips = new ArrayList<>();
        for (Order o : all) {
            boolean pickup = isPickup(o);
            if (idx == 1 && !pickup) continue;
            if (idx == 2 && pickup) continue;
            trips.add(o);
        }
        setText(R.id.chuyenMoQuanhBan2, trips.size() + " chuyến đang mở gần bạn");
        for (int i = 0; i < cardIds.length; i++) {
            View card = findViewById(cardIds[i]);
            if (i < trips.size()) {
                Order o = trips.get(i);
                boolean pickup = isPickup(o);
                if (card != null) card.setVisibility(View.VISIBLE);
                setText(chipIds[i], "ĐANG MỞ · " + OrderFlow.shortLabel(o.stage).toUpperCase());
                setText(titleIds[i], ShipperTrip.money(com.example.myapplication.core.session.OperatingConfigStore.shipperEarnings(this, o)) + "đ · " + (pickup ? "Chuyến lấy đồ" : "Giao trả"));
                setText(subIds[i], subtitle(o, pickup));
            } else if (card != null) {
                card.setVisibility(View.GONE);
            }
        }
        setText(R.id.thongTinTrangThai, trips.isEmpty()
                ? "Hiện chưa có chuyến mở nào phù hợp. Bật Trực tuyến để nhận chuyến mới."
                : "Địa chỉ chi tiết và số điện thoại khách hiển thị sau khi bạn nhận chuyến.");
    }

    private boolean isPickup(Order o) {
        return OrderFlow.ACCEPTED.equals(o.stage) || OrderFlow.PICKING_UP.equals(o.stage);
    }

    private String subtitle(Order o, boolean pickup) {
        String shop = o.shopName != null ? o.shopName : "Cửa hàng";
        String route = pickup
                ? shortAddr(o.pickupAddress) + " → " + shop
                : shop + " → " + shortAddr(o.deliveryAddress);
        int cod = (!pickup && "UNPAID".equals(o.paymentStatus)
                && (o.paymentMethod == null || !o.paymentMethod.startsWith("Chuyển khoản"))) ? o.totalPrice : 0;
        return o.orderCode + " · " + route + " · COD " + ShipperTrip.money(cod) + "đ";
    }

    private String shortAddr(String a) {
        if (a == null) return "";
        int comma = a.indexOf(',');
        return comma > 0 ? a.substring(0, comma).trim() : a.trim();
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render(0);
    }
}
