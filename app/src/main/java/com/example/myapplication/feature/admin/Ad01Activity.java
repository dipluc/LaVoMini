package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.SupportTicket;
import com.example.myapplication.core.navigation.Flow;

import java.util.List;

/**
 * AD01 · Tổng quan quản trị.
 * Hiển thị số liệu thời gian thực và hàng đợi tin nhắn hỗ trợ / khiếu nại gửi từ các vai trò.
 */
public class Ad01Activity extends AppCompatActivity {

    private static final int TAG_ADMIN_INBOX_PILL = 0x7F0A9902;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        attachTopBarInboxButton();

        // Mở hộp thư Hỗ trợ & Khiếu nại (AD07) từ nút chính & thẻ cảnh báo
        View btnQueue = findViewById(R.id.moHangDoiDieuPhoi);
        if (btnQueue != null) {
            btnQueue.setOnClickListener(v -> Flow.openScreen(this, "AD07"));
        }
        View cardUrgent = findViewById(R.id.canXuLyNgay);
        if (cardUrgent != null) {
            cardUrgent.setOnClickListener(v -> Flow.openScreen(this, "AD07"));
        }

        // Các nút điều hướng nhanh trên Dashboard Admin
        Flow.bindScreen(this, R.id.duyetDoiTac, "AD02");
        Flow.bindScreen(this, R.id.doiSoat, "AD10");
        Flow.bindScreen(this, R.id.cauHinh, "AD09");
        Flow.bindScreen(this, R.id.hoSoCanDuyet, "AD02");

        Flow.bindSegmentedBar(this,
                new int[]{R.id.homNay, R.id.n7Ngay, R.id.binhThanh},
                new int[]{R.id.homNay2, R.id.n7Ngay2, R.id.binhThanh2},
                0,
                idx -> {
                    TextView tvHero = findViewById(R.id.vanHanhNgay2311);
                    TextView tvHeroSub = findViewById(R.id.n60Don5CuaHangHoatDong);
                    TextView tvRev = findViewById(R.id.n4410000d);
                    TextView tvShip = findViewById(R.id.n45);
                    if (idx == 0) {
                        if (tvHero != null) tvHero.setText("Vận hành ngày 23/11");
                        if (tvHeroSub != null) tvHeroSub.setText("60 đơn · 5 cửa hàng hoạt động");
                        if (tvRev != null) tvRev.setText("4.410.000đ");
                        if (tvShip != null) tvShip.setText("4 / 5");
                    } else if (idx == 1) {
                        if (tvHero != null) tvHero.setText("Tổng hợp 7 ngày (17–23/11)");
                        if (tvHeroSub != null) tvHeroSub.setText("360 đơn hoàn tất · 5 cửa hàng đối tác");
                        if (tvRev != null) tvRev.setText("37.800.000đ");
                        if (tvShip != null) tvShip.setText("5 / 5");
                    } else {
                        if (tvHero != null) tvHero.setText("Khu vực Bình Thạnh");
                        if (tvHeroSub != null) tvHeroSub.setText("34 đơn hôm nay · 3 cửa hàng trọng điểm");
                        if (tvRev != null) tvRev.setText("2.680.000đ");
                        if (tvShip != null) tvShip.setText("3 / 3");
                    }
                });

