package com.example.myapplication.feature.shipper;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * SP09 · Báo sự cố (Shipper gửi sự cố trực tiếp tới Admin).
 */
public class Sp09Activity extends AppCompatActivity {

    private int selectedIssueIndex = 0;
    private int photoCount = 0;
    private final String[] issueOptions = {
            "Khách không có mặt",
            "Sai địa chỉ nhận / giao",
            "Đồ hư hại / rách sẵn",
            "Thiếu túi đồ so với đơn",
            "Sự cố xe / thời tiết"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_report_issue);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindCommon(this);

        TextView tvIssue = findViewById(R.id.oNhapLoaiSuCo);
        TextView tvDesc = findViewById(R.id.oNhapMoTaTinhHuong);
        TextView tvStatus = findViewById(R.id.choHoTro);

        View issueBox = findViewById(R.id.loaiSuCo);
        if (issueBox != null && tvIssue != null) {
            List<XanhModalSheet.OptionItem> items = Arrays.asList(
                    new XanhModalSheet.OptionItem(R.drawable.ic_warning_triangle_amber, issueOptions[0], "Đã gọi nhưng khách chưa nghe máy"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_location_pin_filled_dark, issueOptions[1], "Địa chỉ thực tế khác trên đơn"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_shield_check_outline_gray, issueOptions[2], "Ghi nhận hiện trạng trước khi nhận"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_shopping_bag_outline, issueOptions[3], "Số túi bàn giao chưa khớp"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_support_shipper, issueOptions[4], "Cần Admin điều phối hỗ trợ")
            );
            issueBox.setOnClickListener(v -> XanhModalSheet.showOptions(
                    this,
                    R.drawable.ic_warning_triangle_amber,
                    "Chọn loại sự cố chuyến",
                    null,
                    items,
                    selectedIssueIndex,
                    idx -> {
                        selectedIssueIndex = idx;
                        tvIssue.setText(issueOptions[idx] + "    ⌄");
                    }
            ));
        }

        View descBox = findViewById(R.id.moTaTinhHuong);
        if (descBox != null && tvDesc != null) {
            descBox.setOnClickListener(v -> XanhModalSheet.showForm(
                    this,
                    R.drawable.ic_support_3d,
                    "Mô tả tình huống cho Admin",
                    "Cung cấp chi tiết để Admin hỗ trợ điều phối hoặc xác nhận sự cố.",
                    Collections.singletonList(new XanhModalSheet.FormField(
                            "Mô tả tình huống",
                            "Nhập tình huống thực tế...",
                            tvDesc.getText().toString(),
                            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                            4)),
                    "Lưu mô tả",
                    (values, inputs) -> {
                        if (values.get(0).isEmpty()) {
                            inputs.get(0).setError("Vui lòng nhập mô tả tình huống");
                            return false;
                        }
                        tvDesc.setText(values.get(0));
                        return true;
                    },
                    null, null
            ));
        }

        View addPhoto = findViewById(R.id.themAnhViTriMinhChung);
        if (addPhoto instanceof TextView) {
            addPhoto.setOnClickListener(v -> {
                photoCount++;
                ((TextView) addPhoto).setText("✓ Đã đính kèm " + photoCount + " ảnh vị trí / minh chứng");
                Toast.makeText(this, "Đã đính kèm ảnh minh chứng", Toast.LENGTH_SHORT).show();
            });
        }

        View btnSend = findViewById(R.id.guiSuCoChoDieuPhoi);
        if (btnSend != null) {
            btnSend.setOnClickListener(v -> {
                String issue = issueOptions[selectedIssueIndex];
                String desc = tvDesc != null ? tvDesc.getText().toString().trim() : "";
                if (desc.isEmpty()) {
                    Toast.makeText(this, "Vui lòng mô tả tình huống sự cố", Toast.LENGTH_SHORT).show();
                    return;
                }
                SupportDispatcher.submitDirect(
                        this,
                        "SHIPPER",
                        "GH-2311-0042",
                        "Sự cố chuyến",
                        issue,
                        desc + (photoCount > 0 ? (" (Kèm " + photoCount + " ảnh hiện trường)") : "")
                );
                if (tvStatus != null) {
                    tvStatus.setText("Đã gửi Admin");
                }
                Toast.makeText(this, "Đã gửi sự cố tới Admin!", Toast.LENGTH_LONG).show();
                Flow.openScreen(this, "SP03");
                finish();
            });
        }

        View btnCall = findViewById(R.id.goiHoTroKhanTrongChuyen);
        if (btnCall != null) {
            btnCall.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_DIAL);
                    intent.setData(Uri.parse("tel:19001234"));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Hotline hỗ trợ khẩn cấp tài xế: 1900.1234", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
