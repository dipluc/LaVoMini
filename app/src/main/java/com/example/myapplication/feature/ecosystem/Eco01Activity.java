package com.example.myapplication.feature.ecosystem;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Arrays;
import java.util.List;

/**
 * ECO01 · Không gian GiặtHub.
 * Đồng bộ hồ sơ người dùng đang đăng nhập và điều hướng sang không gian Khách hàng / Đối tác.
 */
public class Eco01Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ecosystem_hub);

        Flow.bindCommon(this);

        View backBtn = findViewById(R.id.back);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> Flow.navigateBack(this));
        }

        bindUserIdentity();
        bindRoleCards();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindUserIdentity();
    }

    private void bindUserIdentity() {
        int userId = SessionManager.ensureCustomerSession(this);
        User user = AppDatabaseHelper.getInstance(this).getUser(userId);
        if (user == null) {
            return;
        }

        TextView titleTv = findViewById(R.id.giathubCuaHuy);
        TextView infoTv = findViewById(R.id.tranQuocHuy0902345678);

        if (titleTv != null && user.name != null && !user.name.trim().isEmpty()) {
            String[] parts = user.name.trim().split("\\s+");
            String shortName = parts.length > 0 ? parts[parts.length - 1] : user.name.trim();
            titleTv.setText("GiặtHub của " + shortName);
        }
        if (infoTv != null) {
            infoTv.setText(user.name + " · " + user.phone);
        }
    }

    private void bindRoleCards() {
        View customerCard = findViewById(R.id.khachHang);
        if (customerCard != null) {
            customerCard.setOnClickListener(v -> Flow.openRole(this, "CUSTOMER"));
        }

        View shipperCard = findViewById(R.id.doiTacGiaoNhan);
        if (shipperCard != null) {
            shipperCard.setOnClickListener(v -> Flow.openRoleScreen(this, "SHIPPER", "SP03"));
        }

        View shopCard = findViewById(R.id.chuCuaHang);
        if (shopCard != null) {
            shopCard.setOnClickListener(v -> Flow.openScreen(this, "SHOP01"));
        }

        View registerShopBtn = findViewById(R.id.dangKyCuaHangGiat);
        if (registerShopBtn != null) {
            registerShopBtn.setOnClickListener(v -> Flow.openScreen(this, "SHOP01"));
        }

        View enterPartnerBtn = findViewById(R.id.vaoKhongGianDoiTac);
        if (enterPartnerBtn != null) {
            enterPartnerBtn.setOnClickListener(v -> {
                List<XanhModalSheet.OptionItem> options = Arrays.asList(
                        new XanhModalSheet.OptionItem(
                                R.drawable.ic_support_shipper,
                                "Đối tác giao nhận (Shipper)",
                                "Nhận chuyến lấy & giao đồ GiặtHub"
                        ),
                        new XanhModalSheet.OptionItem(
                                R.drawable.ic_support_shop,
                                "Quản lý cửa hàng giặt",
                                "Theo dõi đơn nhận, cân ký & doanh thu tiệm"
                        ),
                        new XanhModalSheet.OptionItem(
                                R.drawable.ic_account_address,
                                "Đăng ký cửa hàng mới",
                                "Mở gian hàng đối tác GiặtHub"
                        )
                );
                XanhModalSheet.showOptions(
                        this,
                        R.drawable.ic_people_three_outline,
                        "Chọn không gian đối tác",
                        "Chuyển nhanh sang không gian làm việc phù hợp.",
                        options,
                        -1,
                        which -> {
                            if (which == 0) {
                                Flow.openRoleScreen(this, "SHIPPER", "SP03");
                            } else if (which == 1) {
                                Flow.openRoleScreen(this, "SHOP", "SHOP02");
                            } else {
                                Flow.openScreen(this, "SHOP01");
                            }
                        }
                );
            });
        }

        View continueCustomer = findViewById(R.id.tiepTucVoiVaiTroKhachHang);
        if (continueCustomer != null) {
            continueCustomer.setOnClickListener(v -> Flow.openRole(this, "CUSTOMER"));
        }

        View logout = findViewById(R.id.dangXuatTaiKhoan);
        if (logout != null) {
            logout.setOnClickListener(v -> {
                Toast.makeText(this, "Đã đăng xuất khỏi tài khoản", Toast.LENGTH_SHORT).show();
                Flow.logout(this);
            });
        }
    }
}
