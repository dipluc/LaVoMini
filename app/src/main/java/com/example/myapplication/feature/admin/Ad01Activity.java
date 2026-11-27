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

    /** 0 hôm nay, 1 bảy ngày, 2 khu vực Bình Thạnh. */
    private int period = 0;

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

        View.OnClickListener openLiveMap = v -> {
            android.content.Intent intent = new android.content.Intent(this, AdminOperationsMapActivity.class);
            intent.putExtra(AdminOperationsMapActivity.EXTRA_PERIOD, period);
            startActivity(intent);
        };
        View mapCard = findViewById(R.id.cardBanDoVanHanh);
        if (mapCard != null) mapCard.setOnClickListener(openLiveMap);
        View mapImg = findViewById(R.id.banDoVanHanhMinhHoa);
        if (mapImg != null) mapImg.setOnClickListener(openLiveMap);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.homNay, R.id.n7Ngay, R.id.binhThanh},
                new int[]{R.id.homNay2, R.id.n7Ngay2, R.id.binhThanh2},
                0,
                idx -> { period = idx; refreshDashboard(); });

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
                    ? ("Mở hộp thư · " + openTickets + " chờ xử lý")
                    : "Mở hộp thư hỗ trợ");
        }

        // Cập nhật thẻ "Cần xử lý ngay" với tin mới nhất từ các vai trò
        TextView tvWarnMeta = findViewById(R.id.canhBaoVanHanh);
        TextView tvWarnTitle = findViewById(R.id.canXuLyNgay2);
        if (tvWarnMeta != null) {
            tvWarnMeta.setText(newTickets > 0
                    ? ("HỖ TRỢ · " + newTickets + " TIN MỚI")
                    : (openTickets > 0 ? "HỖ TRỢ · ĐANG XỬ LÝ" : "HỘP THƯ HỖ TRỢ"));
        }
        View supportCard = findViewById(R.id.canXuLyNgay);
        if (supportCard != null) supportCard.setBackgroundResource(openTickets > 0
                ? R.drawable.bg_amber_soft_r15 : R.drawable.bg_mint_soft_r15);
        ImageView supportIcon = findViewById(R.id.adminSupportIcon);
        if (supportIcon != null) {
            supportIcon.setImageResource(openTickets > 0
                    ? R.drawable.ic_warning_triangle_amber : R.drawable.ic_account_mailbox);
            supportIcon.setImageTintList(null);
        }
        if (tvWarnMeta != null) tvWarnMeta.setTextColor(ContextCompat.getColor(this,
                openTickets > 0 ? R.color.text_warning : R.color.brand_800));
        if (tvWarnTitle != null) {
            SupportTicket latest = null;
            for (SupportTicket t : tickets) {
                if (!SupportTicket.STATUS_RESOLVED.equals(t.status)) {
                    latest = t;
                    break;
                }
            }
                        if (latest != null) {
                tvWarnTitle.setText("[" + latest.getRoleLabel() + "] " + latest.title);
            } else {
                tvWarnTitle.setText("Không có yêu cầu chờ xử lý");
            }
        }

        // Số liệu thật theo kỳ đang chọn.
        List<Order> scoped = new java.util.ArrayList<>();
        for (Order o : db.getAllOrders()) {
            if (inPeriod(o)) scoped.add(o);
        }
        int running = 0, completed = 0, cancelled = 0, revenue = 0;
        for (Order o : scoped) {
            if ("COMPLETED".equalsIgnoreCase(o.status)) { completed++; revenue += o.totalPrice; }
            else if ("CANCELLED".equalsIgnoreCase(o.status)) cancelled++;
            else running++;
        }
        int openShops = 0, totalShops = 0;
        for (com.example.myapplication.core.database.Shop sh : db.getAllShops()) {
            if (period == 2 && (sh.address == null || !sh.address.contains("Bình Thạnh"))) continue;
            totalShops++;
            if ("OPEN".equalsIgnoreCase(sh.status)) openShops++;
        }
        int activeShippers = 0, totalShippers = 0;
        for (com.example.myapplication.core.database.User u : db.getUsersByRole("SHIPPER")) {
            totalShippers++;
            if ("APPROVED".equals(db.getApprovalStatus(u.id))) activeShippers++;
        }
        int pendingPartners = db.getPendingPartners().size();

        String today = new java.text.SimpleDateFormat("dd/MM", java.util.Locale.US).format(new java.util.Date());
        String[] heroes = {"Vận hành ngày " + today, "Tổng hợp 7 ngày gần nhất", "Khu vực Bình Thạnh"};
        setText(R.id.vanHanhNgay2311, heroes[period]);
        setText(R.id.n60Don5CuaHangHoatDong, scoped.size() + " đơn · " + openShops + "/" + totalShops + " cửa hàng đang mở");
        setText(R.id.moTaBanDoVanHanh, scoped.isEmpty() && totalShops == 0
                ? "Chưa có dữ liệu · Chạm để mở bản đồ"
                : scoped.size() + " đơn · " + openShops + " tiệm · Chạm xem bản đồ");
        setText(R.id.n42162, completed + " / " + running + " / " + cancelled);
        setText(R.id.n4410000d, String.format(java.util.Locale.US, "%,dđ", revenue).replace(',', '.'));
        setText(R.id.shipperTrucTuyen2, "Shipper đang hoạt động");
        setText(R.id.n45, activeShippers + " / " + totalShippers);
        setText(R.id.n3HoSo, pendingPartners + " hồ sơ");
    }

    /** Đơn có thuộc kỳ đang xem không (ngày lưu dạng dd/MM HH:mm hoặc "Hôm nay"/"Vừa xong"). */
    private boolean inPeriod(Order o) {
        if (period == 2) {
            String a = (o.pickupAddress == null ? "" : o.pickupAddress) + " " + (o.deliveryAddress == null ? "" : o.deliveryAddress);
            return a.contains("Bình Thạnh");
        }
        String c = o.createdAt == null ? "" : o.createdAt.trim();
        if (c.startsWith("Hôm nay") || c.startsWith("Vừa xong")) return true;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{1,2})/(\\d{1,2})").matcher(c);
        if (!m.find()) return period == 1;
        java.util.Calendar now = java.util.Calendar.getInstance();
        java.util.Calendar d = java.util.Calendar.getInstance();
        d.set(java.util.Calendar.DAY_OF_MONTH, Integer.parseInt(m.group(1)));
        d.set(java.util.Calendar.MONTH, Integer.parseInt(m.group(2)) - 1);
        if (d.after(now)) d.add(java.util.Calendar.YEAR, -1);
        long days = (now.getTimeInMillis() - d.getTimeInMillis()) / 86400000L;
        return period == 0 ? days == 0 : days >= 0 && days < 7;
    }

    private void setText(int id, String value) {
        TextView t = findViewById(id);
        if (t != null) t.setText(value);
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
