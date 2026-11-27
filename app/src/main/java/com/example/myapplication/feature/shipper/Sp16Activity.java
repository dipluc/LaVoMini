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

import java.util.List;

/**
 * SP16 · Lịch sử chuyến — dữ liệu THẬT từ SQLite, khớp theo id shipper.
 */
public class Sp16Activity extends AppCompatActivity {

    private final int[] cardIds = {R.id.gh23110041ChangGiaoTra, R.id.gh23110039ChangLay, R.id.gh22110036ChangLay};
    private final int[] chipIds = {R.id.hoanTat3, R.id.hoanTat4, R.id.hoanTat5};
    private final int[] titleIds = {R.id.gh23110041ChangGiaoTra2, R.id.gh23110039ChangLay2, R.id.gh22110036ChangLay2};
    private final int[] subIds = {R.id.tripSub1, R.id.tripSub2, R.id.tripSub3};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_trip_history);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.xemChiTietChuyenDaChon);
        Flow.bindScreen(this, R.id.moBaoCaoThuNhap, "SP08");

        // Tổng kết thật của shipper.
        AppDatabaseHelper.ShipperStats s = ShipperTrip.stats(this);
        setText(R.id.homNayDaHoanTat2, "Đã hoàn tất");
        setText(R.id.n8Chuyen, s.completedTrips + " chuyến");
        setText(R.id.thuNhapHomNay2, "Thu nhập (đã xong)");
        setText(R.id.n96000d, ShipperTrip.money(s.earnings) + "đ");

        // Tab Hoàn tất / Đang làm / Đã huỷ → lọc dữ liệu thật.
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.hoanTat, R.id.dangLam, R.id.daHuy},
                new int[]{R.id.hoanTat2, R.id.dangLam2, R.id.daHuy2},
                0,
                idx -> render(idx == 0 ? "DONE" : idx == 1 ? "ACTIVE" : "CANCELLED")
        );
        render("DONE");
    }

    private void render(String bucket) {
        int meId = SessionManager.getUserId(this);
        List<Order> trips = AppDatabaseHelper.getInstance(this).getTripsForShipper(meId, bucket);
        for (int i = 0; i < cardIds.length; i++) {
            View card = findViewById(cardIds[i]);
            if (i < trips.size()) {
                Order o = trips.get(i);
                if (card != null) card.setVisibility(View.VISIBLE);
                setText(chipIds[i], badge(o));
                setText(titleIds[i], o.orderCode + " · " + OrderFlow.shortLabel(o.stage));
                setText(subIds[i], subtitle(o));
            } else if (card != null) {
                card.setVisibility(View.GONE);
            }
        }
        String note;
        if (trips.isEmpty()) {
            note = "Chưa có chuyến nào trong mục này.";
        } else if (trips.size() > cardIds.length) {
            note = "Hiển thị " + cardIds.length + " chuyến gần nhất · tổng " + trips.size() + " chuyến.";
        } else {
            note = "Lịch sử tách riêng từng chuyến để bạn dễ đối soát COD và thu nhập.";
        }
        setText(R.id.thongTinTrangThai, note);
    }

    /** Nhãn chip trạng thái + tiền công của chuyến. */
    private String badge(Order o) {
        if (OrderFlow.DONE.equals(o.stage)) {
            return "HOÀN TẤT · +" + ShipperTrip.money(com.example.myapplication.core.session.OperatingConfigStore.shipperEarnings(this, o)) + "đ";
        }
        if (OrderFlow.REJECTED.equals(o.stage) || OrderFlow.CANCELLED.equals(o.stage)) {
            return "ĐÃ HUỶ";
        }
        return OrderFlow.shortLabel(o.stage).toUpperCase();
    }

    /** Dòng phụ: thời điểm + tuyến đường ngắn gọn. */
    private String subtitle(Order o) {
        String when = o.createdAt == null ? "" : o.createdAt;
        String from = shortAddr(o.pickupAddress);
        String to = o.shopName != null && !o.shopName.isEmpty() ? o.shopName : shortAddr(o.deliveryAddress);
        String route = (from.isEmpty() ? "" : from) + (to.isEmpty() ? "" : " → " + to);
        return when.isEmpty() ? route : (route.isEmpty() ? when : when + " · " + route);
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
        AppDatabaseHelper.ShipperStats s = ShipperTrip.stats(this);
        setText(R.id.n8Chuyen, s.completedTrips + " chuyến");
        setText(R.id.n96000d, ShipperTrip.money(s.earnings) + "đ");
        render("DONE");
    }
}
