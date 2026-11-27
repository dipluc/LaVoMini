package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Service;
import com.example.myapplication.core.navigation.Flow;

import java.util.List;

/**
 * SHOP06 · Dịch vụ và bảng giá — đọc/ghi THẬT vào bảng services.
 */
public class Shop06Activity extends AppCompatActivity {

    private final int[] cardIds = {R.id.giatSay18000dKg, R.id.giatHap35000dMon, R.id.chanGa60000dMon};
    private final int[] titleIds = {R.id.giatSay18000dKg2, R.id.giatHap35000dMon2, R.id.chanGa60000dMon2};
    private final int[] subIds = {R.id.thoiGianChuan24GioDangBat, R.id.thoiGianChuan48GioDangBat, R.id.thoiGianChuan48GioDangBat2};

    private AppDatabaseHelper db;
    private int selectedId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_services_pricing);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        db = AppDatabaseHelper.getInstance(this);

        Flow.bindSegmentedBar(this,
                new int[]{R.id.dangBat, R.id.tamTat},
                new int[]{R.id.dangBat2, R.id.tamTat2}, 0, idx -> {});

        // Lưu thay đổi đơn giá / mô tả của dịch vụ đang chọn vào DB.
        View save = findViewById(R.id.luuDichVu);
        if (save != null) save.setOnClickListener(v -> saveSelected());

        // Thêm dịch vụ mới thật vào bảng giá.
        View add = findViewById(R.id.themDichVuMoi);
        if (add != null) add.setOnClickListener(v -> {
            long id = db.addService("Dịch vụ mới", "24 giờ · 3 kg", 20000, "/kg", "gh_washing_machine_1");
            if (id > 0) {
                selectedId = (int) id;
                Toast.makeText(this, "Đã thêm dịch vụ mới · chỉnh giá rồi bấm Lưu", Toast.LENGTH_SHORT).show();
            }
            render();
        });

        render();
    }

    private void render() {
        List<Service> services = db.getServices();
        for (int i = 0; i < cardIds.length; i++) {
            View card = findViewById(cardIds[i]);
            if (i < services.size()) {
                Service s = services.get(i);
                if (card != null) {
                    card.setVisibility(View.VISIBLE);
                    card.setOnClickListener(v -> select(s));
                }
                setText(titleIds[i], s.name + " · " + money(s.price) + "đ" + (s.unit == null ? "" : s.unit));
                setText(subIds[i], s.description != null ? s.description : "");
            } else if (card != null) {
                card.setVisibility(View.GONE);
            }
        }
        if (selectedId < 0 && !services.isEmpty()) {
            select(services.get(0));
        } else if (selectedId >= 0) {
            for (Service s : services) if (s.id == selectedId) { select(s); break; }
        }
    }

    private void select(Service s) {
        selectedId = s.id;
        setText(R.id.chinhSuaGiatSay, "Chỉnh sửa: " + s.name);
        EditText price = findViewById(R.id.oNhapDonGiaDKg);
        if (price != null) price.setText(money(s.price));
        EditText spec = findViewById(R.id.oNhapThoiGianXuLyToiThieu);
        if (spec != null) spec.setText(s.description != null ? s.description : "");
    }

    private void saveSelected() {
        if (selectedId < 0) {
            Toast.makeText(this, "Chọn một dịch vụ để chỉnh sửa", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText priceEt = findViewById(R.id.oNhapDonGiaDKg);
        EditText specEt = findViewById(R.id.oNhapThoiGianXuLyToiThieu);
        int price = parsePrice(priceEt != null ? priceEt.getText().toString() : "");
        if (price <= 0) {
            if (priceEt != null) priceEt.setError("Đơn giá không hợp lệ");
            return;
        }
        String spec = specEt != null ? specEt.getText().toString().trim() : null;
        boolean ok = db.updateService(selectedId, price, null, spec);
        Toast.makeText(this, ok ? "Đã lưu bảng giá" : "Không lưu được", Toast.LENGTH_SHORT).show();
        render();
    }

    private int parsePrice(String s) {
        if (s == null) return -1;
        String digits = s.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return -1;
        try { return Integer.parseInt(digits); } catch (Exception e) { return -1; }
    }

    private String money(int amount) {
        return String.format(java.util.Locale.US, "%,d", amount).replace(',', '.');
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null) render();
    }
}
