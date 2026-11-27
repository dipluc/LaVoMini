package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * AD13 · Xác minh chuyển khoản.
 */
public class Ad13Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_transfer_verification);
        if (!Flow.requireRole(this, "ADMIN")) return;

        Flow.bindActions(this, R.id.guiYeuCauBoSungMinhChung);
        Flow.bindBack(this, R.id.luuLichSuXuLyGiaoDich);
        Flow.bindToast(this, R.id.moBienNhanKhachDaTai, "Đang phóng to biên nhận chuyển khoản GH23110044");

        TextView tvTitle = findViewById(R.id.ketQuaDangChon2);
        TextView tvDesc = findViewById(R.id.guiYeuCauAnhRoHonGiuTrangThaiChuaXacNhan);
        TextView cta = findViewById(R.id.guiYeuCauBoSungMinhChung);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.xacNhan, R.id.boSung, R.id.tuChoi},
                new int[]{R.id.xacNhan2, R.id.boSung2, R.id.tuChoi2},
                1,
                idx -> {
                    if (idx == 0) {
                        if (tvTitle != null) tvTitle.setText("Xác nhận đã thanh toán");
                        if (tvDesc != null) tvDesc.setText("Đối chiếu khớp 126.000đ · Chuyển trạng thái đơn sang Đã thanh toán.");
                        if (cta != null) cta.setText("Xác nhận đã nhận 126.000đ");
                    } else if (idx == 1) {
                        if (tvTitle != null) tvTitle.setText("Yêu cầu bổ sung ảnh");
                        if (tvDesc != null) tvDesc.setText("Gửi yêu cầu ảnh rõ hơn, giữ trạng thái chưa xác nhận.");
                        if (cta != null) cta.setText("Gửi yêu cầu bổ sung minh chứng");
                    } else {
                        if (tvTitle != null) tvTitle.setText("Từ chối biên nhận");
                        if (tvDesc != null) tvDesc.setText("Biên nhận không hợp lệ · Yêu cầu khách chuyển khoản lại hoặc đổi COD.");
                        if (cta != null) cta.setText("Từ chối giao dịch chuyển khoản");
                    }
                });
    }
}
