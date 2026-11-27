package com.example.myapplication.feature.customer;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.Review;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * KH09 · Đánh giá dịch vụ.
 * Chấm sao tiệm + shipper, chọn điểm thích, đính kèm ảnh thật, viết nhận xét,
 * lưu vào bảng reviews và cập nhật điểm trung bình của tiệm + shipper.
 */
public class Kh09Activity extends AppCompatActivity {

    private static final int[] SHOP_STARS = {R.id.shopStar1, R.id.shopStar2, R.id.shopStar3, R.id.shopStar4, R.id.shopStar5};
    private static final int[] SHIP_STARS = {R.id.shipStar1, R.id.shipStar2, R.id.shipStar3, R.id.shipStar4, R.id.shipStar5};
    private static final int[] TAG_IDS = {R.id.tagClean, R.id.tagOnTime, R.id.tagFolded, R.id.tagFriendly, R.id.tagPrice, R.id.tagPacked};
    private static final String[] STAR_LABELS = {"", "Rất tệ", "Chưa hài lòng", "Bình thường", "Hài lòng", "Rất hài lòng"};
    private static final int STAR_ON = 0xFFF2B33D;
    private static final int STAR_OFF = 0xFFD6DCDB;
    private static final int MAX_PHOTOS = 5;

    private int shopStars = 5;
    private int shipStars = 5;
    private final boolean[] tagSelected = new boolean[TAG_IDS.length];
    private final List<String> photoPaths = new ArrayList<>();
    private Order order;
    private int userId;
    private boolean alreadyReviewed = false;

    private TextView btnPhoto;
    private HorizontalScrollView photoScroll;
    private LinearLayout photoPreviewRow;

