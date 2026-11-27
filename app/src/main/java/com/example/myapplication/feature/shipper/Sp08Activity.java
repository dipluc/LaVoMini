package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * Thu nhập — tính từ các đơn đã hoàn tất thật của shipper.
 */
public class Sp08Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_earnings);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.xemDoiSoatCod);
        Flow.bindScreen(this, R.id.codDangGiu, "SP18");

        AppDatabaseHelper.ShipperStats s = ShipperTrip.stats(this);
        String earn = ShipperTrip.money(s.earnings) + "đ";
        String sub = s.completedTrips + " chuyến hoàn tất";

        setText(R.id.n576000d, earn);
        setText(R.id.n576000d2, earn);
        setText(R.id.n48ChuyenHoanTat172311, sub);
        setText(R.id.n246000d, ShipperTrip.money(s.codHeld) + "đ");
        setText(R.id.n1230000d, "0đ");

        TextView heroAmount = findViewById(R.id.n576000d);
        TextView heroSub = findViewById(R.id.n48ChuyenHoanTat172311);
        // Mô hình demo chưa lọc theo thời gian — mọi mốc hiển thị cùng số liệu thật.
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.homNay, R.id.tuanNay, R.id.thangNay},
                new int[]{R.id.homNay2, R.id.tuanNay2, R.id.thangNay2},
                0,
                idx -> {
                    if (heroAmount != null) heroAmount.setText(earn);
                    if (heroSub != null) heroSub.setText(sub);
                }
        );
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }
}
