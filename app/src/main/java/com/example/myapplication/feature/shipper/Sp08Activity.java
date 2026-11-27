package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.OrderFlow;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.OperatingConfigStore;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShipperTrip;

import java.util.List;
import java.util.Locale;

/**
 * Thu nhập — tính từ các đơn và chuyến đã hoàn tất thật của shipper.
 */
public class Sp08Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_earnings);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.xemDoiSoatCod);
        Flow.bindScreen(this, R.id.codDangGiu, "SP18");

        bindRealEarnings();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindRealEarnings();
    }

    private void bindRealEarnings() {
        AppDatabaseHelper.ShipperStats s = ShipperTrip.stats(this);
        String earn = ShipperTrip.money(s.earnings) + "đ";
        String sub = s.completedTrips + " chuyến hoàn tất";

        setText(R.id.n576000d, earn);
        setText(R.id.n576000d2, earn);
        setText(R.id.n48ChuyenHoanTat172311, sub);
        setText(R.id.n246000d, ShipperTrip.money(s.codHeld) + "đ");
        setText(R.id.n1230000d, "0đ");

        TextView heroAmount = findViewById(R.id.n576000d);
        TextView heroSub = findViewById(R.id.n48ChuyenHoanTat172311);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.homNay, R.id.tuanNay, R.id.thangNay},
                new int[]{R.id.homNay2, R.id.tuanNay2, R.id.thangNay2},
                0,
                idx -> {
                    if (heroAmount != null) heroAmount.setText(earn);
                    if (heroSub != null) heroSub.setText(sub);
                }
        );

        int meId = SessionManager.getUserId(this);
        List<Order> doneTrips = AppDatabaseHelper.getInstance(this).getTripsForShipper(meId, "DONE");

        int[] cardIds = {R.id.gh23110041GiaoTra, R.id.gh23110039LayDo};
        int[] badgeIds = {R.id.tvTrip1Badge, R.id.tvTrip2Badge};
        int[] titleIds = {R.id.gh23110041GiaoTra2, R.id.gh23110039LayDo2};
        int[] subIds = {R.id.tvTrip1Sub, R.id.tvTrip2Sub};

        for (int i = 0; i < cardIds.length; i++) {
            View card = findViewById(cardIds[i]);
            if (i < doneTrips.size()) {
                Order o = doneTrips.get(i);
                if (card != null) card.setVisibility(View.VISIBLE);
                int tripEarn = OperatingConfigStore.shipperEarnings(this, o);
                setText(badgeIds[i], "HOÀN TẤT · +" + ShipperTrip.money(tripEarn) + "đ");
                setText(titleIds[i], o.orderCode + " · " + OrderFlow.shortLabel(o.stage));
                String addr = o.deliveryAddress != null && !o.deliveryAddress.trim().isEmpty()
                        ? o.deliveryAddress.trim()
                        : (o.shopName != null ? o.shopName : "");
                String codNote = "TIỀN MẶT".equalsIgnoreCase(o.paymentMethod)
                        ? "Thu COD " + ShipperTrip.money(o.totalPrice) + "đ"
                        : "Không thu COD";
                String kg = o.weightKg > 0 ? String.format(Locale.US, " · %.1f kg", o.weightKg).replace(".0", "") : "";
                setText(subIds[i], (addr.isEmpty() ? "" : addr + kg + " · ") + codNote);
            } else if (card != null) {
                card.setVisibility(View.GONE);
            }
        }

        View empty = findViewById(R.id.tvRecentTripsEmpty);
        if (empty != null) {
            empty.setVisibility(doneTrips.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }
}
