package com.example.myapplication.feature.customer;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShopFilterPrefs;

import java.util.List;
import java.util.Locale;

/**
 * KH37 · Đã gửi đơn nhiều dịch vụ.
 * Đồng bộ mã đơn mới tạo, chi tiết dịch vụ và địa chỉ lấy/trả thực tế từ SQLite & giathub_addresses.
 */
public class Kh37Activity extends AppCompatActivity {

    private Order latestOrder;
    private static final String PREF_ADDRESSES = "giathub_addresses";
    private static final String DEFAULT_HOME_ADDR = "12 Nguyễn Gia Trí, P. 25, Q. Bình Thạnh, TP.HCM";
    private static final String DEFAULT_WORK_ADDR = "720A Điện Biên Phủ, Vinhomes Central Park, Bình Thạnh";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_multi_service_order_sent);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.openHome(this));
        }

        bindOrderDetails();

        View btnTrack = findViewById(R.id.theoDoiDonGh23110052);
        if (btnTrack != null) {
            btnTrack.setOnClickListener(v -> {
                if (latestOrder == null) return;
                android.content.Intent intent = new android.content.Intent(this, Kh22Activity.class);
                intent.putExtra("order_id", latestOrder.id);
                startActivity(intent);
            });
        }

        View btnHome = findViewById(R.id.veTrangChu);
        if (btnHome != null) {
            btnHome.setOnClickListener(v -> Flow.openHome(this));
        }
    }

    private void bindOrderDetails() {
        int userId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = db.getUser(userId);
        int id = getIntent().getIntExtra("order_id", -1);
        latestOrder = id > 0 ? db.getOrderById(id) : null;
        if (latestOrder != null && latestOrder.userId != userId) latestOrder = null;
        if (latestOrder == null) {
            List<Order> orders = db.getOrdersByUser(userId);
            if (!orders.isEmpty()) latestOrder = orders.get(0);
        }

        Shop shop = db.getShopById(ShopFilterPrefs.getSelectedShopId(this));
        String shopName = latestOrder != null && latestOrder.shopName != null && !latestOrder.shopName.isEmpty()
                ? latestOrder.shopName
                : (shop != null ? shop.name : "Giặt Sạch 24h");
        String orderCode = latestOrder != null && latestOrder.orderCode != null && !latestOrder.orderCode.isEmpty()
                ? latestOrder.orderCode
                : "Chưa có mã đơn";

        TextView tvHeroSub = findViewById(R.id.gh23110052ChoGiatSach24hXacNhan);
        if (tvHeroSub != null) {
            tvHeroSub.setText(orderCode + " · Chờ " + shopName + " xác nhận");
        }

        TextView tvTrackBtn = findViewById(R.id.theoDoiDonGh23110052);
        if (tvTrackBtn != null) {
            tvTrackBtn.setText("Theo dõi đơn " + orderCode);
        }

        ShopFilterPrefs.DraftOrder draft = ShopFilterPrefs.loadDraftOrder(this);
        View rowWash = findViewById(R.id.giatSayThuong);
        TextView tvWashPrice = findViewById(R.id.n5Kg90000d);
        if (rowWash != null) {
            rowWash.setVisibility(draft.washKg > 0 ? View.VISIBLE : View.GONE);
            if (tvWashPrice != null) {
                tvWashPrice.setText(draft.washKg + " kg · " + formatVnd(draft.getWashTotal()));
            }
        }

        View rowIron = findViewById(R.id.aoSoMiGiatHap);
        TextView tvIronPrice = findViewById(R.id.n1Mon35000d);
        if (rowIron != null) {
            rowIron.setVisibility(draft.ironCount > 0 ? View.VISIBLE : View.GONE);
            if (tvIronPrice != null) {
                tvIronPrice.setText(draft.ironCount + " món · " + formatVnd(draft.getIronTotal()));
            }
        }

        View rowBedding = findViewById(R.id.chanGaRow);
        TextView tvBeddingPrice = findViewById(R.id.chanGaPrice);
        if (rowBedding != null) {
            rowBedding.setVisibility(draft.beddingCount > 0 ? View.VISIBLE : View.GONE);
            if (tvBeddingPrice != null) {
                tvBeddingPrice.setText(draft.beddingCount + " món · " + formatVnd(draft.getBeddingTotal()));
            }
        }

        int deliveryFee = latestOrder != null ? latestOrder.deliveryFee : 0;
        int totalAmount = latestOrder != null && latestOrder.totalPrice > 0
                ? latestOrder.totalPrice
                : (draft.getLaundrySubtotal() + deliveryFee);

        TextView tvFee = findViewById(R.id.n34000d);
        if (tvFee != null) tvFee.setText(formatVnd(deliveryFee));

        TextView tvTotal = findViewById(R.id.n159000d);
        if (tvTotal != null) tvTotal.setText(formatVnd(totalAmount));

        SharedPreferences p = getSharedPreferences(PREF_ADDRESSES, MODE_PRIVATE);
        String defaultKey = p.getString("default_key_" + userId, "HOME");
        String pickupAddr = latestOrder != null && latestOrder.pickupAddress != null && !latestOrder.pickupAddress.isEmpty()
                ? latestOrder.pickupAddress
                : p.getString("home_addr_" + userId, DEFAULT_HOME_ADDR);
        String deliveryAddr = latestOrder != null && latestOrder.deliveryAddress != null && !latestOrder.deliveryAddress.isEmpty()
                ? latestOrder.deliveryAddress
                : pickupAddr;

        String contact = user != null ? (user.name + " · " + user.phone) : "Nguyễn Minh Anh · 0912 345 678";
        String pickupNote = "WORK".equals(defaultKey)
                ? p.getString("work_note_" + userId, "Gửi lễ tân sảnh B")
                : p.getString("home_note_" + userId, "Hẻm xe hơi, gọi khi tới");
        String returnEst = latestOrder != null && latestOrder.estimatedDelivery != null
                ? latestOrder.estimatedDelivery
                : "Hôm nay, 21:00";

        TextView tvPickupTitle = findViewById(R.id.layTaiNha2);
        TextView tvPickupAddr = findViewById(R.id.tvPickupAddressDetail);
        TextView tvPickupContact = findViewById(R.id.tvPickupContactDetail);
        if (tvPickupTitle != null) {
            tvPickupTitle.setText("WORK".equals(defaultKey) ? "Lấy tại Công ty" : "Lấy tại Nhà");
        }
        if (tvPickupAddr != null) tvPickupAddr.setText(pickupAddr);
        if (tvPickupContact != null) tvPickupContact.setText(contact + " · " + pickupNote);

        TextView tvReturnTitle = findViewById(R.id.traTaiCongTy2);
        TextView tvReturnAddr = findViewById(R.id.tvReturnAddressDetail);
        TextView tvReturnContact = findViewById(R.id.tvReturnContactDetail);
        if (tvReturnTitle != null) {
            boolean sameAsPickup = deliveryAddr.equalsIgnoreCase(pickupAddr);
            if (sameAsPickup) {
                tvReturnTitle.setText("WORK".equals(defaultKey) ? "Trả tại Công ty" : "Trả tại Nhà");
            } else {
                tvReturnTitle.setText("Trả tại Công ty");
            }
        }
        if (tvReturnAddr != null) tvReturnAddr.setText(deliveryAddr);
        if (tvReturnContact != null) {
            tvReturnContact.setText("Dự kiến giao trả: " + returnEst + " · Gọi trước khi giao");
        }
    }

    private String formatVnd(int amount) {
        return String.format(Locale.US, "%,dđ", amount).replace(',', '.');
    }
}
