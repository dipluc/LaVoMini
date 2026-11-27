package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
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
import com.example.myapplication.core.session.ShipperTrip;

public class Sp04Activity extends AppCompatActivity {
    private void text(int id, String value) { TextView v = findViewById(id); if (v != null) v.setText(value); }
    private void hideUnidentifiedText(View root) {
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) hideUnidentifiedText(group.getChildAt(i));
        } else if (root instanceof TextView && root.getId() == View.NO_ID) {
            String content = ((TextView) root).getText().toString();
            if (content.contains("Nguyễn Gia Trí") || content.contains("1,7 km") || content.contains("14:00") || content.contains("Cách điểm lấy"))
                root.setVisibility(View.GONE);
        }
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_shipper_open_trip_detail);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;
        Flow.bindCommon(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int meId = com.example.myapplication.core.session.SessionManager.getUserId(this);
        int id = getIntent().getIntExtra("order_id", 0);
        Order order = db.findOrderForStep(OrderFlow.PICKING_UP, id, meId);
        if (order == null) order = db.findOrderForStep(OrderFlow.PICKING_UP, id, 0);
        if (order == null) {
            Toast.makeText(this, "Chưa có chuyến lấy đồ phù hợp", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        final Order trip = order;
        User customer = db.getUser(trip.userId);
        Shop shop = db.getShopById(trip.shopId);
        hideUnidentifiedText(findViewById(R.id.main));
        findViewById(R.id.banDoChuyenMinhHoa).setVisibility(View.GONE);
        text(R.id.chuyenLayDoGh231100422, "Chuyến lấy đồ · " + trip.orderCode);
        text(R.id.n01DiemLayDo2, (customer != null && customer.name != null ? customer.name : "Khách hàng") + " · " + trip.pickupAddress);
        text(R.id.n02DiemGiao2, (shop != null ? shop.name : trip.shopName) + (shop != null && shop.address != null ? " · " + shop.address : ""));
        findViewById(R.id.chiTiet).setVisibility(View.GONE);
        findViewById(R.id.thuNhapDuKien12000d).setVisibility(View.GONE);
        text(R.id.nhanChuyen, "Nhận chuyến");
        findViewById(R.id.nhanChuyen).setOnClickListener(v -> {
            User driver = db.getUser(com.example.myapplication.core.session.SessionManager.getUserId(this));
            if (driver == null) return;
            Order eligible = db.findOrderForStep(OrderFlow.PICKING_UP, trip.id, driver.id);
            if (eligible == null) eligible = db.findOrderForStep(OrderFlow.PICKING_UP, trip.id, 0);
            if (eligible == null || eligible.id != trip.id) {
                Toast.makeText(this, "Chuyến không còn khả dụng", Toast.LENGTH_SHORT).show();
                return;
            }
            if (eligible.shipperId <= 0) db.assignShipper(trip.id, driver.id, driver.name, driver.phone);
            AppDatabaseHelper.AdvanceResult result = db.advanceOrder(trip.id, OrderFlow.PICKING_UP, "SHIPPER");
            Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show();
            if (result.ok) {
                android.content.Intent next = Flow.intentFor(this, "SP05");
                if (next != null) { next.putExtra("order_id", trip.id); startActivity(next); }
            }
        });
        Flow.bindBack(this, R.id.boQuaVeDanhSachChuyen);
    }
}
