package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.SupportTicket;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;

import java.util.List;

/**
 * KH25 · Theo dõi khiếu nại.
 * Hiển thị trạng thái & phản hồi mới nhất từ Admin và cho phép gửi bổ sung tới Admin.
 */
public class Kh25Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_complaint_tracking);

        Flow.bindCommon(this);

        View btnSuppInfo = findViewById(R.id.guiThongTinBoSung);
        if (btnSuppInfo != null) {
            btnSuppInfo.setOnClickListener(v -> {
                TextView tvAdditional = findViewById(R.id.oNhapBoSungThongTin);
                String prefill = tvAdditional != null ? tvAdditional.getText().toString() : "";
                SupportDispatcher.showComposer(
                        this,
                        "CUSTOMER",
                        "Gửi bổ sung tới Admin",
                        "Bổ sung thông tin để Admin hoàn tất xác minh khiếu nại.",
                        "Khiếu nại",
                        "",
                        prefill,
                        this::refreshLatestTicket
                );
            });
        }

        SupportDispatcher.bindTrigger(
                this,
                R.id.nhanBoPhanHoTro,
                "CUSTOMER",
                "Nhắn bộ phận hỗ trợ Admin",
                "Tin nhắn sẽ chuyển trực tiếp tới Admin phụ trách khiếu nại.",
                "Hỗ trợ",
                ""
        );

        View btnAddDoc = findViewById(R.id.boSungAnhHoacTaiLieu);
        if (btnAddDoc != null) {
            btnAddDoc.setOnClickListener(v ->
                    Toast.makeText(this, "Đã chọn ảnh/tài liệu bổ sung", Toast.LENGTH_SHORT).show());
        }

        refreshLatestTicket();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshLatestTicket();
    }

    private void refreshLatestTicket() {
        int userId = SessionManager.ensureCustomerSession(this);
        List<SupportTicket> tickets = AppDatabaseHelper.getInstance(this).getSupportTicketsByUser(userId);
        if (tickets.isEmpty()) return;

        SupportTicket latest = tickets.get(0);
        TextView tvBadge = findViewById(R.id.chuaCoKetLuan);
        TextView tvTitle = findViewById(R.id.yeuCauDangDuocXacMinh2);
        TextView tvStep1Sub = findViewById(R.id.n23110840PhanAnhAoBiRach);
        TextView tvResultTitle = findViewById(R.id.thongBaoKetQua2);
        TextView tvResultDesc = findViewById(R.id.ketLuanTrachNhiemVaPhuongAnXuLySeHienThi);

        if (tvBadge != null) {
            tvBadge.setText(latest.ticketCode + " · " + latest.getStatusLabel());
        }
        if (tvTitle != null) {
            tvTitle.setText(latest.title);
        }
        if (tvStep1Sub != null) {
            tvStep1Sub.setText(latest.createdAt + " · " + latest.content);
        }
        if (tvResultTitle != null) {
            tvResultTitle.setText(SupportTicket.STATUS_RESOLVED.equals(latest.status)
                    ? "✓ Admin đã xử lý & đóng yêu cầu"
                    : "● Trạng thái hiện tại: " + latest.getStatusLabel());
        }
        if (tvResultDesc != null && latest.adminReply != null && !latest.adminReply.trim().isEmpty()) {
            tvResultDesc.setText("Admin phản hồi: " + latest.adminReply);
        }
    }
}
