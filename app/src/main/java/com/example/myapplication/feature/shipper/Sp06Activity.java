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
 * SP06 · Xác nhận lấy đồ.
 */
public class Sp06Activity extends AppCompatActivity {

    private int photoCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_confirm_pickup);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        ShipperTrip.bindStep(this, R.id.xacNhanDaLayDo, com.example.myapplication.core.database.OrderFlow.PICKED_UP);

        TextView photoStatus = findViewById(R.id.n0AnhBatBuoc);
        TextView customerConfirm = findViewById(R.id.chuaXacNhan);
        View takePhotoBtn = findViewById(R.id.chupAnhTuiDoTruocBanGiao);
        if (takePhotoBtn != null) {
            takePhotoBtn.setOnClickListener(v -> {
                photoCount++;
                if (photoStatus != null) {
                    photoStatus.setText(photoCount + " ảnh · Đã ghi nhận ✓");
                    photoStatus.setTextColor(getColor(R.color.status_success));
                }
                if (customerConfirm != null) {
                    customerConfirm.setText("Đã xác nhận ✓");
                    customerConfirm.setTextColor(getColor(R.color.status_success));
                }
                Toast.makeText(this, "Đã chụp ảnh túi đồ (" + photoCount + " ảnh)", Toast.LENGTH_SHORT).show();
            });
        }

        View addPhotoHint = findViewById(R.id.boSungAnhDeTiepTuc);
        if (addPhotoHint != null) {
            addPhotoHint.setOnClickListener(v -> {
                if (photoCount == 0 && takePhotoBtn != null) {
                    takePhotoBtn.performClick();
                } else {
                    Flow.openScreen(this, "SP13");
                }
            });
        }
    }
}
