package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.Review;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShopFilterPrefs;
import com.example.myapplication.core.ui.ReviewCardBinder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * KH39 · Đánh giá của khách.
 * Đọc dữ liệu đánh giá thật từ bảng reviews trong SQLite, tính phân bố sao và lọc theo mức sao.
 */
public class Kh39Activity extends AppCompatActivity {

    private int filterTab = 0; // 0 = Tất cả, 1 = 5 sao, 2 = 1-4 sao
    private List<Review> allReviews = new ArrayList<>();
    private Shop shop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_shop_reviews);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.tatCa, R.id.n5Sao, R.id.n13Sao},
                new int[]{R.id.tatCa2, R.id.n5Sao2, R.id.n13Sao2},
                0,
                idx -> {
                    filterTab = idx;
                    renderReviews();
                }
        );

        View btnOrder = findViewById(R.id.chonDichVuTaiShop);
        if (btnOrder != null) {
            btnOrder.setOnClickListener(v -> Flow.openScreen(this, "KH31"));
        }

        TextView btnMore = findViewById(R.id.xemThemDanhGia);
        if (btnMore != null) {
            btnMore.setOnClickListener(v -> {
                AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
                int userId = SessionManager.ensureCustomerSession(this);
                Order unreviewed = db.getLatestOrderToReview(userId);
                if (unreviewed != null && !db.hasReviewForOrder(unreviewed.id)) {
                    Flow.openScreen(this, "KH09");
                } else {
                    Toast.makeText(this,
                            allReviews.isEmpty()
                                    ? "Chưa có đánh giá chi tiết nào"
                                    : "Đã hiển thị toàn bộ " + allReviews.size() + " đánh giá thật",
                            Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFromDb();
    }

    private void loadFromDb() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        shop = db.getShopById(ShopFilterPrefs.getSelectedShopId(this));
        if (shop == null) {
            List<Shop> shops = db.getAllShops();
            if (!shops.isEmpty()) shop = shops.get(0);
        }

        if (shop != null) {
            TextView tvTitle = findViewById(R.id.danhGiaCuaKhach);
            if (tvTitle != null) {
                tvTitle.setText("Đánh giá · " + shop.name);
            }
            allReviews = db.getReviewsForShop(shop.name);
        } else {
            allReviews = db.getReviewsForShop(null);
        }

        bindSummary();
        renderReviews();
        updateSecondaryCta();
    }

    private void updateSecondaryCta() {
        TextView btnMore = findViewById(R.id.xemThemDanhGia);
        if (btnMore == null) return;
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int userId = SessionManager.ensureCustomerSession(this);
        Order candidate = db.getLatestOrderToReview(userId);
        if (candidate != null && !db.hasReviewForOrder(candidate.id)) {
            btnMore.setText("Viết đánh giá cho đơn " + candidate.orderCode);
        } else {
            btnMore.setText(allReviews.isEmpty() ? "Chưa có đánh giá" : "Đã tải toàn bộ đánh giá (" + allReviews.size() + ")");
        }
    }

    private void bindSummary() {
        int[] counts = new int[6];
        for (Review r : allReviews) {
            if (r.shopStars >= 1 && r.shopStars <= 5) counts[r.shopStars]++;
        }

        double rating = shop != null ? shop.rating : 0.0;
        if (rating <= 0 && !allReviews.isEmpty()) {
            int sum = 0;
            for (Review r : allReviews) sum += r.shopStars;
            rating = (double) sum / allReviews.size();
        }
        TextView tvScore = findViewById(R.id.n495);
        if (tvScore != null) {
            tvScore.setText(String.format(Locale.US, "%.1f", rating).replace('.', ','));
        }
        TextView tvStars = findViewById(R.id.tvSummaryStars);
        if (tvStars != null) {
            tvStars.setText(Review.starsText((int) Math.round(rating)));
        }
        TextView tvCount = findViewById(R.id.n128DanhGia);
        if (tvCount != null) {
            int shopTotal = shop != null ? Math.max(shop.reviewCount, allReviews.size()) : allReviews.size();
            tvCount.setText(shopTotal + " đánh giá");
        }

        int max = Math.max(1, allReviews.size());
        setBar(R.id.thanh5Sao, R.id.n116, counts[5], max);
        setBar(R.id.thanh4Sao, R.id.n11, counts[4], max);
        setBar(R.id.thanh3Sao, R.id.n1, counts[3], max);
        setBar(R.id.thanh2Sao, R.id.n0, counts[2], max);
        setBar(R.id.thanh1Sao, R.id.n02, counts[1], max);
    }

    private void setBar(int barId, int countId, int count, int max) {
        ProgressBar pb = findViewById(barId);
        if (pb != null) {
            pb.setMax(max);
            pb.setProgress(count);
        }
        TextView tv = findViewById(countId);
        if (tv != null) tv.setText(String.valueOf(count));
    }

    private void renderReviews() {
        LinearLayout container = findViewById(R.id.reviewsContainer);
        View emptyCard = findViewById(R.id.emptyReviewsCard);
        TextView emptyText = findViewById(R.id.tvEmptyReviews);
        if (container == null) return;
        container.removeAllViews();

        List<Review> filtered = new ArrayList<>();
        for (Review r : allReviews) {
            if (filterTab == 1 && r.shopStars != 5) continue;
            if (filterTab == 2 && r.shopStars == 5) continue;
            filtered.add(r);
        }

        if (filtered.isEmpty()) {
            if (emptyCard != null) emptyCard.setVisibility(View.VISIBLE);
            if (emptyText != null) {
                emptyText.setText(allReviews.isEmpty()
                        ? "Chưa có bình luận chi tiết nào cho tiệm này.\nHoàn tất một đơn giặt để gửi đánh giá thực tế đầu tiên!"
                        : "Không có đánh giá nào thuộc mục lọc này.");
            }
            return;
        }
        if (emptyCard != null) emptyCard.setVisibility(View.GONE);
        for (Review r : filtered) {
            container.addView(ReviewCardBinder.inflateForShop(this, container, r, false));
        }
    }
}
