package com.example.myapplication.feature.customer;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.map.XanhMapManager;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.osmdroid.events.DelayedMapListener;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;

import java.util.List;
import java.util.Locale;

/**
 * KH07 · Ghim địa chỉ.
 * Cho phép kéo/chạm bản đồ OpenStreetMap để ghim tọa độ, định vị GPS, chỉnh sửa thông tin
 * và lưu trực tiếp vào danh sách địa chỉ (giathub_addresses) + SQLite.
 */
public class Kh07Activity extends AppCompatActivity {

    private static final String PREF_ADDRESSES = "giathub_addresses";
    private static final String DEFAULT_HOME_ADDR = "";
    private static final String DEFAULT_WORK_ADDR = "";
    private static final GeoPoint DEFAULT_HOME_POINT = new GeoPoint(10.8031, 106.7147);
    private static final GeoPoint DEFAULT_WORK_POINT = new GeoPoint(10.7952, 106.7218);

    private int activeUserId;
    private String selectedSlot = "HOME";
    private boolean isDefaultAddress = true;
    private boolean suppressScrollGeocode = true;
    private GeoPoint pinnedPoint = DEFAULT_HOME_POINT;

    private MapView mapView;
    private TextView tvPinCoords;
    private TextView tvHintBanner;
    private TextView chipHome;
    private TextView chipWork;
    private TextView chipOther;
    private EditText etSearchAddress;
    private EditText etLabel;
    private EditText etAddress;
    private EditText etContact;
    private EditText etNote;
    private TextView tvDefaultBadge;
    private TextView tvDefaultPill;

    private FusedLocationProviderClient fusedLocationClient;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        XanhMapManager.initialize(this);
        setContentView(R.layout.activity_customer_address_pin);

        Flow.bindCommon(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        setupPermissionLauncher();

        bindViews();
        loadInitialData();
        setupMap();
        setupInteractions();
        if (!prefs().contains("home_lat_" + activeUserId) && !prefs().contains("work_lat_" + activeUserId)) requestGpsAndCenter();
    }

    private void bindViews() {
        mapView = findViewById(R.id.mapView);
        etSearchAddress = findViewById(R.id.etSearchPinAddress);
        tvPinCoords = findViewById(R.id.tvPinCoords);
        tvHintBanner = findViewById(R.id.thongTin);
        chipHome = findViewById(R.id.chipHome);
        chipWork = findViewById(R.id.chipWork);
        chipOther = findViewById(R.id.chipOther);
        etLabel = findViewById(R.id.oNhapNhanDiaChi);
        etAddress = findViewById(R.id.oNhapDiaChiChiTiet);
        etContact = findViewById(R.id.oNhapNguoiNhanSoDienThoai);
        etNote = findViewById(R.id.oNhapHemTangCongVaGhiChu);
        tvDefaultBadge = findViewById(R.id.daBat);
        tvDefaultPill = findViewById(R.id.tvDefaultTogglePill);

        ImageView centerPin = findViewById(R.id.ivCenterPin);
        if (centerPin != null) {
            centerPin.setImageDrawable(
                    XanhMapManager.createPinIcon(this, "", Color.parseColor("#00BFA5"), 76)
            );
        }
    }

    private void loadInitialData() {
        activeUserId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = db.getUser(activeUserId);

        String contact = "";
        if (user != null) {
            contact = user.name + " · " + user.phone;
        }
        if (etContact != null) {
            etContact.setText(contact);
        }

        String requestedSlot = getIntent().getStringExtra("address_slot");
        SharedPreferences p = prefs();
        if (requestedSlot == null || requestedSlot.trim().isEmpty()) {
            requestedSlot = p.getString("default_key_" + activeUserId, "HOME");
        }
        if (!"HOME".equals(requestedSlot) && !"WORK".equals(requestedSlot) && !"CUSTOM".equals(requestedSlot)) {
            requestedSlot = "HOME";
        }
        applySlotPreset(requestedSlot, false);
    }

