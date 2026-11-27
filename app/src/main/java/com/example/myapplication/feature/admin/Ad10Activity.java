package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.AdminList;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AD10 · Báo cáo và đối soát.
 * Tính THẬT từ đơn đã hoàn tất: hoa hồng 12% tiền giặt, shipper nhận 80% phí giao nhận.
 * Hai thẻ đối soát thủ công dẫn tới COD còn giữ (AD14) và chuyển khoản chờ xác minh (AD13).
 */
public class Ad10Activity extends AppCompatActivity {



    private int scope = 0; // 0 khu vực Bình Thạnh, 1 toàn khu vực

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_settlement_reports);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        Flow.bindScreen(this, R.id.tranQuocHuyCodConGiu, "AD14");
        findViewById(R.id.gh23110044ChuyenKhoan).setOnClickListener(v -> {
            Ad13Activity.selectedOrderId = -1;
            Flow.openScreen(this, "AD13");
        });
        findViewById(R.id.xacNhanKhoanDoiSoatDaChon).setOnClickListener(v -> Flow.openScreen(this, "AD14"));
        ((TextView) findViewById(R.id.xacNhanKhoanDoiSoatDaChon)).setText("Nhận bàn giao COD");
        ((TextView) findViewById(R.id.n1723112)).setText("Bình Thạnh");

        Flow.bindSegmentedBar(this,
                new int[]{R.id.n172311, R.id.toanKhuVuc, R.id.xuatBaoCao},
                new int[]{R.id.n1723112, R.id.toanKhuVuc2, R.id.xuatBaoCao2},
                0,
                idx -> {
                    if (idx == 2) {
                        AppDatabaseHelper.getInstance(this).addAdminLog("PAYMENT", "Xuất báo cáo đối soát",
                                ((TextView) findViewById(R.id.tienGiat360DonHoanTat5Shop)).getText().toString());
                        Toast.makeText(this, "Đã ghi nhận yêu cầu xuất báo cáo vào nhật ký", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    scope = idx;
                    render();
                });
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int laundry = 0, delivery = 0, count = 0, commission = 0, shipperGets = 0;
        Set<String> shops = new HashSet<>();
        for (Order o : db.getAllOrders()) {
            if (!"COMPLETED".equals(o.status)) continue;
            if (scope == 0) {
                String a = (o.pickupAddress == null ? "" : o.pickupAddress) + (o.deliveryAddress == null ? "" : o.deliveryAddress);
                if (!a.contains("Bình Thạnh")) continue;
            }
            count++;
            delivery += o.deliveryFee;
            laundry += Math.max(0, o.totalPrice - o.deliveryFee);
            int[] rates = com.example.myapplication.core.session.OperatingConfigStore.rates(this, o.id);
            commission += (int) Math.round(Math.max(0, o.totalPrice - o.deliveryFee) * rates[0] / 100d);
            shipperGets += (int) Math.round(o.deliveryFee * rates[1] / 100d);
            if (o.shopName != null) shops.add(o.shopName);
        }


        set(R.id.n37800000d, AdminList.money(laundry));
        set(R.id.tienGiat360DonHoanTat5Shop, "Tiền giặt · " + count + " đơn hoàn tất · " + shops.size() + " tiệm");
        set(R.id.n4536000d, AdminList.money(commission));
        set(R.id.n33264000d, AdminList.money(laundry - commission));
        set(R.id.n10800000d, AdminList.money(delivery));
        set(R.id.n8640000d, AdminList.money(shipperGets));
        set(R.id.n2160000d, AdminList.money(delivery - shipperGets));

        int cod = db.sumUnsettledCod();
        set(R.id.canDoiSoat, cod > 0 ? "CẦN ĐỐI SOÁT" : "ĐÃ ĐỐI SOÁT");
        set(R.id.tranQuocHuyCodConGiu2, "COD shipper còn giữ");
        set(R.id.n246000dChoXacNhanBanGiaoTien, cod > 0 ? AdminList.money(cod) + " · Chờ xác nhận bàn giao" : "Không còn COD chờ bàn giao");

        List<Order> transfers = db.getPendingTransferOrders();
        set(R.id.choXacNhan, transfers.isEmpty() ? "ĐÃ XÁC MINH" : "CHỜ XÁC NHẬN · " + transfers.size());
        set(R.id.gh23110044ChuyenKhoan2, transfers.isEmpty() ? "Không có chuyển khoản chờ"
                : transfers.get(0).orderCode + " · Chuyển khoản " + AdminList.money(transfers.get(0).totalPrice));
    }

    private void set(int id, String v) {
        TextView t = findViewById(id);
        if (t != null) t.setText(v);
    }
}
