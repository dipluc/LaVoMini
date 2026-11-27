package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.AdminList;

import java.util.ArrayList;
import java.util.List;

/**
 * AD02 · Duyệt đối tác — 3 tab THẬT: Chờ duyệt (PENDING), Đã duyệt (APPROVED), Bổ sung (NEED_INFO / REJECTED).
 */
public class Ad02Activity extends AppCompatActivity {

    private LinearLayout list;
    private int tab = 0;
    private User firstShown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_partner_approvals);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);

        list = AdminList.replaceSamples(findViewById(R.id.tranQuocHuyShipper), findViewById(R.id.giatMayCuaHang),
                findViewById(R.id.giatSach24hCuaHang));

        Flow.bindSegmentedBar(this,
                new int[]{R.id.choDuyet, R.id.daDuyet, R.id.boSung},
                new int[]{R.id.choDuyet2, R.id.daDuyet2, R.id.boSung2},
                0,
                idx -> { tab = idx; render(); });

        findViewById(R.id.xemHoSoDangChon).setOnClickListener(v -> {
            if (firstShown == null) {
                Toast.makeText(this, "Không có hồ sơ trong tab này", Toast.LENGTH_SHORT).show();
                return;
            }
            open(firstShown);
        });
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        if (list == null) return;
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        List<User> partners = new ArrayList<>(db.getUsersByRole("SHIPPER"));
        partners.addAll(db.getUsersByRole("SHOP"));
        int pending = 0;
        List<User> rows = new ArrayList<>();
        for (User u : partners) {
            String st = db.getApprovalStatus(u.id);
            if ("PENDING".equals(st)) pending++;
            boolean in = (tab == 0 && "PENDING".equals(st))
                    || (tab == 1 && "APPROVED".equals(st))
                    || (tab == 2 && ("NEED_INFO".equals(st) || "REJECTED".equals(st)));
            if (in) rows.add(u);
        }
        ((TextView) findViewById(R.id.choDuyet2)).setText(pending > 0 ? "Chờ duyệt (" + pending + ")" : "Chờ duyệt");

        list.removeAllViews();
        firstShown = rows.isEmpty() ? null : rows.get(0);
        if (rows.isEmpty()) {
            list.addView(AdminList.empty(this, new String[]{"Không có hồ sơ chờ duyệt", "Chưa có đối tác đã duyệt", "Không có hồ sơ cần bổ sung"}[tab]));
            return;
        }
        for (User u : rows) {
            String st = db.getApprovalStatus(u.id);
            String badge = "PENDING".equals(st) ? "Chờ duyệt" : "APPROVED".equals(st) ? "Đã duyệt"
                    : "NEED_INFO".equals(st) ? "Cần bổ sung" : "Đã từ chối";
            int[] tone = "APPROVED".equals(st) ? AdminList.TONE_OK : "REJECTED".equals(st) ? AdminList.TONE_DANGER : AdminList.TONE_WARN;
            String sub = (u.phone != null && !u.phone.isEmpty() ? u.phone : "Chưa có SĐT")
                    + (u.defaultAddress != null && !u.defaultAddress.isEmpty() ? " · " + u.defaultAddress : "");
            list.addView(AdminList.card(this, badge, tone,
                    u.name + " · " + ("SHIPPER".equals(u.role) ? "Shipper" : "Cửa hàng"), sub, v -> open(u)));
        }
    }

    private void open(User u) {
        Ad03Activity.selectedPartnerId = u.id;
        Flow.openScreen(this, "AD03");
    }
}