    private void applySlotPreset(String slot, boolean animateMap) {
        selectedSlot = slot;
        updateChipStyles();

        SharedPreferences p = prefs();
        String defaultKey = p.getString("default_key_" + activeUserId, "HOME");
        isDefaultAddress = slot.equals(defaultKey) || "CUSTOM".equals(slot);
        updateDefaultToggleUi();

        if ("WORK".equals(slot)) {
            if (etLabel != null) etLabel.setText("Công ty");
            if (etAddress != null) etAddress.setText(p.getString("work_addr_" + activeUserId, DEFAULT_WORK_ADDR));
            if (etNote != null) etNote.setText(p.getString("work_note_" + activeUserId, ""));
            pinnedPoint = readSavedPoint("work", DEFAULT_WORK_POINT);
        } else if ("CUSTOM".equals(slot)) {
            String customLabel = p.getString("custom_label_" + activeUserId, "");
            String customAddr = p.getString("custom_addr_" + activeUserId, "");
            String customNote = p.getString("custom_note_" + activeUserId, "");
            if (etLabel != null) {
                etLabel.setText(customLabel.isEmpty() ? "Địa chỉ mới" : customLabel);
            }
            if (etAddress != null) {
                etAddress.setText(customAddr);
                if (customAddr.isEmpty()) {
                    etAddress.setHint("Chạm hoặc kéo bản đồ để chọn địa chỉ");
                }
            }
            if (etNote != null) etNote.setText(customNote);
            pinnedPoint = readSavedPoint("custom", new GeoPoint(10.7988, 106.7176));
        } else {
            AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
            User user = db.getUser(activeUserId);
            String fallbackHome = DEFAULT_HOME_ADDR;
            if (user != null && user.defaultAddress != null && !user.defaultAddress.trim().isEmpty()) {
                String workAddr = p.getString("work_addr_" + activeUserId, DEFAULT_WORK_ADDR);
                if (!user.defaultAddress.trim().equalsIgnoreCase(workAddr)) {
                    fallbackHome = user.defaultAddress.trim();
                }
            }
            if (etLabel != null) etLabel.setText("Nhà");
            if (etAddress != null) etAddress.setText(p.getString("home_addr_" + activeUserId, fallbackHome));
            if (etNote != null) etNote.setText(p.getString("home_note_" + activeUserId, ""));
            pinnedPoint = readSavedPoint("home", DEFAULT_HOME_POINT);
        }

        updateCoordsBanner(pinnedPoint, false);
        if (animateMap && mapView != null) {
            suppressScrollGeocode = true;
            mapView.getController().animateTo(pinnedPoint, 16.8, 600L);
            mainHandler.postDelayed(() -> suppressScrollGeocode = false, 800L);
        }
    }

    private GeoPoint readSavedPoint(String prefix, GeoPoint fallback) {
        SharedPreferences p = prefs();
        float lat = p.getFloat(prefix + "_lat_" + activeUserId, (float) fallback.getLatitude());
        float lon = p.getFloat(prefix + "_lon_" + activeUserId, (float) fallback.getLongitude());
        return new GeoPoint(lat, lon);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupMap() {
        if (mapView == null) return;

        XanhMapManager.setupMapView(mapView, pinnedPoint, 16.8);
        updateCoordsBanner(pinnedPoint, false);

        // Ngăn NestedScrollView chặn thao tác kéo bản đồ
        mapView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });

