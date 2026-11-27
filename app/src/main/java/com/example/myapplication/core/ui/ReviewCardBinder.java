package com.example.myapplication.core.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.myapplication.R;
import com.example.myapplication.core.database.Review;

import java.util.List;

/**
 * Helper dựng card đánh giá thật từ bảng reviews (hiển thị sao Shop, sao Shipper,
 * tags, ảnh đính kèm và phản hồi từ cửa hàng).
 */
public final class ReviewCardBinder {

    private ReviewCardBinder() {}

    public static View inflateForShop(Activity activity, ViewGroup parent, Review r, boolean shopOwnerMode) {
        View card = LayoutInflater.from(activity).inflate(R.layout.item_review_card, parent, false);

        TextView badge = card.findViewById(R.id.tvReviewBadge);
        if (shopOwnerMode) {
            if (r.hasShopReply()) {
                badge.setText("✓ ĐÃ PHẢN HỒI");
                badge.setTextColor(activity.getColor(R.color.status_success));
            } else {
                badge.setText("CHƯA PHẢN HỒI");
                badge.setTextColor(activity.getColor(R.color.brand_800));
            }
        } else {
            badge.setText(r.hasShopReply() ? "SHOP ĐÃ PHẢN HỒI" : "ĐÃ DÙNG DỊCH VỤ");
            badge.setTextColor(activity.getColor(R.color.brand_800));
        }

        TextView metaTop = card.findViewById(R.id.tvReviewMetaTop);
        String code = r.orderCode != null && !r.orderCode.isEmpty() ? r.orderCode + " · " : "";
        metaTop.setText(code + (r.createdAt != null ? r.createdAt : ""));

        ((TextView) card.findViewById(R.id.tvReviewerName)).setText(
                r.customerName != null && !r.customerName.isEmpty() ? r.customerName : "Khách hàng");
        ((TextView) card.findViewById(R.id.tvReviewStars)).setText(Review.starsText(r.shopStars));

        TextView shipperRow = card.findViewById(R.id.tvShipperSubRating);
        if (r.shipperStars > 0) {
            String shipName = r.shipperName != null && !r.shipperName.trim().isEmpty()
                    && !"Chưa phân công".equalsIgnoreCase(r.shipperName.trim())
                    ? r.shipperName : "Tài xế giao nhận";
            shipperRow.setText("Shipper: " + shipName + " · " + Review.starsText(r.shipperStars));
            shipperRow.setVisibility(View.VISIBLE);
        } else {
            shipperRow.setVisibility(View.GONE);
        }

        TextView tagsTv = card.findViewById(R.id.tvReviewTags);
        if (r.tags != null && !r.tags.trim().isEmpty()) {
            tagsTv.setText(r.tags.trim().replace(", ", " · "));
            tagsTv.setVisibility(View.VISIBLE);
        } else {
            tagsTv.setVisibility(View.GONE);
        }

        TextView commentTv = card.findViewById(R.id.tvReviewComment);
        if (r.comment != null && !r.comment.trim().isEmpty()) {
            commentTv.setText(r.comment.trim());
            commentTv.setTextColor(activity.getColor(R.color.text_secondary));
        } else {
            commentTv.setText("Khách hàng chấm sao nhanh, không để lại bình luận thêm.");
            commentTv.setTextColor(activity.getColor(R.color.text_muted));
        }

        bindPhotos(activity, card, r.getPhotoUriList());

        TextView serviceTv = card.findViewById(R.id.tvReviewService);
        if (r.serviceSummary != null && !r.serviceSummary.isEmpty()) {
            serviceTv.setText("Dịch vụ: " + r.serviceSummary);
            serviceTv.setVisibility(View.VISIBLE);
        } else {
            serviceTv.setVisibility(View.GONE);
        }

        View replyBox = card.findViewById(R.id.shopReplyBox);
        if (r.hasShopReply()) {
            replyBox.setVisibility(View.VISIBLE);
            ((TextView) card.findViewById(R.id.tvShopReplyBody)).setText(r.shopReply.trim());
            TextView replyTime = card.findViewById(R.id.tvShopReplyTime);
            replyTime.setText(r.shopReplyAt != null && !r.shopReplyAt.isEmpty() ? r.shopReplyAt : "");
        } else {
            replyBox.setVisibility(View.GONE);
        }

        return card;
    }

