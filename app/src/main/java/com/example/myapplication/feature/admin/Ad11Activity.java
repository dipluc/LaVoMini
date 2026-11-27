package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.AdminList;

/**
 * AD11 · Nhật ký hệ thống.
 * Hiển thị THẬT các thao tác Admin đã ghi (khóa tài khoản, đổi trạng thái đơn, xác minh CK, duyệt đối tác...).
 */
public class Ad11Activity extends AppCompatActivity {

    private LinearLayout list;
    private EditText search;
    private int tab = 0; // 0 tất cả, 1 trạng thái & quyền, 2 tài chính

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_system_logs);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        list = AdminList.replaceSamples(findViewById(R.id.n1230LanCapNhatTienTrinh), findViewById(R.id.n1045LanChotCanThucTe),
                findViewById(R.id.n0900AdminDuyetDoiTac), findViewById(R.id.n0830AdminDoiCauHinh));
        search = findViewById(R.id.oNhapTimTrongNhatKy);
        AdminList.onSearch(search, this::render);
        ((TextView) findViewById(R.id.homNay2)).setText("Tất cả");

        Flow.bindSegmentedBar(this,
                new int[]{R.id.homNay, R.id.trangThai, R.id.taiChinh},
                new int[]{R.id.homNay2, R.id.trangThai2, R.id.taiChinh2},
                0,
                idx -> { tab = idx; render(); });

        findViewById(R.id.xuatNhatKyTheoBoLoc).setOnClickListener(v -> Toast.makeText(this,
                "Bộ lọc hiện có " + (list == null ? 0 : list.getChildCount()) + " dòng nhật ký", Toast.LENGTH_SHORT).show());
        render();
    }

    private void render() {
        if (list == null) return;
        String q = search != null ? search.getText().toString() : "";
        list.removeAllViews();
        int n = 0;
        for (String[] row : AppDatabaseHelper.getInstance(this).getAdminLogs(null)) {
            String cat = row[0];
            boolean money = "PAYMENT".equals(cat);
            if (tab == 1 && money) continue;
            if (tab == 2 && !money) continue;
            if (!AdminList.matches(q, row[1], row[2])) continue;
            list.addView(AdminList.card(this, labelOf(cat), money ? AdminList.TONE_WARN : AdminList.TONE_OK,
                    row[3] + " · " + row[1], row[2], null));
            n++;
        }
        if (n == 0) list.addView(AdminList.empty(this, "Chưa có thao tác nào được ghi nhận"));
    }

    private static String labelOf(String cat) {
        switch (cat == null ? "" : cat) {
            case "ACCOUNT": return "Nhật ký quyền";
            case "ORDER": return "Nhật ký trạng thái";
            case "PAYMENT": return "Nhật ký tài chính";
            case "PARTNER": return "Duyệt đối tác";
            case "SUPPORT": return "Hỗ trợ & khiếu nại";
            case "CONFIG": return "Nhật ký cấu hình";
            default: return "Hệ thống";
        }
    }
}
