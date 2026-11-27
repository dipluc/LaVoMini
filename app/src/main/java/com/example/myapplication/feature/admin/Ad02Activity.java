package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;

import java.util.List;

/**
 * AD02 · Duyệt đối tác — danh sách CHỜ DUYỆT lấy THẬT từ SQLite.
 */
public class Ad02Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_partner_approvals);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindActions(this, R.id.xemHoSoDangChon);

        View c1 = findViewById(R.id.tranQuocHuyShipper);
        View c2 = findViewById(R.id.giatMayCuaHang);
        View c3 = findViewById(R.id.giatSach24hCuaHang);

        // Nạp đối tác đang chờ duyệt (shipper/shop) vào 2 thẻ đầu.
        List<User> pending = AppDatabaseHelper.getInstance(this).getPendingPartners();
        boolean has1 = bindPartnerCard(c1, R.id.tranQuocHuyShipper2, R.id.tranQuocHuyShipper3,
                pending.size() > 0 ? pending.get(0) : null);
        boolean has2 = bindPartnerCard(c2, R.id.giatMayCuaHang2, R.id.giatMayCuaHang3,
                pending.size() > 1 ? pending.get(1) : null);

        // Đếm trên tab "Chờ duyệt".
        TextView tabPending = findViewById(R.id.choDuyet2);
        if (tabPending != null) {
            tabPending.setText(pending.isEmpty() ? "Chờ duyệt" : "Chờ duyệt (" + pending.size() + ")");
        }

        final boolean fHas1 = has1, fHas2 = has2;
        Flow.bindSegmentedBar(this,
                new int[]{R.id.choDuyet, R.id.daDuyet, R.id.boSung},
                new int[]{R.id.choDuyet2, R.id.daDuyet2, R.id.boSung2},
                0,
                idx -> {
                    if (idx == 0) {
                        setVis(c1, fHas1);
                        setVis(c2, fHas2);
                        setVis(c3, false);
                    } else if (idx == 1) {
                        setVis(c1, false);
                        setVis(c2, false);
                        setVis(c3, false);
                    } else {
                        setVis(c1, false);
                        setVis(c2, false);
                        setVis(c3, true);
                    }
                });
    }

    /** Gắn dữ liệu đối tác thật vào 1 thẻ; trả về true nếu có dữ liệu. */
    private boolean bindPartnerCard(View card, int titleId, int subId, User u) {
        if (card == null) return false;
        if (u == null) {
            card.setVisibility(View.GONE);
            card.setOnClickListener(null);
            return false;
        }
        TextView title = findViewById(titleId);
        if (title != null) {
            title.setText(u.name + " · " + ("SHIPPER".equals(u.role) ? "Shipper" : "Cửa hàng"));
        }
        TextView sub = findViewById(subId);
        if (sub != null) {
            String detail = (u.phone != null && !u.phone.isEmpty()) ? u.phone : "Chưa có SĐT";
            if (u.defaultAddress != null && !u.defaultAddress.isEmpty()) {
                detail += " · " + u.defaultAddress;
            }
            sub.setText(detail);
        }
        final int partnerId = u.id;
        card.setOnClickListener(v -> {
            Ad03Activity.selectedPartnerId = partnerId;
            Flow.openScreen(this, "AD03");
        });
        return true;
    }

    private void setVis(View v, boolean visible) {
        if (v != null) v.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
