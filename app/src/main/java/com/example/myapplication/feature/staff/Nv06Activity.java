package com.example.myapplication.feature.staff;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopTask;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * NV06 · Giao đồ sạch cho shipper.
 */
public class Nv06Activity extends AppCompatActivity {

    private boolean verifiedPartner = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_shipper_handover);
        if (!Flow.requireRole(this, "STAFF", "SHOP", "ADMIN")) return;

        ShopTask.bindStep(this, R.id.xacNhanGiaoTuiChoDoiTac, com.example.myapplication.core.database.OrderFlow.DELIVERING);
        SupportDispatcher.attachTopBarSupport(this, "STAFF", "Sự cố bàn giao");

        View checkRow = findViewById(R.id.daDoiChieuDungDoiTacVaSoTui);
        TextView checkTitle = findViewById(R.id.daDoiChieuDungDoiTacVaSoTui2);
        if (checkRow != null && checkTitle != null) {
            checkRow.setOnClickListener(v -> {
                verifiedPartner = !verifiedPartner;
                checkTitle.setText(verifiedPartner
                        ? "✓ Đã đối chiếu đúng đối tác và số túi"
                        : "☐ Chưa đối chiếu đối tác & số túi");
                checkTitle.setTextColor(getColor(verifiedPartner ? R.color.text_primary : R.color.text_warning));
            });
        }

        View logout = findViewById(R.id.dangXuatNhanVien);
        if (logout != null) {
            logout.setOnClickListener(v -> {
                Toast.makeText(this, "Đã đăng xuất khỏi tài khoản nhân viên", Toast.LENGTH_SHORT).show();
                Flow.logout(this);
            });
        }
    }
}
