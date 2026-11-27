package com.example.myapplication.feature.customer;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.map.XanhMapManager;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopFilterPrefs;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * KH01 · Khám phá tiệm giặt - Bản đồ thật OSM Carto Voyager và danh sách shop chuẩn từ SQLite & bộ lọc.
 */
public class Kh01Activity extends AppCompatActivity {

    private MapView mapView;
    private LinearLayout shopsContainer;
    private List<Shop> displayedShops = new ArrayList<>();
    private TextView tvShopCount;
    private String currentQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        XanhMapManager.initialize(this);
        setContentView(R.layout.activity_customer_shop_explore);

        Flow.bindBottomNav(this, "HOME");

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        View xemShop = findViewById(R.id.xemShopDaChon);
        if (xemShop != null) {
            xemShop.setOnClickListener(v -> {
                if (!displayedShops.isEmpty()) {
                    ShopFilterPrefs.setSelectedShopId(this, displayedShops.get(0).id);
                }
                Flow.openScreen(this, "KH38");
            });
        }

        View btnFilterIcon = findViewById(R.id.btnFilterIcon);
        if (btnFilterIcon != null) {
            btnFilterIcon.setOnClickListener(v -> Flow.openScreen(this, "KH02"));
        }

        View btnRecenter = findViewById(R.id.btnRecenter);
        if (btnRecenter != null) {
            btnRecenter.setOnClickListener(v -> {
                if (mapView != null) {
                    mapView.getController().animateTo(XanhMapManager.DEFAULT_CUSTOMER_LOCATION, 16.0, 600L);
                }
            });
        }

        shopsContainer = findViewById(R.id.shopsContainer);
        tvShopCount = findViewById(R.id.tvShopCount);

