package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * AD06 · Hỗ trợ chuyến mở.
 */
public class Ad06Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_open_trip_support);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindCommon(this);

        final int[] mode = {0};
        com.example.myapplication.core.database.Order target =
                com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this).getOrderNeedingShipper();
        View d1 = findViewById(R.id.tranQuocHuy);
        if (d1 != null) d1.setVisibility(View.GONE);
        View d2Hidden = findViewById(R.id.nguyenVanSon);
        if (d2Hidden != null) d2Hidden.setVisibility(View.GONE);
        View offline = findViewById(R.id.leVanBinhKhongKhaDung);
        if (offline != null) offline.setVisibility(View.GONE);

        TextView badge = findViewById(R.id.chuaCoShipper);
        TextView title = findViewById(R.id.hoTroGh23110049);
        TextView desc = findViewById(R.id.moTaChuyenMo);
        TextView cta = findViewById(R.id.xacNhanGanShipper);

        if (target == null) {
            if (badge != null) badge.setText("TRỐNG");
            if (title != null) title.setText("Chưa có chuyến mở cần hỗ trợ");
            if (desc != null) desc.setText("Hiện không có đơn hàng nào đang chờ shipper nhận.");
            for (int id : new int[]{R.id.boChon, R.id.lyDoDieuPhoiBatBuoc, R.id.thongTin}) {
                View v = findViewById(id);
                if (v != null) v.setVisibility(View.GONE);
            }
            if (cta != null) {
                cta.setText("Quay lại");
                cta.setOnClickListener(v -> finish());
            }
            return;
        }

        if (badge != null) badge.setText("CHƯA CÓ SHIPPER");
        if (title != null) title.setText("Hỗ trợ " + target.orderCode);
        if (desc != null) {
            String shop = target.shopName != null && !target.shopName.isEmpty() ? target.shopName : "Cửa hàng";
            String addr = target.pickupAddress != null && !target.pickupAddress.isEmpty() ? " · " + target.pickupAddress : "";
            desc.setText(shop + addr);
        }

        Flow.bindSegmentedBar(this,
                new int[]{R.id.ganShipper, R.id.doiShop},
                new int[]{R.id.moiDoiTac, R.id.doiShop2},
                0,
                idx -> {
                    mode[0] = idx;
                    if (cta != null) {
                        cta.setText(idx == 0 ? "Điều phối shipper trực tuyến gần nhất" : "Đề xuất đổi cửa hàng tiếp nhận");
                    }
                });

        if (cta != null) {
            cta.setText("Điều phối shipper trực tuyến gần nhất");
            cta.setOnClickListener(v -> {
                com.example.myapplication.core.database.AppDatabaseHelper db =
                        com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
                if (mode[0] == 1) {
                    db.addAdminLog("ORDER", "Đề xuất đổi tiệm " + target.orderCode, target.shopName);
                    android.widget.Toast.makeText(this, "Đã ghi đề xuất đổi tiệm cho " + target.orderCode, android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                com.example.myapplication.core.database.AppDatabaseHelper.Dispatch d = db.dispatchShipper(target.id, null);
                if (d == null) {
                    db.addAdminLog("ORDER", "Mời shipper cho " + target.orderCode, "Không ai trực tuyến · đã mời tất cả");
                    android.widget.Toast.makeText(this, "Chưa có shipper trực tuyến · đã gửi lời mời tới tất cả shipper", android.widget.Toast.LENGTH_LONG).show();
                    return;
                }
                db.addAdminLog("ORDER", "Điều phối " + target.orderCode, d.shipper.name);
                android.widget.Toast.makeText(this, "Đã gửi chuyến cho " + d.shipper.name, android.widget.Toast.LENGTH_SHORT).show();
                finish();
            });
        }
    }
}
