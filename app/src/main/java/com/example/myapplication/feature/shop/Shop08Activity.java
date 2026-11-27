package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * SHOP08 · Quản lý nhân viên.
 */
public class Shop08Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_staff_management);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.taoTaiKhoanNhanVien);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.hoatDong, R.id.tamKhoa},
                new int[]{R.id.hoatDong2, R.id.tamKhoa2},
                0,
                idx -> Toast.makeText(
                        this,
                        idx == 0 ? "Trạng thái nhân viên mới: Hoạt động" : "Trạng thái nhân viên mới: Tạm khóa",
                        Toast.LENGTH_SHORT
                ).show()
        );
    }
}
