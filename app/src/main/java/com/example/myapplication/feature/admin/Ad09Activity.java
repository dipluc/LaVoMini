package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * AD09 · Phí và khu vực.
 */
public class Ad09Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_fees_and_zones);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindCommon(this);
        View saveBtn = findViewById(R.id.luuCauHinhMoi);
        if (saveBtn != null) saveBtn.setOnClickListener(v -> {
            com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this)
                    .addAdminLog("CONFIG", "Lưu cấu hình phí & khu vực", "Admin lưu thay đổi tại màn AD09");
            android.widget.Toast.makeText(this, "Đã lưu và ghi vào nhật ký cấu hình", android.widget.Toast.LENGTH_SHORT).show();
        });
        Flow.bindScreen(this, R.id.xemLichSuCauHinh, "AD11");

        View[] feeViews = {
                findViewById(R.id.phiCoBanMoiChieu),
                findViewById(R.id.tuKmTiepTheo),
                findViewById(R.id.hoaHongTrenTienGiat),
                findViewById(R.id.tyLePhiGiaoNhanChoShipper)
        };
        View[] areaViews = {
                findViewById(R.id.khuVucThiDiem),
                findViewById(R.id.khungGioGiaoNhan)
        };
        View rulesCard = findViewById(R.id.chiTiet);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.phiAmpChiaSe, R.id.khuVuc, R.id.quyTac},
                new int[]{R.id.phiAmpChiaSe2, R.id.khuVuc2, R.id.quyTac2},
                0,
                idx -> {
                    for (View v : feeViews) if (v != null) v.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
                    for (View v : areaViews) if (v != null) v.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
                    if (rulesCard != null) rulesCard.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
                });
    }
}
