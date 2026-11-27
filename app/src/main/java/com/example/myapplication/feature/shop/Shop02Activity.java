package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SHOP02 · Tổng quan cửa hàng.
 */
public class Shop02Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_dashboard);

        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;
        Flow.bindActions(this, R.id.quanLyDonCuaHang);
        SupportDispatcher.attachTopBarSupport(this, "SHOP", "Hỗ trợ đối tác");

        TextView statusText = findViewById(R.id.dangNhanDon23112026);
        com.example.myapplication.core.database.Shop myShop = AppDatabaseHelper.getInstance(this)
                .getShopOfOwner(com.example.myapplication.core.session.SessionManager.getUserId(this));
        boolean open = myShop == null || "OPEN".equalsIgnoreCase(myShop.status);
        String today = new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).format(new java.util.Date());
        if (statusText != null) statusText.setText(open ? "● Đang nhận đơn · " + today : "○ Tạm ngưng nhận đơn mới · " + today);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.dangMo, R.id.tamNgung},
                new int[]{R.id.dangMo2, R.id.tamNgung2},
                open ? 0 : 1,
                idx -> {
                    // Trạng thái thật: tiệm tạm ngưng sẽ không được giao đơn mới (getNearestOpenShop).
                    if (myShop != null) {
                        android.content.ContentValues cv = new android.content.ContentValues();
                        cv.put("status", idx == 0 ? "OPEN" : "PAUSED");
                        AppDatabaseHelper.getInstance(this).getWritableDatabase()
                                .update("shops", cv, "id = ?", new String[]{String.valueOf(myShop.id)});
                    }
                    if (statusText != null) {
                        statusText.setText(idx == 0
                                ? "● Đang nhận đơn · " + today
                                : "○ Tạm ngưng nhận đơn mới · " + today);
                    }
                }
        );

        // Số liệu thật của tiệm.
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int total = 0;
        int running = 0;
        TextView tToday = findViewById(R.id.n12Don);
        if (tToday != null) tToday.setText(total + " đơn");
        TextView tNew = findViewById(R.id.n4Don);
        if (tNew != null) tNew.setText(running + " đơn");

        Flow.bindScreen(this, R.id.lichGiat, "SHOP05");
        Flow.bindScreen(this, R.id.dichVu, "SHOP06");
        Flow.bindScreen(this, R.id.nhanVien, "SHOP08");
        Flow.bindScreen(this, R.id.donMoiGh23110049, "SHOP04");
        Flow.bindScreen(this, R.id.donMoiCanXacNhan, "SHOP03");
        Flow.bindScreen(this, R.id.doanhThuTienGiat, "SHOP09");
        Flow.bindScreen(this, R.id.danhGiaCuaHangRow, "SHOP10");
    }

    @Override
    protected void onResume() {
        super.onResume();
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        com.example.myapplication.core.database.User owner = db.getUser(com.example.myapplication.core.session.SessionManager.getUserId(this));
        java.util.List<com.example.myapplication.core.database.Shop> matches = new java.util.ArrayList<>();
        if (owner != null && owner.phone != null) for (com.example.myapplication.core.database.Shop shop : db.getAllShops()) {
            if (shop.phone != null && !owner.phone.trim().isEmpty() && owner.phone.replaceAll("\\D", "").equals(shop.phone.replaceAll("\\D", ""))) matches.add(shop);
        }
        findViewById(R.id.donMoiGh23110049).setVisibility(android.view.View.GONE);
        findViewById(R.id.congSuatHomNay).setVisibility(android.view.View.GONE);
        if (matches.size() == 1) {
            com.example.myapplication.core.database.Shop shop = matches.get(0);
            ((TextView) findViewById(R.id.giatSach24h)).setText(shop.name);
            int pending = 0, running = 0, total = 0;
            for (com.example.myapplication.core.database.Order order : db.getAllOrders()) {
                if (order.shopId != shop.id) continue;
                total++;
                if (com.example.myapplication.core.database.OrderFlow.NEW.equals(order.stage)) pending++;
                else if (!com.example.myapplication.core.database.OrderFlow.isClosed(order.stage)) running++;
            }
            ((TextView) findViewById(R.id.donHomNay2)).setText("Tổng đơn");
            ((TextView) findViewById(R.id.n12Don)).setText(total + " đơn");
            ((TextView) findViewById(R.id.n4Don)).setText(pending + " đơn");
            ((TextView) findViewById(R.id.n6Don)).setText(running + " đơn");
            findViewById(R.id.sanSangTra).setVisibility(android.view.View.GONE);
            findViewById(R.id.doanhThuTienGiat).setVisibility(android.view.View.GONE);
        } else {
            ((TextView) findViewById(R.id.giatSach24h)).setText("Chưa xác định cửa hàng");
        }
    }
}
