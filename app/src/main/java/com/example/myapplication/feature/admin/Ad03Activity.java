package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;

import java.util.List;

/**
 * AD03 · Chi tiết hồ sơ duyệt — duyệt/từ chối đối tác THẬT trong SQLite.
 */
public class Ad03Activity extends AppCompatActivity {

    /** Id đối tác được chọn từ AD02 (-1 = lấy đối tác chờ duyệt đầu tiên). */
    public static int selectedPartnerId = -1;

    private int decision = 0; // 0 = duyệt, 1 = bổ sung, 2 = từ chối

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_partner_application_detail);
        if (!Flow.requireRole(this, "ADMIN")) return;

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        final User partner = resolvePartner(db);

        // Hiển thị thông tin hồ sơ thật.
        TextView title = findViewById(R.id.tranQuocHuySp00182);
        if (title != null && partner != null) {
            title.setText(partner.name + " · "
                    + ("SHIPPER".equals(partner.role) ? "Shipper" : "Cửa hàng"));
        }

        Flow.bindToast(this, R.id.xemGiayToVaAnhDaNop, "Đang mở bộ ảnh CCCD & bằng lái đã xác thực");

        TextView cta = findViewById(R.id.xacNhanQuyetDinhDuyet);
        Flow.bindSegmentedBar(this,
                new int[]{R.id.duyet, R.id.boSung, R.id.tuChoi},
                new int[]{R.id.duyet2, R.id.boSung2, R.id.tuChoi2},
                0,
                idx -> {
                    decision = idx;
                    if (cta == null) return;
                    if (idx == 0) cta.setText("Xác nhận duyệt đối tác");
                    else if (idx == 1) cta.setText("Yêu cầu bổ sung hồ sơ");
                    else cta.setText("Xác nhận từ chối hồ sơ");
                });

        if (cta != null) {
            cta.setOnClickListener(v -> {
                if (partner == null) {
                    Toast.makeText(this, "Không còn hồ sơ chờ duyệt", Toast.LENGTH_SHORT).show();
                    Flow.openScreen(this, "AD02");
                    return;
                }
                String msg;
                String status;
                if (decision == 0) {
                    status = "APPROVED";
                    msg = "Đã duyệt · " + partner.name;
                } else if (decision == 2) {
                    status = "REJECTED";
                    msg = "Đã từ chối · " + partner.name;
                } else {
                    status = "NEED_INFO";
                    msg = "Đã yêu cầu " + partner.name + " bổ sung hồ sơ";
                }
                db.setUserApproval(partner.id, status);
                db.notifyUser(partner.id,
                        decision == 0 ? "Hồ sơ đối tác đã được duyệt" : decision == 2 ? "Hồ sơ đối tác bị từ chối" : "Cần bổ sung hồ sơ đối tác",
                        decision == 0 ? "Bạn có thể đăng nhập và bắt đầu nhận việc." : "Vui lòng kiểm tra và cập nhật giấy tờ theo yêu cầu của Admin.");
                db.addAdminLog("PARTNER", msg, partner.role + " #" + partner.id);
                selectedPartnerId = -1;
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                Flow.openScreen(this, "AD02");
            });
        }
    }

    private User resolvePartner(AppDatabaseHelper db) {
        if (selectedPartnerId > 0) {
            User u = db.getUser(selectedPartnerId);
            if (u != null) return u;
        }
        List<User> pending = db.getPendingPartners();
        return pending.isEmpty() ? null : pending.get(0);
    }
}
