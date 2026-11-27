package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SP17 · Hồ sơ đối tác.
 */
public class Sp17Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_profile);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindCommon(this);
        Flow.bindScreen(this, R.id.tamNghiNhanChuyen, "SP21");
        Flow.bindScreen(this, R.id.giayToVaHoSo, "SP20");
        Flow.bindScreen(this, R.id.thuNhapVaCod, "SP08");
        Flow.bindScreen(this, R.id.thongBaoDoiTac, "SP16");
        View toCustomer = findViewById(R.id.chuyenVeKhongGianKhachHang);
        if (toCustomer != null) {
            toCustomer.setOnClickListener(v -> Flow.openRole(this, "CUSTOMER"));
        }
        SupportDispatcher.bindTrigger(
                this,
                R.id.anToanVaHoTro,
                "SHIPPER",
                "An toàn & Hỗ trợ Shipper",
                "Gửi báo cáo an toàn hoặc yêu cầu hỗ trợ tới Admin GiặtHub.",
                "Hỗ trợ shipper",
                ""
        );
        View logout = findViewById(R.id.dangXuatTaiKhoan);
        if (logout != null) {
            logout.setOnClickListener(v -> Flow.logout(this));
        }
    }
}
