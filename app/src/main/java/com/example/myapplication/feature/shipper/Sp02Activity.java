package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SP02 · Chờ duyệt hồ sơ.
 */
public class Sp02Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_pending_approval);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindCommon(this);
        View toAccount = findViewById(R.id.veTaiKhoan);
        if (toAccount != null) {
            toAccount.setOnClickListener(v -> Flow.openRoleScreen(this, "CUSTOMER", "KH12"));
        }
        Flow.bindScreen(this, R.id.xemHoacChinhSuaHoSo, "SP01");
        SupportDispatcher.bindTrigger(
                this,
                R.id.lienHeHoTroDoiTac,
                "SHIPPER",
                "Hỗ trợ hồ sơ đối tác Shipper",
                "Gửi câu hỏi xét duyệt hồ sơ trực tiếp tới Admin.",
                "Hỗ trợ đối tác",
                ""
        );
    }
}
