package com.example.myapplication.feature.staff;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopTask;

/**
 * NV02 · Tiếp nhận và cân đồ.
 */
public class Nv02Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_intake_weighing);
        if (!Flow.requireRole(this, "STAFF", "SHOP", "ADMIN")) return;

        ShopTask.bindStep(this, R.id.luuNhapDonVaChotGia, com.example.myapplication.core.database.OrderFlow.WASHING);

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.tuShipper, R.id.khachTuMang},
                new int[]{R.id.tuShipper2, R.id.khachTuMang2},
                0,
                idx -> {}
        );

        View addPhoto = findViewById(R.id.chupAnhCanVaHienTrangDo);
        TextView photoStatus = findViewById(R.id.n0AnhBatBuoc);
        final int[] count = {0};
        if (addPhoto != null && photoStatus != null) {
            addPhoto.setOnClickListener(v -> {
                count[0]++;
                photoStatus.setText(count[0] + " ảnh · Đã ghi nhận ✓");
                photoStatus.setTextColor(getColor(R.color.status_success));
            });
        }

        View photoHintBtn = findViewById(R.id.themAnhTruocKhiXacNhan);
        if (photoHintBtn != null) {
            photoHintBtn.setOnClickListener(v -> {
                if (count[0] == 0 && addPhoto != null) {
                    addPhoto.performClick();
                    Toast.makeText(this, "Đã chụp ảnh cân & hiện trạng đồ", Toast.LENGTH_SHORT).show();
                } else {
                    Flow.openScreen(this, "NV03");
                }
            });
        }
    }
}
