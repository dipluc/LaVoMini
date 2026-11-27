package com.example.myapplication.feature.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.NotificationItem;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.TimeAgo;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.List;

/**
 * Kh11Activity - Màn hình Thông báo. Danh sách hiển thị bằng RecyclerView + Adapter
 * (dữ liệu thật từ SQLite). Nút ba chấm mở PopupMenu (R.menu.menu_notifications).
 */
public class Kh11Activity extends AppCompatActivity {

    private TextView tabTatCa;
    private TextView tabDonGiat;
    private TextView tabHeThong;

    private RecyclerView recycler;
    private NotificationAdapter adapter;

    private int currentTabIndex = 0;
    private List<NotificationItem> allNotifications = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_notifications);

        Flow.bindBottomNav(this, "NOTIFICATIONS");

        View back = findViewById(R.id.back);
        if (back != null) back.setOnClickListener(v -> Flow.navigateBack(this));

        View btnViewOrders = findViewById(R.id.xemDonDangGiat);
        if (btnViewOrders != null) {
            btnViewOrders.setOnClickListener(v -> startActivity(new Intent(this, Kh04Activity.class)));
        }

        View btnMarkAllRead = findViewById(R.id.danhDauTatCaDaDoc);
        if (btnMarkAllRead != null) btnMarkAllRead.setOnClickListener(v -> markAllRead());

        ImageView menuBtn = findViewById(R.id.menuThongBao);
        if (menuBtn != null) menuBtn.setOnClickListener(this::showMenu);

        setupRecycler();
        setupTabs();
    }

    private void setupRecycler() {
        recycler = findViewById(R.id.notifRecycler);
        if (recycler == null) return;
        adapter = new NotificationAdapter(this::onNotificationClick);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
    }

    private void setupTabs() {
        tabTatCa = findViewById(R.id.tatCa);
        tabDonGiat = findViewById(R.id.donGiat);
        tabHeThong = findViewById(R.id.heThong);
        if (tabTatCa != null) tabTatCa.setOnClickListener(v -> selectTab(0));
        if (tabDonGiat != null) tabDonGiat.setOnClickListener(v -> selectTab(1));
        if (tabHeThong != null) tabHeThong.setOnClickListener(v -> selectTab(2));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotificationsFromDatabase();
    }

    private void loadNotificationsFromDatabase() {
        int userId = SessionManager.ensureCustomerSession(this);
        allNotifications = AppDatabaseHelper.getInstance(this).getNotificationsForUser(userId);
        selectTab(currentTabIndex);
    }

    private void selectTab(int tabIndex) {
        currentTabIndex = tabIndex;
        int activeBg = R.drawable.bg_teal_dark_r15;
        int activeColor = ContextCompat.getColor(this, R.color.surface_card);
        int inactiveColor = ContextCompat.getColor(this, R.color.text_tertiary);

        TextView[] tabs = {tabTatCa, tabDonGiat, tabHeThong};
        for (int i = 0; i < tabs.length; i++) {
            if (tabs[i] == null) continue;
            if (i == tabIndex) {
                tabs[i].setBackgroundResource(activeBg);
                tabs[i].setTextColor(activeColor);
            } else {
                tabs[i].setBackground(null);
                tabs[i].setTextColor(inactiveColor);
            }
        }

        List<NotificationItem> filtered = new ArrayList<>();
        for (NotificationItem n : allNotifications) {
            boolean isSystem = "SYSTEM".equalsIgnoreCase(n.type) || "PROMO".equalsIgnoreCase(n.type)
                    || "SUPPORT".equalsIgnoreCase(n.type);
            if (tabIndex == 0 || (tabIndex == 1 && !isSystem) || (tabIndex == 2 && isSystem)) {
                filtered.add(n);
            }
        }
        if (adapter != null) adapter.submit(filtered);
    }

    private void onNotificationClick(NotificationItem item) {
        if (!item.isRead) {
            AppDatabaseHelper.getInstance(this).markNotificationRead(item.id);
            item.isRead = true;
            selectTab(currentTabIndex);
        }
        XanhModalSheet.showInfo(
                this,
                R.drawable.ic_notif_order_check,
                item.title,
                item.content + "\n\nThời gian: " + TimeAgo.format(item.createdAt),
                "Đóng",
                null
        );
    }

    private void showMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_notifications, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_mark_all_read) {
                markAllRead();
                return true;
            } else if (id == R.id.action_refresh) {
                loadNotificationsFromDatabase();
                Toast.makeText(this, "Đã làm mới", Toast.LENGTH_SHORT).show();
                return true;
            } else if (id == R.id.action_view_orders) {
                startActivity(new Intent(this, Kh04Activity.class));
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void markAllRead() {
        int userId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper.getInstance(this).markAllNotificationsRead(userId);
        for (NotificationItem item : allNotifications) item.isRead = true;
        selectTab(currentTabIndex);
        Toast.makeText(this, "Đã đánh dấu tất cả thông báo là đã đọc", Toast.LENGTH_SHORT).show();
    }
}
