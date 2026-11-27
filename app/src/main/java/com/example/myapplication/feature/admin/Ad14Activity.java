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
        java.util.List<com.example.myapplication.core.database.Order> codOrders = new java.util.ArrayList<>();
        for (com.example.myapplication.core.database.Order o : db.getAllOrders()) {
            if ("COMPLETED".equalsIgnoreCase(o.status) && !"PAID".equalsIgnoreCase(o.paymentStatus)
                    && (o.paymentMethod == null || !o.paymentMethod.startsWith("Chuyển khoản"))) {
                codOrders.add(o);
            }
        }

        TextView badge = findViewById(R.id.choBenNhanXacNhan);
        TextView title = findViewById(R.id.yeuCauBanGiaoCodTuHuy2);
        TextView desc = findViewById(R.id.moTaBanGiaoCod);
        TextView amount = findViewById(R.id.n246000d);
        TextView amountDesc = findViewById(R.id.moTaTongTienCod);
        TextView confirm = findViewById(R.id.xacNhanDaNhan246000d);

        if (amount != null) amount.setText(ShipperTrip.money(cod) + "đ");

        if (cod <= 0) {
            if (badge != null) badge.setText("ĐÃ ĐỐI SOÁT");
            if (title != null) title.setText("Không có COD chờ bàn giao");
            if (desc != null) desc.setText("Chưa có khoản thu hộ nào cần xác nhận.");
            if (amountDesc != null) amountDesc.setText("0 đơn giao trả thu tiền mặt chờ đối soát");
            for (int id : new int[]{R.id.chiTiet, R.id.daKiemDemDoiChieuDuSoTien, R.id.coChenhLechYeuCauKiemTra}) {
                View v = findViewById(id);
                if (v != null) v.setVisibility(View.GONE);
            }
            if (confirm != null) {
                confirm.setText("Quay lại");
                confirm.setOnClickListener(v -> finish());
            }
            return;
        }

        if (title != null) title.setText("Bàn giao tiền thu hộ COD");
        if (desc != null) desc.setText("Tổng các đơn giao trả COD chưa đối soát");
        if (amountDesc != null) amountDesc.setText("Gồm " + codOrders.size() + " đơn giao trả thu tiền mặt");

        View row1 = findViewById(R.id.gh23110042);
        View row2 = findViewById(R.id.gh23110041);
        if (!codOrders.isEmpty()) {
            setText(R.id.gh231100422, codOrders.get(0).orderCode);
            setText(R.id.n123600d, ShipperTrip.money(codOrders.get(0).totalPrice) + "đ");
        } else if (row1 != null) {
            row1.setVisibility(View.GONE);
        }
        if (codOrders.size() > 1) {
            setText(R.id.gh231100412, codOrders.get(1).orderCode);
            setText(R.id.n122400d, ShipperTrip.money(codOrders.get(1).totalPrice) + "đ");
        } else if (row2 != null) {
            row2.setVisibility(View.GONE);
        }

        if (confirm != null) {
            confirm.setText("Xác nhận đã nhận " + ShipperTrip.money(cod) + "đ");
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

    private void setText(int id, String value) {
        TextView t = findViewById(id);
        if (t != null) t.setText(value);
    }
}
