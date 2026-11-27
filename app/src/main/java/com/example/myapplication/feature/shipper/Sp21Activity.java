package com.example.myapplication.feature.shipper;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Tạm nghỉ nhận chuyến.
 *
 * <p>Generated from the Figma frame 5:5205.
 */
public class Sp21Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_offline_pause);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.batTrucTuyenVaXemChuyenMo);
        Flow.bindScreen(this, R.id.moChuyenDangThucHien, "SP05");
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.trucTuyen, R.id.tamNghi},
                new int[]{R.id.trucTuyen2, R.id.tamNghi2},
                1,
                idx -> {
                    if (idx == 0) {
                        Flow.openScreen(this, "SP03");
                    }
                }
        );
    }
}
