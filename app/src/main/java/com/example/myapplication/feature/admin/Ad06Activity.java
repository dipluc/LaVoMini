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
        Flow.bindToast(this, R.id.leVanBinhKhongKhaDung, "Shipper Lê Văn Bình hiện đang ngoại tuyến");

        final String[] pick = {"Trần Quốc Huy", "0908 123 456"};
        final int[] mode = {0};
        com.example.myapplication.core.database.Order target =
                com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this).getOrderNeedingShipper();
        View d1 = findViewById(R.id.tranQuocHuy);
        View d2 = findViewById(R.id.nguyenVanSon);
        TextView b1 = findViewById(R.id.khaDungDaChon);
        TextView t1 = findViewById(R.id.tranQuocHuy2);
        TextView b2 = findViewById(R.id.khaDung);
        TextView t2 = findViewById(R.id.nguyenVanSon2);

        if (d1 != null) {
            d1.setOnClickListener(v -> {
                d1.setBackgroundResource(R.drawable.bg_hero_mint);
                if (d2 != null) d2.setBackgroundResource(R.drawable.bg_white_r15);
                if (b1 != null) b1.setText("KHẢ DỤNG · ĐÃ CHỌN");
                if (t1 != null) t1.setText("◉ Trần Quốc Huy");
                if (b2 != null) b2.setText("KHẢ DỤNG");
                if (t2 != null) t2.setText("○ Nguyễn Văn Sơn");
                pick[0] = "Trần Quốc Huy"; pick[1] = "0908 123 456";
            });
        }
        if (d2 != null) {
            d2.setOnClickListener(v -> {
                if (d1 != null) d1.setBackgroundResource(R.drawable.bg_white_r15);
                d2.setBackgroundResource(R.drawable.bg_hero_mint);
                if (b1 != null) b1.setText("KHẢ DỤNG");
                if (t1 != null) t1.setText("○ Trần Quốc Huy");
                if (b2 != null) b2.setText("KHẢ DỤNG · ĐÃ CHỌN");
                if (t2 != null) t2.setText("◉ Nguyễn Văn Sơn");
                pick[0] = "Nguyễn Văn Sơn"; pick[1] = "0909 555 777";
            });
        }

        TextView cta = findViewById(R.id.xacNhanGanShipper);
        Flow.bindSegmentedBar(this,
                new int[]{R.id.ganShipper, R.id.doiShop},
                new int[]{R.id.moiDoiTac, R.id.doiShop2},
                0,
                idx -> {
                    mode[0] = idx;
                    if (cta != null) {
                        cta.setText(idx == 0 ? "Gửi lời mời · Chờ đồng ý" : "Đề xuất đổi cửa hàng tiếp nhận");
                    }
                });

        if (cta != null) {
            cta.setOnClickListener(v -> {
                com.example.myapplication.core.database.AppDatabaseHelper db =
                        com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
                if (target == null) {
                    android.widget.Toast.makeText(this, "Không có đơn nào đang thiếu shipper", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                if (mode[0] == 1) {
                    db.addAdminLog("ORDER", "Đề xuất đổi tiệm " + target.orderCode, target.shopName);
                    android.widget.Toast.makeText(this, "Đã ghi đề xuất đổi tiệm cho " + target.orderCode, android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                db.assignShipper(target.id, pick[0], pick[1]);
                db.notifyUser(target.userId, "Đã có shipper cho đơn " + target.orderCode, pick[0] + " · " + pick[1]);
                db.addAdminLog("ORDER", "Gán shipper " + target.orderCode, pick[0]);
                android.widget.Toast.makeText(this, "Đã gán " + pick[0] + " cho " + target.orderCode, android.widget.Toast.LENGTH_SHORT).show();
                finish();
            });
        }
    }
}
