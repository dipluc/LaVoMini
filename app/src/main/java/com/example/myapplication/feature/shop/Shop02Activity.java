package com.example.myapplication.feature.shop;

import android.content.ContentValues;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.OrderFlow;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.geo.GeoCenter;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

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

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        Shop myShop = resolveOrCreateOwnerShop(db);
        boolean open = myShop == null || "OPEN".equalsIgnoreCase(myShop.status);
        String today = new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());

        TextView statusText = findViewById(R.id.dangNhanDon23112026);
        if (statusText != null) {
            statusText.setText(open ? "● Đang nhận đơn · " + today : "○ Tạm ngưng nhận đơn mới · " + today);
        }

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.dangMo, R.id.tamNgung},
                new int[]{R.id.dangMo2, R.id.tamNgung2},
                open ? 0 : 1,
                idx -> {
                    Shop current = resolveOrCreateOwnerShop(db);
                    if (current != null) {
                        ContentValues cv = new ContentValues();
                        cv.put("status", idx == 0 ? "OPEN" : "PAUSED");
                        db.getWritableDatabase()
                                .update("shops", cv, "id = ?", new String[]{String.valueOf(current.id)});
                        db.notifyLocalMutation();
                    }
                    if (statusText != null) {
                        statusText.setText(idx == 0
                                ? "● Đang nhận đơn · " + today
                                : "○ Tạm ngưng nhận đơn mới · " + today);
                    }
                }
        );

        Flow.bindScreen(this, R.id.lichGiat, "SHOP05");
        Flow.bindScreen(this, R.id.dichVu, "SHOP06");
        Flow.bindScreen(this, R.id.nhanVien, "NV01");
        Flow.bindScreen(this, R.id.donMoiGh23110049, "SHOP04");
        Flow.bindScreen(this, R.id.donMoiCanXacNhan, "SHOP03");
        Flow.bindScreen(this, R.id.doanhThuTienGiat, "SHOP09");
        Flow.bindScreen(this, R.id.danhGiaCuaHangRow, "SHOP10");
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshShopOverview();
    }

    private Shop resolveOrCreateOwnerShop(AppDatabaseHelper db) {
        int userId = SessionManager.getUserId(this);
        Shop shop = db.getShopOfOwner(userId);
        if (shop != null) return shop;
        User owner = db.getUser(userId);
        if (owner != null && "SHOP".equalsIgnoreCase(owner.role)
                && "APPROVED".equalsIgnoreCase(db.getApprovalStatus(owner.id))
                && owner.phone != null && !owner.phone.trim().isEmpty()) {
            SharedPreferences prefs = getSharedPreferences("shop_onboarding_prefs", MODE_PRIVATE);
            String prefix = "u_" + owner.id + "_";
            String shopName = prefs.getString(prefix + "shop_name", owner.name);
            String shopAddr = prefs.getString(prefix + "address", owner.defaultAddress);
            double lat = prefs.getFloat(prefix + "lat", (float) GeoCenter.LAT);
            double lon = prefs.getFloat(prefix + "lon", (float) GeoCenter.LON);
            db.upsertShopForApprovedOwner(shopName, shopAddr, owner.phone, lat, lon);
            shop = db.getShopOfOwner(userId);
        }
        return shop;
    }

    private void refreshShopOverview() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        Shop shop = resolveOrCreateOwnerShop(db);

        View sampleOrder = findViewById(R.id.donMoiGh23110049);
        if (sampleOrder != null) sampleOrder.setVisibility(View.GONE);
        View capacityCard = findViewById(R.id.congSuatHomNay);
        if (capacityCard != null) capacityCard.setVisibility(View.GONE);

        if (shop != null) {
            TextView tvName = findViewById(R.id.giatSach24h);
            if (tvName != null) tvName.setText(shop.name);

            String today = new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());
            TextView statusText = findViewById(R.id.dangNhanDon23112026);
            boolean open = "OPEN".equalsIgnoreCase(shop.status);
            if (statusText != null) {
                statusText.setText(open ? "● Đang nhận đơn · " + today : "○ Tạm ngưng nhận đơn mới · " + today);
            }

            int pending = 0, running = 0, total = 0;
            for (Order order : db.getAllOrders()) {
                if (order.shopId != shop.id) continue;
                total++;
                if (OrderFlow.NEW.equals(order.stage)) pending++;
                else if (!OrderFlow.isClosed(order.stage)) running++;
            }
            setText(R.id.donHomNay2, "Tổng đơn");
            setText(R.id.n12Don, total + " đơn");
            setText(R.id.n4Don, pending + " đơn");
            setText(R.id.n6Don, running + " đơn");

            View readyCard = findViewById(R.id.sanSangTra);
            if (readyCard != null) readyCard.setVisibility(View.GONE);
            View revCard = findViewById(R.id.doanhThuTienGiat);
            if (revCard != null) revCard.setVisibility(View.GONE);

            View banner = findViewById(R.id.bannerPending);
            TextView bannerText = findViewById(R.id.luuY);
            if (banner != null) banner.setVisibility(pending > 0 ? View.VISIBLE : View.GONE);
            if (bannerText != null && pending > 0) {
                bannerText.setText(pending + " đơn mới đang chờ bạn xác nhận.");
            }
        } else {
            setText(R.id.giatSach24h, "Chưa xác định cửa hàng");
            View banner = findViewById(R.id.bannerPending);
            if (banner != null) banner.setVisibility(View.GONE);
        }
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }
}
