package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.SupportTicket;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * KH25 · Theo dõi khiếu nại.
 * Timeline phản ánh trạng thái thật (MỚI → ĐANG XỬ LÝ → ĐÃ XỬ LÝ), hiện phản hồi Admin,
 * cho phép gửi bổ sung (ghi vào ticket + báo Admin).
 */
public class Kh25Activity extends AppCompatActivity {

    private static final int AMBER_TEXT = 0xFF8A5A00;

    private SupportTicket ticket;
    private int attachCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_complaint_tracking);
        Flow.bindCommon(this);
        findViewById(R.id.back).setOnClickListener(v -> Flow.navigateBack(this));

        findViewById(R.id.btnNewComplaint).setOnClickListener(v -> Flow.openScreen(this, "KH10"));
        findViewById(R.id.btnNewComplaint2).setOnClickListener(v -> Flow.openScreen(this, "KH10"));

        SupportDispatcher.bindTrigger(this, R.id.btnContact, "CUSTOMER",
                "Nhắn bộ phận hỗ trợ", "Tin nhắn chuyển thẳng tới Admin phụ trách khiếu nại.",
                "Hỗ trợ", null);

        TextView btnDoc = findViewById(R.id.btnAddDoc);
        btnDoc.setOnClickListener(v -> {
            if (attachCount >= 5) {
                Toast.makeText(this, "Tối đa 5 tệp bổ sung", Toast.LENGTH_SHORT).show();
                return;
            }
            attachCount++;
            btnDoc.setText("＋ Ảnh (" + attachCount + ")");
        });

        findViewById(R.id.btnSendMore).setOnClickListener(v -> sendMore());
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        int userId = SessionManager.ensureCustomerSession(this);
        ticket = AppDatabaseHelper.getInstance(this).getLatestComplaintByUser(userId);
        boolean has = ticket != null;
        findViewById(R.id.emptyCard).setVisibility(has ? View.GONE : View.VISIBLE);
        findViewById(R.id.ticketBlock).setVisibility(has ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnContact).setVisibility(has ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnNewComplaint2).setVisibility(has ? View.VISIBLE : View.GONE);
        if (!has) return;

        text(R.id.tvTicketCode, ticket.ticketCode);
        text(R.id.tvTicketTitle, ticket.title);
        text(R.id.tvTicketMeta, "Gửi lúc " + ticket.createdAt
                + (ticket.updatedAt != null && !ticket.updatedAt.equals(ticket.createdAt) ? " · Cập nhật " + ticket.updatedAt : ""));

        String status = ticket.status == null ? SupportTicket.STATUS_NEW : ticket.status;
        TextView badge = findViewById(R.id.tvStatusBadge);
        badge.setText(ticket.getStatusLabel());
        if (SupportTicket.STATUS_RESOLVED.equals(status)) {
            badge.setBackgroundResource(R.drawable.bg_teal_dark_r15);
            badge.setTextColor(getColor(R.color.surface_card));
        } else if (SupportTicket.STATUS_IN_PROGRESS.equals(status)) {
            badge.setBackgroundResource(R.drawable.bg_mint_soft_r14);
            badge.setTextColor(getColor(R.color.brand_800));
        } else {
            badge.setBackgroundResource(R.drawable.bg_amber_soft_r15);
            badge.setTextColor(AMBER_TEXT);
        }

        // Bước 1 luôn xong; bước 2 xong khi đã xử lý, đang chạy khi IN_PROGRESS; bước 3 xong khi RESOLVED.
        int stage = SupportTicket.STATUS_RESOLVED.equals(status) ? 3
                : SupportTicket.STATUS_IN_PROGRESS.equals(status) ? 2 : 1;
        String firstLine = ticket.content == null ? "" : ticket.content.split("\n")[0];
        text(R.id.stepSub1, ticket.createdAt + " · " + firstLine);
        styleStep(1, true, false);
        styleStep(2, stage >= 3, stage == 2);
        styleStep(3, stage >= 3, false);
        text(R.id.stepSub2, stage == 1 ? "Chờ Admin tiếp nhận và kiểm tra ảnh bàn giao."
                : "Kiểm tra ảnh lấy đồ, ảnh nhập tiệm, QC và lịch sử bàn giao.");
        text(R.id.stepSub3, stage >= 3 ? "Admin đã kết luận và đóng yêu cầu." : "Kết quả sẽ hiển thị tại đây.");

        boolean hasReply = ticket.adminReply != null && !ticket.adminReply.trim().isEmpty();
        findViewById(R.id.replyCard).setVisibility(hasReply ? View.VISIBLE : View.GONE);
        if (hasReply) {
            text(R.id.tvReply, ticket.adminReply.trim());
            text(R.id.tvReplyTime, "Cập nhật " + ticket.updatedAt);
        }
    }

    private void styleStep(int n, boolean done, boolean active) {
        int dotId = n == 1 ? R.id.stepDot1 : n == 2 ? R.id.stepDot2 : R.id.stepDot3;
        int titleId = n == 1 ? R.id.stepTitle1 : n == 2 ? R.id.stepTitle2 : R.id.stepTitle3;
        TextView dot = findViewById(dotId);
        TextView title = findViewById(titleId);
        if (done) {
            dot.setText("✓");
            dot.setBackgroundResource(R.drawable.bg_teal_dark_r15);
            dot.setTextColor(getColor(R.color.surface_card));
            title.setTextColor(getColor(R.color.text_primary));
        } else if (active) {
            dot.setText(String.valueOf(n));
            dot.setBackgroundResource(R.drawable.bg_mint_soft_r14);
            dot.setTextColor(getColor(R.color.brand_800));
            title.setTextColor(getColor(R.color.brand_800));
        } else {
            dot.setText(String.valueOf(n));
            dot.setBackgroundResource(R.drawable.bg_segmented_unselected);
            dot.setTextColor(getColor(R.color.text_tertiary));
            title.setTextColor(getColor(R.color.text_tertiary));
        }
    }

    private void sendMore() {
        if (ticket == null) return;
        EditText et = findViewById(R.id.etMore);
        String note = et.getText().toString().trim();
        if (note.isEmpty() && attachCount == 0) {
            Toast.makeText(this, "Nhập nội dung hoặc thêm ảnh để bổ sung", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean ok = AppDatabaseHelper.getInstance(this).appendSupportTicketNote(ticket.id, note, attachCount);
        if (!ok) {
            Toast.makeText(this, "Gửi bổ sung không thành công", Toast.LENGTH_SHORT).show();
            return;
        }
        et.setText("");
        attachCount = 0;
        ((TextView) findViewById(R.id.btnAddDoc)).setText("＋ Ảnh (0)");
        Toast.makeText(this, "Đã gửi bổ sung tới Admin", Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void text(int id, String value) { ((TextView) findViewById(id)).setText(value); }
}
