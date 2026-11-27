package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Review;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.ReviewCardBinder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SHOP10 · Đánh giá cửa hàng.
 * Đọc toàn bộ đánh giá thật của tiệm từ SQLite, lọc theo trạng thái phản hồi / mức sao
 * và cho phép chủ tiệm gửi phản hồi công khai lưu trực tiếp vào bảng reviews.
 */
public class Shop10Activity extends AppCompatActivity {

    private int filterTab = 0; // 0 = Tất cả, 1 = Chưa trả lời, 2 = 1-3 sao
    private Shop shop;
    private List<Review> allReviews = new ArrayList<>();
    private Review selectedReview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_reviews);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindCommon(this);

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.tatCa, R.id.chuaTraLoi, R.id.n13Sao},
                new int[]{R.id.tatCa2, R.id.chuaTraLoi2, R.id.n13Sao2},
                0,
                idx -> {
                    filterTab = idx;
                    selectedReview = null;
                    renderReviews();
                }
        );

        View submitReply = findViewById(R.id.guiPhanHoiDanhGia);
        if (submitReply != null) {
            submitReply.setOnClickListener(v -> sendReply());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFromDb();
    }

    private void loadFromDb() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        List<Shop> shops = db.getAllShops();
        shop = shops.isEmpty() ? null : shops.get(0);
        allReviews = db.getReviewsForShop(shop != null ? shop.name : null);

        if (shop != null) {
            TextView title = findViewById(R.id.danhGiaCuaHang);
            if (title != null) title.setText("Đánh giá · " + shop.name);
        }
        bindSummary();
        renderReviews();
    }

    private void bindSummary() {
        double rating = shop != null ? shop.rating : 0.0;
        int totalCount = shop != null ? Math.max(shop.reviewCount, allReviews.size()) : allReviews.size();
        int waitingReply = 0;
        for (Review r : allReviews) {
            if (!r.hasShopReply()) waitingReply++;
        }

        TextView tvScore = findViewById(R.id.n495);
        if (tvScore != null) {
            tvScore.setText(String.format(Locale.US, "★ %.1f / 5", rating).replace('.', ','));
        }
        TextView tvTotal = findViewById(R.id.n128);
        if (tvTotal != null) tvTotal.setText(totalCount + " lượt");
        TextView tvWaiting = findViewById(R.id.n2);
        if (tvWaiting != null) tvWaiting.setText(waitingReply + " đánh giá");
    }

    private void renderReviews() {
        LinearLayout container = findViewById(R.id.shopReviewsContainer);
        View emptyCard = findViewById(R.id.emptyShopReviewsCard);
        TextView emptyText = findViewById(R.id.tvEmptyShopReviews);
        if (container == null) return;
        container.removeAllViews();

        List<Review> filtered = new ArrayList<>();
        for (Review r : allReviews) {
            if (filterTab == 1 && r.hasShopReply()) continue;
            if (filterTab == 2 && r.shopStars > 3) continue;
            filtered.add(r);
        }

        if (filtered.isEmpty()) {
            selectedReview = null;
            if (emptyCard != null) emptyCard.setVisibility(View.VISIBLE);
            if (emptyText != null) {
                emptyText.setText(allReviews.isEmpty()
                        ? "Chưa có đánh giá nào từ khách hàng cho cửa hàng."
                        : "Không có đánh giá nào phù hợp bộ lọc này.");
            }
            bindReplyBox();
            return;
        }
        if (emptyCard != null) emptyCard.setVisibility(View.GONE);

        if (selectedReview == null || !containsReview(filtered, selectedReview.id)) {
            selectedReview = filtered.get(0);
            for (Review r : filtered) {
                if (!r.hasShopReply()) {
                    selectedReview = r;
                    break;
                }
            }
        }

        for (Review r : filtered) {
            View card = ReviewCardBinder.inflateForShop(this, container, r, true);
            boolean isSelected = selectedReview != null && selectedReview.id == r.id;
            card.setBackgroundResource(isSelected ? R.drawable.bg_mint_soft_r15 : R.drawable.bg_white_r15);
            card.setOnClickListener(v -> {
                selectedReview = r;
                renderReviews();
            });
            container.addView(card);
        }
        bindReplyBox();
    }

    private static boolean containsReview(List<Review> list, int id) {
        for (Review r : list) {
            if (r.id == id) return true;
        }
        return false;
    }

    private void bindReplyBox() {
        View replyBox = findViewById(R.id.phanHoiCongKhai);
        TextView replyTitle = findViewById(R.id.phanHoiCongKhai2);
        EditText etReply = findViewById(R.id.oNhapPhanHoiCongKhai);
        TextView cta = findViewById(R.id.guiPhanHoiDanhGia);

        if (selectedReview == null) {
            if (replyBox != null) replyBox.setVisibility(View.GONE);
            if (cta != null) {
                cta.setText("Chưa có đánh giá để phản hồi");
                cta.setAlpha(0.6f);
            }
            return;
        }

        if (replyBox != null) replyBox.setVisibility(View.VISIBLE);
        if (replyTitle != null) {
            String code = selectedReview.orderCode != null && !selectedReview.orderCode.isEmpty()
                    ? " · " + selectedReview.orderCode : "";
            replyTitle.setText("Phản hồi công khai cho " + selectedReview.customerName + code);
        }
        if (etReply != null) {
            etReply.setText(selectedReview.hasShopReply() ? selectedReview.shopReply : "");
        }
        if (cta != null) {
            cta.setAlpha(1f);
            cta.setText(selectedReview.hasShopReply() ? "Cập nhật phản hồi đánh giá" : "Gửi phản hồi đánh giá");
        }
    }

    private void sendReply() {
        if (selectedReview == null) {
            Toast.makeText(this, "Chưa có đánh giá nào được chọn", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText etReply = findViewById(R.id.oNhapPhanHoiCongKhai);
        String reply = etReply != null ? etReply.getText().toString().trim() : "";
        if (reply.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập nội dung phản hồi cho khách", Toast.LENGTH_SHORT).show();
            if (etReply != null) etReply.requestFocus();
            return;
        }
        boolean ok = AppDatabaseHelper.getInstance(this).replyToShopReview(selectedReview.id, reply);
        if (!ok) {
            Toast.makeText(this, "Không lưu được phản hồi, vui lòng thử lại", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Đã gửi phản hồi công khai cho " + selectedReview.customerName, Toast.LENGTH_SHORT).show();
        loadFromDb();
    }
}
