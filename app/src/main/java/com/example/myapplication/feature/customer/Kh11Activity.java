package com.example.myapplication.feature.customer;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.NotificationItem;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Kh11Activity - Màn hình Thông báo (Tab "Thông báo" trên thanh điều hướng).
 */
public class Kh11Activity extends AppCompatActivity {

    private TextView tabTatCa;
    private TextView tabDonGiat;
    private TextView tabHeThong;

    private View cardNotif1;
    private View cardNotif2;
    private View cardNotif3;
    private View cardNotif4;

    private ImageView dotUnread1;
    private ImageView dotUnread2;
    private ImageView dotUnread3;
    private ImageView dotUnread4;

    private int currentTabIndex = 0;
    private List<NotificationItem> loadedNotifications = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_notifications);

        Flow.bindBottomNav(this, "NOTIFICATIONS");

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        View btnViewOrders = findViewById(R.id.xemDonDangGiat);
        if (btnViewOrders != null) {
            btnViewOrders.setOnClickListener(v -> {
                Intent intent = new Intent(this, Kh04Activity.class);
                startActivity(intent);
            });
        }

        initViews();
        setupTabs();
        loadNotificationsFromDatabase();
    }

    private void initViews() {
        tabTatCa = findViewById(R.id.tatCa);
        tabDonGiat = findViewById(R.id.donGiat);
        tabHeThong = findViewById(R.id.heThong);

        cardNotif1 = findViewById(R.id.shopDaChotGiaDonCuaBan);
        cardNotif2 = findViewById(R.id.shipperDaLayDo);
        cardNotif3 = findViewById(R.id.doDaGiaoThanhCong);
        cardNotif4 = findViewById(R.id.capNhatQuyenRiengTu);

        dotUnread1 = findViewById(R.id.dotUnread1);
        dotUnread2 = findViewById(R.id.dotUnread2);
        dotUnread3 = findViewById(R.id.dotUnread3);
        dotUnread4 = findViewById(R.id.dotUnread4);

        View btnMarkAllRead = findViewById(R.id.danhDauTatCaDaDoc);
        if (btnMarkAllRead != null) {
            btnMarkAllRead.setOnClickListener(v -> {
                int userId = SessionManager.ensureCustomerSession(this);
                AppDatabaseHelper.getInstance(this).markAllNotificationsRead(userId);
                for (NotificationItem item : loadedNotifications) {
                    item.isRead = true;
                }
                bindAllCards();
                Toast.makeText(this, "Đã đánh dấu tất cả thông báo là đã đọc", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void setupTabs() {
        if (tabTatCa != null) tabTatCa.setOnClickListener(v -> selectTab(0));
        if (tabDonGiat != null) tabDonGiat.setOnClickListener(v -> selectTab(1));
        if (tabHeThong != null) tabHeThong.setOnClickListener(v -> selectTab(2));
    }

    private void selectTab(int tabIndex) {
        currentTabIndex = tabIndex;
        int activeBg = R.drawable.bg_teal_dark_r15;
        int activeColor = ContextCompat.getColor(this, R.color.surface_card);
        int inactiveColor = ContextCompat.getColor(this, R.color.text_tertiary);

        if (tabTatCa != null) {
            tabTatCa.setBackground(null);
            tabTatCa.setTextColor(inactiveColor);
        }
        if (tabDonGiat != null) {
            tabDonGiat.setBackground(null);
            tabDonGiat.setTextColor(inactiveColor);
        }
        if (tabHeThong != null) {
            tabHeThong.setBackground(null);
            tabHeThong.setTextColor(inactiveColor);
        }

        if (tabIndex == 0 && tabTatCa != null) {
            tabTatCa.setBackgroundResource(activeBg);
            tabTatCa.setTextColor(activeColor);
        } else if (tabIndex == 1 && tabDonGiat != null) {
            tabDonGiat.setBackgroundResource(activeBg);
            tabDonGiat.setTextColor(activeColor);
        } else if (tabIndex == 2 && tabHeThong != null) {
            tabHeThong.setBackgroundResource(activeBg);
            tabHeThong.setTextColor(activeColor);
        }

        View[] cards = {cardNotif1, cardNotif2, cardNotif3, cardNotif4};
        for (int i = 0; i < cards.length; i++) {
            View card = cards[i];
            if (card == null) continue;
            if (i >= loadedNotifications.size()) {
                card.setVisibility(View.GONE);
            } else if (tabIndex == 0) {
                card.setVisibility(View.VISIBLE);
            } else {
                String type = i < loadedNotifications.size()
                        ? loadedNotifications.get(i).type
                        : (i == 3 ? "SYSTEM" : "ORDER");
                boolean isSystem = "SYSTEM".equalsIgnoreCase(type) || "PROMO".equalsIgnoreCase(type)
                        || "SUPPORT".equalsIgnoreCase(type);
                boolean show = (tabIndex == 1 && !isSystem) || (tabIndex == 2 && isSystem);
                card.setVisibility(show ? View.VISIBLE : View.GONE);
            }
        }
    }

    /** Làm mới nhãn thời gian ("5 phút trước") định kỳ khi màn đang hiển thị. */
    private final android.os.Handler ticker = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!loadedNotifications.isEmpty()) bindAllCards();
            ticker.postDelayed(this, 30_000L);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        loadNotificationsFromDatabase();
        ticker.postDelayed(tick, 30_000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ticker.removeCallbacks(tick);
    }

    private void loadNotificationsFromDatabase() {
        int userId = SessionManager.ensureCustomerSession(this);
        loadedNotifications = AppDatabaseHelper.getInstance(this).getNotificationsForUser(userId);
        bindAllCards();
        selectTab(currentTabIndex);
    }

    private void bindAllCards() {
        bindCard(cardNotif1, 0, R.id.iconNotif1, R.id.shopDaChotGiaDonCuaBan2, R.id.moi1230, R.id.descNotif1, dotUnread1, R.drawable.ic_support_3d);
        bindCard(cardNotif2, 1, R.id.iconNotif2, R.id.shipperDaLayDo2, R.id.n1020HomNay, R.id.descNotif2, dotUnread2, R.drawable.ic_support_shipper);
        bindCard(cardNotif3, 2, R.id.iconNotif3, R.id.doDaGiaoThanhCong2, R.id.n22111840, R.id.gh21110031CamOnBanDaSuDungGiathubHayChia, dotUnread3, R.drawable.ic_notif_order_check);
        bindCard(cardNotif4, 3, R.id.iconNotif4, R.id.capNhatQuyenRiengTu2, R.id.heThong3, R.id.viTriChiDuocChiaSeKhiDonDangCoChuyenLayH, dotUnread4, R.drawable.ic_notif_co2);
    }

    private void bindCard(View card, int index, int iconId, int titleId, int metaId, int descId, ImageView dot, int fallbackIcon) {
        if (card == null || index >= loadedNotifications.size()) return;
        NotificationItem item = loadedNotifications.get(index);
        ImageView ivIcon = findViewById(iconId);
        TextView tvTitle = findViewById(titleId);
        TextView tvMeta = findViewById(metaId);
        TextView tvDesc = findViewById(descId);
        int iconRes = resolveNotifIcon(item, fallbackIcon);
        if (ivIcon != null) {
            ivIcon.setImageResource(iconRes);
        }
        if (tvTitle != null) tvTitle.setText(item.title);
        if (tvDesc != null) tvDesc.setText(item.content == null ? "" : item.content);

        applyReadState(card, ivIcon, tvTitle, tvMeta, tvDesc, dot, item);

        card.setOnClickListener(v -> {
            if (!item.isRead) {
                AppDatabaseHelper.getInstance(this).markNotificationRead(item.id);
                item.isRead = true;
                applyReadState(card, ivIcon, tvTitle, tvMeta, tvDesc, dot, item);
            }
            XanhModalSheet.showInfo(
                    this,
                    iconRes,
                    item.title,
                    item.content + "\n\nThời gian: " + com.example.myapplication.core.ui.TimeAgo.format(item.createdAt),
                    "Đóng",
                    null
            );
        });
    }

    private void applyReadState(View card, ImageView ivIcon, TextView tvTitle, TextView tvMeta,
                                TextView tvDesc, ImageView dot, NotificationItem item) {
        String timeUpper = com.example.myapplication.core.ui.TimeAgo.format(item.createdAt).toUpperCase(new Locale("vi", "VN"));
        Typeface semibold = ResourcesCompat.getFont(this, R.font.inter_semibold);
        Typeface medium = ResourcesCompat.getFont(this, R.font.inter_medium);

        if (!item.isRead) {
            card.setBackgroundResource(R.drawable.bg_notif_unread);
            if (dot != null) dot.setVisibility(View.VISIBLE);
            if (tvMeta != null) {
                tvMeta.setText(timeUpper.isEmpty() ? "MỚI" : "MỚI · " + timeUpper);
                tvMeta.setTextColor(ContextCompat.getColor(this, R.color.brand_800));
                if (semibold != null) tvMeta.setTypeface(semibold);
            }
            if (tvTitle != null) {
                tvTitle.setTextColor(ContextCompat.getColor(this, R.color.text_strong));
                if (semibold != null) tvTitle.setTypeface(semibold);
            }
            if (tvDesc != null) {
                tvDesc.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            }
            if (ivIcon != null) ivIcon.setAlpha(1.0f);
        } else {
            card.setBackgroundResource(R.drawable.bg_white_r15);
            if (dot != null) dot.setVisibility(View.GONE);
            if (tvMeta != null) {
                tvMeta.setText(timeUpper);
                tvMeta.setTextColor(ContextCompat.getColor(this, R.color.text_tertiary));
                if (medium != null) tvMeta.setTypeface(medium);
            }
            if (tvTitle != null) {
                tvTitle.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                if (medium != null) tvTitle.setTypeface(medium);
            }
            if (tvDesc != null) {
                tvDesc.setTextColor(ContextCompat.getColor(this, R.color.text_tertiary));
            }
            if (ivIcon != null) ivIcon.setAlpha(0.8f);
        }
    }

    private int resolveNotifIcon(NotificationItem item, int fallbackIcon) {
        String text = ((item.title != null ? item.title : "") + " " + (item.content != null ? item.content : ""))
                .toLowerCase(Locale.ROOT);
        if (text.contains("co2") || text.contains("khí thải") || text.contains("tiết kiệm")) {
            return R.drawable.ic_notif_co2;
        }
        if (text.contains("admin") || text.contains("phản hồi") || text.contains("hỗ trợ")
                || "SUPPORT".equalsIgnoreCase(item.type)) {
            return R.drawable.ic_support_3d;
        }
        if (text.contains("tạo thành công") || text.contains("tài xế") || text.contains("shipper")
                || text.contains("đang giao") || text.contains("lấy đồ")) {
            return R.drawable.ic_support_shipper;
        }
        if (text.contains("trạng thái") || text.contains("kiểm tra") || text.contains("phân loại")
                || text.contains("chốt giá") || text.contains("đơn")) {
            return R.drawable.ic_notif_order_check;
        }
        return fallbackIcon;
    }
}
