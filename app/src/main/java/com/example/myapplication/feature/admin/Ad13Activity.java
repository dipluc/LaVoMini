package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.AdminList;

import java.util.List;

/**
 * AD13 · Xác minh chuyển khoản.
 * Lấy đơn chuyển khoản CHƯA ghi nhận tiền; Admin xác nhận → PAID, yêu cầu bổ sung, hoặc từ chối.
 */
public class Ad13Activity extends AppCompatActivity {

    /** Đơn được chọn từ AD05 (-1 = lấy đơn chờ đầu tiên). */
    public static int selectedOrderId = -1;

    private int decision = 0; // 0 xác nhận, 1 bổ sung, 2 từ chối
    private Order order;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_transfer_verification);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        order = resolveOrder(db);
        bindOrder(db);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.xacNhan, R.id.boSung, R.id.tuChoi},
                new int[]{R.id.xacNhan2, R.id.boSung2, R.id.tuChoi2},
                0,
                idx -> { decision = idx; bindDecision(); });
        bindDecision();

        findViewById(R.id.guiYeuCauBoSungMinhChung).setOnClickListener(v -> apply(db));
        Flow.bindScreen(this, R.id.luuLichSuXuLyGiaoDich, "AD11");
        ((TextView) findViewById(R.id.luuLichSuXuLyGiaoDich)).setText("Xem nhật ký xử lý giao dịch");
        findViewById(R.id.moBienNhanKhachDaTai).setOnClickListener(v -> Toast.makeText(this,
                order == null ? "Chưa có giao dịch" : "Đối chiếu sao kê theo nội dung " + transferRef(order),
                Toast.LENGTH_SHORT).show());
    }

    private Order resolveOrder(AppDatabaseHelper db) {
        if (selectedOrderId > 0) {
            Order o = db.getOrderById(selectedOrderId);
            if (o != null && "UNPAID".equals(o.paymentStatus)) return o;
        }
        List<Order> pending = db.getPendingTransferOrders();
        return pending.isEmpty() ? null : pending.get(0);
    }

    private void bindOrder(AppDatabaseHelper db) {
        TextView badge = findViewById(R.id.choXacMinhThuCong);
        TextView title = findViewById(R.id.xacMinhGiaoDichChuyenKhoan2);
        int pending = db.getPendingTransferOrders().size();
        if (order == null) {
            badge.setText("KHÔNG CÓ GIAO DỊCH CHỜ");
            title.setText("Đã xác minh hết chuyển khoản");
            text(R.id.gh23110044, "—");
            text(R.id.n126000d, "—");
            text(R.id.n1BienNhan, "—");
            text(R.id.n23110852, "—");
            return;
        }
        badge.setText("CHỜ XÁC MINH · " + pending + " GIAO DỊCH");
        title.setText(order.orderCode + " · " + order.shopName);
        text(R.id.gh23110044, transferRef(order));
        text(R.id.n126000d, AdminList.money(order.totalPrice));
        text(R.id.n1BienNhan, order.paymentMethod);
        text(R.id.n23110852, order.createdAt != null ? order.createdAt : "—");
        ((TextView) findViewById(R.id.noiDungCanKhop2)).setText("Nội dung CK cần khớp");
        ((TextView) findViewById(R.id.anhDaGui2)).setText("Phương thức");
        ((TextView) findViewById(R.id.lanGuiGanNhat2)).setText("Thời điểm đặt");
    }

    private void bindDecision() {
        TextView tvTitle = findViewById(R.id.ketQuaDangChon2);
        TextView tvDesc = findViewById(R.id.guiYeuCauAnhRoHonGiuTrangThaiChuaXacNhan);
        TextView cta = findViewById(R.id.guiYeuCauBoSungMinhChung);
        String amount = order != null ? AdminList.money(order.totalPrice) : "";
        if (decision == 0) {
            tvTitle.setText("Xác nhận đã thanh toán");
            tvDesc.setText("Sao kê khớp " + amount + " và nội dung CK · Đơn chuyển sang Đã thanh toán.");
            cta.setText("Xác nhận đã nhận " + amount);
        } else if (decision == 1) {
            tvTitle.setText("Yêu cầu bổ sung");
            tvDesc.setText("Gửi khách yêu cầu ảnh biên nhận rõ hơn, giữ trạng thái chưa xác nhận.");
            cta.setText("Gửi yêu cầu bổ sung minh chứng");
        } else {
            tvTitle.setText("Từ chối giao dịch");
            tvDesc.setText("Không thấy tiền về · Yêu cầu khách chuyển lại hoặc đổi sang COD.");
            cta.setText("Từ chối giao dịch chuyển khoản");
        }
    }

    private void apply(AppDatabaseHelper db) {
        if (order == null) {
            Toast.makeText(this, "Không có giao dịch cần xác minh", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText etReason = findViewById(R.id.oNhapLyDoYeuCauBoSung);
        String reason = etReason != null ? etReason.getText().toString().trim() : "";
        String ref = transferRef(order);
        if (decision == 0) {
            db.setOrderPaymentStatus(order.id, "PAID");
            db.notifyUser(order.userId, "Đã nhận chuyển khoản " + order.orderCode,
                    "Admin xác nhận đã nhận " + AdminList.money(order.totalPrice) + " (" + ref + ").");
            db.addAdminLog("PAYMENT", "Xác nhận chuyển khoản " + order.orderCode, AdminList.money(order.totalPrice) + " · " + ref);
            Toast.makeText(this, "Đã ghi nhận thanh toán " + order.orderCode, Toast.LENGTH_SHORT).show();
        } else {
            if (reason.isEmpty()) {
                Toast.makeText(this, "Nhập lý do để gửi cho khách", Toast.LENGTH_SHORT).show();
                if (etReason != null) etReason.requestFocus();
                return;
            }
            if (decision == 2) db.setOrderPaymentStatus(order.id, "REJECTED");
            db.notifyUser(order.userId,
                    (decision == 1 ? "Cần bổ sung minh chứng CK " : "Chuyển khoản chưa hợp lệ ") + order.orderCode, reason);
            db.addAdminLog("PAYMENT", (decision == 1 ? "Yêu cầu bổ sung CK " : "Từ chối CK ") + order.orderCode, reason);
            Toast.makeText(this, "Đã gửi thông báo cho khách", Toast.LENGTH_SHORT).show();
        }
        selectedOrderId = -1;
        finish();
    }

    private static String transferRef(Order o) {
        String m = o.paymentMethod == null ? "" : o.paymentMethod;
        int i = m.indexOf("· ");
        return i >= 0 ? m.substring(i + 2).trim() : o.orderCode;
    }

    private void text(int id, String v) { ((TextView) findViewById(id)).setText(v); }
}
