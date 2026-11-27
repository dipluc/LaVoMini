package com.example.myapplication.feature.customer;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.core.database.NotificationItem;
import com.example.myapplication.core.ui.TimeAgo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adapter cho RecyclerView danh sách thông báo (KH11) — dữ liệu thật từ SQLite.
 */
public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {

    public interface OnItemClick {
        void onClick(NotificationItem item);
    }

    private final List<NotificationItem> items = new ArrayList<>();
    private final OnItemClick listener;

    public NotificationAdapter(OnItemClick listener) {
        this.listener = listener;
    }

    public void submit(List<NotificationItem> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        NotificationItem item = items.get(position);
        h.title.setText(item.title);
        h.desc.setText(item.content == null ? "" : item.content);
        h.icon.setImageResource(iconFor(item));

        String time = TimeAgo.format(item.createdAt).toUpperCase(new Locale("vi", "VN"));
        Typeface semibold = ResourcesCompat.getFont(h.itemView.getContext(), R.font.inter_semibold);
        Typeface medium = ResourcesCompat.getFont(h.itemView.getContext(), R.font.inter_medium);

        if (!item.isRead) {
            h.itemView.setBackgroundResource(R.drawable.bg_notif_unread);
            h.dot.setVisibility(View.VISIBLE);
            h.meta.setText(time.isEmpty() ? "MỚI" : "MỚI · " + time);
            h.meta.setTextColor(color(h, R.color.brand_800));
            h.meta.setTypeface(semibold);
            h.title.setTextColor(color(h, R.color.text_strong));
            h.title.setTypeface(semibold);
            h.desc.setTextColor(color(h, R.color.text_primary));
        } else {
            h.itemView.setBackgroundResource(R.drawable.bg_white_r15);
            h.dot.setVisibility(View.GONE);
            h.meta.setText(time);
            h.meta.setTextColor(color(h, R.color.text_tertiary));
            h.meta.setTypeface(medium);
            h.title.setTextColor(color(h, R.color.text_secondary));
            h.title.setTypeface(medium);
            h.desc.setTextColor(color(h, R.color.text_tertiary));
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private int color(VH h, int res) {
        return ContextCompat.getColor(h.itemView.getContext(), res);
    }

    /** Chọn icon theo nội dung thông báo. */
    private int iconFor(NotificationItem item) {
        String text = ((item.title != null ? item.title : "") + " " + (item.content != null ? item.content : ""))
                .toLowerCase(Locale.ROOT);
        if (text.contains("co2") || text.contains("khí thải") || text.contains("tiết kiệm")) return R.drawable.ic_notif_co2;
        if (text.contains("admin") || text.contains("phản hồi") || text.contains("hỗ trợ")
                || "SUPPORT".equalsIgnoreCase(item.type)) return R.drawable.ic_support_3d;
        if (text.contains("tài xế") || text.contains("shipper") || text.contains("đang giao")
                || text.contains("lấy đồ")) return R.drawable.ic_support_shipper;
        return R.drawable.ic_notif_order_check;
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final ImageView dot;
        final TextView meta;
        final TextView title;
        final TextView desc;

        VH(@NonNull View v) {
            super(v);
            icon = v.findViewById(R.id.itemIcon);
            dot = v.findViewById(R.id.itemDot);
            meta = v.findViewById(R.id.itemMeta);
            title = v.findViewById(R.id.itemTitle);
            desc = v.findViewById(R.id.itemDesc);
        }
    }
}
