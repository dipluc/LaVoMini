package com.example.myapplication.feature.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import java.util.List;
import java.util.Locale;

public class Kh22Activity extends AppCompatActivity {
    private Order order;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_customer_order_delivery_tracking);
        Flow.bindCommon(this);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.goiShipper).setOnClickListener(v -> contact(false));
        findViewById(R.id.nhanTin).setOnClickListener(v -> contact(true));
        findViewById(R.id.xemThongTinGiaoNhan).setOnClickListener(v -> {
            if (order == null || !"COMPLETED".equalsIgnoreCase(order.status)) {
                Toast.makeText(this, "Đơn đang xử lý; chưa có chi tiết hoàn tất.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = Flow.intentFor(this, "KH05");
            if (intent != null) {
                intent.putExtra("order_id", order.id);
                startActivity(intent);
            }
        });
        findViewById(R.id.baoSuCoGiaoTra).setOnClickListener(v -> Flow.openScreen(this, "KH10"));
        refreshOrderUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshOrderUi();
    }


    private void refreshOrderUi() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int userId = SessionManager.ensureCustomerSession(this);
        int id = getIntent().getIntExtra("order_id", -1);
        Order candidate = id > 0 ? db.getOrderById(id) : null;
        order = null;
        if (candidate != null && candidate.userId == userId) order = candidate;
        if (order == null) {
            List<Order> orders = db.getOrdersByUser(userId);
            if (!orders.isEmpty()) order = orders.get(0);
        }
        findViewById(R.id.mapContainer).setVisibility(View.GONE);
        findViewById(R.id.tranQuocHuy59G112345).setVisibility(View.GONE);
        ((TextView) findViewById(R.id.chiCungCapMaKhiDaNhanDuTuiNeuChuyenKhoan)).setText("Thông tin giao nhận sẽ được cập nhật khi đơn được xử lý.");
        findViewById(R.id.maNhanDo).setVisibility(View.GONE);
        findViewById(R.id.maXacNhanNhanDo).setVisibility(View.GONE);
        TextView title = findViewById(R.id.dangGiaoTra);
        title.setText("Theo dõi đơn");
        TextView status = findViewById(R.id.changGiaoTra);
        TextView destination = findViewById(R.id.doSachDangDuocGiaoVe2);
        TextView summary = findViewById(R.id.tvDeliveryEtaHint);
        TextView driver = findViewById(R.id.tranQuocHuy59G1123452);
        if (order == null) {
            status.setText("CHƯA CÓ ĐƠN HÀNG");
            destination.setText("Bạn chưa có đơn để theo dõi");
            summary.setText("");
            driver.setText("Chưa phân công shipper");
            findViewById(R.id.chiTiet).setVisibility(View.GONE);
        } else {
            findViewById(R.id.chiTiet).setVisibility(View.VISIBLE);
            status.setText(order.statusLabel == null ? "ĐANG CẬP NHẬT" : order.statusLabel);
            destination.setText("Địa chỉ trả: " + order.deliveryAddress);
            summary.setText(order.shopName + " · " + order.orderCode);
            driver.setText(order.shipperName == null || order.shipperName.trim().isEmpty()
                    ? "Chưa phân công shipper" : order.shipperName);
            boolean paid = "PAID".equalsIgnoreCase(order.paymentStatus);
            ((TextView) findViewById(R.id.n123600d)).setText(String.format(Locale.US, "%,dđ", paid ? 0 : order.totalPrice).replace(',', '.'));
            ((TextView) findViewById(R.id.chuaThanhToan)).setText(paid ? "Đã thanh toán" : "Chưa thanh toán");
        }
    }

    private void contact(boolean sms) {
        if (order == null || order.shipperPhone == null || order.shipperPhone.trim().isEmpty()) {
            Toast.makeText(this, "Chưa có thông tin liên hệ shipper", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(sms ? Intent.ACTION_SENDTO : Intent.ACTION_DIAL);
        intent.setData(Uri.parse((sms ? "smsto:" : "tel:") + Uri.encode(order.shipperPhone)));
        if (intent.resolveActivity(getPackageManager()) != null) startActivity(intent);
        else Toast.makeText(this, "Không tìm thấy ứng dụng liên hệ", Toast.LENGTH_SHORT).show();
    }
}
