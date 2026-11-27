package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * AD10 · Báo cáo và đối soát.
 */
public class Ad10Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_settlement_reports);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindActions(this, R.id.xacNhanKhoanDoiSoatDaChon);
        Flow.bindScreen(this, R.id.tranQuocHuyCodConGiu, "AD14");
        Flow.bindScreen(this, R.id.gh23110044ChuyenKhoan, "AD13");

        TextView tvSum = findViewById(R.id.n37800000d);
        TextView tvSub = findViewById(R.id.tienGiat360DonHoanTat5Shop);
        Flow.bindSegmentedBar(this,
                new int[]{R.id.n172311, R.id.toanKhuVuc, R.id.xuatBaoCao},
                new int[]{R.id.n1723112, R.id.toanKhuVuc2, R.id.xuatBaoCao2},
                0,
                idx -> {
                    if (idx == 0) {
                        if (tvSum != null) tvSum.setText("37.800.000đ");
                        if (tvSub != null) tvSub.setText("Tiền giặt · 360 đơn hoàn tất · 5 shop");
                    } else if (idx == 1) {
                        if (tvSum != null) tvSum.setText("48.650.000đ");
                        if (tvSub != null) tvSub.setText("Toàn khu vực TP.HCM · 462 đơn hoàn tất");
                    } else {
                        Toast.makeText(this, "Đã tạo báo cáo đối soát CSV (tuần 17–23/11)", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
