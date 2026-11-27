package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SHOP07 · Thiết lập cửa hàng.
 */
public class Shop07Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_settings);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;
        Flow.bindCommon(this);

        com.example.myapplication.core.database.AppDatabaseHelper db = com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
        com.example.myapplication.core.database.User owner = db.getUser(com.example.myapplication.core.session.SessionManager.getUserId(this));
        java.util.List<com.example.myapplication.core.database.Shop> matches = new java.util.ArrayList<>();
        if (owner != null && owner.phone != null && !owner.phone.trim().isEmpty()) {
            for (com.example.myapplication.core.database.Shop shop : db.getAllShops()) {
                if (owner.phone.replaceAll("\\D", "").equals(shop.phone == null ? "" : shop.phone.replaceAll("\\D", ""))) matches.add(shop);
            }
        }
        if (matches.size() == 1) {
            com.example.myapplication.core.database.Shop shop = matches.get(0);
            android.widget.EditText name = findViewById(R.id.oNhapTenCuaHang);
            android.widget.EditText address = findViewById(R.id.oNhapDiaChiVaGhimViTri);
            android.content.SharedPreferences settings = getSharedPreferences("shop_settings_" + shop.id, MODE_PRIVATE);
            int[] fields = {R.id.oNhapGioHoatDong, R.id.oNhapNgayNghiDacBiet, R.id.oNhapCongSuatToiDa, R.id.oNhapBanKinhGiaoNhan, R.id.oNhapDonToiThieu};
            String[] keys = {"hours", "holidays", "capacity", "radius", "minimum"};
            for (int i = 0; i < fields.length; i++) ((android.widget.EditText) findViewById(fields[i])).setText(settings.getString(keys[i], ""));
            name.setText(shop.name);
            address.setText(shop.address);
            findViewById(R.id.luuThietLap).setOnClickListener(v -> {
                String newName = name.getText().toString().trim();
                if (newName.isEmpty()) { name.setError("Nhập tên cửa hàng"); return; }
                if (!address.getText().toString().trim().equals(shop.address)) {
                    address.setError("Thay đổi địa chỉ cần được duyệt và ghim lại vị trí"); return;
                }
                android.content.ContentValues values = new android.content.ContentValues();
                values.put("name", newName);
                int changed = db.getWritableDatabase().update("shops", values, "id = ?", new String[]{String.valueOf(shop.id)});
                android.widget.Toast.makeText(this, changed == 1 ? "Đã lưu tên cửa hàng" : "Không thể lưu", android.widget.Toast.LENGTH_SHORT).show();
                if (changed == 1) {
                    android.content.ContentValues orderName = new android.content.ContentValues();
                    orderName.put("shop_name", newName);
                    db.getWritableDatabase().update("orders", orderName, "shop_id = ?", new String[]{String.valueOf(shop.id)});
                    db.notifyLocalMutation();
                    shop.name = newName;
                    android.content.SharedPreferences.Editor editor = settings.edit();
                    for (int i = 0; i < fields.length; i++) editor.putString(keys[i], ((android.widget.EditText) findViewById(fields[i])).getText().toString().trim());
                    editor.apply();
                }
            });
        } else {
            findViewById(R.id.luuThietLap).setOnClickListener(v -> android.widget.Toast.makeText(this, "Chưa xác định được cửa hàng của tài khoản này", android.widget.Toast.LENGTH_LONG).show());
        }
        SupportDispatcher.attachTopBarSupport(this, "SHOP", "Hỗ trợ đối tác");

        View acceptCard = findViewById(R.id.dangNhanDonMoi);
        android.widget.TextView badge = findViewById(R.id.dangBat);
        if (acceptCard != null && badge != null) {
            final boolean[] accepting = {matches.size() == 1 && "OPEN".equalsIgnoreCase(matches.get(0).status)};
            badge.setText(accepting[0] ? "✓ ĐANG BẬT" : "TẠM NGƯNG");
            acceptCard.setOnClickListener(v -> {
                if (matches.size() != 1) { android.widget.Toast.makeText(this, "Chưa xác định được cửa hàng", android.widget.Toast.LENGTH_SHORT).show(); return; }
                accepting[0] = !accepting[0];
                android.content.ContentValues status = new android.content.ContentValues();
                status.put("status", accepting[0] ? "OPEN" : "CLOSED");
                db.getWritableDatabase().update("shops", status, "id = ?", new String[]{String.valueOf(matches.get(0).id)});
                db.notifyLocalMutation();
                badge.setText(accepting[0] ? "✓ ĐANG BẬT" : "TẠM NGƯNG");
                badge.setTextColor(getColor(accepting[0] ? R.color.status_success : R.color.status_warning));
            });
        }

        Flow.bindScreen(this, R.id.xemDanhGiaCuaHang, "SHOP10");

        View logout = findViewById(R.id.dangXuatCuaHang);
        if (logout != null) {
            logout.setOnClickListener(v -> Flow.logout(this));
        }
    }
}