        refreshDashboard();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDashboard();
    }

    private void attachTopBarInboxButton() {
        View topBarView = findViewById(R.id.topBar);
        if (!(topBarView instanceof ConstraintLayout)) return;
        ConstraintLayout topBar = (ConstraintLayout) topBarView;
        if (topBar.findViewById(TAG_ADMIN_INBOX_PILL) != null) return;

        LinearLayout pill = new LinearLayout(this);
        pill.setId(TAG_ADMIN_INBOX_PILL);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackgroundResource(R.drawable.bg_mint_soft_r15);
        pill.setPadding(dp(10), dp(6), dp(12), dp(6));

        ImageView icon = new ImageView(this);
        int iconSize = dp(18);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSize, iconSize);
        iconLp.rightMargin = dp(5);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImageResource(R.drawable.ic_account_mailbox);
        pill.addView(icon, iconLp);

        TextView label = new TextView(this);
        label.setId(android.R.id.text1);
        label.setText("Hộp thư");
        label.setTextSize(12f);
        label.setTypeface(ResourcesCompat.getFont(this, R.font.inter_semibold));
        label.setTextColor(ContextCompat.getColor(this, R.color.brand_800));
        label.setIncludeFontPadding(false);
        pill.addView(label);

        topBar.addView(pill, new ConstraintLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ConstraintSet cs = new ConstraintSet();
        cs.clone(topBar);
        cs.connect(TAG_ADMIN_INBOX_PILL, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END, dp(16));
        if (topBar.findViewById(R.id.back) != null) {
            cs.connect(TAG_ADMIN_INBOX_PILL, ConstraintSet.TOP, R.id.back, ConstraintSet.TOP);
            cs.connect(TAG_ADMIN_INBOX_PILL, ConstraintSet.BOTTOM, R.id.back, ConstraintSet.BOTTOM);
        } else {
            cs.connect(TAG_ADMIN_INBOX_PILL, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, dp(36));
        }
        cs.applyTo(topBar);

        pill.setOnClickListener(v -> Flow.openScreen(this, "AD07"));
    }

    private void refreshDashboard() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int newTickets = db.countSupportTicketsByStatus(SupportTicket.STATUS_NEW);
        int openTickets = db.countOpenSupportTickets();
        List<SupportTicket> tickets = db.getAllSupportTickets();

        // Cập nhật badge trên topBar
        View pill = findViewById(TAG_ADMIN_INBOX_PILL);
        if (pill != null) {
            TextView tv = pill.findViewById(android.R.id.text1);
            if (tv != null) {
                tv.setText(newTickets > 0 ? ("Hộp thư (" + newTickets + ")") : "Hộp thư");
            }
        }

        // Cập nhật nút mở hàng đợi hỗ trợ
        TextView btnQueue = findViewById(R.id.moHangDoiDieuPhoi);
        if (btnQueue != null) {
            btnQueue.setText(openTickets > 0
                    ? ("Mở hộp thư hỗ trợ (" + openTickets + " chờ xử lý)")
                    : "Mở hộp thư hỗ trợ & khiếu nại");
        }

        // Cập nhật thẻ "Cần xử lý ngay" với tin mới nhất từ các vai trò
        TextView tvWarnMeta = findViewById(R.id.canhBaoVanHanh);
        TextView tvWarnTitle = findViewById(R.id.canXuLyNgay2);
        if (tvWarnMeta != null) {
            tvWarnMeta.setText(newTickets > 0
                    ? ("TIN HỖ TRỢ MỚI · " + newTickets + " CHỜ TIẾP NHẬN")
                    : "HỘP THƯ HỖ TRỢ ĐÃ CẬP NHẬT");
        }
        if (tvWarnTitle != null) {
            SupportTicket latest = null;
            for (SupportTicket t : tickets) {
                if (!SupportTicket.STATUS_RESOLVED.equals(t.status)) {
                    latest = t;
                    break;
                }
            }
            if (latest == null && !tickets.isEmpty()) {
                latest = tickets.get(0);
            }
            if (latest != null) {
                tvWarnTitle.setText("[" + latest.getRoleLabel() + "] " + latest.title);
            } else {
                tvWarnTitle.setText("Chưa có tin hỗ trợ nào cần xử lý");
            }
        }

        // Cập nhật số liệu đơn hàng thực tế từ SQLite
        List<Order> allOrders = db.getAllOrders();
        int running = 0, completed = 0, cancelled = 0;
        for (Order o : allOrders) {
            if ("COMPLETED".equalsIgnoreCase(o.status)) completed++;
            else if ("CANCELLED".equalsIgnoreCase(o.status)) cancelled++;
            else running++;
        }
        TextView tvOrderRatio = findViewById(R.id.n42162);
        if (tvOrderRatio != null && !allOrders.isEmpty()) {
            tvOrderRatio.setText(completed + " / " + running + " / " + cancelled);
        }
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
