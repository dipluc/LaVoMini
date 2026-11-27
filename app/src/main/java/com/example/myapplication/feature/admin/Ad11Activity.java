package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * AD11 · Nhật ký hệ thống.
 */
public class Ad11Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_system_logs);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindActions(this, R.id.xuatNhatKyTheoBoLoc);

        View v1 = findViewById(R.id.n1230LanCapNhatTienTrinh);
        View v2 = findViewById(R.id.n1045LanChotCanThucTe);
        View v3 = findViewById(R.id.n0900AdminDuyetDoiTac);
        View v4 = findViewById(R.id.n0830AdminDoiCauHinh);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.homNay, R.id.trangThai, R.id.taiChinh},
                new int[]{R.id.homNay2, R.id.trangThai2, R.id.taiChinh2},
                0,
                idx -> {
                    if (idx == 0) {
                        if (v1 != null) v1.setVisibility(View.VISIBLE);
                        if (v2 != null) v2.setVisibility(View.VISIBLE);
                        if (v3 != null) v3.setVisibility(View.VISIBLE);
                        if (v4 != null) v4.setVisibility(View.VISIBLE);
                    } else if (idx == 1) {
                        if (v1 != null) v1.setVisibility(View.VISIBLE);
                        if (v2 != null) v2.setVisibility(View.GONE);
                        if (v3 != null) v3.setVisibility(View.VISIBLE);
                        if (v4 != null) v4.setVisibility(View.GONE);
                    } else {
                        if (v1 != null) v1.setVisibility(View.GONE);
                        if (v2 != null) v2.setVisibility(View.VISIBLE);
                        if (v3 != null) v3.setVisibility(View.GONE);
                        if (v4 != null) v4.setVisibility(View.VISIBLE);
                    }
                });
    }
}
