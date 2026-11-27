package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * KH24 · Trạng thái chuyển khoản.
 */
public class Kh24Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_transfer_status);

        Flow.bindActions(this, R.id.guiLaiMinhChung);
        SupportDispatcher.bindTrigger(
                this,
                R.id.lienHeXacMinhThanhToan,
                "CUSTOMER",
                "Xác minh thanh toán với Admin",
                "Gửi mã giao dịch hoặc nội dung chuyển khoản để Admin kiểm tra.",
                "Hỗ trợ thanh toán",
                ""
        );
    }
}
