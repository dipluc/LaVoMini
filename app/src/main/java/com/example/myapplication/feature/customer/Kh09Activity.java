package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * KH09 · Đánh giá dịch vụ.
 * Chấm sao tiệm + shipper, chọn điểm thích, viết nhận xét, lưu vào bảng reviews
 * và cập nhật điểm trung bình của tiệm.
 */
public class Kh09Activity extends AppCompatActivity {

    private static final int[] SHOP_STARS = {R.id.shopStar1, R.id.shopStar2, R.id.shopStar3, R.id.shopStar4, R.id.shopStar5};
    private static final int[] SHIP_STARS = {R.id.shipStar1, R.id.shipStar2, R.id.shipStar3, R.id.shipStar4, R.id.shipStar5};
    private static final int[] TAG_IDS = {R.id.tagClean, R.id.tagOnTime, R.id.tagFolded, R.id.tagFriendly, R.id.tagPrice, R.id.tagPacked};
    private static final String[] STAR_LABELS = {"", "Rất tệ", "Chưa hài lòng", "Bình thường", "Hài lòng", "Rất hài lòng"};
    private static final int STAR_ON = 0xFFF2B33D;
    private static final int STAR_OFF = 0xFFD6DCDB;

    private int shopStars = 5;
    private int shipStars = 5;
    private int photoCount = 0;
    private final boolean[] tagSelected = new boolean[TAG_IDS.length];
    private Order order;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_rate_service);
        Flow.bindCommon(this);
        findViewById(R.id.back).setOnClickListener(v -> Flow.navigateBack(this));

        userId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        order = db.getLatestOrderToReview(userId);
        bindOrder();

        for (int i = 0; i < 5; i++) {
            final int value = i + 1;
            findViewById(SHOP_STARS[i]).setOnClickListener(v -> { shopStars = value; renderStars(); });
            findViewById(SHIP_STARS[i]).setOnClickListener(v -> { shipStars = value; renderStars(); });
        }
        for (int i = 0; i < TAG_IDS.length; i++) {
            final int idx = i;
            findViewById(TAG_IDS[i]).setOnClickListener(v -> { tagSelected[idx] = !tagSelected[idx]; renderTags(); });
        }

        EditText etComment = findViewById(R.id.etComment);
        TextView tvCount = findViewById(R.id.tvCommentCount);
        etComment.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { tvCount.setText(s.length() + "/300"); }
        });

        TextView btnPhoto = findViewById(R.id.btnAddPhoto);
        btnPhoto.setOnClickListener(v -> {
            if (photoCount >= 5) {
                Toast.makeText(this, "Tối đa 5 ảnh", Toast.LENGTH_SHORT).show();
                return;
            }
            photoCount++;
            btnPhoto.setText("＋  Thêm ảnh (" + photoCount + "/5)");
        });

        findViewById(R.id.guiDanhGia).setOnClickListener(v -> submit(db, etComment.getText().toString().trim()));

        renderStars();
        renderTags();
    }

    private void bindOrder() {
        TextView tvShop = findViewById(R.id.tvShopName);
        TextView tvMeta = findViewById(R.id.tvOrderMeta);
        TextView tvShipper = findViewById(R.id.tvShipperName);
        if (order == null) {
            tvShop.setText("Chưa có đơn để đánh giá");
            tvMeta.setText("Hoàn tất một đơn giặt để gửi đánh giá");
            return;
        }
        tvShop.setText(order.shopName);
        String when = order.estimatedDelivery != null && !order.estimatedDelivery.isEmpty()
                ? order.estimatedDelivery : order.createdAt;
        tvMeta.setText(order.orderCode + " · " + (order.statusLabel != null ? order.statusLabel : "") + (when != null ? " · " + when : ""));
        boolean hasShipper = order.shipperName != null && !order.shipperName.trim().isEmpty()
                && !"Chưa phân công".equalsIgnoreCase(order.shipperName.trim());
        tvShipper.setText(hasShipper ? order.shipperName : "Tài xế giao nhận");
    }

    private void renderStars() {
        for (int i = 0; i < 5; i++) {
            ((TextView) findViewById(SHOP_STARS[i])).setTextColor(i < shopStars ? STAR_ON : STAR_OFF);
            ((TextView) findViewById(SHIP_STARS[i])).setTextColor(i < shipStars ? STAR_ON : STAR_OFF);
        }
        ((TextView) findViewById(R.id.tvShopStarLabel)).setText(STAR_LABELS[shopStars]);
        ((TextView) findViewById(R.id.tvShipStarLabel)).setText(STAR_LABELS[shipStars]);
    }

    private void renderTags() {
        for (int i = 0; i < TAG_IDS.length; i++) {
            TextView t = findViewById(TAG_IDS[i]);
            t.setBackgroundResource(tagSelected[i] ? R.drawable.bg_teal_dark_r15 : R.drawable.bg_segmented_unselected);
            t.setTextColor(getColor(tagSelected[i] ? R.color.surface_card : R.color.text_secondary));
        }
    }

    private void submit(AppDatabaseHelper db, String comment) {
        if (order == null) {
            Toast.makeText(this, "Chưa có đơn hoàn tất để đánh giá", Toast.LENGTH_SHORT).show();
            return;
        }
        if (db.hasReviewForOrder(order.id)) {
            Toast.makeText(this, "Bạn đã đánh giá đơn " + order.orderCode + " rồi", Toast.LENGTH_SHORT).show();
            return;
        }
        if (shopStars <= 2 && comment.isEmpty()) {
            Toast.makeText(this, "Cho tiệm biết điều chưa ổn để cải thiện nhé", Toast.LENGTH_SHORT).show();
            findViewById(R.id.etComment).requestFocus();
            return;
        }
        List<String> tags = new ArrayList<>();
        for (int i = 0; i < TAG_IDS.length; i++) {
            if (tagSelected[i]) tags.add(((TextView) findViewById(TAG_IDS[i])).getText().toString());
        }
        String now = new SimpleDateFormat("dd/MM HH:mm", Locale.US).format(new Date());
        long id = db.insertReview(order, userId, shopStars, shipStars, String.join(", ", tags), comment, photoCount, now);
        if (id <= 0) {
            Toast.makeText(this, "Không lưu được đánh giá, thử lại", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Cảm ơn bạn đã đánh giá!", Toast.LENGTH_SHORT).show();
        finish();
    }
}
