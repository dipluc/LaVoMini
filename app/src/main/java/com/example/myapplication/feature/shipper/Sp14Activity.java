package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * SP14 · Nhận đồ sạch tại shop.
 */
public class Sp14Activity extends AppCompatActivity {

    private boolean bagChecked = true;
    private int photoCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_receive_clean_from_shop);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        ShipperTrip.bindStep(this, R.id.xacNhanNhanDoSach, com.example.myapplication.core.database.OrderFlow.DELIVERING);
        Flow.bindScreen(this, R.id.lienHeShopNeuKhongKhopThongTin, "ECO02");

        View bagRow = findViewById(R.id.dungMaTuiDuSoTui);
        TextView bagTitle = findViewById(R.id.dungMaTuiDuSoTui2);
        if (bagRow != null && bagTitle != null) {
            bagRow.setOnClickListener(v -> {
                bagChecked = !bagChecked;
                bagTitle.setText(bagChecked
                        ? "✓ Đúng mã túi · Đủ số túi"
                        : "☐ Chưa đối chiếu xong mã & số túi");
                bagTitle.setTextColor(getColor(bagChecked ? R.color.text_primary : R.color.text_warning));
            });
        }

        TextView addPhotoBtn = findViewById(R.id.themAnhXacNhanNhanTui);
        if (addPhotoBtn != null) {
            addPhotoBtn.setOnClickListener(v -> {
                photoCount++;
                addPhotoBtn.setText("Đã thêm " + photoCount + " ảnh nhận túi ✓");
                Toast.makeText(this, "Đã lưu ảnh xác nhận nhận túi sạch", Toast.LENGTH_SHORT).show();
            });
        }
    }
}
