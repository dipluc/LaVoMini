package com.example.myapplication.feature.admin;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.SupportTicket;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * AD07 · Hộp thư Hỗ trợ & Khiếu nại của Admin.
 * Nhận toàn bộ tin nhắn hỗ trợ / sự cố / khiếu nại từ mọi vai trò (plan) và cho phép Admin phản hồi trực tiếp.
 */
public class Ad07Activity extends AppCompatActivity {

    private String statusFilter = "ALL"; // ALL, NEW, IN_PROGRESS, RESOLVED
    private String roleFilter = "ALL";   // ALL, CUSTOMER, SHIPPER, SHOP, STAFF, AUTH

    private LinearLayout tabAll, tabNew, tabInProgress, tabResolved;
    private TextView tabAllText, tabNewText, tabInProgressText, tabResolvedText;
    private TextView tvCountNew, tvCountInProgress, tvCountTotal;
    private LinearLayout roleFilterContainer;
    private LinearLayout listContainer;
    private List<SupportTicket> visibleTickets = new ArrayList<>();

    private final String[][] roleFilters = {
            {"ALL", "Tất cả vai trò"},
            {"CUSTOMER", "Khách hàng"},
            {"SHIPPER", "Shipper"},
            {"SHOP", "Chủ tiệm"},
            {"STAFF", "Nhân viên"},
            {"AUTH", "Tài khoản"}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_support_inbox);

        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        tabAll = findViewById(R.id.tabTatCa);
        tabNew = findViewById(R.id.moi);
        tabInProgress = findViewById(R.id.dangXacMinh);
        tabResolved = findViewById(R.id.daDong);

        tabAllText = findViewById(R.id.tabTatCaText);
        tabNewText = findViewById(R.id.moi2);
        tabInProgressText = findViewById(R.id.dangXacMinh2);
        tabResolvedText = findViewById(R.id.daDong2);

        tvCountNew = findViewById(R.id.n1);
        tvCountInProgress = findViewById(R.id.n2);
        tvCountTotal = findViewById(R.id.n12);

        roleFilterContainer = findViewById(R.id.roleFilterContainer);
        listContainer = findViewById(R.id.supportTicketListContainer);