        // Chạm trực tiếp vào bản đồ để chuyển ghim tới vị trí đó
        MapEventsOverlay tapOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                movePinAndResolveAddress(p, true);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                movePinAndResolveAddress(p, true);
                return true;
            }
        });
        mapView.getOverlays().add(0, tapOverlay);

        // Theo dõi khi người dùng kéo bản đồ để cập nhật ghim & địa chỉ
        mapView.addMapListener(new DelayedMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                if (suppressScrollGeocode || mapView == null) return false;
                org.osmdroid.api.IGeoPoint center = mapView.getMapCenter();
                if (center != null) {
                    GeoPoint moved = new GeoPoint(center.getLatitude(), center.getLongitude());
                    if (distanceMeters(pinnedPoint, moved) > 12.0) {
                        pinnedPoint = moved;
                        updateCoordsBanner(moved, true);
                        resolveAddressFromPoint(moved, true);
                    }
                }
                return false;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                return false;
            }
        }, 420));

        // Bật lắng nghe kéo sau khi bản đồ render xong khung đầu
        mainHandler.postDelayed(() -> suppressScrollGeocode = false, 900L);
    }

    private void setupInteractions() {
        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        if (chipHome != null) {
            chipHome.setOnClickListener(v -> applySlotPreset("HOME", true));
        }
        if (chipWork != null) {
            chipWork.setOnClickListener(v -> applySlotPreset("WORK", true));
        }
        if (chipOther != null) {
            chipOther.setOnClickListener(v -> {
                applySlotPreset("CUSTOM", true);
                if (etLabel != null) {
                    etLabel.requestFocus();
                    etLabel.selectAll();
                }
            });
        }

        View btnZoomIn = findViewById(R.id.btnZoomIn);
        if (btnZoomIn != null && mapView != null) {
            btnZoomIn.setOnClickListener(v -> mapView.getController().zoomIn());
        }

        View btnZoomOut = findViewById(R.id.btnZoomOut);
        if (btnZoomOut != null && mapView != null) {
            btnZoomOut.setOnClickListener(v -> mapView.getController().zoomOut());
        }

        View btnGps = findViewById(R.id.fabMyLocation);
        if (btnGps != null) {
            btnGps.setOnClickListener(v -> requestGpsAndCenter());
        }

        View btnFillPin = findViewById(R.id.btnFillFromPin);
        if (btnFillPin != null) {
            btnFillPin.setOnClickListener(v -> {
                if (mapView != null && mapView.getMapCenter() != null) {
                    pinnedPoint = new GeoPoint(
                            mapView.getMapCenter().getLatitude(),
                            mapView.getMapCenter().getLongitude()
                    );
                }
                updateCoordsBanner(pinnedPoint, true);
                resolveAddressFromPoint(pinnedPoint, true);
                Toast.makeText(this, "Đã cập nhật địa chỉ theo tọa độ ghim", Toast.LENGTH_SHORT).show();
            });
        }

        View defaultCard = findViewById(R.id.dungLamDiaChiMacDinh);
        if (defaultCard != null) {
            defaultCard.setOnClickListener(v -> {
                isDefaultAddress = !isDefaultAddress;
                updateDefaultToggleUi();
            });
        }

        View btnSearch = findViewById(R.id.btnSearchPinAddress);
        if (btnSearch != null) {
            btnSearch.setOnClickListener(v -> searchAndMovePin());
        }
        if (etSearchAddress != null) {
            etSearchAddress.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEARCH
                        || actionId == EditorInfo.IME_ACTION_DONE
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                        && event.getAction() == KeyEvent.ACTION_DOWN)) {
                    searchAndMovePin();
                    return true;
                }
                return false;
            });
        }

        View saveBtn = findViewById(R.id.luuDiaChi);
        if (saveBtn != null) {
            saveBtn.setOnClickListener(v -> savePinnedAddress());
        }
    }

    private void searchAndMovePin() {
        String query = etSearchAddress != null ? etSearchAddress.getText().toString().trim() : "";
        if (query.isEmpty() && etAddress != null) {
            query = etAddress.getText().toString().trim();
        }
        if (query.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập địa chỉ cần tìm trên bản đồ", Toast.LENGTH_SHORT).show();
            if (etSearchAddress != null) etSearchAddress.requestFocus();
            return;
        }
        if (etSearchAddress != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(etSearchAddress.getWindowToken(), 0);
        }
        if (tvHintBanner != null) {
            tvHintBanner.setText("Đang tìm vị trí: " + query + "...");
        }
        final String rawQuery = query;
        new Thread(() -> {
            GeoPoint found = null;
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("vi", "VN"));
                String q1 = rawQuery.toLowerCase(Locale.ROOT).contains("hồ chí minh")
                        || rawQuery.toLowerCase(Locale.ROOT).contains("hcm")
                        || rawQuery.toLowerCase(Locale.ROOT).contains("việt nam")
                        ? rawQuery : rawQuery + ", TP.HCM, Việt Nam";
                List<Address> list = geocoder.getFromLocationName(q1, 1);
                if (list == null || list.isEmpty()) {
                    list = geocoder.getFromLocationName(rawQuery, 1);
                }
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    found = new GeoPoint(a.getLatitude(), a.getLongitude());
                }
            } catch (Exception ignored) {
            }
            GeoPoint result = found;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (result != null) {
                    if (mapView != null) {
                        mapView.getController().setZoom(17.0);
                    }
                    movePinAndResolveAddress(result, true);
                } else {
                    if (tvHintBanner != null) {
                        tvHintBanner.setText("Không tìm thấy địa chỉ. Bạn có thể kéo bản đồ để ghim thủ công.");
                    }
                    Toast.makeText(this, "Không tìm thấy địa chỉ \"" + rawQuery + "\"", Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    private void movePinAndResolveAddress(GeoPoint point, boolean animate) {
        pinnedPoint = point;
        updateCoordsBanner(point, true);
        if (mapView != null) {
            suppressScrollGeocode = true;
            if (animate) {
                mapView.getController().animateTo(point);
            } else {
                mapView.getController().setCenter(point);
            }
            mainHandler.postDelayed(() -> suppressScrollGeocode = false, 650L);
        }
        resolveAddressFromPoint(point, true);
    }

    private void updateCoordsBanner(GeoPoint p, boolean userAdjusted) {
        String coords = String.format(Locale.US, "%.4f, %.4f", p.getLatitude(), p.getLongitude());
        if (tvPinCoords != null) {
            tvPinCoords.setText(coords);
        }
        if (tvHintBanner != null) {
            tvHintBanner.setText(userAdjusted
                    ? "Đã ghim tại (" + coords + ") · Kéo bản đồ hoặc chạm để tinh chỉnh."
                    : "Kéo bản đồ hoặc chạm vào điểm bất kỳ để ghim vị trí (" + coords + ").");
        }
    }

    private void resolveAddressFromPoint(GeoPoint point, boolean updateField) {
        new Thread(() -> {
            String resolved = null;
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("vi", "VN"));
                List<Address> list = geocoder.getFromLocation(point.getLatitude(), point.getLongitude(), 1);
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    StringBuilder sb = new StringBuilder();
                    if (a.getThoroughfare() != null) {
                        if (a.getSubThoroughfare() != null) {
                            sb.append(a.getSubThoroughfare()).append(" ");
                        }
                        sb.append(a.getThoroughfare());
                    } else if (a.getFeatureName() != null) {
                        sb.append(a.getFeatureName());
                    }
                    if (a.getSubLocality() != null && !a.getSubLocality().isEmpty()) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(a.getSubLocality());
                    }
                    if (a.getSubAdminArea() != null && !a.getSubAdminArea().isEmpty()) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(a.getSubAdminArea());
                    }
                    if (a.getAdminArea() != null && !a.getAdminArea().isEmpty()) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(a.getAdminArea());
                    }
                    if (sb.length() > 0) {
                        resolved = sb.toString();
                    }
                }
            } catch (Exception ignored) {
            }

            if (resolved == null || resolved.trim().isEmpty()) {
                resolved = "";
            }

            String finalAddress = resolved;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (distanceMeters(pinnedPoint, point) > 20) return;
                if (updateField && etAddress != null && !finalAddress.isEmpty()) {
                    etAddress.setText(finalAddress);
                    etAddress.setError(null);
                }
                if (tvHintBanner != null) {
                    tvHintBanner.setText(finalAddress.isEmpty() ? "Không xác định được địa chỉ. Hãy nhập địa chỉ chi tiết." : "Vị trí ghim: " + finalAddress);
                }
            });
        }).start();
    }

    private String buildFallbackStreetAddress(GeoPoint point) {
        double dHome = distanceMeters(point, DEFAULT_HOME_POINT);
        double dWork = distanceMeters(point, DEFAULT_WORK_POINT);
        if (dHome < 120) {
            return DEFAULT_HOME_ADDR;
        }
        if (dWork < 150) {
            return DEFAULT_WORK_ADDR;
        }
        return String.format(
                Locale.US,
                "Gần khu vực Bình Thạnh, TP.HCM (%.4f, %.4f)",
                point.getLatitude(),
                point.getLongitude()
        );
    }

    private void setupPermissionLauncher() {
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    Boolean fine = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                    Boolean coarse = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                    if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                        fetchGpsLocation();
                    } else {
                        Toast.makeText(this, "Chưa cấp quyền GPS, đang giữ ghim hiện tại.", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void requestGpsAndCenter() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }
        fetchGpsLocation();
    }

    @SuppressLint("MissingPermission")
    private void fetchGpsLocation() {
        Toast.makeText(this, "Đang định vị GPS...", Toast.LENGTH_SHORT).show();
        CancellationTokenSource cts = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(this, loc -> {
                    if (loc != null) {
                        movePinAndResolveAddress(new GeoPoint(loc.getLatitude(), loc.getLongitude()), true);
                    } else {
                        fallbackLastKnownLocation();
                    }
                })
                .addOnFailureListener(this, e -> fallbackLastKnownLocation());
    }

    @SuppressLint("MissingPermission")
    private void fallbackLastKnownLocation() {
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (lm != null) {
                Location gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                Location net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                Location best = gps != null ? gps : net;
                if (best != null) {
                    movePinAndResolveAddress(new GeoPoint(best.getLatitude(), best.getLongitude()), true);
                    return;
                }
            }
        } catch (Exception ignored) {
        }
        Toast.makeText(this, "Không lấy được vị trí. Hãy bật GPS hoặc tự chọn trên bản đồ.", Toast.LENGTH_LONG).show();
    }

    private void savePinnedAddress() {
        String label = etLabel != null ? etLabel.getText().toString().trim() : "";
        String address = etAddress != null ? etAddress.getText().toString().trim() : "";
        String contact = etContact != null ? etContact.getText().toString().trim() : "";
        String note = etNote != null ? etNote.getText().toString().trim() : "";

        if (address.isEmpty()) {
            if (etAddress != null) {
                etAddress.setError("Vui lòng nhập hoặc chọn địa chỉ trên bản đồ");
                etAddress.requestFocus();
            }
            Toast.makeText(this, "Vui lòng nhập địa chỉ chi tiết", Toast.LENGTH_SHORT).show();
            return;
        }
        if (label.isEmpty()) {
            label = "WORK".equals(selectedSlot) ? "Công ty" : ("CUSTOM".equals(selectedSlot) ? "Địa chỉ mới" : "Nhà");
        }
        if (note.isEmpty()) {
            note = "Không có ghi chú";
        }

        String normalizedLabel = label.toLowerCase(Locale.ROOT);
        String targetSlot;
        if ("nhà".equals(normalizedLabel) || "nha".equals(normalizedLabel) || "home".equals(normalizedLabel)) {
            targetSlot = "HOME";
        } else if (normalizedLabel.contains("công ty") || normalizedLabel.contains("văn phòng") || "work".equals(normalizedLabel)) {
            targetSlot = "WORK";
        } else {
            targetSlot = "CUSTOM";
        }

        SharedPreferences p = prefs();
        SharedPreferences.Editor ed = p.edit();
        if ("HOME".equals(targetSlot)) {
            ed.putString("home_addr_" + activeUserId, address);
            ed.putString("home_note_" + activeUserId, note);
            ed.putFloat("home_lat_" + activeUserId, (float) pinnedPoint.getLatitude());
            ed.putFloat("home_lon_" + activeUserId, (float) pinnedPoint.getLongitude());
        } else if ("WORK".equals(targetSlot)) {
            ed.putString("work_addr_" + activeUserId, address);
            ed.putString("work_note_" + activeUserId, note);
            ed.putBoolean("work_deleted_" + activeUserId, false);
            ed.putFloat("work_lat_" + activeUserId, (float) pinnedPoint.getLatitude());
            ed.putFloat("work_lon_" + activeUserId, (float) pinnedPoint.getLongitude());
        } else {
            ed.putString("custom_label_" + activeUserId, label);
            ed.putString("custom_addr_" + activeUserId, address);
            ed.putString("custom_note_" + activeUserId, note);
            ed.putBoolean("custom_deleted_" + activeUserId, false);
            ed.putFloat("custom_lat_" + activeUserId, (float) pinnedPoint.getLatitude());
            ed.putFloat("custom_lon_" + activeUserId, (float) pinnedPoint.getLongitude());
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        if (isDefaultAddress) {
            ed.putString("default_key_" + activeUserId, targetSlot);
            db.updateUserDefaultAddress(activeUserId, address);
        }
        ed.putString("last_saved_addr_" + activeUserId, address);
        ed.putLong("last_saved_ts_" + activeUserId, System.currentTimeMillis());
        ed.apply();

        if (!contact.isEmpty()) {
            String[] parts = contact.split("·", 2);
            String name = parts[0].trim();
            String phone = parts.length > 1 ? parts[1].trim() : null;
            if (!name.isEmpty() || (phone != null && !phone.isEmpty())) {
                db.updateUserProfile(activeUserId, name, phone, null);
            }
        }

        Toast.makeText(this, "Đã lưu địa chỉ \"" + label + "\"", Toast.LENGTH_SHORT).show();
        if (isTaskRoot()) {
            Flow.openScreen(this, "KH06");
        }
        finish();
    }

    private void updateChipStyles() {
        styleChip(chipHome, "HOME".equals(selectedSlot));
        styleChip(chipWork, "WORK".equals(selectedSlot));
        styleChip(chipOther, "CUSTOM".equals(selectedSlot));
    }

    private void styleChip(TextView chip, boolean active) {
        if (chip == null) return;
        chip.setBackgroundResource(active ? R.drawable.bg_teal_dark_r13 : R.drawable.bg_chip);
        chip.setTextColor(getColor(active ? R.color.white : R.color.brand_800));
    }

    private void updateDefaultToggleUi() {
        if (tvDefaultBadge != null) {
            tvDefaultBadge.setText(isDefaultAddress ? "✓ ĐÃ BẬT" : "TÙY CHỌN");
            tvDefaultBadge.setBackgroundResource(isDefaultAddress ? R.drawable.bg_status_chip : R.drawable.bg_segmented_unselected);
            tvDefaultBadge.setTextColor(getColor(isDefaultAddress ? R.color.brand_800 : R.color.text_tertiary));
        }
        if (tvDefaultPill != null) {
            tvDefaultPill.setText(isDefaultAddress ? "Đang bật" : "Đặt mặc định");
            tvDefaultPill.setBackgroundResource(isDefaultAddress ? R.drawable.bg_teal_dark_r13 : R.drawable.bg_chip);
            tvDefaultPill.setTextColor(getColor(isDefaultAddress ? R.color.white : R.color.brand_800));
        }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREF_ADDRESSES, MODE_PRIVATE);
    }

    private double distanceMeters(GeoPoint a, GeoPoint b) {
        if (a == null || b == null) return Double.MAX_VALUE;
        return a.distanceToAsDouble(b);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }
}
