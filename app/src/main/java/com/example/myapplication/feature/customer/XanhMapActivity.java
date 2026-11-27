package com.example.myapplication.feature.customer;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.map.XanhMapManager;
import com.example.myapplication.core.ui.XanhModalSheet;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * XanhMapActivity - Màn hình Đặt giao đồ & Khám phá bản đồ thời gian thực phong cách Xanh SM.
 * - Lấy tọa độ GPS trực tiếp từ phần cứng thiết bị qua FusedLocationProviderClient & MyLocationNewOverlay.
 * - Hỗ trợ 4 loại bản đồ: Xanh SM Hiện Đại (Carto Voyager), Đường Phố Chi Tiết, Ảnh Vệ Tinh, Ban Đêm.
 * - Tự động giải mã địa chỉ (Reverse Geocode) hiển thị số nhà, tên đường, phường, quận.
 * - 5 xe máy điện Xanh SM tuần tra thời gian thực xung quanh tọa độ GPS thực tế của khách hàng.
 */
public class XanhMapActivity extends AppCompatActivity {

    private static final String TAG = "XanhMapGPS";

    private MapView mapView;
    private Marker pickupMarker;
    private MyLocationNewOverlay myLocationOverlay;
    private final List<Marker> vehicleMarkers = new ArrayList<>();
    private final Handler patrolHandler = new Handler(Looper.getMainLooper());
    private boolean isExpressSelected = false;

    private GeoPoint currentCustomerLocation = XanhMapManager.DEFAULT_CUSTOMER_LOCATION;
    private int selectedLayerIndex = 0; // 0 = Carto Voyager

