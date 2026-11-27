package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * AD14 · Xác nhận bàn giao COD — đối soát THẬT: xác nhận xong là tất toán COD.
 */
public class Ad14Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_cod_handover_confirm);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int cod = db.sumUnsettledCod();
        TextView amount = findViewById(R.id.n246000d);
        if (amount != null) amount.setText(ShipperTrip.money(cod) + "đ");

        View confirm = findViewById(R.id.xacNhanDaNhan246000d);
        if (confirm != null) {
            confirm.setOnClickListener(v -> {
                int n = db.settleAllCod();
                Toast.makeText(this,
                        n > 0 ? "Đã đối soát COD " + ShipperTrip.money(cod) + "đ · " + n + " đơn"
                              : "Không có COD cần bàn giao",
                        Toast.LENGTH_SHORT).show();
                Flow.openScreen(this, "AD01");
            });
        }

        Flow.bindToast(this, R.id.coChenhLechYeuCauKiemTra,
                "Đã ghi nhận chênh lệch COD và gửi thông báo kiểm tra");
    }
}
