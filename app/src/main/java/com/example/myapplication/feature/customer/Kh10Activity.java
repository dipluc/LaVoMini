package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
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
    private final ArrayList<Uri> photos = new ArrayList<>();
    private LinearLayout photoPreview;
    private final ActivityResultLauncher<String[]> photoPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || photos.size() >= 5) return;
                try {
                    getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    photos.add(uri);
                    refreshPhotos();
                } catch (SecurityException e) {
                    Toast.makeText(this, "Không thể truy cập ảnh đã chọn", Toast.LENGTH_SHORT).show();
                }
            });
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
        photoPreview = new LinearLayout(this);
        photoPreview.setOrientation(LinearLayout.HORIZONTAL);
        ((android.view.ViewGroup) btnPhoto.getParent()).addView(photoPreview);
        if (savedInstanceState != null) {
            ArrayList<String> saved = savedInstanceState.getStringArrayList("photos");
            if (saved != null) for (String uri : saved) photos.add(Uri.parse(uri));
        }
        refreshPhotos();
        btnPhoto.setOnClickListener(v -> {
            if (photos.size() >= 5) {
                Toast.makeText(this, "Tối đa 5 ảnh minh chứng", Toast.LENGTH_SHORT).show();
            } else {
                photoPicker.launch(new String[]{"image/*"});
            }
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

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        ArrayList<String> saved = new ArrayList<>();
        for (Uri uri : photos) saved.add(uri.toString());
        out.putStringArrayList("photos", saved);
    }

    private void refreshPhotos() {
        ((TextView) findViewById(R.id.btnAddPhoto)).setText("＋  Thêm ảnh minh chứng (" + photos.size() + "/5)");
        photoPreview.removeAllViews();
        int size = (int) (64 * getResources().getDisplayMetrics().density);
        for (Uri uri : new ArrayList<>(photos)) {
            ImageView image = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(0, 12, 12, 0);
            image.setLayoutParams(lp);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImageURI(uri);
            image.setContentDescription("Ảnh minh chứng, chạm để xóa");
            image.setOnClickListener(v -> {
                new androidx.appcompat.app.AlertDialog.Builder(this).setMessage("Xóa ảnh này?")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Xóa", (d, w) -> { photos.remove(uri); refreshPhotos(); }).show();
            });
            photoPreview.addView(image);
        }
    }

    private boolean saveEvidence(long ticketId) {
        File dir = new File(getFilesDir(), "support_evidence/" + ticketId);
        if (!dir.mkdirs() && !dir.isDirectory()) return false;
        try {
            for (int i = 0; i < photos.size(); i++) {
                try (InputStream in = getContentResolver().openInputStream(photos.get(i));
                     FileOutputStream out = new FileOutputStream(new File(dir, i + ".img"))) {
                    if (in == null) throw new java.io.IOException("Cannot open image");
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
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
                desc);
        if (id <= 0) {
            Toast.makeText(this, "Gửi không thành công, thử lại", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!saveEvidence(id)) {
            Toast.makeText(this, "Yêu cầu đã được gửi nhưng không lưu được ảnh", Toast.LENGTH_LONG).show();
        }
        ((TextView) findViewById(R.id.tvStatus)).setText("Đã gửi Admin");
        Toast.makeText(this, "Đã gửi khiếu nại tới Admin", Toast.LENGTH_SHORT).show();
        Flow.openScreen(this, "KH25");
        finish();
    }
}
