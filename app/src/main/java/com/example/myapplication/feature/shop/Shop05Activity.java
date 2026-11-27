package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.OrderFlow;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;

import java.util.List;

/**
 * SHOP05 · Lịch giặt và công suất — dữ liệu THẬT của tiệm từ SQLite.
 */
public class Shop05Activity extends AppCompatActivity {

    private static final int CAPACITY_KG = 180;

    private final int[] slotCardIds = {R.id.n08001000, R.id.n12301430, R.id.n14301630};
    private final int[] slotTitleIds = {R.id.gh231100398Kg, R.id.gh2311004252Kg, R.id.gh231100495Kg};
    private final int[] slotSubIds = {R.id.may01LanDaXong, R.id.may02LanDangGiat, R.id.may01HoaDuKien};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_schedule_capacity);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.dieuChinhLichGiat);
        Flow.bindScreen(this, R.id.xemHangDoiUuTien, "SHOP03");

        // Nút phụ: giữ hành vi chọn, không còn dữ liệu giả.
        Flow.bindSegmentedBar(this,
                new int[]{R.id.doiKhungGio, R.id.phanCong},
                new int[]{R.id.doiKhungGio2, R.id.phanCong2}, 0, idx -> {});

        renderSchedule();
    }

    private void renderSchedule() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        Shop myShop = db.getShopOfOwner(SessionManager.getUserId(this));
        int shopId = myShop != null ? myShop.id : 0;
        List<Order> open = db.getOpenOrdersForShop(shopId);

        // Công suất thật = tổng khối lượng đơn đang mở của tiệm.
        double used = 0;
        for (Order o : open) used += o.weightKg;
        int pct = (int) Math.round(Math.min(100.0, used / CAPACITY_KG * 100.0));
        setText(R.id.congSuatNgay23112, "Công suất hôm nay");
        setText(R.id.n120180Kg67CongSuat, fmtKg(used) + " / " + CAPACITY_KG + " kg · " + pct + "%");
        setBarWeight(R.id.congSuatDaDung, pct);

        // Ba thẻ lịch: đổ đơn thật đang xử lý tại tiệm (code · kg + trạng thái), ẩn thẻ dư.
        for (int i = 0; i < slotCardIds.length; i++) {
            View card = findViewById(slotCardIds[i]);
            if (i < open.size()) {
                Order o = open.get(i);
                if (card != null) card.setVisibility(View.VISIBLE);
                setText(slotTitleIds[i], o.orderCode + " · " + fmtKg(o.weightKg) + " kg");
                setText(slotSubIds[i], OrderFlow.shortLabel(o.stage));
            } else if (card != null) {
                card.setVisibility(View.GONE);
            }
        }

        setText(R.id.donGapDuocUuTienThayDoiLichPhaiKiemTraCo, open.isEmpty()
                ? "Chưa có đơn nào đang xử lý tại tiệm."
                : "Đang xử lý " + open.size() + " đơn · tổng " + fmtKg(used) + " kg.");
    }

    private void setBarWeight(int id, int pct) {
        View bar = findViewById(id);
        if (bar == null) return;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) bar.getLayoutParams();
        lp.weight = Math.max(0, Math.min(100, pct));
        bar.setLayoutParams(lp);
    }

    private String fmtKg(double kg) {
        if (kg == Math.floor(kg)) return String.valueOf((int) kg);
        return String.format(java.util.Locale.US, "%.1f", kg).replace('.', ',');
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderSchedule();
    }
}
