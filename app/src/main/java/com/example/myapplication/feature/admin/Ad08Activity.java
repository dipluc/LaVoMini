package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.SupportTicket;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.AdminList;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Locale;

/**
 * AD08 · Xử lý bồi thường.
 * Làm việc trên MỘT phiếu khiếu nại cụ thể (chọn từ AD07, mặc định phiếu khiếu nại mở mới nhất)
 * — không còn đóng nhầm phiếu đầu tiên bất kỳ.
 */
public class Ad08Activity extends AppCompatActivity {

    /** Phiếu được chọn từ hộp thư (-1 = khiếu nại mở mới nhất). */
    public static int selectedTicketId = -1;

    private SupportTicket ticket;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_compensation_handling);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        for (int id : new int[]{R.id.oNhapKetLuanTrachNhiem, R.id.oNhapMucBoiThuongDeXuat, R.id.oNhapGhiChuQuyetDinh}) {
            EditText e = findViewById(id);
            if (e != null) { e.setHint(e.getText()); e.setText(""); }
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        ticket = resolveTicket(db);
        bindTicket(db);

        Flow.bindScreen(this, R.id.moBangChungVaLichSuBanGiao, "AD07");
        ((TextView) findViewById(R.id.moBangChungVaLichSuBanGiao)).setText("Mở phiếu trong hộp thư hỗ trợ");
        Flow.bindSegmentedBar(this,
                new int[]{R.id.anhLayDo, R.id.anhNhap, R.id.anhQc},
                new int[]{R.id.anhLayDo2, R.id.anhNhap2, R.id.anhQc2},
                0,
                idx -> XanhModalSheet.showInfo(this, R.drawable.ic_camera_filled_dark,
                        new String[]{"Ảnh lúc lấy đồ", "Ảnh nhập tiệm", "Ảnh QC sau giặt"}[idx],
                        ticket == null ? "Chưa có phiếu." : "Nội dung khách đã gửi:\n" + ticket.content,
                        "Đóng", null));

        findViewById(R.id.oNhapBenChiuKhoanBoiThuong).setOnClickListener(v -> XanhModalSheet.showOptions(this,
                R.drawable.ic_support_3d, "Bên chịu khoản bồi thường", null,
                java.util.Arrays.asList(
                        new XanhModalSheet.OptionItem(R.drawable.ic_storefront_filled_amber, "Tiệm giặt", "Lỗi trong quá trình giặt / bảo quản"),
                        new XanhModalSheet.OptionItem(R.drawable.ic_shopping_bag_outline, "Shipper", "Lỗi khi vận chuyển"),
                        new XanhModalSheet.OptionItem(R.drawable.ic_shield_check_teal, "Nền tảng", "Hỗ trợ thiện chí"),
                        new XanhModalSheet.OptionItem(R.drawable.ic_warning_triangle_amber, "Không bồi thường", "Không đủ căn cứ")),
                -1,
                idx -> ((TextView) findViewById(R.id.oNhapBenChiuKhoanBoiThuong))
                        .setText(new String[]{"Tiệm giặt", "Shipper", "Nền tảng", "Không bồi thường"}[idx])));

        findViewById(R.id.luuPhuongAnXuLy).setOnClickListener(v -> save(db));
        findViewById(R.id.yeuCauBoSungBangChung).setOnClickListener(v -> {
            if (ticket == null) { noTicket(); return; }
            db.replySupportTicket(ticket.id, SupportTicket.STATUS_IN_PROGRESS,
                    "Admin cần thêm ảnh/bằng chứng để xác minh. Vui lòng bổ sung trong mục Theo dõi khiếu nại.");
            db.addAdminLog("SUPPORT", "Yêu cầu bổ sung " + ticket.ticketCode, ticket.title);
            Toast.makeText(this, "Đã gửi yêu cầu bổ sung cho " + ticket.senderName, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private SupportTicket resolveTicket(AppDatabaseHelper db) {
        if (selectedTicketId > 0) {
            SupportTicket t = db.getSupportTicketById(selectedTicketId);
            if (t != null) return t;
        }
        for (SupportTicket t : db.getAllSupportTickets()) {
            boolean complaint = t.category != null && t.category.toLowerCase(Locale.ROOT).contains("khiếu");
            if (complaint && !SupportTicket.STATUS_RESOLVED.equals(t.status)) return t;
        }
        return null;
    }

    private void bindTicket(AppDatabaseHelper db) {
        TextView header = findViewById(R.id.kn0008Gh211100302);
        TextView badge = findViewById(R.id.dangXacMinh);
        TextView desc = findViewById(R.id.moTaKhieuNai);
        if (ticket == null) {
            header.setText("Không có khiếu nại đang mở");
            badge.setText("TRỐNG");
            if (desc != null) desc.setText("Hiện chưa có phiếu khiếu nại cần xử lý bồi thường.");
            ((TextView) findViewById(R.id.n70000d)).setText("—");
            ((TextView) findViewById(R.id.n200000d)).setText("—");
            return;
        }
        header.setText(ticket.ticketCode + " · " + ticket.title);
        badge.setText(ticket.getStatusLabel());
        if (desc != null) desc.setText(ticket.category != null ? ticket.category : "");
        Order order = null;
        for (Order o : db.getAllOrders()) {
            if (o.orderCode != null && o.orderCode.equals(ticket.orderCode)) { order = o; break; }
        }
        ((TextView) findViewById(R.id.n70000d)).setText(order != null ? AdminList.money(order.totalPrice) : "—");
        ((TextView) findViewById(R.id.yeuCauTuKhach2)).setText("Người gửi");
        ((TextView) findViewById(R.id.n200000d)).setText(ticket.senderName);
    }

    private void save(AppDatabaseHelper db) {
        if (ticket == null) { noTicket(); return; }
        String conclusion = val(R.id.oNhapKetLuanTrachNhiem);
        String amount = val(R.id.oNhapMucBoiThuongDeXuat);
        String party = ((TextView) findViewById(R.id.oNhapBenChiuKhoanBoiThuong)).getText().toString().trim();
        String note = val(R.id.oNhapGhiChuQuyetDinh);
        if (conclusion.isEmpty() || "Chờ kết luận".equals(party)) {
            Toast.makeText(this, "Nhập kết luận và chọn bên chịu bồi thường", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder reply = new StringBuilder("Kết luận: ").append(conclusion);
        if (!"Không bồi thường".equals(party)) {
            reply.append("\nBồi thường: ").append(amount.isEmpty() ? "theo thoả thuận" : amount).append(" · Bên chịu: ").append(party);
        } else {
            reply.append("\nKhông đủ căn cứ bồi thường.");
        }
        if (!note.isEmpty()) reply.append("\n").append(note);

        XanhModalSheet.showConfirm(this, R.drawable.ic_shield_check_teal, false,
                "Chốt và đóng " + ticket.ticketCode + "?", reply.toString(), "Chốt & gửi khách", () -> {
                    db.replySupportTicket(ticket.id, SupportTicket.STATUS_RESOLVED, reply.toString());
                    db.addAdminLog("SUPPORT", "Chốt bồi thường " + ticket.ticketCode, party + " · " + amount);
                    selectedTicketId = -1;
                    Toast.makeText(this, "Đã chốt và thông báo cho " + ticket.senderName, Toast.LENGTH_SHORT).show();
                    finish();
                }, "Xem lại");
    }

    private void noTicket() {
        Toast.makeText(this, "Không có khiếu nại đang mở", Toast.LENGTH_SHORT).show();
    }

    private String val(int id) {
        EditText e = findViewById(id);
        return e == null ? "" : e.getText().toString().trim();
    }
}
