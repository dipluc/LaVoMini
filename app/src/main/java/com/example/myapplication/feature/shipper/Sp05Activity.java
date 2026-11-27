package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * SP05 · Chi tiết chuyến.
 */
public class Sp05Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_pickup_en_route);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        ShipperTrip.bindStep(this, R.id.toiDaToiTiepNhanDo, com.example.myapplication.core.database.OrderFlow.PICKING_UP);
        Flow.bindScreen(this, R.id.baoSuCoKhachKhongCoMat, "SP09");
        Flow.bindToast(this, R.id.goiKhach, "Đang kết nối cuộc gọi tới Nguyễn Minh Anh (090 123 4567)...");
        Flow.bindToast(this, R.id.nhanKhach, "Đã mở tin nhắn với khách hàng Nguyễn Minh Anh");

        View btnDirections = findViewById(R.id.chiDuong);
        if (btnDirections != null) {
            btnDirections.setOnClickListener(v -> ShipperDirectionsActivity.openPickup(this));
        }
        View mapCard = findViewById(R.id.banDoChuyenMinhHoa);
        if (mapCard != null) {
            mapCard.setOnClickListener(v -> ShipperDirectionsActivity.openPickup(this));
        }
    }
}
