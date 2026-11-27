package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * KH40 · Điều kiện nhận giặt.
 */
public class Kh40Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_shop_conditions);

        Flow.bindActions(this, R.id.toiDaHieuChonDichVu);
        SupportDispatcher.bindTrigger(
                this,
                R.id.huyDonVaKhieuNai,
                "CUSTOMER",
                "Hỗ trợ hủy đơn & khiếu nại",
                "Gửi thắc mắc hoặc yêu cầu khiếu nại tới Admin Lavo Mini.",
                "Khiếu nại",
                ""
        );
    }
}
