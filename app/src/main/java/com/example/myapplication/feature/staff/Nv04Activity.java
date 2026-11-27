package com.example.myapplication.feature.staff;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopTask;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * NV04 · Kiểm tra chất lượng.
 */
public class Nv04Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_quality_check);
        if (!Flow.requireRole(this, "STAFF", "SHOP", "ADMIN")) return;

        ShopTask.bindStep(this, R.id.datQcSanSangTra, com.example.myapplication.core.database.OrderFlow.READY);
        SupportDispatcher.attachTopBarSupport(this, "STAFF", "Sự cố QC");
        Flow.bindToast(this, R.id.chuaDatYeuCauXuLyLai, "Đã gửi yêu cầu xử lý lại mẻ giặt tới bộ phận giặt");

        View addPhoto = findViewById(R.id.chupAnhSauGiatDongGoi);
        TextView qcPhoto = findViewById(R.id.n0AnhBatBuoc);
        final int[] count = {0};
        if (addPhoto != null && qcPhoto != null) {
            addPhoto.setOnClickListener(v -> {
                count[0]++;
                qcPhoto.setText(count[0] + " ảnh · Đạt yêu cầu ✓");
                qcPhoto.setTextColor(getColor(R.color.status_success));
            });
        }

        View photoPrompt = findViewById(R.id.boSungAnhQcDeTiepTuc);
        if (photoPrompt != null) {
            photoPrompt.setOnClickListener(v -> {
                if (count[0] == 0 && addPhoto != null) {
                    addPhoto.performClick();
                } else {
                    Flow.openScreen(this, "NV05");
                }
            });
        }

        bindCheckRow(R.id.sachVetBanThongThuong, R.id.sachVetBanThongThuong2, R.id.dat, "Sạch vết bẩn thông thường");
        bindCheckRow(R.id.khoKhongMuiAm, R.id.khoKhongMuiAm2, R.id.dat2, "Khô, không mùi ẩm");
        bindCheckRow(R.id.khongHuHaiMoi, R.id.khongHuHaiMoi2, R.id.dat3, "Không hư hại mới");
        bindCheckRow(R.id.daGapVaDongGoi, R.id.daGapVaDongGoi2, R.id.dat4, "Đã gấp và đóng gói");
    }

    private void bindCheckRow(int rowId, int labelId, int valId, String baseLabel) {
        View row = findViewById(rowId);
        TextView lbl = findViewById(labelId);
        TextView val = findViewById(valId);
        if (row != null && lbl != null && val != null) {
            final boolean[] ok = {true};
            row.setOnClickListener(v -> {
                ok[0] = !ok[0];
                lbl.setText((ok[0] ? "☑ " : "☐ ") + baseLabel);
                val.setText(ok[0] ? "Đạt" : "Cần kiểm tra");
                val.setTextColor(getColor(ok[0] ? R.color.status_success : R.color.status_warning));
            });
        }
    }
}
