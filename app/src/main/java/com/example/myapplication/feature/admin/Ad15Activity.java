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

import java.util.List;

/**
 * AD15 · Hỗ trợ chuyến gặp sự cố.
 */
public class Ad15Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_trip_incident_support);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindCommon(this);

        View btnUpdate = findViewById(R.id.capNhatTheoDoiHoTro);
        if (btnUpdate != null) {
            btnUpdate.setOnClickListener(v -> {
                TextView tvNote = findViewById(R.id.oNhapGhiChuXuLySuCo);
                String note = tvNote != null ? tvNote.getText().toString().trim() : "";
                if (note.isEmpty()) note = "Admin đã cập nhật theo dõi xử lý sự cố chuyến.";
                AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
                SupportTicket target = findTripTicket(db);
                if (target == null) {
                    Toast.makeText(this, "Không có sự cố chuyến nào đang mở", Toast.LENGTH_SHORT).show();
                    return;
                }
                db.replySupportTicket(target.id, SupportTicket.STATUS_IN_PROGRESS, note);
                db.addAdminLog("SUPPORT", "Cập nhật sự cố " + target.ticketCode, note);
                Toast.makeText(this, "Đã cập nhật " + target.ticketCode + " & báo " + target.senderName, Toast.LENGTH_LONG).show();
                Flow.openScreen(this, "AD07");
                finish();
            });
        }

        Flow.bindBack(this, R.id.moRongPhamViTheoChinhSach);
        Flow.bindToast(this, R.id.hoTroDoiGioTuMangToi, "Đã gửi gợi ý đổi khung giờ lấy đồ tới khách");

        TextView tvNote = findViewById(R.id.oNhapGhiChuXuLySuCo);
        Flow.bindSegmentedBar(this,
                new int[]{R.id.dangLai, R.id.moRong, R.id.moiDoiTac},
                new int[]{R.id.dangLai2, R.id.moRong2, R.id.moiDoiTac2},
                2,
                idx -> {
                    if (tvNote == null) return;
                    if (idx == 0) tvNote.setText("Đăng lại chuyến trên bảng tin tài xế khu vực Bình Thạnh.");
                    else if (idx == 1) tvNote.setText("Mở rộng bán kính tìm tài xế lên 5 km trong 10 phút.");
                    else tvNote.setText("Đã liên hệ khách; tiếp tục chờ đối tác tự nhận.");
                });
    }

    /** Phiếu sự cố chuyến đang mở mới nhất (do shipper gửi hoặc danh mục "Sự cố chuyến"). */
    private SupportTicket findTripTicket(AppDatabaseHelper db) {
        for (SupportTicket t : db.getAllSupportTickets()) {
            if (SupportTicket.STATUS_RESOLVED.equals(t.status)) continue;
            boolean trip = "SHIPPER".equalsIgnoreCase(t.senderRole)
                    || (t.category != null && t.category.toLowerCase(java.util.Locale.ROOT).contains("chuyến"));
            if (trip) return t;
        }
        return null;
    }
}
