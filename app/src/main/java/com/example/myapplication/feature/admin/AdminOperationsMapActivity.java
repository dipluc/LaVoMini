package com.example.myapplication.feature.admin;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.geo.GeoCenter;
import com.example.myapplication.core.map.XanhMapManager;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.AdminList;
import com.example.myapplication.core.ui.XanhModalSheet;

import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bản đồ vận hành thực tế (OpenStreetMap) cho Admin.
 * Hiển thị vị trí các cửa hàng, đơn hàng đang chạy và shipper có GPS thật từ SQLite.
 */
public class AdminOperationsMapActivity extends AppCompatActivity {

    public static final String EXTRA_PERIOD = "extra_period";

    private MapView mapView;
    private int selectedLayerIndex = 0; // 0 = OSM Chuẩn, 1 = Vệ tinh, 2 = Ban đêm
    private int filterMode = 0; // 0 = Tất cả, 1 = Cửa hàng, 2 = Đơn chạy, 3 = Shipper
    private boolean onlyBinhThanh = false;

    private final List<GeoPoint> renderedPoints = new ArrayList<>();

    private TextView tvMapTitle;
    private TextView tvMapSubtitle;
    private TextView tvPinBadge;
    private TextView tvPinTitle;
    private TextView tvPinSubtitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Flow.requireRole(this, "ADMIN")) return;

        XanhMapManager.initialize(this);
        setContentView(R.layout.activity_admin_operations_map);

        onlyBinhThanh = getIntent().getIntExtra(EXTRA_PERIOD, 0) == 2;

        mapView = findViewById(R.id.mapView);
        tvMapTitle = findViewById(R.id.tvMapTitle);
        tvMapSubtitle = findViewById(R.id.tvMapSubtitle);
        tvPinBadge = findViewById(R.id.tvPinBadge);
        tvPinTitle = findViewById(R.id.tvPinTitle);
        tvPinSubtitle = findViewById(R.id.tvPinSubtitle);

        if (tvMapTitle != null) {
            tvMapTitle.setText(onlyBinhThanh
                    ? "Bản đồ vận hành · Bình Thạnh"
                    : "Bản đồ vận hành · TP.HCM");
        }

        GeoPoint initialCenter = new GeoPoint(GeoCenter.LAT, GeoCenter.LON);
        XanhMapManager.setupMapView(mapView, initialCenter, 13.5);

        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        View fabLayers = findViewById(R.id.fabLayers);
        if (fabLayers != null) fabLayers.setOnClickListener(v -> showLayerPicker());

        View fabRefresh = findViewById(R.id.fabRefresh);
        if (fabRefresh != null) {
            fabRefresh.setOnClickListener(v -> {
                renderMapData(true);
                Toast.makeText(this, "Đã làm mới dữ liệu bản đồ", Toast.LENGTH_SHORT).show();
            });
        }

        View fabCenter = findViewById(R.id.fabCenter);
        if (fabCenter != null) fabCenter.setOnClickListener(v -> centerMapOnData());

        Flow.bindSegmentedBar(this,
                new int[]{R.id.tabAll, R.id.tabShops, R.id.tabOrders, R.id.tabShippers},
                new int[]{R.id.tabAllText, R.id.tabShopsText, R.id.tabOrdersText, R.id.tabShippersText},
                0,
                idx -> {
                    filterMode = idx;
                    renderMapData(false);
                });

        View btnOrders = findViewById(R.id.btnOpenOrders);
        if (btnOrders != null) btnOrders.setOnClickListener(v -> Flow.openScreen(this, "AD05"));

        View btnPartners = findViewById(R.id.btnOpenPartners);
        if (btnPartners != null) btnPartners.setOnClickListener(v -> Flow.openScreen(this, "AD02"));

        renderMapData(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
        renderMapData(false);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }

    private void renderMapData(boolean recenter) {
        if (mapView == null) return;
        mapView.getOverlays().clear();
        renderedPoints.clear();

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        List<Shop> allShops = db.getAllShops();
        List<Order> allOrders = db.getAllOrders();
        List<AppDatabaseHelper.ShipperCandidate> shippers = db.rankShippers(-1);

        // Đếm đơn đang chạy / chờ nhận theo từng shop
        Map<Integer, List<Order>> activeOrdersByShop = new HashMap<>();
        int runningOrderCount = 0;
        for (Order o : allOrders) {
            boolean active = "RUNNING".equalsIgnoreCase(o.status) || "PENDING".equalsIgnoreCase(o.status);
            if (!active) continue;
            if (onlyBinhThanh && !isBinhThanhOrder(o)) continue;
            runningOrderCount++;
            activeOrdersByShop.computeIfAbsent(o.shopId, k -> new ArrayList<>()).add(o);
        }

        int openShops = 0;
        int totalVisibleShops = 0;
        int shopsWithCoords = 0;
        for (Shop sh : allShops) {
            if (onlyBinhThanh && (sh.address == null || !sh.address.contains("Bình Thạnh"))) continue;
            totalVisibleShops++;
            boolean isOpen = "OPEN".equalsIgnoreCase(sh.status);
            if (isOpen) openShops++;

            List<Order> shopOrders = activeOrdersByShop.get(sh.id);
            int shopOrderCount = shopOrders == null ? 0 : shopOrders.size();

            boolean showThisShop = (filterMode == 0 || filterMode == 1)
                    || (filterMode == 2 && shopOrderCount > 0);
            if (showThisShop && (sh.latitude != 0 || sh.longitude != 0)) {
                shopsWithCoords++;
                GeoPoint pt = new GeoPoint(sh.latitude, sh.longitude);
                renderedPoints.add(pt);
                addShopMarker(sh, pt, isOpen, shopOrderCount);
            }
        }

        int onlineShippers = 0;
        int shippersWithCoords = 0;
        for (AppDatabaseHelper.ShipperCandidate cand : shippers) {
            if (cand.online) onlineShippers++;
            boolean showShipper = (filterMode == 0 || filterMode == 3)
                    || (filterMode == 2 && cand.activeTrips > 0);
            if (showShipper && cand.hasLocation && (cand.lat != 0 || cand.lng != 0)) {
                shippersWithCoords++;
                GeoPoint pt = new GeoPoint(cand.lat, cand.lng);
                renderedPoints.add(pt);
                addShipperMarker(cand, pt);
            }
        }

        if (tvMapSubtitle != null) {
            tvMapSubtitle.setText(openShops + "/" + totalVisibleShops + " tiệm · "
                    + runningOrderCount + " đơn · " + onlineShippers + " shipper");
        }

        showDefaultSummaryCard(totalVisibleShops, openShops, runningOrderCount, onlineShippers,
                shopsWithCoords + shippersWithCoords);

        mapView.invalidate();
        if (recenter) {
            centerMapOnData();
        }
    }

    private void addShopMarker(Shop sh, GeoPoint pt, boolean isOpen, int activeOrders) {
        Marker marker = new Marker(mapView);
        marker.setPosition(pt);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        int bgColor = isOpen ? Color.parseColor("#00B14F") : Color.parseColor("#7A869A");
        marker.setIcon(XanhMapManager.createXanhVehicleIcon(
                this, R.drawable.ic_storefront_filled_amber, bgColor, 88));
        marker.setTitle(sh.name);
        marker.setSnippet((isOpen ? "Đang mở" : "Tạm đóng") + " · " + activeOrders + " đơn đang chạy");
        marker.setOnMarkerClickListener((m, mv) -> {
            if (tvPinBadge != null) tvPinBadge.setText(isOpen ? "CỬA HÀNG ĐANG MỞ" : "CỬA HÀNG TẠM ĐÓNG");
            if (tvPinTitle != null) tvPinTitle.setText(sh.name);
            if (tvPinSubtitle != null) {
                String addr = sh.address != null && !sh.address.isEmpty() ? sh.address : "Chưa có địa chỉ";
                tvPinSubtitle.setText(addr + "\n" + activeOrders + " đơn đang xử lý · "
                        + AdminList.money(sh.pricePerKg) + "/kg");
            }
            mapView.getController().animateTo(pt);
            return true;
        });
        mapView.getOverlays().add(marker);
    }

    private void addShipperMarker(AppDatabaseHelper.ShipperCandidate cand, GeoPoint pt) {
        Marker marker = new Marker(mapView);
        marker.setPosition(pt);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        int bgColor = cand.online ? Color.parseColor("#00796B") : Color.parseColor("#7A869A");
        marker.setIcon(XanhMapManager.createXanhVehicleIcon(
                this, R.drawable.ic_support_shipper, bgColor, 84));
        marker.setTitle(cand.shipper.name);
        marker.setSnippet((cand.online ? "Trực tuyến" : "Ngoại tuyến") + " · " + cand.activeTrips + " chuyến");
        marker.setOnMarkerClickListener((m, mv) -> {
            if (tvPinBadge != null) tvPinBadge.setText(cand.online ? "SHIPPER TRỰC TUYẾN" : "SHIPPER NGOẠI TUYẾN");
            if (tvPinTitle != null) tvPinTitle.setText(cand.shipper.name);
            if (tvPinSubtitle != null) {
                String phone = cand.shipper.phone != null && !cand.shipper.phone.isEmpty()
                        ? cand.shipper.phone : "Chưa có SĐT";
                tvPinSubtitle.setText(phone + " · Đang nhận " + cand.activeTrips + " chuyến");
            }
            mapView.getController().animateTo(pt);
            return true;
        });
        mapView.getOverlays().add(marker);
    }

    private void showDefaultSummaryCard(int totalShops, int openShops, int runningOrders,
                                        int onlineShippers, int pinsOnMap) {
        if (tvPinBadge != null) {
            tvPinBadge.setText(onlyBinhThanh ? "KHU VỰC BÌNH THẠNH" : "TOÀN KHU VỰC TP.HCM");
        }
        if (totalShops == 0 && runningOrders == 0 && onlineShippers == 0) {
            if (tvPinTitle != null) tvPinTitle.setText("Chưa có dữ liệu vận hành trên bản đồ");
            if (tvPinSubtitle != null) {
                tvPinSubtitle.setText("Khi có cửa hàng mở, đơn hàng đang chạy hoặc shipper bật vị trí, các điểm sẽ hiển thị tại đây.");
            }
            return;
        }
        if (tvPinTitle != null) {
            tvPinTitle.setText(openShops + "/" + totalShops + " cửa hàng đang mở · " + runningOrders + " đơn đang chạy");
        }
        if (tvPinSubtitle != null) {
            tvPinSubtitle.setText("Shipper trực tuyến: " + onlineShippers
                    + " · Điểm có tọa độ trên bản đồ: " + pinsOnMap
                    + " (chạm vào ghim để xem chi tiết).");
        }
    }

    private void centerMapOnData() {
        if (mapView == null) return;
        if (renderedPoints.isEmpty()) {
            mapView.getController().setZoom(13.5);
            mapView.getController().animateTo(new GeoPoint(GeoCenter.LAT, GeoCenter.LON));
            return;
        }
        if (renderedPoints.size() == 1) {
            mapView.getController().setZoom(15.0);
            mapView.getController().animateTo(renderedPoints.get(0));
            return;
        }
        BoundingBox box = BoundingBox.fromGeoPoints(renderedPoints);
        mapView.post(() -> mapView.zoomToBoundingBox(box, true, 120));
    }

    private void showLayerPicker() {
        List<XanhModalSheet.OptionItem> options = java.util.Arrays.asList(
                new XanhModalSheet.OptionItem(R.drawable.ic_map_layers_outline, "Bản đồ đường phố (OSM)", "Chi tiết tên đường và hẻm"),
                new XanhModalSheet.OptionItem(R.drawable.ic_map_layers_outline, "Ảnh vệ tinh (Esri)", "Quan sát thực địa từ vệ tinh"),
                new XanhModalSheet.OptionItem(R.drawable.ic_map_layers_outline, "Chế độ ban đêm", "Tối ưu hiển thị tương phản cao")
        );
        XanhModalSheet.showOptions(this, R.drawable.ic_map_layers_outline, "Chọn lớp bản đồ",
                "Thay đổi nền hiển thị OpenStreetMap", options, selectedLayerIndex, idx -> {
                    selectedLayerIndex = idx;
                    if (idx == 0) mapView.setTileSource(XanhMapManager.OSM_FR);
                    else if (idx == 1) mapView.setTileSource(XanhMapManager.ESRI_SATELLITE);
                    else mapView.setTileSource(XanhMapManager.CARTO_DARK);
                    mapView.invalidate();
                });
    }

    private static boolean isBinhThanhOrder(Order o) {
        String a = (o.pickupAddress == null ? "" : o.pickupAddress) + " "
                + (o.deliveryAddress == null ? "" : o.deliveryAddress);
        return a.contains("Bình Thạnh");
    }
}
