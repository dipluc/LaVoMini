package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * Hành trình giao trả.
 *
 * <p>Generated from the Figma frame 5:3845.
 */
public class Sp15Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_delivery_en_route);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        ShipperTrip.bindStep(this, R.id.daToiXacMinhMaVaThuTien, com.example.myapplication.core.database.OrderFlow.DELIVERING);
        Flow.bindToast(this, R.id.goiKhach, "Đang gọi Nguyễn Minh Anh (090 123 4567)...");
        Flow.bindToast(this, R.id.nhanTin, "Đã mở hộp thoại nhắn tin với khách hàng");
        Flow.bindScreen(this, R.id.baoGiaoKhongThanhCong, "SP22");

        View btnDirections = findViewById(R.id.chiDuong);
        if (btnDirections != null) {
            btnDirections.setOnClickListener(v -> ShipperDirectionsActivity.openDelivery(this));
        }
        View mapCard = findViewById(R.id.banDoHanhTrinhMinhHoa);
        if (mapCard != null) {
            mapCard.setOnClickListener(v -> ShipperDirectionsActivity.openDelivery(this));
        }
    }
}
