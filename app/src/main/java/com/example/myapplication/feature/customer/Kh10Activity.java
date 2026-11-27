package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * KH10 · Gửi khiếu nại.
 * Gửi khiếu nại trực tiếp tới hộp thư Admin trong SQLite.
 */
public class Kh10Activity extends AppCompatActivity {

    private int photoCount = 0;
    private int selectedIssueIndex = 0;
    private String selectedOrderCode = "GH-202611-001";
    private final String[] issueOptions = {
            "Đồ bị hư hại",
            "Thiếu món đồ",
            "Giao trả quá chậm",
            "Sai cước / thanh toán",
            "Vấn đề khác"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_submit_complaint);

        Flow.bindCommon(this);

        TextView tvPhone = findViewById(R.id.n0901234567);
        int userId = SessionManager.ensureCustomerSession(this);
        User user = AppDatabaseHelper.getInstance(this).getUser(userId);
        if (tvPhone != null && user != null && user.phone != null && !user.phone.isEmpty()) {
            tvPhone.setText(user.phone);
        }

        TextView tvIssue = findViewById(R.id.oNhapVanDeGapPhai);
        TextView tvDesc = findViewById(R.id.oNhapMoTaChiTiet);
        TextView tvPhotoCount = findViewById(R.id.n05);
        TextView tvStatus = findViewById(R.id.chuaGui);

        View orderCard = findViewById(R.id.banCanHoTroDonNao);
        TextView tvOrderTitle = findViewById(R.id.banCanHoTroDonNao2);
        if (orderCard != null && tvOrderTitle != null) {
            tvOrderTitle.setText("Bạn cần hỗ trợ đơn " + selectedOrderCode + "?");
            orderCard.setOnClickListener(v -> XanhModalSheet.showForm(
                    this,
                    R.drawable.ic_receipt_filled_blue,
                    "Chọn mã đơn cần hỗ trợ",
                    "Nhập mã đơn hàng liên quan để Admin đối chiếu nhanh hơn.",
                    Collections.singletonList(new XanhModalSheet.FormField(
                            "Mã đơn hàng", "VD: GH-202611-001", selectedOrderCode,
                            InputType.TYPE_CLASS_TEXT, 1)),
                    "Xác nhận",
                    (values, inputs) -> {
                        if (!values.get(0).isEmpty()) {
                            selectedOrderCode = values.get(0);
                            tvOrderTitle.setText("Bạn cần hỗ trợ đơn " + selectedOrderCode + "?");
                        }
                        return true;
                    },
                    null, null
            ));
        }

        View issueBox = findViewById(R.id.vanDeGapPhai);
        if (issueBox != null && tvIssue != null) {
            List<XanhModalSheet.OptionItem> items = Arrays.asList(
                    new XanhModalSheet.OptionItem(R.drawable.ic_warning_triangle_amber, issueOptions[0], "Rách, phai màu, co rút sau giặt"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_shopping_bag_outline, issueOptions[1], "Thiếu số lượng món so với kiểm đếm"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_clock_filled_gray, issueOptions[2], "Chậm so với lịch hẹn giao"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_receipt_filled_dark, issueOptions[3], "Chênh lệch phí giặt hoặc thanh toán"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_support_3d, issueOptions[4], "Yêu cầu hỗ trợ khác")
            );
            issueBox.setOnClickListener(v -> XanhModalSheet.showOptions(
                    this,
                    R.drawable.ic_warning_triangle_amber,
                    "Chọn vấn đề gặp phải",
                    null,
                    items,
                    selectedIssueIndex,
                    idx -> {
                        selectedIssueIndex = idx;
                        tvIssue.setText(issueOptions[idx] + "    ⌄");
                    }
            ));
        }

        View descBox = findViewById(R.id.moTaChiTiet);
        if (descBox != null && tvDesc != null) {
            descBox.setOnClickListener(v -> XanhModalSheet.showForm(
                    this,
                    R.drawable.ic_support_3d,
                    "Mô tả chi tiết khiếu nại",
                    "Cung cấp thông tin chi tiết để Admin đối chiếu minh chứng.",
                    Collections.singletonList(new XanhModalSheet.FormField(
                            "Nội dung chi tiết",
                            "Mô tả tình trạng đồ hoặc vấn đề gặp phải...",
                            tvDesc.getText().toString(),
                            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                            4)),
                    "Lưu nội dung",
                    (values, inputs) -> {
                        if (values.get(0).isEmpty()) {
                            inputs.get(0).setError("Vui lòng nhập mô tả");
                            return false;
                        }
                        tvDesc.setText(values.get(0));
                        return true;
                    },
                    null, null
            ));
        }

        View addPhoto = findViewById(R.id.themAnhMinhChungToiDa5);
        if (addPhoto != null && tvPhotoCount != null) {
            addPhoto.setOnClickListener(v -> {
                if (photoCount < 5) {
                    photoCount++;
                    tvPhotoCount.setText(photoCount + " / 5");
                    Toast.makeText(this, "Đã đính kèm ảnh minh chứng (" + photoCount + "/5)", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Đã đạt tối đa 5 ảnh minh chứng", Toast.LENGTH_SHORT).show();
                }
            });
        }

        View btnSend = findViewById(R.id.guiYeuCauHoTro);
        if (btnSend != null) {
            btnSend.setOnClickListener(v -> {
                String issue = issueOptions[selectedIssueIndex];
                String desc = tvDesc != null ? tvDesc.getText().toString().trim() : "";
                if (desc.isEmpty()) {
                    Toast.makeText(this, "Vui lòng nhập mô tả chi tiết", Toast.LENGTH_SHORT).show();
                    return;
                }
                SupportDispatcher.submitDirect(
                        this,
                        "CUSTOMER",
                        selectedOrderCode,
                        "Khiếu nại",
                        issue + " · " + selectedOrderCode,
                        desc + (photoCount > 0 ? (" (Kèm " + photoCount + " ảnh minh chứng)") : "")
                );
                if (tvStatus != null) {
                    tvStatus.setText("Đã gửi Admin");
                }
                Toast.makeText(this, "Đã gửi khiếu nại tới Admin!", Toast.LENGTH_LONG).show();
                Flow.openScreen(this, "KH25");
                finish();
            });
        }

        View policy = findViewById(R.id.xemChinhSachXuLyKhieuNai);
        if (policy != null) {
            policy.setOnClickListener(v -> XanhModalSheet.showInfo(
                    this,
                    R.drawable.ic_shield_check_outline_gray,
                    "Chính sách xử lý khiếu nại",
                    "• Tiếp nhận trong vòng 24 giờ kể từ lúc nhận đồ.\n"
                            + "• Admin đối chiếu ảnh lấy đồ, ảnh bàn giao tại shop và phản hồi trực tiếp trên ứng dụng.",
                    "Đã hiểu",
                    null
            ));
        }
    }
}