    private final ActivityResultLauncher<String> pickImagesLauncher =
            registerForActivityResult(new ActivityResultContracts.GetMultipleContents(), uris -> {
                if (uris == null || uris.isEmpty()) return;
                final int remaining = MAX_PHOTOS - photoPaths.size();
                if (remaining <= 0) return;
                final int startIndex = photoPaths.size();
                new Thread(() -> {
                    List<String> newlySaved = new ArrayList<>();
                    int idx = startIndex;
                    for (Uri uri : uris) {
                        if (newlySaved.size() >= remaining) break;
                        String savedPath = copyImageToInternalStorage(uri, idx++);
                        if (savedPath != null) newlySaved.add(savedPath);
                    }
                    runOnUiThread(() -> {
                        if (!newlySaved.isEmpty()) {
                            photoPaths.addAll(newlySaved);
                            renderPhotoThumbnails();
                        } else {
                            Toast.makeText(this, "Không đọc được ảnh đã chọn", Toast.LENGTH_SHORT).show();
                        }
                    });
                }).start();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_rate_service);
        Flow.bindCommon(this);
        findViewById(R.id.back).setOnClickListener(v -> Flow.navigateBack(this));

        userId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int preferredOrderId = getIntent().getIntExtra("order_id", -1);
        order = db.getOrderToReview(userId, preferredOrderId);
        bindOrder();

        for (int i = 0; i < 5; i++) {
            final int value = i + 1;
            findViewById(SHOP_STARS[i]).setOnClickListener(v -> {
                if (alreadyReviewed) return;
                shopStars = value;
                renderStars();
            });
            findViewById(SHIP_STARS[i]).setOnClickListener(v -> {
                if (alreadyReviewed) return;
                shipStars = value;
                renderStars();
            });
        }
        for (int i = 0; i < TAG_IDS.length; i++) {
            final int idx = i;
            findViewById(TAG_IDS[i]).setOnClickListener(v -> {
                if (alreadyReviewed) return;
                tagSelected[idx] = !tagSelected[idx];
                renderTags();
            });
        }

        EditText etComment = findViewById(R.id.etComment);
        TextView tvCount = findViewById(R.id.tvCommentCount);
        etComment.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { tvCount.setText(s.length() + "/300"); }
        });

        btnPhoto = findViewById(R.id.btnAddPhoto);
        photoScroll = findViewById(R.id.photoPreviewScroll);
        photoPreviewRow = findViewById(R.id.photoPreviewRow);

        btnPhoto.setOnClickListener(v -> {
            if (alreadyReviewed) return;
            if (photoPaths.size() >= MAX_PHOTOS) {
                Toast.makeText(this, "Tối đa " + MAX_PHOTOS + " ảnh", Toast.LENGTH_SHORT).show();
                return;
            }
            pickImagesLauncher.launch("image/*");
        });

        if (order != null) {
            Review existing = db.getReviewByOrderId(order.id);
            if (existing != null) {
                alreadyReviewed = true;
                shopStars = existing.shopStars > 0 ? existing.shopStars : 5;
                shipStars = existing.shipperStars > 0 ? existing.shipperStars : 5;
                if (existing.tags != null) {
                    for (int i = 0; i < TAG_IDS.length; i++) {
                        String label = ((TextView) findViewById(TAG_IDS[i])).getText().toString();
                        tagSelected[i] = existing.tags.contains(label);
                    }
                }
                if (existing.comment != null) {
                    etComment.setText(existing.comment);
                }
                etComment.setEnabled(false);
                photoPaths.addAll(existing.getPhotoUriList());
                TextView btnSubmit = findViewById(R.id.guiDanhGia);
                btnSubmit.setText("✓ Đơn này đã được đánh giá");
                btnSubmit.setAlpha(0.7f);
                btnPhoto.setVisibility(View.GONE);
            }
        }

        findViewById(R.id.guiDanhGia).setOnClickListener(v -> submit(db, etComment.getText().toString().trim()));

        renderStars();
        renderTags();
        renderPhotoThumbnails();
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
        tvMeta.setText(order.orderCode + " · " + (order.statusLabel != null ? order.statusLabel : "")
                + (when != null && !when.isEmpty() ? " · " + when : ""));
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

    private void renderPhotoThumbnails() {
        if (btnPhoto != null) {
            btnPhoto.setText("＋  Thêm ảnh (" + photoPaths.size() + "/" + MAX_PHOTOS + ")");
        }
        if (photoScroll == null || photoPreviewRow == null) return;
        photoPreviewRow.removeAllViews();
        if (photoPaths.isEmpty()) {
            photoScroll.setVisibility(View.GONE);
            return;
        }
        photoScroll.setVisibility(View.VISIBLE);
        int sizePx = dp(68);
        int gapPx = dp(8);
        for (int i = 0; i < photoPaths.size(); i++) {
            final int idx = i;
            String path = photoPaths.get(i);
            FrameLayout box = new FrameLayout(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sizePx, sizePx);
            if (i > 0) lp.setMarginStart(gapPx);
            box.setLayoutParams(lp);

            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new FrameLayout.LayoutParams(sizePx, sizePx));
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundResource(R.drawable.bg_chip);
            Bitmap bm = decodeSampledBitmap(path, 220);
            if (bm != null) {
                iv.setImageBitmap(bm);
            } else {
                iv.setImageResource(R.drawable.ic_camera_add_outline);
            }
            box.addView(iv);

            if (!alreadyReviewed) {
                TextView remove = new TextView(this);
                FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(dp(20), dp(20));
                rlp.gravity = Gravity.TOP | Gravity.END;
                rlp.setMargins(0, dp(2), dp(2), 0);
                remove.setLayoutParams(rlp);
                remove.setText("×");
                remove.setTextSize(12);
                remove.setGravity(Gravity.CENTER);
                remove.setTextColor(getColor(R.color.white));
                remove.setBackgroundResource(R.drawable.bg_teal_dark_r15);
                remove.setOnClickListener(v -> {
                    photoPaths.remove(idx);
                    renderPhotoThumbnails();
                });
                box.addView(remove);
            }
            photoPreviewRow.addView(box);
        }
    }

    private String copyImageToInternalStorage(Uri uri, int index) {
        try {
            File dir = new File(getFilesDir(), "review_photos");
            if (!dir.exists() && !dir.mkdirs()) return null;
            Bitmap decoded;
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                decoded = BitmapFactory.decodeStream(is);
            }
            if (decoded == null) return null;
            Bitmap scaled = scaleDown(decoded, 1080);
            File out = new File(dir, "rev_" + System.currentTimeMillis() + "_" + index + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            if (scaled != decoded) decoded.recycle();
            scaled.recycle();
            return out.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap scaleDown(Bitmap src, int maxDim) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxDim && h <= maxDim) return src;
        float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
        return Bitmap.createScaledBitmap(src, Math.round(w * ratio), Math.round(h * ratio), true);
    }

    private static Bitmap decodeSampledBitmap(String path, int reqSize) {
        if (path == null || path.isEmpty()) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, opts);
        int sample = 1;
        while (opts.outWidth / sample > reqSize * 2 || opts.outHeight / sample > reqSize * 2) {
            sample *= 2;
        }
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, opts);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void submit(AppDatabaseHelper db, String comment) {
        if (order == null) {
            Toast.makeText(this, "Chưa có đơn hoàn tất để đánh giá", Toast.LENGTH_SHORT).show();
            return;
        }
        if (alreadyReviewed || db.hasReviewForOrder(order.id)) {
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
        String joinedPhotos = TextUtils.join("|", photoPaths);
        long id = db.insertReview(order, userId, shopStars, shipStars,
                String.join(", ", tags), comment, photoPaths.size(), joinedPhotos, now);
        if (id <= 0) {
            Toast.makeText(this, "Không lưu được đánh giá, thử lại", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Cảm ơn bạn đã đánh giá Shop & Shipper!", Toast.LENGTH_SHORT).show();
        finish();
    }
}