        setupStatusTabs();
        setupRoleChips();
        setupPrimaryButton();
        refreshInbox();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshInbox();
    }

    private void setupStatusTabs() {
        if (tabAll != null) tabAll.setOnClickListener(v -> selectStatus("ALL"));
        if (tabNew != null) tabNew.setOnClickListener(v -> selectStatus(SupportTicket.STATUS_NEW));
        if (tabInProgress != null) tabInProgress.setOnClickListener(v -> selectStatus(SupportTicket.STATUS_IN_PROGRESS));
        if (tabResolved != null) tabResolved.setOnClickListener(v -> selectStatus(SupportTicket.STATUS_RESOLVED));
    }

    private void selectStatus(String status) {
        statusFilter = status;
        updateTabVisuals();
        refreshInbox();
    }

    private void updateTabVisuals() {
        int activeText = ContextCompat.getColor(this, R.color.surface_card);
        int inactiveText = ContextCompat.getColor(this, R.color.text_tertiary);

        LinearLayout[] tabs = {tabAll, tabNew, tabInProgress, tabResolved};
        TextView[] labels = {tabAllText, tabNewText, tabInProgressText, tabResolvedText};
        String[] keys = {"ALL", SupportTicket.STATUS_NEW, SupportTicket.STATUS_IN_PROGRESS, SupportTicket.STATUS_RESOLVED};

        for (int i = 0; i < tabs.length; i++) {
            boolean active = keys[i].equals(statusFilter);
            if (tabs[i] != null) {
                tabs[i].setBackgroundResource(active ? R.drawable.bg_teal_dark_r15 : 0);
            }
            if (labels[i] != null) {
                labels[i].setTextColor(active ? activeText : inactiveText);
                labels[i].setTypeface(font(active ? R.font.inter_semibold : R.font.inter_medium));
            }
        }
    }

    private void setupRoleChips() {
        if (roleFilterContainer == null) return;
        roleFilterContainer.removeAllViews();

        for (int i = 0; i < roleFilters.length; i++) {
            String key = roleFilters[i][0];
            String label = roleFilters[i][1];
            boolean selected = key.equals(roleFilter);

            TextView chip = new TextView(this);
            chip.setText(label);
            chip.setTextSize(11.5f);
            chip.setTypeface(font(selected ? R.font.inter_semibold : R.font.inter_medium));
            chip.setTextColor(ContextCompat.getColor(this,
                    selected ? R.color.surface_card : R.color.brand_800));
            chip.setPadding(dp(12), dp(7), dp(12), dp(7));
            chip.setBackground(pillDrawable(
                    ContextCompat.getColor(this, selected ? R.color.brand_800 : R.color.surface_card),
                    ContextCompat.getColor(this, selected ? R.color.brand_800 : R.color.surface_input_border),
                    16
            ));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = dp(8);

            chip.setOnClickListener(v -> {
                roleFilter = key;
                setupRoleChips();
                refreshInbox();
            });
            roleFilterContainer.addView(chip, lp);
        }
    }

    private void setupPrimaryButton() {
        View btnOpenNewest = findViewById(R.id.moHoSoKhieuNai);
        if (btnOpenNewest != null) {
            btnOpenNewest.setOnClickListener(v -> {
                if (visibleTickets.isEmpty()) {
                    Toast.makeText(this, "Không có yêu cầu nào trong mục đang lọc", Toast.LENGTH_SHORT).show();
                    return;
                }
                SupportTicket target = visibleTickets.get(0);
                for (SupportTicket t : visibleTickets) {
                    if (!SupportTicket.STATUS_RESOLVED.equals(t.status)) {
                        target = t;
                        break;
                    }
                }
                openTicketDetail(target);
            });
        }
    }

    private void refreshInbox() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int newCount = db.countSupportTicketsByStatus(SupportTicket.STATUS_NEW);
        int inProgressCount = db.countSupportTicketsByStatus(SupportTicket.STATUS_IN_PROGRESS);
        int totalCount = db.countSupportTicketsByStatus("ALL");

        if (tvCountNew != null) tvCountNew.setText(String.valueOf(newCount));
        if (tvCountInProgress != null) tvCountInProgress.setText(String.valueOf(inProgressCount));
        if (tvCountTotal != null) tvCountTotal.setText(String.valueOf(totalCount));

        List<SupportTicket> byStatus = db.getSupportTicketsByStatus(statusFilter);
        visibleTickets = new ArrayList<>();
        for (SupportTicket t : byStatus) {
            if ("ALL".equals(roleFilter) || roleFilter.equalsIgnoreCase(t.senderRole)) {
                visibleTickets.add(t);
            }
        }

        renderTicketCards();
    }

    private void renderTicketCards() {
        if (listContainer == null) return;
        listContainer.removeAllViews();

        if (visibleTickets.isEmpty()) {
            LinearLayout emptyBox = new LinearLayout(this);
            emptyBox.setOrientation(LinearLayout.VERTICAL);
            emptyBox.setGravity(Gravity.CENTER);
            emptyBox.setBackgroundResource(R.drawable.bg_white_r15);
            emptyBox.setPadding(dp(20), dp(28), dp(20), dp(28));

            TextView tvEmptyTitle = new TextView(this);
            tvEmptyTitle.setText("Chưa có tin hỗ trợ nào phù hợp");
            tvEmptyTitle.setTextSize(14f);
            tvEmptyTitle.setTypeface(font(R.font.inter_semibold));
            tvEmptyTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvEmptyTitle.setGravity(Gravity.CENTER);
            emptyBox.addView(tvEmptyTitle);

            TextView tvEmptySub = new TextView(this);
            tvEmptySub.setText("Khi Khách hàng, Shipper, Chủ tiệm hoặc Nhân viên gửi hỗ trợ, tin nhắn sẽ xuất hiện ngay tại đây.");
            tvEmptySub.setTextSize(12f);
            tvEmptySub.setTypeface(font(R.font.inter_regular));
            tvEmptySub.setTextColor(ContextCompat.getColor(this, R.color.text_tertiary));
            tvEmptySub.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = dp(6);
            emptyBox.addView(tvEmptySub, subLp);

            listContainer.addView(emptyBox);
            return;
        }

        for (int i = 0; i < visibleTickets.size(); i++) {
            SupportTicket t = visibleTickets.get(i);
            View card = buildTicketCard(t);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.topMargin = dp(10);
            listContainer.addView(card, lp);
        }
    }

    private View buildTicketCard(SupportTicket t) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_white_r15);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setElevation(dp(1));

        // Top meta row: [Role Badge] [Code · Time] ... [Status Badge]
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView roleBadge = new TextView(this);
        roleBadge.setText(t.getRoleLabel());
        roleBadge.setTextSize(10.5f);
        roleBadge.setTypeface(font(R.font.inter_semibold));
        int[] roleColors = roleBadgeColors(t.senderRole);
        roleBadge.setTextColor(roleColors[0]);
        roleBadge.setPadding(dp(8), dp(4), dp(8), dp(4));
        roleBadge.setBackground(pillDrawable(roleColors[1], roleColors[1], 10));
        topRow.addView(roleBadge);

        TextView meta = new TextView(this);
        meta.setText(t.ticketCode + " · " + t.createdAt);
        meta.setTextSize(11f);
        meta.setTypeface(font(R.font.inter_medium));
        meta.setTextColor(ContextCompat.getColor(this, R.color.text_tertiary));
        LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        metaLp.leftMargin = dp(8);
        topRow.addView(meta, metaLp);

        TextView statusBadge = new TextView(this);
        statusBadge.setText(t.getStatusLabel());
        statusBadge.setTextSize(10f);
        statusBadge.setTypeface(font(R.font.inter_semibold));
        int[] statusColors = statusBadgeColors(t.status);
        statusBadge.setTextColor(statusColors[0]);
        statusBadge.setPadding(dp(8), dp(4), dp(8), dp(4));
        statusBadge.setBackground(pillDrawable(statusColors[1], statusColors[1], 10));
        topRow.addView(statusBadge);

        card.addView(topRow);

        // Title
        TextView tvTitle = new TextView(this);
        tvTitle.setText(t.title);
        tvTitle.setTextSize(14.5f);
        tvTitle.setTypeface(font(R.font.inter_semibold));
        tvTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = dp(8);
        card.addView(tvTitle, titleLp);

        // Sender info + order code
        StringBuilder senderMeta = new StringBuilder();
        senderMeta.append("Từ: ").append(t.senderName);
        if (t.senderPhone != null && !t.senderPhone.trim().isEmpty()) {
            senderMeta.append(" · ").append(t.senderPhone);
        }
        if (t.orderCode != null && !t.orderCode.trim().isEmpty()) {
            senderMeta.append(" · Đơn ").append(t.orderCode);
        }
        TextView tvSender = new TextView(this);
        tvSender.setText(senderMeta.toString());
        tvSender.setTextSize(11.5f);
        tvSender.setTypeface(font(R.font.inter_medium));
        tvSender.setTextColor(ContextCompat.getColor(this, R.color.brand_800));
        LinearLayout.LayoutParams senderLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        senderLp.topMargin = dp(4);
        card.addView(tvSender, senderLp);

        // Message body
        if (t.content != null && !t.content.trim().isEmpty()) {
            TextView tvBody = new TextView(this);
            tvBody.setText(t.content);
            tvBody.setTextSize(12.5f);
            tvBody.setTypeface(font(R.font.inter_regular));
            tvBody.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            tvBody.setLineSpacing(dp(2), 1f);
            tvBody.setMaxLines(3);
            LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bodyLp.topMargin = dp(6);
            card.addView(tvBody, bodyLp);
        }

        // Admin reply preview if present
        if (t.adminReply != null && !t.adminReply.trim().isEmpty()) {
            TextView tvReply = new TextView(this);
            tvReply.setText("Phản hồi của Admin: " + t.adminReply);
            tvReply.setTextSize(12f);
            tvReply.setTypeface(font(R.font.inter_medium));
            tvReply.setTextColor(ContextCompat.getColor(this, R.color.brand_800));
            tvReply.setBackgroundResource(R.drawable.bg_mint_soft_r15);
            tvReply.setPadding(dp(10), dp(8), dp(10), dp(8));
            LinearLayout.LayoutParams replyLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            replyLp.topMargin = dp(8);
            card.addView(tvReply, replyLp);
        }

        card.setOnClickListener(v -> openTicketDetail(t));
        return card;
    }

    private void openTicketDetail(SupportTicket t) {
        StringBuilder details = new StringBuilder();
        details.append("Mã yêu cầu: ").append(t.ticketCode).append("\n");
        details.append("Vai trò gửi: ").append(t.getRoleLabel()).append("\n");
        details.append("Người gửi: ").append(t.senderName);
        if (t.senderPhone != null && !t.senderPhone.isEmpty()) {
            details.append(" (").append(t.senderPhone).append(")");
        }
        details.append("\n");
        if (t.orderCode != null && !t.orderCode.isEmpty()) {
            details.append("Mã đơn / hồ sơ: ").append(t.orderCode).append("\n");
        }
        details.append("Phân loại: ").append(t.category).append(" · ").append(t.getStatusLabel()).append("\n");
        details.append("Thời gian: ").append(t.createdAt).append("\n\n");
        details.append("Nội dung:\n").append(t.content);
        if (t.adminReply != null && !t.adminReply.trim().isEmpty()) {
            details.append("\n\nPhản hồi trước đó:\n").append(t.adminReply);
        }

        boolean isResolved = SupportTicket.STATUS_RESOLVED.equals(t.status);
        XanhModalSheet.showInfo(
                this,
                R.drawable.ic_support_3d,
                t.title,
                details.toString(),
                isResolved ? "Cập nhật phản hồi" : "Phản hồi & Đóng",
                () -> showReplyComposer(t, SupportTicket.STATUS_RESOLVED),
                isResolved ? "Đóng" : "Tiếp nhận xử lý",
                isResolved ? null : () -> showReplyComposer(t, SupportTicket.STATUS_IN_PROGRESS)
        );
    }

    private void showReplyComposer(SupportTicket t, String targetStatus) {
        boolean isClose = SupportTicket.STATUS_RESOLVED.equals(targetStatus);
        String sheetTitle = isClose ? ("Phản hồi & đóng " + t.ticketCode) : ("Tiếp nhận xử lý " + t.ticketCode);
        String btnLabel = isClose ? "Gửi phản hồi & đóng" : "Lưu & đang xử lý";
        String defaultReply = (t.adminReply != null && !t.adminReply.trim().isEmpty())
                ? t.adminReply
                : (isClose ? "Admin đã kiểm tra và xử lý hoàn tất yêu cầu của bạn."
                : "Admin đã tiếp nhận yêu cầu và đang xác minh với các bên liên quan.");

        XanhModalSheet.showForm(
                this,
                R.drawable.ic_support_3d,
                sheetTitle,
                "Phản hồi sẽ được gửi thông báo về tài khoản " + t.getRoleLabel() + " (" + t.senderName + ").",
                Collections.singletonList(new XanhModalSheet.FormField(
                        "Nội dung phản hồi từ Admin",
                        "Nhập phản hồi gửi tới người dùng...",
                        defaultReply,
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                        4)),
                btnLabel,
                (values, inputs) -> {
                    String reply = values.get(0);
                    if (reply.isEmpty()) {
                        inputs.get(0).setError("Vui lòng nhập nội dung phản hồi");
                        return false;
                    }
                    AppDatabaseHelper.getInstance(this).replySupportTicket(t.id, targetStatus, reply);
                    Toast.makeText(this,
                            "Đã cập nhật & gửi phản hồi cho " + t.senderName,
                            Toast.LENGTH_LONG).show();
                    refreshInbox();
                    return true;
                },
                null,
                null
        );
    }

    private int[] roleBadgeColors(String role) {
        if (role == null) return new int[]{Color.parseColor("#075058"), Color.parseColor("#E5F9F6")};
        switch (role.toUpperCase()) {
            case "SHIPPER":
                return new int[]{Color.parseColor("#0B6E4F"), Color.parseColor("#E6F7F0")};
            case "SHOP":
                return new int[]{Color.parseColor("#795315"), Color.parseColor("#FFF4DD")};
            case "STAFF":
                return new int[]{Color.parseColor("#3B499F"), Color.parseColor("#ECEEFF")};
            case "AUTH":
                return new int[]{Color.parseColor("#8B2635"), Color.parseColor("#FDECEF")};
            case "CUSTOMER":
            default:
                return new int[]{Color.parseColor("#075058"), Color.parseColor("#E5F9F6")};
        }
    }

    private int[] statusBadgeColors(String status) {
        if (SupportTicket.STATUS_RESOLVED.equalsIgnoreCase(status)) {
            return new int[]{Color.parseColor("#0B6E4F"), Color.parseColor("#E6F7F0")};
        }
        if (SupportTicket.STATUS_IN_PROGRESS.equalsIgnoreCase(status)) {
            return new int[]{Color.parseColor("#075058"), Color.parseColor("#DDF6F1")};
        }
        return new int[]{Color.parseColor("#B42318"), Color.parseColor("#FEE4E2")};
    }

    private GradientDrawable pillDrawable(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(radiusDp));
        d.setColor(fillColor);
        d.setStroke(dp(1), strokeColor);
        return d;
    }

    private Typeface font(int fontRes) {
        return ResourcesCompat.getFont(this, fontRes);
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
