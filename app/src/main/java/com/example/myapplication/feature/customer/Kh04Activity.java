package com.example.myapplication.feature.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;

import java.util.List;

/**
 * Kh04Activity — Màn hình "Đơn của tôi".
 *
 * <p>Danh sách đơn được dựng động từ SQLite theo tab trạng thái, dồn dọc nên
 * không để lại khoảng trống khi ít đơn.
 */
public class Kh04Activity extends AppCompatActivity {

    private String currentTab = "RUNNING"; // RUNNING, COMPLETED, CANCELLED

    private TextView tabRunning;
    private TextView tabDone;
    private TextView tabCancelled;
    private LinearLayout orderList;
    private View emptyState;
    private TextView emptyText;
    private TextView sectionTitle;
    private View reorderBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_order_list);

        Flow.bindBottomNav(this, "ORDERS");

        View back = findViewById(R.id.back);
        if (back != null) back.setOnClickListener(v -> Flow.navigateBack(this));

        View btnCreate = findViewById(R.id.taoDonGiatMoi);
        if (btnCreate != null) {
            btnCreate.setOnClickListener(v -> Flow.openScreen(this, "KH31"));
        }

        tabRunning = findViewById(R.id.tabRunning);
        tabDone = findViewById(R.id.tabDone);
        tabCancelled = findViewById(R.id.tabCancelled);
        orderList = findViewById(R.id.orderList);
        emptyState = findViewById(R.id.emptyState);
        emptyText = findViewById(R.id.emptyText);
        sectionTitle = findViewById(R.id.orderSectionTitle);
        reorderBtn = findViewById(R.id.datLaiDonDaHoanTat);

        if (reorderBtn != null) reorderBtn.setOnClickListener(v -> Flow.openScreen(this, "KH31"));

        tabRunning.setOnClickListener(v -> selectTab("RUNNING"));
        tabDone.setOnClickListener(v -> selectTab("COMPLETED"));
        tabCancelled.setOnClickListener(v -> selectTab("CANCELLED"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        selectTab(currentTab);
    }


    private void selectTab(String tab) {
        currentTab = tab;
        styleTab(tabRunning, "RUNNING".equals(tab));
        styleTab(tabDone, "COMPLETED".equals(tab));
        styleTab(tabCancelled, "CANCELLED".equals(tab));

        if (sectionTitle != null) {
            sectionTitle.setText("RUNNING".equals(tab) ? "Đơn đang chạy"
                    : "COMPLETED".equals(tab) ? "Đơn đã hoàn tất" : "Đơn đã hủy");
        }
        loadOrders();
    }

    private void styleTab(TextView tab, boolean selected) {
        if (tab == null) return;
        tab.setBackgroundResource(selected ? R.drawable.bg_segment_selected : 0);
        tab.setTextColor(getColor(selected ? R.color.surface_card : R.color.text_tertiary));
        tab.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(
                this, selected ? R.font.inter_semibold : R.font.inter_medium));
    }

    private void loadOrders() {
        if (orderList == null) return;
        orderList.removeAllViews();

        int userId = SessionManager.ensureCustomerSession(this);
        List<Order> orders;
        if ("RUNNING".equals(currentTab)) {
            orders = new java.util.ArrayList<>();
            for (Order item : AppDatabaseHelper.getInstance(this).getOrdersByUser(userId)) {
                if ("RUNNING".equalsIgnoreCase(item.status) || "PENDING".equalsIgnoreCase(item.status)) orders.add(item);
            }
        } else {
            orders = AppDatabaseHelper.getInstance(this).getOrdersByUserAndStatus(userId, currentTab);
        }

        boolean empty = orders.isEmpty();
        orderList.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (emptyState != null) emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (emptyText != null) {
            emptyText.setText("COMPLETED".equals(currentTab) ? "Bạn chưa có đơn đã hoàn tất"
                    : "CANCELLED".equals(currentTab) ? "Không có đơn nào bị hủy"
                    : "Bạn chưa có đơn đang chạy");
        }
        if (reorderBtn != null) {
            reorderBtn.setVisibility(
                    "COMPLETED".equals(currentTab) && !empty ? View.VISIBLE : View.GONE);
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (Order order : orders) {
            View card = inflater.inflate(R.layout.item_customer_order_card, orderList, false);
            ((TextView) card.findViewById(R.id.orderTitle)).setText(order.shopName);
            ((TextView) card.findViewById(R.id.orderSubtitle))
                    .setText(order.orderCode + " · " + order.serviceType);
            styleStatus((TextView) card.findViewById(R.id.orderStatus));
            if ("PENDING".equalsIgnoreCase(order.status)) ((TextView) card.findViewById(R.id.orderStatus)).setText("Chờ xác nhận");
            card.setOnClickListener(v -> openOrder(order));
            orderList.addView(card);
        }
    }

    /** Trạng thái rút gọn theo nhóm, màu bám theo ngữ cảnh. */
    private void styleStatus(TextView status) {
        if (status == null) return;
        if ("COMPLETED".equals(currentTab)) {
            status.setText("Hoàn tất");
            status.setTextColor(getColor(R.color.brand_800));
            status.setBackgroundResource(R.drawable.bg_status_pill);
        } else if ("CANCELLED".equals(currentTab)) {
            status.setText("Đã hủy");
            status.setTextColor(getColor(R.color.text_muted));
            status.setBackgroundResource(R.drawable.bg_segment_track);
        } else {
            status.setText("Đang xử lý");
            status.setTextColor(getColor(R.color.brand_800));
            status.setBackgroundResource(R.drawable.bg_status_pill);
        }
    }

    private void openOrder(Order order) {
        if ("COMPLETED".equalsIgnoreCase(currentTab)) {
            Intent intent = Flow.intentFor(this, "KH05");
            if (intent != null) {
                intent.putExtra("order_id", order.id);
                startActivity(intent);
            }
        } else {
            Intent intent = new Intent(this, Kh22Activity.class);
            intent.putExtra("order_id", order.id);
            startActivity(intent);
        }
    }
}
