package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.SupportTicket;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.List;

/**
 * AD08 · Xử lý bồi thường.
 */
public class Ad08Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_compensation_handling);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindCommon(this);
        Flow.bindScreen(this, R.id.moBangChungVaLichSuBanGiao, "KH23");

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.anhLayDo, R.id.anhNhap, R.id.anhQc},
                new int[]{R.id.anhLayDo2, R.id.anhNhap2, R.id.anhQc2},
                0,
                idx -> {
                    String title;
                    String desc;
                    if (idx == 0) {
                        title = "Bằng chứng lúc lấy đồ (Shipper)";
                        desc = "Chụp lúc 14:10 · Túi niêm phong nguyên vẹn, đủ 1 túi từ khách hàng.";
                    } else if (idx == 1) {
                        title = "Bằng chứng lúc nhập kho (Nhân viên shop)";
                        desc = "Chụp lúc 14:38 · Xác nhận nhận đủ 1 túi (5,2 kg) tại Shop An Nhiên.";
                    } else {
                        title = "Bằng chứng QC sau giặt";
                        desc = "Chụp lúc 17:50 · Kiểm tra sau sấy phát hiện thiếu 1 áo sơ mi trắng.";
                    }
                    XanhModalSheet.showInfo(this, R.drawable.ic_camera_filled_dark, title, desc, "Đóng", null);
                }
        );

        View btnSave = findViewById(R.id.luuPhuongAnXuLy);
        if (btnSave != null) {
            btnSave.setOnClickListener(v -> {
                TextView tvNote = findViewById(R.id.oNhapGhiChuQuyetDinh);
                String note = tvNote != null ? tvNote.getText().toString().trim() : "";
                if (note.isEmpty()) note = "Admin đã lưu phương án bồi thường.";
                updateLatestOpenTicket(SupportTicket.STATUS_RESOLVED, note);
                Toast.makeText(this, "Đã lưu phương án & thông báo cho người gửi", Toast.LENGTH_LONG).show();
                Flow.openScreen(this, "AD07");
                finish();
            });
        }

        View btnAskMore = findViewById(R.id.yeuCauBoSungBangChung);
        if (btnAskMore != null) {
            btnAskMore.setOnClickListener(v -> {
                updateLatestOpenTicket(SupportTicket.STATUS_IN_PROGRESS,
                        "Admin yêu cầu bổ sung thêm ảnh / bằng chứng đối chiếu.");
                Toast.makeText(this, "Đã gửi yêu cầu bổ sung bằng chứng", Toast.LENGTH_SHORT).show();
                Flow.navigateBack(this);
            });
        }
    }

    private void updateLatestOpenTicket(String status, String reply) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        List<SupportTicket> list = db.getAllSupportTickets();
        for (SupportTicket t : list) {
            if (!SupportTicket.STATUS_RESOLVED.equals(t.status)) {
                db.replySupportTicket(t.id, status, reply);
                break;
            }
        }
    }
}
