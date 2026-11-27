package com.example.myapplication.feature.admin;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.OperatingConfig;
import com.example.myapplication.core.session.OperatingConfigStore;

/** Real, validated settings backed by the local database. */
public class Ad09Activity extends AppCompatActivity {
    private final EditText[] fields = new EditText[7];
    private TextView status;
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_admin_fees_and_zones);
        if (!Flow.requireRole(this, "ADMIN")) return;
        Flow.bindCommon(this);
        OperatingConfig c = OperatingConfigStore.load(this);
        LinearLayout base = card(R.id.phiCoBanMoiChieu);
        status = label(base, OperatingConfigStore.isSaved(this) ? "Cấu hình dùng chung cho các vai trò trên máy" : "Chưa lưu cấu hình · Đang dùng mức mặc định", 12);
        field(base, 0, "Phí cơ bản mỗi chiều (đ)", String.valueOf(c.baseFee), true);
        field(base, 1, "Áp dụng cho số km đầu", String.valueOf(c.baseKm), true);
        field(card(R.id.tuKmTiepTheo), 2, "Phí mỗi km vượt mức (đ, làm tròn lên)", String.valueOf(c.extraKmFee), true);
        field(card(R.id.hoaHongTrenTienGiat), 3, "Hoa hồng trên tiền giặt (%)", String.valueOf(c.commissionPercent), true);
        field(card(R.id.tyLePhiGiaoNhanChoShipper), 4, "Phần phí giao nhận của shipper (%)", String.valueOf(c.shipperPercent), true);
        LinearLayout area = card(R.id.khuVucThiDiem);
        field(area, 5, "Khu vực phục vụ", c.areas, false);
        fields[5].setHint("Ví dụ: Bình Thạnh, Thủ Đức");
        label(area, "Phân cách bằng dấu phẩy. Để trống nếu không giới hạn. Kiểm tra theo tên khu vực trong địa chỉ.", 12);
        LinearLayout slots = card(R.id.khungGioGiaoNhan);
        field(slots, 6, "Bốn khung giờ giao nhận", c.slots, false);
        label(slots, "Ví dụ: 08-10,10-12,14-16,18-20. Lấy đồ dùng cả 4 khung; trả đồ dùng 2 khung cuối.", 12);
        LinearLayout rules = card(R.id.chiTiet);
        label(rules, "Quy tắc đang áp dụng", 16);
        label(rules, "• Phí mỗi chiều = phí cơ bản + phần km vượt mức làm tròn lên.\n• Cự ly hiện tính theo đường thẳng giữa ghim địa chỉ và tiệm, là phí dự kiến.\n• Đơn mới lưu tỷ lệ chia tiền tại thời điểm đặt; đổi cấu hình không tính lại đơn cũ.", 14);
        label(rules, "Chưa hỗ trợ tự động: ngưỡng duyệt tăng giá, thời hạn shop xác nhận, hết hạn lời mời shipper và thời hạn khiếu nại. Các giá trị mẫu trước đây đã được bỏ.", 14);
        label(rules, "Cấu hình dùng chung trong ứng dụng trên máy này. Khi chuyển sang khách, tiệm hoặc shipper, đơn mới dùng mức đã lưu. Thiết bị khác chưa được đồng bộ.", 12);
        if (saved != null) for (int i = 0; i < fields.length; i++) fields[i].setText(saved.getString("field" + i, fields[i].getText().toString()));
        findViewById(R.id.luuCauHinhMoi).setOnClickListener(v -> save());
        Flow.bindScreen(this, R.id.xemLichSuCauHinh, "AD11");
        int[] fee = {R.id.phiCoBanMoiChieu, R.id.tuKmTiepTheo, R.id.hoaHongTrenTienGiat, R.id.tyLePhiGiaoNhanChoShipper};
        int[] areas = {R.id.khuVucThiDiem, R.id.khungGioGiaoNhan};
        java.util.function.IntConsumer select = idx -> {
            for (int id : fee) findViewById(id).setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
            for (int id : areas) findViewById(id).setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
            rules.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        };
        Flow.bindSegmentedBar(this, new int[]{R.id.phiAmpChiaSe, R.id.khuVuc, R.id.quyTac},
                new int[]{R.id.phiAmpChiaSe2, R.id.khuVuc2, R.id.quyTac2}, 0, select::accept);
        select.accept(0);
    }
    private void save() {
        try {
            OperatingConfig c = new OperatingConfig();
            c.baseFee = number(0); c.baseKm = number(1); c.extraKmFee = number(2);
            c.commissionPercent = number(3); c.shipperPercent = number(4);
            c.areas = fields[5].getText().toString().trim(); c.slots = fields[6].getText().toString().trim();
            c.validate();
            OperatingConfigStore.save(this, c);
            status.setText("Đã lưu dùng chung · Áp dụng cho đơn mới");
            Toast.makeText(this, "Đã lưu cấu hình và lịch sử thay đổi", Toast.LENGTH_SHORT).show();
        } catch (IllegalArgumentException e) {
            new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Kiểm tra cấu hình").setMessage(e.getMessage()).setPositiveButton("Đã hiểu", null).show();
        } catch (RuntimeException e) {
            Toast.makeText(this, "Không lưu được cấu hình. Vui lòng thử lại.", Toast.LENGTH_LONG).show();
        }
    }
    private int number(int index) {
        try { return Integer.parseInt(fields[index].getText().toString().trim()); }
        catch (NumberFormatException e) {
            fields[index].setError("Nhập số nguyên hợp lệ");
            throw new IllegalArgumentException("Các ô phí, cự ly và tỷ lệ phải là số nguyên, không kèm đơn vị.");
        }
    }
    private LinearLayout card(int id) {
        LinearLayout layout = findViewById(id);
        layout.removeAllViews();
        return layout;
    }
    private TextView label(LinearLayout parent, String text, int size) {
        TextView v = new TextView(this); v.setText(text); v.setTextSize(size);
        v.setTextColor(getColor(R.color.text_primary)); v.setPadding(0, dp(6), 0, dp(8));
        parent.addView(v); return v;
    }
    private void field(LinearLayout parent, int index, String title, String value, boolean numeric) {
        label(parent, title, 13);
        EditText input = new EditText(this);
        input.setTextSize(14); input.setTextColor(getColor(R.color.text_primary));
        input.setBackgroundResource(R.drawable.bg_input_field); input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setMinHeight(dp(52)); input.setSingleLine(numeric);
        input.setInputType(numeric ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setText(value); parent.addView(input, new LinearLayout.LayoutParams(-1, -2)); fields[index] = input;
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        for (int i = 0; i < fields.length; i++) if (fields[i] != null) out.putString("field" + i, fields[i].getText().toString());
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
