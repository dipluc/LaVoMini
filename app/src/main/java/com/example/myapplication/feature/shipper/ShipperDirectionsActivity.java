package com.example.myapplication.feature.shipper;

import android.Manifest;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.map.OsrmRoutingService;
import com.example.myapplication.core.map.XanhMapManager;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;
import com.example.myapplication.core.ui.XanhModalSheet;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Màn hình Chỉ đường dành riêng cho Shipper (lấy đồ / giao trả / về cửa hàng).
 * Hiển thị bản đồ OSM + tuyến đường OSRM thực tế, định vị GPS và mở Google Maps dẫn đường.
 */
public class ShipperDirectionsActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "directions_mode";
    public static final String EXTRA_TITLE = "directions_title";
    public static final String EXTRA_DEST_BADGE = "directions_dest_badge";
    public static final String EXTRA_DEST_NAME = "directions_dest_name";
    public static final String EXTRA_DEST_ADDRESS = "directions_dest_address";
    public static final String EXTRA_DEST_LAT = "directions_dest_lat";
    public static final String EXTRA_DEST_LON = "directions_dest_lon";

    public static final String MODE_PICKUP = "PICKUP";
    public static final String MODE_DELIVERY = "DELIVERY";
    public static final String MODE_TO_SHOP = "TO_SHOP";

    private MapView mapView;
    private Marker shipperMarker;
    private Marker destinationMarker;
    private Polyline routePolyline;
    private MyLocationNewOverlay myLocationOverlay;

    private GeoPoint originPoint;
    private GeoPoint destinationPoint;
    private List<GeoPoint> routePoints;
    private int selectedLayerIndex = 0;

    private boolean isSimulating = false;
    private int simIndex = 0;
    private ValueAnimator simAnimator;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    private String destName;
    private String destAddress;

    public static void openPickup(Activity activity) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(activity);
        Order order = ShipperTrip.active(activity);
        String customerName = "Nguyễn Minh Anh";
        String address = "12 Nguyễn Gia Trí, P.25, Bình Thạnh";
        if (order != null) {
            User customer = db.getUser(order.userId);
            if (customer != null && customer.name != null && !customer.name.isEmpty()) {
                customerName = customer.name;
            }
            if (order.pickupAddress != null && !order.pickupAddress.trim().isEmpty()) {
                address = order.pickupAddress;
            }
        }
        Intent intent = new Intent(activity, ShipperDirectionsActivity.class);
        intent.putExtra(EXTRA_MODE, MODE_PICKUP);
        intent.putExtra(EXTRA_TITLE, "Chỉ đường tới điểm lấy đồ");
        intent.putExtra(EXTRA_DEST_BADGE, "ĐIỂM LẤY ĐỒ");
        intent.putExtra(EXTRA_DEST_NAME, customerName);
        intent.putExtra(EXTRA_DEST_ADDRESS, address);
        intent.putExtra(EXTRA_DEST_LAT, XanhMapManager.DEFAULT_CUSTOMER_LOCATION.getLatitude());
        intent.putExtra(EXTRA_DEST_LON, XanhMapManager.DEFAULT_CUSTOMER_LOCATION.getLongitude());
        activity.startActivity(intent);
    }

    public static void openDelivery(Activity activity) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(activity);
        Order order = ShipperTrip.active(activity);
        String customerName = "Nguyễn Minh Anh";
        String address = "12 Nguyễn Gia Trí, P.25, Bình Thạnh";
        if (order != null) {
            User customer = db.getUser(order.userId);
            if (customer != null && customer.name != null && !customer.name.isEmpty()) {
                customerName = customer.name;
            }
            if (order.deliveryAddress != null && !order.deliveryAddress.trim().isEmpty()) {
                address = order.deliveryAddress;
            } else if (order.pickupAddress != null && !order.pickupAddress.trim().isEmpty()) {
                address = order.pickupAddress;
            }
        }
        Intent intent = new Intent(activity, ShipperDirectionsActivity.class);
        intent.putExtra(EXTRA_MODE, MODE_DELIVERY);
        intent.putExtra(EXTRA_TITLE, "Chỉ đường tới điểm giao trả");
        intent.putExtra(EXTRA_DEST_BADGE, "ĐIỂM GIAO TRẢ");
        intent.putExtra(EXTRA_DEST_NAME, customerName);
        intent.putExtra(EXTRA_DEST_ADDRESS, address);
        intent.putExtra(EXTRA_DEST_LAT, XanhMapManager.DEFAULT_CUSTOMER_LOCATION.getLatitude());
        intent.putExtra(EXTRA_DEST_LON, XanhMapManager.DEFAULT_CUSTOMER_LOCATION.getLongitude());
        activity.startActivity(intent);
    }

    public static void openToShop(Activity activity) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(activity);
        Order order = ShipperTrip.active(activity);
        Shop shop = order != null ? db.getShopById(order.shopId) : null;
        if (shop == null) {
            List<Shop> shops = db.getAllShops();
            if (!shops.isEmpty()) {
                shop = shops.get(0);
            }
        }
        String shopName = shop != null ? shop.name : "Giặt Sạch 24h";
        String shopAddr = shop != null ? shop.address : "601 Âu Cơ, P. 10, Tân Bình";
        double lat = (shop != null && shop.latitude != 0)
                ? shop.latitude : XanhMapManager.DEFAULT_SHOP_LOCATION.getLatitude();
        double lon = (shop != null && shop.longitude != 0)
                ? shop.longitude : XanhMapManager.DEFAULT_SHOP_LOCATION.getLongitude();

        Intent intent = new Intent(activity, ShipperDirectionsActivity.class);
        intent.putExtra(EXTRA_MODE, MODE_TO_SHOP);
        intent.putExtra(EXTRA_TITLE, "Chỉ đường về cửa hàng");
        intent.putExtra(EXTRA_DEST_BADGE, "CỬA HÀNG GIẶT");
        intent.putExtra(EXTRA_DEST_NAME, shopName);
        intent.putExtra(EXTRA_DEST_ADDRESS, shopAddr);
        intent.putExtra(EXTRA_DEST_LAT, lat);
        intent.putExtra(EXTRA_DEST_LON, lon);
        activity.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        XanhMapManager.initialize(this);
        setContentView(R.layout.activity_shipper_directions);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        setupPermissionLauncher();

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) mode = MODE_PICKUP;

        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String badge = getIntent().getStringExtra(EXTRA_DEST_BADGE);
        destName = getIntent().getStringExtra(EXTRA_DEST_NAME);
        destAddress = getIntent().getStringExtra(EXTRA_DEST_ADDRESS);

        if (title == null) title = "Chỉ đường tới điểm đến";
        if (badge == null) badge = "ĐIỂM ĐẾN";
        if (destName == null) destName = "Nguyễn Minh Anh";
        if (destAddress == null) destAddress = "12 Nguyễn Gia Trí, Bình Thạnh";

        double destLat = getIntent().getDoubleExtra(EXTRA_DEST_LAT, XanhMapManager.DEFAULT_CUSTOMER_LOCATION.getLatitude());
        double destLon = getIntent().getDoubleExtra(EXTRA_DEST_LON, XanhMapManager.DEFAULT_CUSTOMER_LOCATION.getLongitude());
        destinationPoint = new GeoPoint(destLat, destLon);

        // Điểm xuất phát mặc định của shipper cách điểm đến một đoạn thực tế để vẽ được lộ trình ngay lập tức
        if (MODE_TO_SHOP.equals(mode)) {
            originPoint = XanhMapManager.DEFAULT_CUSTOMER_LOCATION;
        } else {
            originPoint = XanhMapManager.DEFAULT_SHOP_LOCATION;
        }

        bindHeaderAndSheet(title, badge);
        setupMap();
        setupActions();
        geocodeAddressIfNeeded(destAddress);
        tryQuickGpsOrigin();
    }

    private void bindHeaderAndSheet(String title, String badge) {
        TextView tvTitle = findViewById(R.id.tvDirectionsTitle);
        TextView tvSubtitle = findViewById(R.id.tvDirectionsSubtitle);
        TextView tvBadge = findViewById(R.id.tvDestBadge);
        TextView tvName = findViewById(R.id.tvDestName);
        TextView tvAddr = findViewById(R.id.tvDestAddress);

        if (tvTitle != null) tvTitle.setText(title);
        if (tvSubtitle != null) tvSubtitle.setText(destAddress);
        if (tvBadge != null) tvBadge.setText(badge);
        if (tvName != null) tvName.setText(destName);
        if (tvAddr != null) tvAddr.setText(destAddress);
    }

    private void setupPermissionLauncher() {
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    Boolean fine = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                    Boolean coarse = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                    if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                        fetchDirectGpsLocation(true);
                    } else {
                        Toast.makeText(this, "Chưa cấp quyền GPS, đang dùng lộ trình dự kiến.", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void setupMap() {
        mapView = findViewById(R.id.mapView);
        if (mapView == null) return;

        GeoPoint mid = new GeoPoint(
                (originPoint.getLatitude() + destinationPoint.getLatitude()) / 2.0,
                (originPoint.getLongitude() + destinationPoint.getLongitude()) / 2.0
        );
        XanhMapManager.setupMapView(mapView, mid, 15.5);

        shipperMarker = new Marker(mapView);
        shipperMarker.setPosition(originPoint);
        shipperMarker.setTitle("Vị trí của bạn (Shipper)");
        shipperMarker.setIcon(XanhMapManager.createXanhVehicleIcon(this, R.drawable.ic_support_shipper,
                Color.parseColor("#00D2B4"), 68));
        shipperMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        mapView.getOverlayManager().add(shipperMarker);

        destinationMarker = new Marker(mapView);
        destinationMarker.setPosition(destinationPoint);
        destinationMarker.setTitle(destName + " · " + destAddress);
        destinationMarker.setIcon(XanhMapManager.createPinIcon(this, destName, Color.parseColor("#075058"), 52));
        destinationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlayManager().add(destinationMarker);

        setupGpsOverlay();
        requestAndDrawRoute();
    }

    private void setupGpsOverlay() {
        if (!hasLocationPermissions() || mapView == null) return;
        try {
            GpsMyLocationProvider provider = new GpsMyLocationProvider(this);
            provider.addLocationSource(LocationManager.GPS_PROVIDER);
            provider.addLocationSource(LocationManager.NETWORK_PROVIDER);
            provider.setLocationUpdateMinTime(2000);
            provider.setLocationUpdateMinDistance(3);
            myLocationOverlay = new MyLocationNewOverlay(provider, mapView);
            myLocationOverlay.enableMyLocation();
            myLocationOverlay.setDrawAccuracyEnabled(true);
            mapView.getOverlayManager().add(myLocationOverlay);
        } catch (Exception ignored) {
        }
    }

    private void requestAndDrawRoute() {
        if (mapView == null || originPoint == null || destinationPoint == null) return;

        XanhMapManager.getOsrmRoute(originPoint, destinationPoint, new OsrmRoutingService.RouteCallback() {
            @Override
            public void onSuccess(OsrmRoutingService.RouteResult result) {
                if (isFinishing() || isDestroyed()) return;
                routePoints = result.points;
                if (routePolyline != null) {
                    mapView.getOverlayManager().remove(routePolyline);
                }
                routePolyline = XanhMapManager.drawRoute(mapView, routePoints, Color.parseColor("#00D2B4"), 14f);
                fitRouteBounds();

                TextView tvDuration = findViewById(R.id.tvRouteDuration);
                TextView tvMeta = findViewById(R.id.tvRouteMeta);
                if (tvDuration != null) {
                    tvDuration.setText(result.getFormattedDuration());
                }
                if (tvMeta != null) {
                    tvMeta.setText("Quãng đường " + result.getFormattedDistance()
                            + " · Dự kiến " + result.getFormattedDuration());
                }
            }

            @Override
            public void onFailure(Throwable error) {
                if (isFinishing() || isDestroyed()) return;
                routePoints = Arrays.asList(originPoint, destinationPoint);
                if (routePolyline != null) {
                    mapView.getOverlayManager().remove(routePolyline);
                }
                routePolyline = XanhMapManager.drawRoute(mapView, routePoints, Color.parseColor("#00D2B4"), 14f);
                fitRouteBounds();
            }
        });
    }

    private void fitRouteBounds() {
        if (mapView == null || originPoint == null || destinationPoint == null) return;
        mapView.post(() -> {
            if (isFinishing() || isDestroyed()) return;
            try {
                double north = Math.max(originPoint.getLatitude(), destinationPoint.getLatitude()) + 0.002;
                double south = Math.min(originPoint.getLatitude(), destinationPoint.getLatitude()) - 0.002;
                double east = Math.max(originPoint.getLongitude(), destinationPoint.getLongitude()) + 0.002;
                double west = Math.min(originPoint.getLongitude(), destinationPoint.getLongitude()) - 0.002;
                if (routePoints != null) {
                    for (GeoPoint p : routePoints) {
                        north = Math.max(north, p.getLatitude() + 0.001);
                        south = Math.min(south, p.getLatitude() - 0.001);
                        east = Math.max(east, p.getLongitude() + 0.001);
                        west = Math.min(west, p.getLongitude() - 0.001);
                    }
                }
                mapView.zoomToBoundingBox(new BoundingBox(north, east, south, west), true, 120);
            } catch (Exception ignored) {
            }
        });
    }

    private void geocodeAddressIfNeeded(String addressText) {
        if (addressText == null || addressText.trim().isEmpty()) return;
        new Thread(() -> {
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("vi", "VN"));
                List<Address> results = geocoder.getFromLocationName(addressText + ", TP. Hồ Chí Minh", 1);
                if (results != null && !results.isEmpty()) {
                    Address a = results.get(0);
                    GeoPoint resolved = new GeoPoint(a.getLatitude(), a.getLongitude());
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        destinationPoint = resolved;
                        if (destinationMarker != null) {
                            destinationMarker.setPosition(resolved);
                        }
                        requestAndDrawRoute();
                    });
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    @SuppressLint("MissingPermission")
    private void tryQuickGpsOrigin() {
        if (!hasLocationPermissions()) return;
        try {
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (isFinishing() || isDestroyed() || location == null) return;
                // Chỉ cập nhật điểm xuất phát nếu vị trí GPS thực tế ở gần TP.HCM (tránh emulator mặc định Mountain View)
                if (Math.abs(location.getLatitude() - 10.8) < 1.5 && Math.abs(location.getLongitude() - 106.7) < 1.5) {
                    originPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
                    if (shipperMarker != null) shipperMarker.setPosition(originPoint);
                    requestAndDrawRoute();
                }
            });
        } catch (Exception ignored) {
        }
    }

    @SuppressLint("MissingPermission")
    private void fetchDirectGpsLocation(boolean animateCamera) {
        if (!hasLocationPermissions()) {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }
        setupGpsOverlay();
        Toast.makeText(this, "Đang lấy vị trí GPS hiện tại...", Toast.LENGTH_SHORT).show();
        CancellationTokenSource cts = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(this, location -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (location != null) {
                        applyGpsOrigin(location, animateCamera);
                    } else {
                        fitRouteBounds();
                    }
                })
                .addOnFailureListener(this, e -> fitRouteBounds());

        startContinuousLocationUpdates();
    }

    private void applyGpsOrigin(@NonNull Location location, boolean animateCamera) {
        // Nếu thiết bị chạy emulator với GPS mặc định ở Mỹ, giữ tọa độ TP.HCM để lộ trình vẫn chính xác
        if (Math.abs(location.getLatitude() - 10.8) > 2.0 || Math.abs(location.getLongitude() - 106.7) > 2.0) {
            if (animateCamera) fitRouteBounds();
            return;
        }
        originPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
        if (shipperMarker != null) {
            shipperMarker.setPosition(originPoint);
        }
        if (animateCamera && mapView != null) {
            mapView.getController().animateTo(originPoint, 16.5, 800L);
        }
        requestAndDrawRoute();
    }

    @SuppressLint("MissingPermission")
    private void startContinuousLocationUpdates() {
        if (!hasLocationPermissions()) return;
        LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
                .setMinUpdateIntervalMillis(2000L)
                .setMinUpdateDistanceMeters(5f)
                .build();
        if (locationCallback == null) {
            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult result) {
                    if (isFinishing() || isDestroyed() || isSimulating) return;
                    Location loc = result.getLastLocation();
                    if (loc != null) applyGpsOrigin(loc, false);
                }
            };
        }
        try {
            fusedLocationClient.requestLocationUpdates(req, locationCallback, Looper.getMainLooper());
        } catch (Exception ignored) {
        }
    }

    private boolean hasLocationPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void setupActions() {
        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        View fabLayers = findViewById(R.id.fabLayers);
        if (fabLayers != null) {
            fabLayers.setOnClickListener(v -> showMapLayerDialog());
        }

        View fabMyLocation = findViewById(R.id.fabMyLocation);
        if (fabMyLocation != null) {
            fabMyLocation.setOnClickListener(v -> fetchDirectGpsLocation(true));
        }

        TextView btnSimulate = findViewById(R.id.btnSimulateRoute);
        if (btnSimulate != null) {
            btnSimulate.setOnClickListener(v -> toggleSimulation(btnSimulate));
        }

        View btnGoogleMaps = findViewById(R.id.btnOpenGoogleMaps);
        if (btnGoogleMaps != null) {
            btnGoogleMaps.setOnClickListener(v -> openExternalMaps());
        }
    }

    private void toggleSimulation(TextView btnSimulate) {
        if (routePoints == null || routePoints.size() < 2) {
            Toast.makeText(this, "Đang tải lộ trình, vui lòng đợi...", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isSimulating) {
            stopSimulation();
            btnSimulate.setText("Chạy thử lộ trình");
            return;
        }
        isSimulating = true;
        simIndex = 0;
        btnSimulate.setText("Dừng chạy thử");
        if (shipperMarker != null) {
            shipperMarker.setPosition(routePoints.get(0));
        }
        stepSimulation(btnSimulate);
    }

    private void stepSimulation(TextView btnSimulate) {
        if (!isSimulating || isFinishing() || isDestroyed() || routePoints == null) return;
        if (simIndex >= routePoints.size() - 1) {
            isSimulating = false;
            btnSimulate.setText("Chạy thử lộ trình");
            Toast.makeText(this, "Đã tới điểm đến: " + destName, Toast.LENGTH_SHORT).show();
            return;
        }
        GeoPoint start = routePoints.get(simIndex);
        GeoPoint end = routePoints.get(simIndex + 1);
        int duration = Math.max(250, 10000 / Math.max(1, routePoints.size()));
        simAnimator = XanhMapManager.animateMarker(mapView, shipperMarker, start, end, duration, () -> {
            simIndex++;
            stepSimulation(btnSimulate);
        });
    }

    private void stopSimulation() {
        isSimulating = false;
        if (simAnimator != null) {
            simAnimator.cancel();
            simAnimator = null;
        }
    }

    private void openExternalMaps() {
        double lat = destinationPoint.getLatitude();
        double lon = destinationPoint.getLongitude();

        // 1. Thử mở Google Maps Turn-by-Turn Navigation
        try {
            Uri navUri = Uri.parse(String.format(Locale.US, "google.navigation:q=%.6f,%.6f&mode=d", lat, lon));
            Intent navIntent = new Intent(Intent.ACTION_VIEW, navUri);
            navIntent.setPackage("com.google.android.apps.maps");
            startActivity(navIntent);
            return;
        } catch (Exception ignored) {
        }

        // 2. Fallback geo: URI (mở ứng dụng bản đồ bất kỳ trên máy)
        try {
            Uri geoUri = Uri.parse(String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)",
                    lat, lon, lat, lon, Uri.encode(destAddress)));
            Intent geoIntent = new Intent(Intent.ACTION_VIEW, geoUri);
            startActivity(geoIntent);
            return;
        } catch (Exception ignored) {
        }

        // 3. Fallback trình duyệt Google Maps Directions
        try {
            String webUrl = String.format(Locale.US,
                    "https://www.google.com/maps/dir/?api=1&destination=%.6f,%.6f&travelmode=driving",
                    lat, lon);
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)));
        } catch (Exception e) {
            Toast.makeText(this, "Không tìm thấy ứng dụng bản đồ trên thiết bị", Toast.LENGTH_SHORT).show();
        }
    }

    private void showMapLayerDialog() {
        List<XanhModalSheet.OptionItem> items = Arrays.asList(
                new XanhModalSheet.OptionItem(R.drawable.ic_map_layers_circle_button, "Đường Phố Chi Tiết", "OpenStreetMap France · Hiển thị số nhà, ngõ"),
                new XanhModalSheet.OptionItem(R.drawable.ic_map_lollipop_pin, "Ảnh Vệ Tinh Trực Quan", "Esri Satellite · Quan sát thực địa")
        );

        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_map_layers_circle_button,
                "Chọn loại bản đồ",
                "Thay đổi giao diện nền bản đồ dẫn đường.",
                items,
                selectedLayerIndex,
                which -> {
                    selectedLayerIndex = which;
                    if (which == 0) {
                        mapView.setTileSource(XanhMapManager.OSM_FR);
                    } else {
                        mapView.setTileSource(XanhMapManager.ESRI_SATELLITE);
                    }
                    mapView.invalidate();
                }
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
        if (myLocationOverlay != null) myLocationOverlay.enableMyLocation();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
        if (myLocationOverlay != null) myLocationOverlay.disableMyLocation();
        stopSimulation();
        handler.removeCallbacksAndMessages(null);
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mapView != null) mapView.onDetach();
    }
}