    public static View inflateForShipper(Activity activity, ViewGroup parent, Review r) {
        View card = LayoutInflater.from(activity).inflate(R.layout.item_review_card, parent, false);

        TextView badge = card.findViewById(R.id.tvReviewBadge);
        badge.setText(r.shopName != null && !r.shopName.isEmpty() ? r.shopName : "CHUYẾN GIAO NHẬN");

        TextView metaTop = card.findViewById(R.id.tvReviewMetaTop);
        String code = r.orderCode != null && !r.orderCode.isEmpty() ? r.orderCode + " · " : "";
        metaTop.setText(code + (r.createdAt != null ? r.createdAt : ""));

        ((TextView) card.findViewById(R.id.tvReviewerName)).setText(
                r.customerName != null && !r.customerName.isEmpty() ? r.customerName : "Khách hàng");
        ((TextView) card.findViewById(R.id.tvReviewStars)).setText(Review.starsText(r.shipperStars));

        TextView sub = card.findViewById(R.id.tvShipperSubRating);
        sub.setText("Đánh giá tiệm: " + Review.starsText(r.shopStars));
        sub.setVisibility(View.VISIBLE);

        card.findViewById(R.id.tvReviewTags).setVisibility(View.GONE);

        TextView commentTv = card.findViewById(R.id.tvReviewComment);
        if (r.comment != null && !r.comment.trim().isEmpty()) {
            commentTv.setText(r.comment.trim());
            commentTv.setTextColor(activity.getColor(R.color.text_secondary));
        } else {
            commentTv.setText("Khách đã chấm " + r.shipperStars + " sao cho chuyến giao nhận.");
            commentTv.setTextColor(activity.getColor(R.color.text_muted));
        }

        bindPhotos(activity, card, r.getPhotoUriList());
        card.findViewById(R.id.tvReviewService).setVisibility(View.GONE);
        card.findViewById(R.id.shopReplyBox).setVisibility(View.GONE);
        return card;
    }

    private static void bindPhotos(Activity activity, View card, List<String> paths) {
        View scroll = card.findViewById(R.id.photoGalleryScroll);
        LinearLayout row = card.findViewById(R.id.photoGalleryRow);
        row.removeAllViews();
        if (paths == null || paths.isEmpty()) {
            scroll.setVisibility(View.GONE);
            return;
        }
        float d = activity.getResources().getDisplayMetrics().density;
        int size = Math.round(64 * d);
        int gap = Math.round(8 * d);
        int added = 0;
        for (String path : paths) {
            Bitmap bm = decodeSampled(path, 220);
            if (bm == null) continue;
            ImageView iv = new ImageView(activity);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            if (added > 0) lp.setMarginStart(gap);
            iv.setLayoutParams(lp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundResource(R.drawable.bg_chip);
            iv.setImageBitmap(bm);
            iv.setOnClickListener(v -> showFullPhotoDialog(activity, path));
            row.addView(iv);
            added++;
        }
        scroll.setVisibility(added > 0 ? View.VISIBLE : View.GONE);
    }

    private static void showFullPhotoDialog(Activity activity, String path) {
        Bitmap bm = decodeSampled(path, 1080);
        if (bm == null) return;
        Dialog dlg = new Dialog(activity);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ImageView iv = new ImageView(activity);
        iv.setImageBitmap(bm);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setBackgroundColor(0xEE111817);
        int pad = Math.round(16 * activity.getResources().getDisplayMetrics().density);
        iv.setPadding(pad, pad, pad, pad);
        iv.setOnClickListener(v -> dlg.dismiss());
        dlg.setContentView(iv);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dlg.show();
    }

    private static Bitmap decodeSampled(String path, int reqSize) {
        if (path == null || path.isEmpty()) return null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, opts);
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return null;
            int sample = 1;
            while (opts.outWidth / sample > reqSize * 2 || opts.outHeight / sample > reqSize * 2) {
                sample *= 2;
            }
            opts.inJustDecodeBounds = false;
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Exception e) {
            return null;
        }
    }
}