        setupFilterChips();
        setupSearch();
        setupMap();
        refreshFilterChipsAndList();
    }

    private void setupFilterChips() {
        TextView chipOpen = findViewById(R.id.chipOpen);
        TextView chipNearby = findViewById(R.id.chipNearby);
        TextView chipFilter = findViewById(R.id.chipFilter);

        if (chipOpen == null || chipNearby == null || chipFilter == null) return;

        chipOpen.setOnClickListener(v -> {
            ShopFilterPrefs.setSortAndOpen(this, true, ShopFilterPrefs.SORT_TOP_RATED);
            refreshFilterChipsAndList();
        });

        chipNearby.setOnClickListener(v -> {
            ShopFilterPrefs.FilterState cur = ShopFilterPrefs.load(this);
            ShopFilterPrefs.setSortAndOpen(this, cur.onlyOpen, ShopFilterPrefs.SORT_NEAREST);
            refreshFilterChipsAndList();
        });

        chipFilter.setOnClickListener(v -> Flow.openScreen(this, "KH02"));
    }

    private void refreshFilterChipsAndList() {
        TextView chipOpen = findViewById(R.id.chipOpen);
        TextView chipNearby = findViewById(R.id.chipNearby);
        TextView chipFilter = findViewById(R.id.chipFilter);

        if (chipOpen != null && chipNearby != null && chipFilter != null) {
            ShopFilterPrefs.FilterState filter = ShopFilterPrefs.load(this);
            boolean nearbySelected = ShopFilterPrefs.SORT_NEAREST.equals(filter.sortMode);
            boolean openSelected = !nearbySelected && filter.onlyOpen;

            styleChip(chipOpen, openSelected);
            styleChip(chipNearby, nearbySelected);

            int rules = filter.activeRuleCount();
            chipFilter.setText(rules > 0 ? ("Bộ lọc (" + rules + ")") : "Bộ lọc");
            styleChip(chipFilter, filter.hasCustomFilter());
        }

        loadShops(currentQuery);
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        chip.setTextColor(getColor(selected ? R.color.text_inverse : R.color.text_primary));
    }

    private void setupSearch() {
        EditText edtSearch = findViewById(R.id.edtSearch);
        if (edtSearch == null) return;

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim();
                loadShops(currentQuery);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadShops(String query) {
        if (shopsContainer == null) return;
        shopsContainer.removeAllViews();

        List<Shop> allShops = AppDatabaseHelper.getInstance(this).getAllShops();
        ShopFilterPrefs.FilterState filter = ShopFilterPrefs.load(this);
        List<Shop> filtered = ShopFilterPrefs.apply(allShops, filter);

        displayedShops = new ArrayList<>();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (Shop s : filtered) {
            if (!query.isEmpty()
                    && !s.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))
                    && !s.address.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))
                    && !s.servicesList.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) {
                continue;
            }

            displayedShops.add(s);
            View card = inflater.inflate(R.layout.item_customer_shop_explore_card, shopsContainer, false);
            TextView tvName = card.findViewById(R.id.tvShopName);
            TextView tvRating = card.findViewById(R.id.tvShopRating);
            TextView tvAddress = card.findViewById(R.id.tvShopAddress);
            TextView tvPrice = card.findViewById(R.id.tvShopPrice);
            TextView tvTag = card.findViewById(R.id.tvShopTag);

            if (tvName != null) tvName.setText(s.name);
            if (tvRating != null) {
                tvRating.setText(String.format(Locale.US, "★ %.1f (%d) · Cách %.1f km", s.rating, s.reviewCount, s.distanceKm));
            }
            if (tvAddress != null) tvAddress.setText(s.address);
            if (tvPrice != null) tvPrice.setText(String.format(Locale.US, "%,dđ", s.pricePerKg));
            if (tvTag != null) {
                String firstService = (s.servicesList != null && !s.servicesList.isEmpty())
                        ? s.servicesList.split(",")[0].trim() : "Giặt sấy";
                tvTag.setText("⚡ " + firstService + " · Giao Lavo Mini");
            }

            card.setOnClickListener(v -> {
                ShopFilterPrefs.setSelectedShopId(this, s.id);
                Flow.openScreen(this, "KH38");
            });
            shopsContainer.addView(card);
        }

        if (tvShopCount != null) {
            tvShopCount.setText(displayedShops.size() + " tiệm phù hợp đang nhận đơn");
        }
        TextView tvMapBadge = findViewById(R.id.tvMapLiveBadge);
        if (tvMapBadge != null) {
            tvMapBadge.setText("Bản đồ trực tiếp · " + displayedShops.size() + " tiệm gần bạn");
        }
    }

    private void setupMap() {
        mapView = findViewById(R.id.mapView);
        if (mapView == null) return;

        XanhMapManager.setupMapView(mapView, XanhMapManager.DEFAULT_CUSTOMER_LOCATION, 15.6);
        refreshMapMarkers();
    }

    private void refreshMapMarkers() {
        if (mapView == null) return;
        mapView.getOverlayManager().clear();

        Marker userMarker = new Marker(mapView);
        userMarker.setPosition(XanhMapManager.DEFAULT_CUSTOMER_LOCATION);
        userMarker.setTitle("Vị trí của bạn");
        userMarker.setIcon(XanhMapManager.createPinIcon(this, "Bạn", Color.parseColor("#E53935"), 46));
        userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlayManager().add(userMarker);

        List<Shop> shops = AppDatabaseHelper.getInstance(this).getAllShops();
        for (int i = 0; i < shops.size(); i++) {
            Shop shop = shops.get(i);
            Marker marker = new Marker(mapView);
            marker.setPosition(new GeoPoint(shop.latitude, shop.longitude));
            marker.setTitle(String.format(Locale.US, "%s · %,dđ/kg", shop.name, shop.pricePerKg));
            int color = i % 2 == 0 ? Color.parseColor("#00D2B4") : Color.parseColor("#075058");
            marker.setIcon(XanhMapManager.createPinIcon(this, "Shop", color, 46));
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setOnMarkerClickListener((m, mv) -> {
                ShopFilterPrefs.setSelectedShopId(this, shop.id);
                Flow.openScreen(this, "KH38");
                return true;
            });
            mapView.getOverlayManager().add(marker);
        }

        mapView.invalidate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
        refreshFilterChipsAndList();
        refreshMapMarkers();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mapView != null) mapView.onDetach();
    }
}
