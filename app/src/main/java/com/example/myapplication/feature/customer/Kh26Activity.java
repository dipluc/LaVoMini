package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * KH26 · Chưa có đối tác nhận.
 */
public class Kh26Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_no_partner_found);

        Flow.bindActions(this, R.id.tuMangToiTamTinh105000d);
        Flow.bindBack(this, R.id.huyYeuCauThayDoi);
        SupportDispatcher.bindTrigger(
                this,
                R.id.nhoHoTroDangLaiChuyen,
                "CUSTOMER",
                "Nhờ Admin điều phối lại chuyến",
                "Yêu cầu sẽ chuyển ngay tới Admin để hỗ trợ tìm tài xế gần nhất.",
                "Hỗ trợ điều phối",
                ""
        );
    }
}
