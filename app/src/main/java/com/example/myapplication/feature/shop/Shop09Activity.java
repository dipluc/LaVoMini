package com.example.myapplication.feature.shop;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.OrderFlow;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShipperTrip;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * SHOP09 · Báo cáo doanh thu — tính từ các đơn đã hoàn tất THẬT của tiệm.
 */
public class Shop09Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_revenue_report);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.xuatBaoCaoDoanhThu);
        Flow.bindScreen(this, R.id.xemChiTietCacDonDaDoiSoat, "SHOP03");

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        Shop shop = db.getShopOfOwner(SessionManager.getUserId(this));
        if (shop == null && !"ADMIN".equals(SessionManager.getRole(this))) {
            android.widget.Toast.makeText(this, "Chưa xác định được tiệm của tài khoản này.", android.widget.Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        int count = 0;
        long revenue = 0, commission = 0;
        for (Order o : db.getAllOrders()) {
            if (shop != null && o.shopId != shop.id) continue;
            if (!OrderFlow.DONE.equals(o.stage)) continue;
            count++;
            long laundry = Math.max(0, o.totalPrice - o.deliveryFee);
            revenue += laundry;
            commission += Math.round(laundry * com.example.myapplication.core.session.OperatingConfigStore.rates(this, o.id)[0] / 100d);
        }
        final String money = ShipperTrip.money((int) revenue) + "đ";
        final String sub = count + " đơn hoàn tất";

        setText(R.id.n7560000d, money);
        setText(R.id.n72DonHoanTat172311, sub);

        // Đối soát thật: tiền giặt = doanh thu, hoa hồng nền tảng 12%, còn lại 88%.

        setText(R.id.n7560000d2, money);
        setText(R.id.n907200d, ShipperTrip.money((int) commission) + "đ");
        setText(R.id.n6652800d, ShipperTrip.money((int) (revenue - commission)) + "đ");

        buildChart(db, shop);

        TextView rev = findViewById(R.id.n7560000d);
        TextView subTv = findViewById(R.id.n72DonHoanTat172311);
        // Chưa lọc theo thời gian — mọi mốc hiển thị cùng số liệu thật của tiệm.
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.homNay, R.id.n7Ngay, R.id.thangNay},
                new int[]{R.id.homNay2, R.id.n7Ngay2, R.id.thangNay2},
                1,
                idx -> {
                    if (rev != null) rev.setText(money);
                    if (subTv != null) subTv.setText(sub);
                }
        );
    }

    /** Dựng lại biểu đồ 7 ngày gần nhất từ doanh thu đơn hoàn tất thật (theo ngày created_at). */
    private void buildChart(AppDatabaseHelper db, Shop shop) {
        LinearLayout chart = findViewById(R.id.bieuDoDoanhThu);
        if (chart == null) return;

        Map<String, Long> byDay = new HashMap<>();
        for (Order o : db.getAllOrders()) {
            if (shop != null && o.shopId != shop.id) continue;
            if (!OrderFlow.DONE.equals(o.stage)) continue;
            if (o.createdAt == null) continue;
            String d = o.createdAt.trim().split(" ")[0]; // "dd/MM"
            if (d.isEmpty()) continue;
            byDay.merge(d, (long) o.totalPrice, Long::sum);
        }

        SimpleDateFormat fKey = new SimpleDateFormat("dd/MM", Locale.US);
        SimpleDateFormat fDay = new SimpleDateFormat("dd", Locale.US);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);
        String[] dayLbl = new String[7];
        long[] vals = new long[7];
        long max = 1;
        for (int i = 0; i < 7; i++) {
            dayLbl[i] = fDay.format(cal.getTime());
            Long v = byDay.get(fKey.format(cal.getTime()));
            vals[i] = v == null ? 0L : v;
            if (vals[i] > max) max = vals[i];
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        chart.removeAllViews();
        int maxBarH = dp(120);
        for (int i = 0; i < 7; i++) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1));

            TextView val = tv(vals[i] > 0 ? trieu(vals[i]) : "", 9, R.color.text_tertiary);
            val.setPadding(0, 0, 0, dp(4));
            col.addView(val);

            View bar = new View(this);
            int h = vals[i] <= 0 ? dp(3) : (int) Math.max(dp(5), maxBarH * vals[i] / (double) max);
            bar.setLayoutParams(new LinearLayout.LayoutParams(dp(20), h));
            bar.setBackgroundResource(R.drawable.bg_cyan_primary_r4);
            col.addView(bar);

            TextView day = tv(dayLbl[i], 11, R.color.text_tertiary);
            day.setPadding(0, dp(6), 0, 0);
            col.addView(day);

            chart.addView(col);
        }
    }

    /** Doanh thu ra chuỗi "triệu đồng" 2 chữ số: 260000 -> "0,26". */
    private String trieu(long amount) {
        return String.format(Locale.US, "%.2f", amount / 1_000_000.0).replace('.', ',');
    }

    private TextView tv(String text, float size, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(getColor(color));
        try { t.setTypeface(ResourcesCompat.getFont(this, R.font.inter_medium)); } catch (Exception ignore) { t.setTypeface(Typeface.DEFAULT); }
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }
}
