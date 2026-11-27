package com.example.myapplication.feature.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;

import java.util.List;
import java.util.Locale;

/**
 * KH05 · Chi tiết đơn đã xong.
 * Hiển thị thông tin đơn hoàn tất từ SQLite và mở KH09 kèm đúng order_id để đánh giá.
 */
public class Kh05Activity extends AppCompatActivity {

    private Order order;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_order_completed_detail);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        int userId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int orderId = getIntent().getIntExtra("order_id", -1);
        if (orderId > 0) {
            order = db.getOrderById(orderId);
        }
        if (order != null && order.userId != userId) order = null;
        if (order != null && !"COMPLETED".equalsIgnoreCase(order.status)) {
            Intent tracking = new Intent(this, Kh22Activity.class);
            tracking.putExtra("order_id", order.id);
            startActivity(tracking);
            finish();
            return;
        }
        if (order == null && orderId > 0) {
            android.widget.Toast.makeText(this, "Không tìm thấy đơn hàng", android.widget.Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if (order == null) {
            List<Order> done = db.getOrdersByUserAndStatus(userId, "COMPLETED");
            if (!done.isEmpty()) order = done.get(0);
        }
        if (order == null) {
            android.widget.Toast.makeText(this, "Chưa có đơn hoàn tất", android.widget.Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        bindOrderSummary();

        View rateBtn = findViewById(R.id.danhGiaShopVaShipper);
        if (rateBtn != null) {
            rateBtn.setOnClickListener(v -> {
                Intent intent = Flow.intentFor(this, "KH09");
                if (intent != null) {
                    if (order != null) intent.putExtra("order_id", order.id);
                    startActivity(intent);
                }
            });
        }

        View complaintBtn = findViewById(R.id.guiKhieuNai);
        if (complaintBtn != null) {
            complaintBtn.setOnClickListener(v -> Flow.openScreen(this, "KH10"));
        }

        View reorderBtn = findViewById(R.id.datLaiDonNay);
        if (reorderBtn != null) {
            reorderBtn.setOnClickListener(v -> Flow.openScreen(this, "KH31"));
        }

        View receiptBtn = findViewById(R.id.xemBienNhanThanhToan);
        if (receiptBtn != null) {
            receiptBtn.setOnClickListener(v -> Flow.openScreen(this, "KH27"));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        android.view.ViewGroup rateRow = findViewById(R.id.danhGiaShopVaShipper);
        if (rateRow != null && order != null && rateRow.getChildCount() > 1
                && rateRow.getChildAt(1) instanceof TextView) {
            boolean reviewed = AppDatabaseHelper.getInstance(this).hasReviewForOrder(order.id);
            TextView tv = (TextView) rateRow.getChildAt(1);
            tv.setText(reviewed ? "✓ Đã đánh giá shop và shipper" : "Đánh giá shop và shipper");
        }
    }

    private void bindOrderSummary() {
        if (order == null) return;
        setText(R.id.tvOrderMeta, order.orderCode + " · " + order.shopName);
        String svc = (order.serviceType != null ? order.serviceType : "Giặt sấy")
                + (order.weightKg > 0 ? String.format(Locale.US, " · %.1f kg", order.weightKg).replace('.', ',') : "");
        setText(R.id.giatSay4Kg2, svc);
        int laundryFee = Math.max(0, order.totalPrice - order.deliveryFee);
        int pickupFee = order.deliveryFee / 2;
        int returnFee = order.deliveryFee - pickupFee;
        setText(R.id.n72000d, money(laundryFee));
        setText(R.id.n15000d, money(pickupFee));
        setText(R.id.n15000d2, money(returnFee));
        setText(R.id.n102000d, money(order.totalPrice));
        if (order.paymentMethod != null && !order.paymentMethod.isEmpty()) {
            setText(R.id.tienMatCod, order.paymentMethod);
        }
    }

    private void setText(int id, String text) {
        TextView tv = findViewById(id);
        if (tv != null && text != null) tv.setText(text);
    }

    private static String money(int amount) {
        return String.format(Locale.US, "%,dđ", amount).replace(',', '.');
    }
}
