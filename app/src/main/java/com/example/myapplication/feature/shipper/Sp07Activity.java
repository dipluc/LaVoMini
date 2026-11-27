package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;

/**
 * SP07 · Bàn giao và thu COD.
 */
public class Sp07Activity extends AppCompatActivity {

    private boolean codChecked = true;
    private int photoCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_deliver_collect_cod);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        ShipperTrip.bindStep(this, R.id.xacNhanGiaoVaDaThuTien, com.example.myapplication.core.database.OrderFlow.DONE);

        // COD thật từ đơn đang giao: chỉ thu tiền mặt khi đơn COD chưa thanh toán.
        com.example.myapplication.core.database.Order trip = ShipperTrip.active(this);
        boolean isCod = trip != null && "UNPAID".equals(trip.paymentStatus);
        int codAmount = isCod ? trip.totalPrice : 0;
        String codText = ShipperTrip.money(codAmount) + "đ tiền mặt";

        // Bảng khoản thu khớp ĐÚNG đơn thật (hết lệch 123.600đ vs 97.000đ).
        if (trip != null) {
            setText(R.id.n93600d, ShipperTrip.money(trip.totalPrice - trip.deliveryFee) + "đ");
            setText(R.id.n30000d, ShipperTrip.money(trip.deliveryFee) + "đ");
            setText(R.id.n123600d, ShipperTrip.money(codAmount) + "đ");
        }

        View codCard = findViewById(R.id.daNhanDu123600dTienMat);
        TextView codTitle = findViewById(R.id.daNhanDu123600dTienMat2);
        if (codCard != null && codTitle != null) {
            codChecked = isCod;
            codTitle.setText(isCod
                    ? "✓ Đã nhận đủ " + codText
                    : "Đơn đã thanh toán trước · không thu COD");
            codCard.setOnClickListener(v -> {
                if (!isCod) return;
                codChecked = !codChecked;
                codTitle.setText(codChecked
                        ? "✓ Đã nhận đủ " + codText
                        : "☐ Chưa xác nhận thu " + codText);
                codTitle.setTextColor(getColor(codChecked ? R.color.text_primary : R.color.text_warning));
            });
        }

        TextView addPhotoBtn = findViewById(R.id.themAnhBanGiaoTuyChon);
        if (addPhotoBtn != null) {
            addPhotoBtn.setOnClickListener(v -> {
                photoCount++;
                addPhotoBtn.setText("Đã thêm " + photoCount + " ảnh bàn giao ✓");
                Toast.makeText(this, "Đã đính kèm ảnh bàn giao (" + photoCount + ")", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }
}