    // Google Play Services Fused Location Provider
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        XanhMapManager.initialize(this);
        setContentView(R.layout.activity_customer_xanh_map);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        setupPermissionLauncher();
        applySavedPickupAddress();
        setupMap();
        setupBookingUI();
    }

    private void applySavedPickupAddress() {
        int userId = com.example.myapplication.core.session.SessionManager.ensureCustomerSession(this);
        android.content.SharedPreferences p = getSharedPreferences("giathub_addresses", MODE_PRIVATE);
        String defaultHome = "";
        String defaultWork = "";
        String workAddr = p.getString("work_addr_" + userId, defaultWork);
        String homeAddr = p.getString("home_addr_" + userId, defaultHome);
        boolean workDeleted = p.getBoolean("work_deleted_" + userId, false);
        String customAddr = p.getString("custom_addr_" + userId, "");
        boolean customDeleted = p.getBoolean("custom_deleted_" + userId, true) || customAddr.trim().isEmpty();
        String defaultKey = p.getString("default_key_" + userId, "HOME");
        String activeAddr;
        if ("WORK".equals(defaultKey) && !workDeleted) {
            activeAddr = workAddr;
            currentCustomerLocation = new GeoPoint(
                    p.getFloat("work_lat_" + userId, 10.7952f),
                    p.getFloat("work_lon_" + userId, 106.7218f));
        } else if ("CUSTOM".equals(defaultKey) && !customDeleted) {
            activeAddr = customAddr;
            currentCustomerLocation = new GeoPoint(
                    p.getFloat("custom_lat_" + userId, 10.7988f),
                    p.getFloat("custom_lon_" + userId, 106.7176f));
        } else {
            activeAddr = homeAddr;
            currentCustomerLocation = new GeoPoint(
                    p.getFloat("home_lat_" + userId, (float) XanhMapManager.DEFAULT_CUSTOMER_LOCATION.getLatitude()),
                    p.getFloat("home_lon_" + userId, (float) XanhMapManager.DEFAULT_CUSTOMER_LOCATION.getLongitude()));
        }
        TextView tvSubtitle = findViewById(R.id.tvLocationSubtitle);
        if (tvSubtitle != null) {
            tvSubtitle.setText(activeAddr);
        }
    }

    private void setupPermissionLauncher() {
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    Boolean fineGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                    Boolean coarseGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                    if (Boolean.TRUE.equals(fineGranted) || Boolean.TRUE.equals(coarseGranted)) {
                        fetchDirectGpsLocation(true);
                    } else {
                        Toast.makeText(this, "Chưa cấp quyền GPS. Dùng vị trí mặc định tại Bình Thạnh.", Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void setupMap() {
        mapView = findViewById(R.id.mapView);
        if (mapView == null) return;

        XanhMapManager.setupMapView(mapView, currentCustomerLocation, 16.5);

        // 1. Pickup location marker (Ghim điểm đón Xanh SM)
        pickupMarker = new Marker(mapView);
        pickupMarker.setPosition(currentCustomerLocation);
        pickupMarker.setTitle("Điểm lấy đồ");
        pickupMarker.setIcon(XanhMapManager.createPinIcon(this, "Điểm đón", Color.parseColor("#00D2B4"), 52));
        pickupMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlayManager().add(pickupMarker);

        // 2. Chấm xanh GPS thực tế (Pulsing blue dot with accuracy circle)
        setupGpsOverlay();

        // 3. Khởi tạo 5 xe máy điện Xanh SM tuần tra
        initNearbyVehicles(currentCustomerLocation);

        mapView.invalidate();

        // Bắt đầu mô phỏng tuần tra
        startDriverPatrolSimulation();
    }

    private void setupGpsOverlay() {
        try {
            GpsMyLocationProvider provider = new GpsMyLocationProvider(this);
            provider.addLocationSource(LocationManager.GPS_PROVIDER);
            provider.addLocationSource(LocationManager.NETWORK_PROVIDER);
            provider.setLocationUpdateMinTime(1000);
            provider.setLocationUpdateMinDistance(1);

            myLocationOverlay = new MyLocationNewOverlay(provider, mapView);
            myLocationOverlay.enableMyLocation();
            myLocationOverlay.setDrawAccuracyEnabled(true);
            mapView.getOverlayManager().add(myLocationOverlay);
        } catch (Exception e) {
            Log.e(TAG, "Cannot init MyLocationNewOverlay: " + e.getMessage());
        }
    }

    private void initNearbyVehicles(GeoPoint center) {
        for (Marker m : vehicleMarkers) {
            mapView.getOverlayManager().remove(m);
        }
        vehicleMarkers.clear();

        List<GeoPoint> initialPositions = generateVehiclesAround(center);
        for (int i = 0; i < initialPositions.size(); i++) {
            GeoPoint pos = initialPositions.get(i);
            Marker vehicle = new Marker(mapView);
            vehicle.setPosition(pos);
            vehicle.setTitle("Xe máy điện Lavo Mini #" + (i + 1) + " (Sẵn sàng)");
            vehicle.setIcon(XanhMapManager.createXanhVehicleIcon(this, R.drawable.ic_support_shipper,
                    Color.parseColor("#00D2B4"), 64));
            vehicle.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            mapView.getOverlayManager().add(vehicle);
            vehicleMarkers.add(vehicle);
        }
    }

    private List<GeoPoint> generateVehiclesAround(GeoPoint center) {
        List<GeoPoint> vehicles = new ArrayList<>();
        double lat = center.getLatitude();
        double lon = center.getLongitude();
        // 5 xe điện rải đều trong bán kính 150m - 400m quanh điểm lấy đồ
        vehicles.add(new GeoPoint(lat + 0.0018, lon - 0.0012));
        vehicles.add(new GeoPoint(lat + 0.0008, lon + 0.0021));
        vehicles.add(new GeoPoint(lat - 0.0015, lon + 0.0009));
        vehicles.add(new GeoPoint(lat - 0.0009, lon - 0.0020));
        vehicles.add(new GeoPoint(lat + 0.0022, lon + 0.0005));
        return vehicles;
    }

    /**
     * Lấy trực tiếp tọa độ GPS từ chip định vị thiết bị bằng FusedLocationProviderClient.
     * Độ chính xác cao nhất (PRIORITY_HIGH_ACCURACY) từ Vệ tinh GPS + Trạm phát + Wi-Fi.
     */
    @SuppressLint("MissingPermission")
    private void fetchDirectGpsLocation(boolean animateCamera) {
        if (!hasLocationPermissions()) {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }

        Toast.makeText(this, "Đang kết nối vệ tinh GPS...", Toast.LENGTH_SHORT).show();

        // 1. Lấy vị trí gần nhất nếu có sẵn để hiển thị ngay lập tức
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (isFinishing() || isDestroyed()) return;
            if (location != null) {
                Log.d(TAG, "LastLocation: " + location.getLatitude() + ", " + location.getLongitude());
                applyRealLocation(location.getLatitude(), location.getLongitude(), location.getAccuracy(), animateCamera);
            }
        });

        // 2. Yêu cầu tọa độ GPS tươi mới trực tiếp từ phần cứng vệ tinh
        CancellationTokenSource cts = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(this, location -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (location != null) {
                        Log.d(TAG, "CurrentLocation GPS: " + location.getLatitude() + ", " + location.getLongitude());
                        applyRealLocation(location.getLatitude(), location.getLongitude(), location.getAccuracy(), animateCamera);
                    } else {
                        fallbackLocationManager(animateCamera);
                    }
                })
                .addOnFailureListener(this, e -> {
                    if (isFinishing() || isDestroyed()) return;
                    Log.w(TAG, "FusedLocation failed, trying LocationManager: " + e.getMessage());
                    fallbackLocationManager(animateCamera);
                });

        // 3. Đăng ký cập nhật vị trí trực tiếp liên tục khi người dùng di chuyển
        startContinuousLocationUpdates();
    }

    @SuppressLint("MissingPermission")
    private void startContinuousLocationUpdates() {
        if (!hasLocationPermissions()) return;

        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
                .setMinUpdateIntervalMillis(1500L)
                .setMinUpdateDistanceMeters(2f)
                .build();

        if (locationCallback == null) {
            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult locationResult) {
                    if (isFinishing() || isDestroyed()) return;
                    Location loc = locationResult.getLastLocation();
                    if (loc != null) {
                        applyRealLocation(loc.getLatitude(), loc.getLongitude(), loc.getAccuracy(), false);
                    }
                }
            };
        }

        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        } catch (Exception e) {
            Log.e(TAG, "requestLocationUpdates failed: " + e.getMessage());
        }
    }

    @SuppressLint("MissingPermission")
    private void fallbackLocationManager(boolean animateCamera) {
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return;
            Location gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            Location best = (gps != null) ? gps : net;
            if (best != null) {
                applyRealLocation(best.getLatitude(), best.getLongitude(), best.getAccuracy(), animateCamera);
            }
        } catch (Exception ignored) {
        }
    }

    private boolean hasLocationPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Cập nhật bản đồ, ghim đón và giải mã địa chỉ khi nhận được tọa độ GPS thực tế
     */
    private void applyRealLocation(double lat, double lon, float accuracy, boolean animateCamera) {
        GeoPoint newPoint = new GeoPoint(lat, lon);
        currentCustomerLocation = newPoint;

        if (pickupMarker != null) {
            pickupMarker.setPosition(newPoint);
        }
        if (animateCamera && mapView != null) {
            mapView.getController().animateTo(newPoint, 17.0, 1000L);
        }
        if (mapView != null) {
            mapView.invalidate();
        }

        // Cập nhật lại 5 xe máy điện xung quanh điểm đón mới
        initNearbyVehicles(newPoint);

        // Giải mã địa chỉ thành tên đường thật
        reverseGeocode(lat, lon, accuracy);
    }

    private void reverseGeocode(double lat, double lon, float accuracy) {
        new Thread(() -> {
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("vi", "VN"));
                List<Address> addresses = geocoder.getFromLocation(lat, lon, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address addr = addresses.get(0);
                    StringBuilder sb = new StringBuilder();
                    if (addr.getThoroughfare() != null) {
                        if (addr.getSubThoroughfare() != null) {
                            sb.append(addr.getSubThoroughfare()).append(" ");
                        }
                        sb.append(addr.getThoroughfare());
                    } else if (addr.getFeatureName() != null) {
                        sb.append(addr.getFeatureName());
                    }

                    String subAdmin = addr.getSubAdminArea() != null ? addr.getSubAdminArea() : "";
                    String admin = addr.getAdminArea() != null ? addr.getAdminArea() : "";

                    String line1 = sb.toString();
                    if (line1.isEmpty()) {
                        line1 = String.format(Locale.US, "GPS: %.4f, %.4f", lat, lon);
                    }
                    if (!subAdmin.isEmpty()) {
                        line1 = line1 + " · " + subAdmin;
                    } else if (!admin.isEmpty()) {
                        line1 = line1 + " · " + admin;
                    }

                    String finalAddress = line1;
                    runOnUiThread(() -> {
                        TextView tvSubtitle = findViewById(R.id.tvLocationSubtitle);
                        if (tvSubtitle != null) {
                            tvSubtitle.setText(finalAddress);
                        }
                        if (pickupMarker != null) {
                            pickupMarker.setTitle(finalAddress + " · Điểm lấy đồ");
                        }
                        Toast.makeText(this, "Đã định vị trực tiếp: " + finalAddress, Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    /**
     * Hộp thoại đổi loại bản đồ
     */
    private void showMapLayerDialog() {
        java.util.List<XanhModalSheet.OptionItem> items = java.util.Arrays.asList(
                new XanhModalSheet.OptionItem(R.drawable.ic_map_folded_outline_dark, "Lavo Mini Hiện Đại", "Carto Voyager · Tinh gọn, dễ nhìn"),
                new XanhModalSheet.OptionItem(R.drawable.ic_map_layers_circle_button, "Đường Phố Chi Tiết", "OpenStreetMap France · Hiển thị số nhà, ngõ"),
                new XanhModalSheet.OptionItem(R.drawable.ic_map_lollipop_pin, "Ảnh Vệ Tinh Trực Quan", "Esri Satellite · Quan sát thực địa"),
                new XanhModalSheet.OptionItem(R.drawable.ic_map_folded_outline_gray, "Chế Độ Ban Đêm", "Carto Dark · Dịu mắt buổi tối")
        );

        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_map_layers_circle_button,
                "Chọn loại bản đồ",
                "Thay đổi giao diện nền bản đồ theo nhu cầu quan sát.",
                items,
                selectedLayerIndex,
                which -> {
                    selectedLayerIndex = which;
                    switch (which) {
                        case 0:
                            mapView.setTileSource(XanhMapManager.CARTO_VOYAGER);
                            Toast.makeText(this, "Đã chọn: Lavo Mini Hiện Đại", Toast.LENGTH_SHORT).show();
                            break;
                        case 1:
                            mapView.setTileSource(XanhMapManager.OSM_FR);
                            Toast.makeText(this, "Đã chọn: Đường Phố Chi Tiết", Toast.LENGTH_SHORT).show();
                            break;
                        case 2:
                            mapView.setTileSource(XanhMapManager.ESRI_SATELLITE);
                            Toast.makeText(this, "Đã chọn: Ảnh Vệ Tinh", Toast.LENGTH_SHORT).show();
                            break;
                        case 3:
                            mapView.setTileSource(XanhMapManager.CARTO_DARK);
                            Toast.makeText(this, "Đã chọn: Chế Độ Ban Đêm", Toast.LENGTH_SHORT).show();
                            break;
                    }
                    mapView.invalidate();
                }
        );
    }

    private void startDriverPatrolSimulation() {
        patrolHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isFinishing() || isDestroyed()) return;

                for (Marker vehicle : vehicleMarkers) {
                    GeoPoint curr = vehicle.getPosition();
                    double deltaLat = (Math.random() - 0.5) * 0.0004;
                    double deltaLon = (Math.random() - 0.5) * 0.0004;
                    GeoPoint next = new GeoPoint(curr.getLatitude() + deltaLat, curr.getLongitude() + deltaLon);
                    XanhMapManager.animateMarker(mapView, vehicle, curr, next, 2500, null);
                }

                patrolHandler.postDelayed(this, 3000);
            }
        }, 1500);
    }

    private void setupBookingUI() {
        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Nút đổi loại bản đồ
        View fabLayers = findViewById(R.id.fabLayers);
        if (fabLayers != null) {
            fabLayers.setOnClickListener(v -> showMapLayerDialog());
        }

        // Nút định vị trực tiếp GPS
        View fabMyLocation = findViewById(R.id.fabMyLocation);
        if (fabMyLocation != null) {
            fabMyLocation.setOnClickListener(v -> fetchDirectGpsLocation(true));
        }

        View optionFast = findViewById(R.id.optionFast);
        View optionExpress = findViewById(R.id.optionExpress);
        Button btnBook = findViewById(R.id.btnBookXanh);

        if (optionFast != null && optionExpress != null && btnBook != null) {
            optionFast.setOnClickListener(v -> {
                isExpressSelected = false;
                optionFast.setBackgroundResource(R.drawable.bg_mint_light_r14);
                optionExpress.setBackgroundResource(R.drawable.bg_white_r15);
                btnBook.setText("ĐẶT GIAO ĐỒ XANH SM · 16.000đ");
            });

            optionExpress.setOnClickListener(v -> {
                isExpressSelected = true;
                optionExpress.setBackgroundResource(R.drawable.bg_mint_light_r14);
                optionFast.setBackgroundResource(R.drawable.bg_white_r15);
                btnBook.setText("ĐẶT HỎA TỐC XANH SM · 25.000đ");
            });

            btnBook.setOnClickListener(v -> {
                com.example.myapplication.core.database.AppDatabaseHelper db =
                        com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
                com.example.myapplication.core.database.Shop nearestShop = db.getNearestOpenShop();
                if (nearestShop == null) {
                    android.widget.Toast.makeText(this, "Hiện chưa có cửa hàng nào đang mở nhận đơn.", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                String serviceName = isExpressSelected ? "Lavo Mini Hỏa Tốc (25.000đ)" : "Lavo Mini Giao Nhanh (16.000đ)";
                int fee = isExpressSelected ? 25000 : 16000;
                TextView tvSubtitle = findViewById(R.id.tvLocationSubtitle);
                String currentAddr = tvSubtitle != null ? tvSubtitle.getText().toString() : "";

                // Lưu đơn giặt vào cơ sở dữ liệu SQLite
                int userId = com.example.myapplication.core.session.SessionManager.getUserId(this);
                db.insertNewOrder(
                        userId,
                        nearestShop.id,
                        nearestShop.name,
                        serviceName,
                        4.0,
                        fee + (int) (nearestShop.pricePerKg * 4L),
                        fee,
                        currentAddr,
                        currentAddr,
                        "Ví Lavo Mini",
                        "",
                        "",
                        ""
                );

                XanhModalSheet.showInfo(
                        this,
                        R.drawable.ic_support_shipper,
                        "Đã tạo đơn tại " + nearestShop.name,
                        "• Dịch vụ: " + serviceName
                                + "\n• Điểm lấy đồ: " + (currentAddr.isEmpty() ? "Chưa chọn địa chỉ" : currentAddr),
                        "Xem lộ trình trực tiếp",
                        () -> {
                            Intent intent = new Intent(this, Kh22Activity.class);
                            startActivity(intent);
                            finish();
                        },
                        "Đóng",
                        null
                );
            });
        }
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
        patrolHandler.removeCallbacksAndMessages(null);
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
