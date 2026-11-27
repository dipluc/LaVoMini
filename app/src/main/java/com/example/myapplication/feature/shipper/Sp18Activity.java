package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShipperTrip;

import java.util.List;

/**
 * SP18 · Bàn giao tiền thu hộ (COD) — số liệu THẬT từ các đơn shipper đang giữ.
 */
public class Sp18Activity extends AppCompatActivity {

    private final int[] rowIds = {R.id.gh23110042, R.id.gh23110041};
    private final int[] rowTitleIds = {R.id.gh231100422, R.id.gh231100412};
    private final int[] rowAmountIds = {R.id.n123600d, R.id.n122400d};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_cod_settlement);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.guiYeuCauXacNhanBanGiao);
        Flow.bindBack(this, R.id.xemLichSuDoiSoat);

        render();
    }

    private void render() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int meId = SessionManager.getUserId(this);
        AppDatabaseHelper.ShipperStats s = ShipperTrip.stats(this);
        List<Order> cod = db.getUnsettledCodOrders(meId);

        String total = ShipperTrip.money(s.codHeld) + "đ";
        setText(R.id.n246000d, total);
        setText(R.id.n246000d2, total);

        Shop shop = null;
        for (int i = 0; i < rowIds.length; i++) {
            View row = findViewById(rowIds[i]);
            if (i < cod.size()) {
                Order o = cod.get(i);
                if (shop == null) shop = db.getShopById(o.shopId);
                User cust = db.getUser(o.userId);
                String name = cust != null && cust.name != null ? cust.name : "Khách hàng";
                if (row != null) row.setVisibility(View.VISIBLE);
                setText(rowTitleIds[i], o.orderCode + " · " + name);
                setText(rowAmountIds[i], ShipperTrip.money(o.totalPrice) + "đ");
            } else if (row != null) {
                row.setVisibility(View.GONE);
            }
        }

        String receiver = shop != null && shop.name != null
                ? "Nộp tại " + shop.name : "Nộp trực tiếp tại cửa hàng";
        setText(R.id.oNhapNguoiNhanTien, receiver);

        if (cod.isEmpty()) {
            setText(R.id.guiYeuCauKhongTuXoaKhoanCodDangGiuChiGia,
                    "Hiện bạn không giữ khoản COD nào cần bàn giao.");
        }
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }
}
