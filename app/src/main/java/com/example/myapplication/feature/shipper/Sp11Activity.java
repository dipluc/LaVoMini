package com.example.myapplication.feature.shipper;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.OrderFlow;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * SP11 · Đã nhận chuyến — hiển thị chuyến THẬT đang được gán cho shipper.
 */
public class Sp11Activity extends AppCompatActivity {

    private String customerPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_trip_accepted);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.batDauToiDiemLay);
        Flow.bindScreen(this, R.id.xemChuyenDangThucHien, "SP05");
        Flow.bindScreen(this, R.id.nhanTin, "ECO02");

        bindTrip();

        View btnDirections = findViewById(R.id.chiDuong);
        if (btnDirections != null) {
            btnDirections.setOnClickListener(v -> ShipperDirectionsActivity.openPickup(this));
        }
        View callBtn = findViewById(R.id.goiKhach);
        if (callBtn != null) {
            callBtn.setOnClickListener(v -> {
                if (customerPhone == null || customerPhone.isEmpty()) {
                    android.widget.Toast.makeText(this, "Chưa có số điện thoại khách", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + customerPhone)));
            });
        }
    }

    private void bindTrip() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        Order trip = ShipperTrip.active(this);
        if (trip == null) {
            setText(R.id.tripAcceptedLine, "Chưa có chuyến nào được gán cho bạn.");
            return;
        }
        User cust = db.getUser(trip.userId);
        Shop shop = db.getShopById(trip.shopId);
        customerPhone = cust != null && cust.phone != null ? cust.phone : "";

        setText(R.id.tripAcceptedLine, trip.orderCode + " · " + OrderFlow.shortLabel(trip.stage)
                + " · Hãy di chuyển tới điểm lấy.");
        setText(R.id.n12000d, ShipperTrip.money(com.example.myapplication.core.session.OperatingConfigStore.shipperEarnings(this, trip)) + "đ");
        int codPickup = "UNPAID".equals(trip.paymentStatus) ? 0 : 0; // thu hộ diễn ra lúc giao, không phải lúc lấy
        setText(R.id.n0d, ShipperTrip.money(codPickup) + "đ");
        if (trip.createdAt != null) setText(R.id.n12002311, trip.createdAt);

        String custName = cust != null && cust.name != null ? cust.name : "Khách hàng";
        setText(R.id.n01NguyenMinhAnh2, "01 · " + custName);
        setText(R.id.pickupAddr, trip.pickupAddress != null ? trip.pickupAddress : "");

        String shopName = shop != null ? shop.name : trip.shopName;
        setText(R.id.n02GiatSach24h2, "02 · " + (shopName != null ? shopName : "Cửa hàng"));
        setText(R.id.shopAddr, shop != null && shop.address != null ? shop.address : "");
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindTrip();
    }
}
