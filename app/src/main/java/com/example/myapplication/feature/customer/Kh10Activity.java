package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.ArrayList;
import java.util.List;

/**
 * KH10 · Gửi khiếu nại.
 * Chọn đơn của chính khách, chọn vấn đề, mô tả, đính kèm ảnh rồi gửi vào hộp thư Admin.
 */
public class Kh10Activity extends AppCompatActivity {

    private static final String[] ISSUES = {
            "Đồ bị hư hại", "Thiếu món đồ", "Giao trả quá chậm", "Sai cước / thanh toán", "Vấn đề khác"
    };
    private static final String[] ISSUE_HINTS = {
            "Rách, phai màu, co rút sau giặt",
            "Thiếu số lượng món so với kiểm đếm",
            "Chậm so với lịch hẹn giao",
            "Chênh lệch phí giặt hoặc thanh toán",
            "Yêu cầu hỗ trợ khác"
    };
    private static final int[] ISSUE_ICONS = {
            R.drawable.ic_warning_triangle_amber, R.drawable.ic_shopping_bag_outline,
            R.drawable.ic_clock_filled_gray, R.drawable.ic_receipt_filled_dark, R.drawable.ic_support_3d
    };

    private int issueIndex = 0;
    private int photoCount = 0;
    private Order selectedOrder;
    private List<Order> myOrders = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_submit_complaint);
        Flow.bindCommon(this);
        findViewById(R.id.back).setOnClickListener(v -> Flow.navigateBack(this));

        int userId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = db.getUser(userId);
        ((TextView) findViewById(R.id.tvPhone)).setText(
                user != null && user.phone != null && !user.phone.isEmpty() ? user.phone : "Chưa có");

        myOrders = db.getOrdersByUser(userId);
        selectedOrder = myOrders.isEmpty() ? null : myOrders.get(0);
        bindOrder();
        findViewById(R.id.orderCard).setOnClickListener(v -> pickOrder());

        findViewById(R.id.issueField).setOnClickListener(v -> pickIssue());
        bindIssue();

        EditText etDesc = findViewById(R.id.etDesc);
        TextView tvCount = findViewById(R.id.tvDescCount);
        etDesc.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { tvCount.setText(s.length() + "/500"); }
        });

        TextView btnPhoto = findViewById(R.id.btnAddPhoto);
        btnPhoto.setOnClickListener(v -> {
            if (photoCount >= 5) {
                Toast.makeText(this, "Tối đa 5 ảnh minh chứng", Toast.LENGTH_SHORT).show();
                return;
            }
            photoCount++;
            btnPhoto.setText("＋  Thêm ảnh minh chứng (" + photoCount + "/5)");
        });

        findViewById(R.id.btnSubmit).setOnClickListener(v -> submit(etDesc.getText().toString().trim()));

        findViewById(R.id.tvPolicy).setOnClickListener(v -> XanhModalSheet.showInfo(
                this,
                R.drawable.ic_shield_check_outline_gray,
                "Chính sách xử lý khiếu nại",
                "• Tiếp nhận trong 24 giờ kể từ lúc nhận đồ.\n"
                        + "• Admin đối chiếu ảnh lấy đồ, ảnh nhập tiệm và lịch sử bàn giao.\n"
                        + "• Kết quả và phương án bồi hoàn được phản hồi ngay trong ứng dụng.",
                "Đã hiểu",
                null));
    }

    private void bindOrder() {
        TextView tvCode = findViewById(R.id.tvOrderCode);
        TextView tvMeta = findViewById(R.id.tvOrderMeta);
        if (selectedOrder == null) {
            tvCode.setText("Bạn chưa có đơn nào");
            tvMeta.setText("Khiếu nại cần gắn với một đơn giặt");
            return;
        }
        tvCode.setText(selectedOrder.orderCode);
        tvMeta.setText(selectedOrder.shopName + " · " + (selectedOrder.statusLabel != null ? selectedOrder.statusLabel : ""));
    }

    private void pickOrder() {
        if (myOrders.isEmpty()) {
            Toast.makeText(this, "Bạn chưa có đơn nào", Toast.LENGTH_SHORT).show();
            return;
        }
        List<XanhModalSheet.OptionItem> items = new ArrayList<>();
        int selected = 0;
        for (int i = 0; i < myOrders.size(); i++) {
            Order o = myOrders.get(i);
            items.add(new XanhModalSheet.OptionItem(R.drawable.ic_receipt_filled_blue, o.orderCode,
                    o.shopName + " · " + (o.statusLabel != null ? o.statusLabel : "")));
            if (selectedOrder != null && o.id == selectedOrder.id) selected = i;
        }
        XanhModalSheet.showOptions(this, R.drawable.ic_receipt_filled_blue, "Chọn đơn cần hỗ trợ", null,
                items, selected, idx -> { selectedOrder = myOrders.get(idx); bindOrder(); });
    }

    private void pickIssue() {
        List<XanhModalSheet.OptionItem> items = new ArrayList<>();
        for (int i = 0; i < ISSUES.length; i++) {
            items.add(new XanhModalSheet.OptionItem(ISSUE_ICONS[i], ISSUES[i], ISSUE_HINTS[i]));
        }
        XanhModalSheet.showOptions(this, R.drawable.ic_warning_triangle_amber, "Chọn vấn đề gặp phải", null,
                items, issueIndex, idx -> { issueIndex = idx; bindIssue(); });
    }

    private void bindIssue() {
        ((TextView) findViewById(R.id.tvIssue)).setText(ISSUES[issueIndex]);
        ((TextView) findViewById(R.id.tvIssueHint)).setText(ISSUE_HINTS[issueIndex]);
    }

    private void submit(String desc) {
        if (selectedOrder == null) {
            Toast.makeText(this, "Chọn đơn cần khiếu nại", Toast.LENGTH_SHORT).show();
            return;
        }
        if (desc.length() < 10) {
            Toast.makeText(this, "Mô tả ít nhất 10 ký tự để Admin xác minh", Toast.LENGTH_SHORT).show();
            findViewById(R.id.etDesc).requestFocus();
            return;
        }
        long id = SupportDispatcher.submitDirect(
                this, "CUSTOMER", selectedOrder.orderCode, "Khiếu nại",
                ISSUES[issueIndex] + " · " + selectedOrder.orderCode,
                desc + (photoCount > 0 ? " (Kèm " + photoCount + " ảnh minh chứng)" : ""));
        if (id <= 0) {
            Toast.makeText(this, "Gửi không thành công, thử lại", Toast.LENGTH_SHORT).show();
            return;
        }
        ((TextView) findViewById(R.id.tvStatus)).setText("Đã gửi Admin");
        Toast.makeText(this, "Đã gửi khiếu nại tới Admin", Toast.LENGTH_SHORT).show();
        Flow.openScreen(this, "KH25");
        finish();
    }
}
