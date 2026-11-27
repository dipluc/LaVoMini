package com.example.myapplication.feature.shop;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.geo.GeoCenter;
import com.example.myapplication.core.map.XanhMapManager;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.XanhModalSheet;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.osmdroid.events.DelayedMapListener;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SHOP01 · Đăng ký cửa hàng.
 * Hỗ trợ ghim vị trí cửa hàng trên bản đồ OSM + GPS, chọn giờ mở/đóng cửa & bán kính giao nhận,
 * tải ảnh thật giấy tờ kinh doanh / thiết bị và gửi xét duyệt sang SHOP11.
 */
public class Shop01Activity extends AppCompatActivity {

    private static final String PREFS_SHOP_ONBOARDING = "shop_onboarding_prefs";
    private static final int SLOT_BUSINESS_DOC = 1;
    private static final int SLOT_STORE_PHOTO = 2;

    private boolean businessDocAttached = false;
    private boolean storePhotoAttached = false;
    private String businessDocPath = "";
    private String storePhotoPath = "";
    private int activeUploadSlot = 0;

    // Pinned location state
    private boolean hasPinnedCoords = false;
    private double pinnedLat = GeoCenter.LAT;
    private double pinnedLon = GeoCenter.LON;

    // Hours & delivery radius state
    private int openHour = 7;
    private int openMinute = 0;
    private int closeHour = 21;
    private int closeMinute = 0;
    private int deliveryRadiusKm = 5;

    // Map dialog active references (for GPS callback)
    private MapView activeDialogMapView;
    private TextView activeDialogCoordsTv;
    private TextView activeDialogResolvedTv;
    private GeoPoint activeDialogPoint;
    private String activeDialogResolvedAddress = "";
    private boolean suppressMapScrollGeocode = false;
    private boolean userTouchedMapInDialog = false;

    private FusedLocationProviderClient fusedLocationClient;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarse = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                    fetchGpsForPinDialog();
                } else {
                    Toast.makeText(this, "Chưa cấp quyền GPS, vui lòng chạm hoặc kéo bản đồ để chọn vị trí.", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null || activeUploadSlot == 0) return;
                final int slot = activeUploadSlot;
                new Thread(() -> {
                    String savedPath = saveUriToInternalStorage(uri, slot);
                    runOnUiThread(() -> handleSavedPhoto(slot, savedPath));
                }).start();
            });

    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap == null || activeUploadSlot == 0) return;
                final int slot = activeUploadSlot;
                new Thread(() -> {
                    String savedPath = saveBitmapToInternalStorage(bitmap, slot);
                    runOnUiThread(() -> handleSavedPhoto(slot, savedPath));
                }).start();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        XanhMapManager.initialize(this);
        setContentView(R.layout.activity_shop_register);
        if (!Flow.requireRole(this, "SHOP", "ADMIN", "CUSTOMER", "ECO", "AUTH")) return;

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        Flow.bindCommon(this);

        View backBtn = findViewById(R.id.back);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> Flow.navigateBack(this));
        }

        prefillOwnerData();
        setupLocationPinning();
        setupHoursAndRadiusPicker();
        setupDocumentUploads();
        setupSubmit();
    }

    private void prefillOwnerData() {
        int userId = SessionManager.getUserId(this);
        User user = AppDatabaseHelper.getInstance(this).getUser(userId);
        EditText etShopName = findViewById(R.id.oNhapTenCuaHang);
        EditText etOwnerPhone = findViewById(R.id.oNhapChuCuaHangDienThoai);
        EditText etAddress = findViewById(R.id.oNhapDiaChiGhimViTri);
        EditText etHours = findViewById(R.id.oNhapGioMoCuaBanKinhGiaoNhan);
        EditText etCapacity = findViewById(R.id.oNhapThietBiCongSuatDuKien);

        SharedPreferences prefs = getSharedPreferences(PREFS_SHOP_ONBOARDING, MODE_PRIVATE);
        String keyPrefix = "u_" + userId + "_";

        String savedShopName = prefs.getString(keyPrefix + "shop_name", "");
        if (etShopName != null) {
            if (!savedShopName.isEmpty()) {
                etShopName.setText(savedShopName);
            } else if (user != null && "SHOP".equalsIgnoreCase(user.role)
                    && user.defaultAddress != null && !user.defaultAddress.trim().isEmpty()
                    && user.name != null && !user.name.trim().isEmpty()) {
                etShopName.setText(user.name.trim());
            }
        }

        String savedOwnerPhone = prefs.getString(keyPrefix + "owner_phone", "");
        if (etOwnerPhone != null) {
            if (!savedOwnerPhone.isEmpty()) {
                etOwnerPhone.setText(savedOwnerPhone);
            } else if (user != null) {
                String name = user.name != null ? user.name.trim() : "";
                String phone = user.phone != null ? user.phone.trim() : "";
                if (!name.isEmpty() && !phone.isEmpty()) {
                    etOwnerPhone.setText(name + " · " + phone);
                } else if (!name.isEmpty()) {
                    etOwnerPhone.setText(name);
                } else if (!phone.isEmpty()) {
                    etOwnerPhone.setText(phone);
                }
            }
        }

        String savedAddress = prefs.getString(keyPrefix + "address", "");
        if (savedAddress.isEmpty() && user != null && "SHOP".equalsIgnoreCase(user.role)
                && user.defaultAddress != null) {
            savedAddress = user.defaultAddress.trim();
        }
        if (etAddress != null && !savedAddress.isEmpty()) {
            etAddress.setText(savedAddress);
        }

        hasPinnedCoords = prefs.getBoolean(keyPrefix + "pinned", false);
        pinnedLat = prefs.getFloat(keyPrefix + "lat", (float) GeoCenter.LAT);
        pinnedLon = prefs.getFloat(keyPrefix + "lon", (float) GeoCenter.LON);
        refreshPinnedCoordsBanner();

        openHour = prefs.getInt(keyPrefix + "open_hour", 7);
        openMinute = prefs.getInt(keyPrefix + "open_min", 0);
        closeHour = prefs.getInt(keyPrefix + "close_hour", 21);
        closeMinute = prefs.getInt(keyPrefix + "close_min", 0);
        deliveryRadiusKm = prefs.getInt(keyPrefix + "radius_km", 5);

        String savedHours = prefs.getString(keyPrefix + "hours", "");
        if (etHours != null && !savedHours.isEmpty()) {
            etHours.setText(savedHours);
        }

        String savedCapacity = prefs.getString(keyPrefix + "capacity", "");
        if (etCapacity != null && !savedCapacity.isEmpty()) {
            etCapacity.setText(savedCapacity);
        }

        businessDocPath = prefs.getString(keyPrefix + "doc_path", "");
        storePhotoPath = prefs.getString(keyPrefix + "photo_path", "");
        businessDocAttached = prefs.getBoolean(keyPrefix + "doc_img", false)
                || (!businessDocPath.isEmpty() && new File(businessDocPath).exists());
        storePhotoAttached = prefs.getBoolean(keyPrefix + "photo_img", false)
                || (!storePhotoPath.isEmpty() && new File(storePhotoPath).exists());

        refreshUploadSlotUi(SLOT_BUSINESS_DOC);
        refreshUploadSlotUi(SLOT_STORE_PHOTO);
    }

    // ==================== 1. GHIM VỊ TRÍ BẢN ĐỒ & GPS ====================

    private void setupLocationPinning() {
        View btnPin = findViewById(R.id.btnPinShopLocation);
        View pinIcon = findViewById(R.id.ivShopPinIcon);
        View.OnClickListener openPinListener = v -> showMapPinDialog();
        if (btnPin != null) btnPin.setOnClickListener(openPinListener);
        if (pinIcon != null) pinIcon.setOnClickListener(openPinListener);
    }

    private void refreshPinnedCoordsBanner() {
        TextView tvCoords = findViewById(R.id.tvShopPinCoords);
        TextView btnPin = findViewById(R.id.btnPinShopLocation);
        if (tvCoords != null) {
            if (hasPinnedCoords) {
                tvCoords.setText(String.format(Locale.US,
                        "✓ Đã ghim trên bản đồ (%.4f, %.4f)", pinnedLat, pinnedLon));
                tvCoords.setTextColor(getColor(R.color.status_success));
            } else {
                tvCoords.setText("Chưa ghim tọa độ · Chạm 'Ghim bản đồ' để chọn vị trí chính xác");
                tvCoords.setTextColor(getColor(R.color.text_tertiary));
            }
        }
        if (btnPin != null) {
            btnPin.setText(hasPinnedCoords ? "Đổi ghim" : "Ghim bản đồ");
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void showMapPinDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setContentView(R.layout.dialog_shop_map_pin);

        MapView mapView = dialog.findViewById(R.id.shopPinMapView);
        ImageView ivCenterPin = dialog.findViewById(R.id.ivShopCenterPin);
        TextView tvDialogCoords = dialog.findViewById(R.id.tvDialogPinCoords);
        TextView tvResolved = dialog.findViewById(R.id.tvDialogResolvedAddress);
        EditText etSearch = dialog.findViewById(R.id.etMapSearchAddress);
        View btnSearch = dialog.findViewById(R.id.btnSearchAddressOnMap);
        View btnZoomIn = dialog.findViewById(R.id.btnMapZoomIn);
        View btnZoomOut = dialog.findViewById(R.id.btnMapZoomOut);
        View btnGps = dialog.findViewById(R.id.btnMapGps);
        View btnClose = dialog.findViewById(R.id.btnCloseMapDialog);
        View btnCancel = dialog.findViewById(R.id.btnCancelMapPin);
        View btnConfirm = dialog.findViewById(R.id.btnConfirmMapPin);

        activeDialogMapView = mapView;
        activeDialogCoordsTv = tvDialogCoords;
        activeDialogResolvedTv = tvResolved;
        activeDialogPoint = new GeoPoint(pinnedLat, pinnedLon);
        activeDialogResolvedAddress = "";
        userTouchedMapInDialog = false;
        suppressMapScrollGeocode = true;

        if (ivCenterPin != null) {
            ivCenterPin.setImageDrawable(
                    XanhMapManager.createPinIcon(this, "", Color.parseColor("#00BFA5"), 72));
        }

        EditText etMainAddress = findViewById(R.id.oNhapDiaChiGhimViTri);
        String currentTyped = etMainAddress != null ? etMainAddress.getText().toString().trim() : "";
        if (etSearch != null && !currentTyped.isEmpty()) {
            etSearch.setText(currentTyped);
            etSearch.setSelection(currentTyped.length());
        }

        if (mapView != null) {
            XanhMapManager.setupMapView(mapView, activeDialogPoint, 16.5);
            updateDialogPinBanner(activeDialogPoint, null);

            mapView.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                }
                return false;
            });

            MapEventsOverlay tapOverlay = new MapEventsOverlay(new MapEventsReceiver() {
                @Override
                public boolean singleTapConfirmedHelper(GeoPoint p) {
                    userTouchedMapInDialog = true;
                    moveDialogPin(p, true);
                    return true;
                }

                @Override
                public boolean longPressHelper(GeoPoint p) {
                    userTouchedMapInDialog = true;
                    moveDialogPin(p, true);
                    return true;
                }
            });
            mapView.getOverlays().add(0, tapOverlay);

            mapView.addMapListener(new DelayedMapListener(new MapListener() {
                @Override
                public boolean onScroll(ScrollEvent event) {
                    if (suppressMapScrollGeocode || activeDialogMapView == null) return false;
                    org.osmdroid.api.IGeoPoint center = activeDialogMapView.getMapCenter();
                    if (center != null) {
                        GeoPoint moved = new GeoPoint(center.getLatitude(), center.getLongitude());
                        if (activeDialogPoint == null || activeDialogPoint.distanceToAsDouble(moved) > 12.0) {
                            userTouchedMapInDialog = true;
                            activeDialogPoint = moved;
                            updateDialogPinBanner(moved, null);
                            reverseGeocodeForDialog(moved);
                        }
                    }
                    return false;
                }

                @Override
                public boolean onZoom(ZoomEvent event) {
                    return false;
                }
            }, 400));

            mapView.onResume();
            mainHandler.postDelayed(() -> suppressMapScrollGeocode = false, 800L);
        }

        if (!hasPinnedCoords && !currentTyped.isEmpty()) {
            forwardGeocodeAddress(currentTyped, false);
        } else {
            reverseGeocodeForDialog(activeDialogPoint);
        }

        if (btnSearch != null && etSearch != null) {
            View.OnClickListener doSearch = v -> {
                String q = etSearch.getText().toString().trim();
                if (q.isEmpty()) {
                    Toast.makeText(this, "Nhập địa chỉ cần tìm trên bản đồ", Toast.LENGTH_SHORT).show();
                    return;
                }
                forwardGeocodeAddress(q, true);
            };
            btnSearch.setOnClickListener(doSearch);
            etSearch.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    doSearch.onClick(v);
                    return true;
                }
                return false;
            });
        }

        if (btnZoomIn != null && mapView != null) {
            btnZoomIn.setOnClickListener(v -> mapView.getController().zoomIn());
        }
        if (btnZoomOut != null && mapView != null) {
            btnZoomOut.setOnClickListener(v -> mapView.getController().zoomOut());
        }
        if (btnGps != null) {
            btnGps.setOnClickListener(v -> requestGpsForPinDialog());
        }

        View.OnClickListener closeAction = v -> dialog.dismiss();
        if (btnClose != null) btnClose.setOnClickListener(closeAction);
        if (btnCancel != null) btnCancel.setOnClickListener(closeAction);

        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                if (activeDialogMapView != null && activeDialogMapView.getMapCenter() != null) {
                    activeDialogPoint = new GeoPoint(
                            activeDialogMapView.getMapCenter().getLatitude(),
                            activeDialogMapView.getMapCenter().getLongitude());
                }
                if (activeDialogPoint != null) {
                    pinnedLat = activeDialogPoint.getLatitude();
                    pinnedLon = activeDialogPoint.getLongitude();
                    hasPinnedCoords = true;
                }

                if (etMainAddress != null) {
                    String typed = etMainAddress.getText().toString().trim();
                    if (!TextUtils.isEmpty(activeDialogResolvedAddress)
                            && (userTouchedMapInDialog || typed.isEmpty())) {
                        etMainAddress.setText(activeDialogResolvedAddress);
                        etMainAddress.setError(null);
                    } else if (typed.isEmpty()) {
                        etMainAddress.setText(String.format(Locale.US,
                                "Vị trí ghim (%.4f, %.4f)", pinnedLat, pinnedLon));
                        etMainAddress.setError(null);
                    }
                }

                int userId = SessionManager.getUserId(this);
                String keyPrefix = "u_" + userId + "_";
                getSharedPreferences(PREFS_SHOP_ONBOARDING, MODE_PRIVATE).edit()
                        .putBoolean(keyPrefix + "pinned", true)
                        .putFloat(keyPrefix + "lat", (float) pinnedLat)
                        .putFloat(keyPrefix + "lon", (float) pinnedLon)
                        .putString(keyPrefix + "address",
                                etMainAddress != null ? etMainAddress.getText().toString().trim() : "")
                        .apply();

                refreshPinnedCoordsBanner();
                Toast.makeText(this, "Đã ghim vị trí cửa hàng trên bản đồ", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }

        dialog.setOnDismissListener(d -> {
            if (activeDialogMapView != null) {
                activeDialogMapView.onPause();
                activeDialogMapView.onDetach();
            }
            activeDialogMapView = null;
            activeDialogCoordsTv = null;
            activeDialogResolvedTv = null;
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.94f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void moveDialogPin(GeoPoint point, boolean animate) {
        activeDialogPoint = point;
        updateDialogPinBanner(point, null);
        if (activeDialogMapView != null) {
            suppressMapScrollGeocode = true;
            if (animate) {
                activeDialogMapView.getController().animateTo(point, 16.8, 550L);
            } else {
                activeDialogMapView.getController().setCenter(point);
            }
            mainHandler.postDelayed(() -> suppressMapScrollGeocode = false, 650L);
        }
        reverseGeocodeForDialog(point);
    }

    private void updateDialogPinBanner(GeoPoint point, String resolvedAddr) {
        String coords = String.format(Locale.US, "%.4f, %.4f", point.getLatitude(), point.getLongitude());
        if (activeDialogCoordsTv != null) {
            activeDialogCoordsTv.setText(coords);
        }
        if (activeDialogResolvedTv != null) {
            if (!TextUtils.isEmpty(resolvedAddr)) {
                activeDialogResolvedTv.setText("Vị trí ghim: " + resolvedAddr);
            } else {
                activeDialogResolvedTv.setText("Tọa độ ghim (" + coords + ") · Kéo bản đồ hoặc chạm để tinh chỉnh");
            }
        }
    }

    private void forwardGeocodeAddress(String rawQuery, boolean notifyIfNotFound) {
        new Thread(() -> {
            GeoPoint found = null;
            String label = null;
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("vi", "VN"));
                String queryWithCity = rawQuery.toLowerCase(Locale.ROOT).contains("hồ chí minh")
                        || rawQuery.toLowerCase(Locale.ROOT).contains("hcm")
                        ? rawQuery
                        : rawQuery + ", TP. Hồ Chí Minh, Việt Nam";
                List<Address> list = geocoder.getFromLocationName(queryWithCity, 1);
                if ((list == null || list.isEmpty()) && !queryWithCity.equals(rawQuery)) {
                    list = geocoder.getFromLocationName(rawQuery, 1);
                }
                if (list != null && !list.isEmpty()) {
                    Address a = list.get(0);
                    found = new GeoPoint(a.getLatitude(), a.getLongitude());
                    label = formatGeocoderAddress(a);
                }
            } catch (Exception ignored) {
            }

            GeoPoint finalPoint = found;
            String finalLabel = label;
            runOnUiThread(() -> {
                if (activeDialogMapView == null) return;
                if (finalPoint != null) {
                    activeDialogPoint = finalPoint;
                    if (!TextUtils.isEmpty(finalLabel)) {
                        activeDialogResolvedAddress = finalLabel;
                    }
                    suppressMapScrollGeocode = true;
                    activeDialogMapView.getController().animateTo(finalPoint, 17.0, 600L);
                    mainHandler.postDelayed(() -> suppressMapScrollGeocode = false, 700L);
                    updateDialogPinBanner(finalPoint, !TextUtils.isEmpty(finalLabel) ? finalLabel : rawQuery);
                } else if (notifyIfNotFound) {
                    Toast.makeText(this, "Không tìm thấy địa chỉ chính xác. Bạn hãy chạm hoặc kéo bản đồ để ghim.", Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    private void reverseGeocodeForDialog(GeoPoint point) {
        new Thread(() -> {
            String resolved = "";
            try {
                Geocoder geocoder = new Geocoder(this, new Locale("vi", "VN"));
                List<Address> list = geocoder.getFromLocation(point.getLatitude(), point.getLongitude(), 1);
                if (list != null && !list.isEmpty()) {
                    resolved = formatGeocoderAddress(list.get(0));
                }
            } catch (Exception ignored) {
            }
            String finalResolved = resolved;
            runOnUiThread(() -> {
                if (activeDialogMapView == null || activeDialogPoint == null) return;
                if (activeDialogPoint.distanceToAsDouble(point) > 25.0) return;
                if (!TextUtils.isEmpty(finalResolved)) {
                    activeDialogResolvedAddress = finalResolved;
                    updateDialogPinBanner(point, finalResolved);
                }
            });
        }).start();
    }

    private static String formatGeocoderAddress(Address a) {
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
        return sb.toString();
    }

    private void requestGpsForPinDialog() {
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
        fetchGpsForPinDialog();
    }

    @SuppressLint("MissingPermission")
    private void fetchGpsForPinDialog() {
        Toast.makeText(this, "Đang định vị GPS...", Toast.LENGTH_SHORT).show();
        CancellationTokenSource cts = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(this, loc -> {
                    if (loc != null) {
                        userTouchedMapInDialog = true;
                        moveDialogPin(new GeoPoint(loc.getLatitude(), loc.getLongitude()), true);
                    } else {
                        fallbackLastKnownGps();
                    }
                })
                .addOnFailureListener(this, e -> fallbackLastKnownGps());
    }

    @SuppressLint("MissingPermission")
    private void fallbackLastKnownGps() {
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (lm != null) {
                Location gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                Location net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                Location best = gps != null ? gps : net;
                if (best != null) {
                    userTouchedMapInDialog = true;
                    moveDialogPin(new GeoPoint(best.getLatitude(), best.getLongitude()), true);
                    return;
                }
            }
        } catch (Exception ignored) {
        }
        Toast.makeText(this, "Không lấy được vị trí GPS. Hãy chạm hoặc kéo bản đồ để chọn.", Toast.LENGTH_SHORT).show();
    }

    // ==================== 2. GIỜ MỞ CỬA & BÁN KÍNH GIAO NHẬN ====================

    private void setupHoursAndRadiusPicker() {
        View row = findViewById(R.id.rowHoursRadius);
        View etHours = findViewById(R.id.oNhapGioMoCuaBanKinhGiaoNhan);
        View btnPick = findViewById(R.id.btnPickHoursRadius);
        View.OnClickListener openPicker = v -> showHoursAndRadiusSheet();
        if (row != null) row.setOnClickListener(openPicker);
        if (etHours != null) etHours.setOnClickListener(openPicker);
        if (btnPick != null) btnPick.setOnClickListener(openPicker);
    }

    private void showHoursAndRadiusSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this, R.style.XanhBottomSheetDialogTheme);
        sheet.setContentView(R.layout.dialog_shop_hours_radius);

        final int[] tempOpenH = {openHour};
        final int[] tempOpenM = {openMinute};
        final int[] tempCloseH = {closeHour};
        final int[] tempCloseM = {closeMinute};
        final int[] tempRadius = {Math.max(1, Math.min(15, deliveryRadiusKm))};

        TextView tvOpen = sheet.findViewById(R.id.tvPickedOpenTime);
        TextView tvClose = sheet.findViewById(R.id.tvPickedCloseTime);
        TextView tvRadiusVal = sheet.findViewById(R.id.tvPickedRadiusValue);
        TextView tvPreview = sheet.findViewById(R.id.tvHoursRadiusPreview);
        SeekBar seekBar = sheet.findViewById(R.id.seekDeliveryRadius);

        TextView chipR2 = sheet.findViewById(R.id.chipRadius2);
        TextView chipR3 = sheet.findViewById(R.id.chipRadius3);
        TextView chipR5 = sheet.findViewById(R.id.chipRadius5);
        TextView chipR8 = sheet.findViewById(R.id.chipRadius8);
        TextView chipR10 = sheet.findViewById(R.id.chipRadius10);

        Runnable syncUi = () -> {
            String openStr = fmtTime(tempOpenH[0], tempOpenM[0]);
            String closeStr = fmtTime(tempCloseH[0], tempCloseM[0]);
            if (tvOpen != null) tvOpen.setText(openStr);
            if (tvClose != null) tvClose.setText(closeStr);
            if (tvRadiusVal != null) tvRadiusVal.setText(tempRadius[0] + " km");
            if (tvPreview != null) {
                tvPreview.setText("Hiển thị: " + openStr + " – " + closeStr + " · Bán kính " + tempRadius[0] + " km");
            }
            styleRadiusChip(chipR2, tempRadius[0] == 2);
            styleRadiusChip(chipR3, tempRadius[0] == 3);
            styleRadiusChip(chipR5, tempRadius[0] == 5);
            styleRadiusChip(chipR8, tempRadius[0] == 8);
            styleRadiusChip(chipR10, tempRadius[0] == 10);
        };

        syncUi.run();

        View cardOpen = sheet.findViewById(R.id.cardPickOpenTime);
        if (cardOpen != null) {
            cardOpen.setOnClickListener(v -> new TimePickerDialog(this, (picker, h, m) -> {
                tempOpenH[0] = h;
                tempOpenM[0] = m;
                syncUi.run();
            }, tempOpenH[0], tempOpenM[0], true).show());
        }

        View cardClose = sheet.findViewById(R.id.cardPickCloseTime);
        if (cardClose != null) {
            cardClose.setOnClickListener(v -> new TimePickerDialog(this, (picker, h, m) -> {
                tempCloseH[0] = h;
                tempCloseM[0] = m;
                syncUi.run();
            }, tempCloseH[0], tempCloseM[0], true).show());
        }

        View preset1 = sheet.findViewById(R.id.presetTimeMorning);
        if (preset1 != null) {
            preset1.setOnClickListener(v -> {
                tempOpenH[0] = 6; tempOpenM[0] = 30;
                tempCloseH[0] = 21; tempCloseM[0] = 0;
                syncUi.run();
            });
        }
        View preset2 = sheet.findViewById(R.id.presetTimeStandard);
        if (preset2 != null) {
            preset2.setOnClickListener(v -> {
                tempOpenH[0] = 7; tempOpenM[0] = 0;
                tempCloseH[0] = 22; tempCloseM[0] = 0;
                syncUi.run();
            });
        }
        View preset3 = sheet.findViewById(R.id.presetTimeLate);
        if (preset3 != null) {
            preset3.setOnClickListener(v -> {
                tempOpenH[0] = 8; tempOpenM[0] = 0;
                tempCloseH[0] = 23; tempCloseM[0] = 0;
                syncUi.run();
            });
        }

        if (seekBar != null) {
            seekBar.setProgress(tempRadius[0] - 1);
            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                    if (fromUser) {
                        tempRadius[0] = progress + 1;
                        syncUi.run();
                    }
                }
                @Override public void onStartTrackingTouch(SeekBar bar) {}
                @Override public void onStopTrackingTouch(SeekBar bar) {}
            });
        }

        bindRadiusChip(chipR2, 2, tempRadius, seekBar, syncUi);
        bindRadiusChip(chipR3, 3, tempRadius, seekBar, syncUi);
        bindRadiusChip(chipR5, 5, tempRadius, seekBar, syncUi);
        bindRadiusChip(chipR8, 8, tempRadius, seekBar, syncUi);
        bindRadiusChip(chipR10, 10, tempRadius, seekBar, syncUi);

        View btnClose = sheet.findViewById(R.id.btnCloseHoursSheet);
        if (btnClose != null) btnClose.setOnClickListener(v -> sheet.dismiss());

        View btnConfirm = sheet.findViewById(R.id.btnConfirmHoursRadius);
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                int openTotal = tempOpenH[0] * 60 + tempOpenM[0];
                int closeTotal = tempCloseH[0] * 60 + tempCloseM[0];
                if (closeTotal <= openTotal) {
                    Toast.makeText(this, "Giờ đóng cửa phải sau giờ mở cửa", Toast.LENGTH_SHORT).show();
                    return;
                }
                openHour = tempOpenH[0];
                openMinute = tempOpenM[0];
                closeHour = tempCloseH[0];
                closeMinute = tempCloseM[0];
                deliveryRadiusKm = tempRadius[0];

                String formatted = fmtTime(openHour, openMinute) + " – "
                        + fmtTime(closeHour, closeMinute) + " · Bán kính " + deliveryRadiusKm + " km";
                EditText etHours = findViewById(R.id.oNhapGioMoCuaBanKinhGiaoNhan);
                if (etHours != null) {
                    etHours.setText(formatted);
                    etHours.setError(null);
                }

                int userId = SessionManager.getUserId(this);
                String keyPrefix = "u_" + userId + "_";
                getSharedPreferences(PREFS_SHOP_ONBOARDING, MODE_PRIVATE).edit()
                        .putInt(keyPrefix + "open_hour", openHour)
                        .putInt(keyPrefix + "open_min", openMinute)
                        .putInt(keyPrefix + "close_hour", closeHour)
                        .putInt(keyPrefix + "close_min", closeMinute)
                        .putInt(keyPrefix + "radius_km", deliveryRadiusKm)
                        .putString(keyPrefix + "hours", formatted)
                        .apply();

                sheet.dismiss();
            });
        }

        sheet.setOnShowListener(d -> {
            View bs = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) {
                BottomSheetBehavior.from(bs).setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });
        sheet.show();
    }

    private void bindRadiusChip(TextView chip, int km, int[] tempRadius, SeekBar seekBar, Runnable syncUi) {
        if (chip == null) return;
        chip.setOnClickListener(v -> {
            tempRadius[0] = km;
            if (seekBar != null) seekBar.setProgress(km - 1);
            syncUi.run();
        });
    }

    private void styleRadiusChip(TextView chip, boolean active) {
        if (chip == null) return;
        chip.setBackgroundResource(active ? R.drawable.bg_teal_dark_r13 : R.drawable.bg_chip);
        chip.setTextColor(getColor(active ? R.color.white : R.color.brand_800));
    }

    private static String fmtTime(int h, int m) {
        return String.format(Locale.US, "%02d:%02d", h, m);
    }

    // ==================== 3. TẢI ẢNH THẬT GIẤY TỜ & MẶT TIỀN ====================

    private void setupDocumentUploads() {
        View docRow = findViewById(R.id.giayToKinhDoanh);
        if (docRow != null) {
            docRow.setOnClickListener(v -> showUploadActionSheet(SLOT_BUSINESS_DOC));
        }

        View photoRow = findViewById(R.id.anhMatTienVaThietBiGiat);
        if (photoRow != null) {
            photoRow.setOnClickListener(v -> showUploadActionSheet(SLOT_STORE_PHOTO));
        }
    }

    private void showUploadActionSheet(int slot) {
        activeUploadSlot = slot;
        boolean isDoc = slot == SLOT_BUSINESS_DOC;
        String title = isDoc ? "Giấy tờ kinh doanh" : "Ảnh mặt tiền và thiết bị giặt";
        String currentPath = isDoc ? businessDocPath : storePhotoPath;
        boolean hasRealFile = !TextUtils.isEmpty(currentPath) && new File(currentPath).exists();

        List<XanhModalSheet.OptionItem> options = new ArrayList<>();
        options.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_camera_add_outline,
                "Chọn ảnh từ thư viện",
                "Tải ảnh rõ nét có sẵn trên thiết bị"
        ));
        options.add(new XanhModalSheet.OptionItem(
                R.drawable.ic_camera_outline_dark,
                "Chụp ảnh trực tiếp",
                "Mở camera để chụp ngay"
        ));
        if (hasRealFile) {
            options.add(new XanhModalSheet.OptionItem(
                    R.drawable.ic_info_circle_blue,
                    "Xem ảnh đã tải lên",
                    "Kiểm tra độ rõ nét của ảnh hiện tại"
            ));
            options.add(new XanhModalSheet.OptionItem(
                    R.drawable.ic_document_pencil_outline_gray,
                    "Gỡ ảnh đã tải",
                    "Xóa ảnh hiện tại để tải ảnh khác"
            ));
        }

        XanhModalSheet.showOptions(
                this,
                R.drawable.ic_camera_add_outline,
                title,
                "Chọn nguồn ảnh thật để đính kèm vào hồ sơ cửa hàng",
                options,
                -1,
                idx -> {
                    if (idx == 0) {
                        pickImageLauncher.launch("image/*");
                    } else if (idx == 1) {
                        try {
                            takePhotoLauncher.launch(null);
                        } catch (Exception e) {
                            Toast.makeText(this, "Không mở được camera trên thiết bị này", Toast.LENGTH_SHORT).show();
                        }
                    } else if (idx == 2 && hasRealFile) {
                        showPhotoPreviewDialog(title, currentPath);
                    } else if (idx == 3 && hasRealFile) {
                        clearSlotPhoto(slot);
                    }
                }
        );
    }

    private void handleSavedPhoto(int slot, String savedPath) {
        if (TextUtils.isEmpty(savedPath)) {
            Toast.makeText(this, "Không đọc được ảnh đã chọn", Toast.LENGTH_SHORT).show();
            return;
        }
        int userId = SessionManager.getUserId(this);
        String keyPrefix = "u_" + userId + "_";
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_SHOP_ONBOARDING, MODE_PRIVATE).edit();
        if (slot == SLOT_BUSINESS_DOC) {
            businessDocPath = savedPath;
            businessDocAttached = true;
            editor.putString(keyPrefix + "doc_path", savedPath)
                    .putBoolean(keyPrefix + "doc_img", true);
            Toast.makeText(this, "Đã tải ảnh giấy tờ kinh doanh thành công", Toast.LENGTH_SHORT).show();
        } else {
            storePhotoPath = savedPath;
            storePhotoAttached = true;
            editor.putString(keyPrefix + "photo_path", savedPath)
                    .putBoolean(keyPrefix + "photo_img", true);
            Toast.makeText(this, "Đã tải ảnh mặt tiền & thiết bị", Toast.LENGTH_SHORT).show();
        }
        editor.apply();
        refreshUploadSlotUi(slot);
    }

    private void clearSlotPhoto(int slot) {
        int userId = SessionManager.getUserId(this);
        String keyPrefix = "u_" + userId + "_";
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_SHOP_ONBOARDING, MODE_PRIVATE).edit();
        if (slot == SLOT_BUSINESS_DOC) {
            businessDocPath = "";
            businessDocAttached = false;
            editor.remove(keyPrefix + "doc_path").putBoolean(keyPrefix + "doc_img", false);
        } else {
            storePhotoPath = "";
            storePhotoAttached = false;
            editor.remove(keyPrefix + "photo_path").putBoolean(keyPrefix + "photo_img", false);
        }
        editor.apply();
        refreshUploadSlotUi(slot);
        Toast.makeText(this, "Đã gỡ ảnh", Toast.LENGTH_SHORT).show();
    }

    private void refreshUploadSlotUi(int slot) {
        boolean isDoc = slot == SLOT_BUSINESS_DOC;
        ImageView icon = findViewById(isDoc ? R.id.ivBusinessDocStatus : R.id.ivStorePhotoStatus);
        TextView badge = findViewById(isDoc ? R.id.tvBusinessDocBadge : R.id.tvStorePhotoBadge);
        TextView sub = findViewById(isDoc ? R.id.tvBusinessDocSub : R.id.tvStorePhotoSub);
        boolean attached = isDoc ? businessDocAttached : storePhotoAttached;
        String path = isDoc ? businessDocPath : storePhotoPath;

        Bitmap thumb = (!TextUtils.isEmpty(path) && new File(path).exists())
                ? decodeSampledBitmap(path, 160) : null;

        if (icon != null) {
            if (thumb != null) {
                icon.setPadding(0, 0, 0, 0);
                icon.clearColorFilter();
                icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
                icon.setBackgroundResource(R.drawable.bg_icon_tile);
                icon.setClipToOutline(true);
                icon.setImageBitmap(thumb);
            } else if (attached) {
                int pad = dp(9);
                icon.setPadding(pad, pad, pad, pad);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                icon.setClipToOutline(false);
                icon.setImageResource(R.drawable.ic_check_circle_outline_teal);
                icon.setColorFilter(getColor(R.color.status_success));
            } else {
                int pad = dp(9);
                icon.setPadding(pad, pad, pad, pad);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                icon.setClipToOutline(false);
                icon.setImageResource(R.drawable.ic_camera_add_outline);
                icon.setColorFilter(getColor(R.color.brand_800));
            }
        }
        if (badge != null) {
            if (thumb != null) {
                badge.setText("Đã tải ảnh ✓");
                badge.setTextColor(getColor(R.color.status_success));
            } else if (attached) {
                badge.setText("Đã đính kèm ✓");
                badge.setTextColor(getColor(R.color.status_success));
            } else {
                badge.setText("Tải ảnh");
                badge.setTextColor(getColor(R.color.brand_800));
            }
        }
        if (sub != null) {
            if (thumb != null) {
                sub.setText("Đã lưu ảnh thật · Chạm để xem hoặc đổi ảnh");
                sub.setTextColor(getColor(R.color.status_success));
            } else if (attached) {
                sub.setText("Chạm để chọn ảnh thật từ thư viện hoặc chụp lại");
                sub.setTextColor(getColor(R.color.text_tertiary));
            } else {
                sub.setText("Chọn ảnh từ thư viện hoặc chụp trực tiếp");
                sub.setTextColor(getColor(R.color.text_tertiary));
            }
        }
    }

    private void showPhotoPreviewDialog(String title, String path) {
        Bitmap bm = decodeSampledBitmap(path, 1080);
        if (bm == null) {
            Toast.makeText(this, "Không mở được tệp ảnh", Toast.LENGTH_SHORT).show();
            return;
        }
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundResource(R.drawable.bg_white_r15);
        int pad = dp(16);
        container.setPadding(pad, pad, pad, pad);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(15f);
        tvTitle.setTextColor(getColor(R.color.text_strong));
        tvTitle.setPadding(0, 0, 0, dp(12));
        container.addView(tvTitle);

        ImageView imageView = new ImageView(this);
        LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(280));
        imageView.setLayoutParams(imgLp);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setBackgroundResource(R.drawable.bg_chip);
        imageView.setImageBitmap(bm);
        container.addView(imageView);

        TextView btnClose = new TextView(this);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        btnLp.topMargin = dp(14);
        btnClose.setLayoutParams(btnLp);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setText("Đóng");
        btnClose.setTextSize(14f);
        btnClose.setTextColor(getColor(R.color.brand_800));
        btnClose.setBackgroundResource(R.drawable.bg_cyan_primary_r13);
        btnClose.setOnClickListener(v -> dialog.dismiss());
        container.addView(btnClose);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private String saveUriToInternalStorage(Uri uri, int slot) {
        try {
            Bitmap decoded;
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                decoded = BitmapFactory.decodeStream(is);
            }
            if (decoded == null) return null;
            return saveBitmapToInternalStorage(decoded, slot);
        } catch (Exception e) {
            return null;
        }
    }

    private String saveBitmapToInternalStorage(Bitmap source, int slot) {
        try {
            File dir = new File(getFilesDir(), "shop_docs");
            if (!dir.exists() && !dir.mkdirs()) return null;
            int userId = SessionManager.getUserId(this);
            String tag = slot == SLOT_BUSINESS_DOC ? "doc" : "store";
            File out = new File(dir, "u_" + userId + "_" + tag + "_" + System.currentTimeMillis() + ".jpg");
            Bitmap scaled = scaleDown(source, 1080);
            try (FileOutputStream fos = new FileOutputStream(out)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            if (scaled != source) scaled.recycle();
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
        if (TextUtils.isEmpty(path)) return null;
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
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setupSubmit() {
        View submitBtn = findViewById(R.id.guiDangKyCuaHang);
        if (submitBtn == null) return;

        submitBtn.setOnClickListener(v -> {
            EditText etShopName = findViewById(R.id.oNhapTenCuaHang);
            EditText etOwnerPhone = findViewById(R.id.oNhapChuCuaHangDienThoai);
            EditText etAddress = findViewById(R.id.oNhapDiaChiGhimViTri);
            EditText etHours = findViewById(R.id.oNhapGioMoCuaBanKinhGiaoNhan);
            EditText etCapacity = findViewById(R.id.oNhapThietBiCongSuatDuKien);

            if (etShopName != null && etShopName.getText().toString().trim().isEmpty()) {
                etShopName.setError("Vui lòng nhập tên cửa hàng");
                etShopName.requestFocus();
                return;
            }
            if (etOwnerPhone != null && etOwnerPhone.getText().toString().trim().isEmpty()) {
                etOwnerPhone.setError("Vui lòng nhập thông tin chủ cửa hàng");
                etOwnerPhone.requestFocus();
                return;
            }
            if (etAddress != null && etAddress.getText().toString().trim().isEmpty()) {
                etAddress.setError("Vui lòng nhập hoặc ghim địa chỉ cửa hàng");
                etAddress.requestFocus();
                return;
            }

            String shopName = etShopName != null ? etShopName.getText().toString().trim() : "";
            String ownerRaw = etOwnerPhone != null ? etOwnerPhone.getText().toString().trim() : "";
            int sep = ownerRaw.indexOf('·');
            if (sep < 0) sep = ownerRaw.indexOf('-');
            String ownerPhone = sep >= 0 ? ownerRaw.substring(sep + 1).trim() : ownerRaw;

            int userId = SessionManager.getUserId(this);
            if (ownerPhone.replaceAll("[^0-9]", "").length() < 9 && userId > 0) {
                User existing = AppDatabaseHelper.getInstance(this).getUser(userId);
                if (existing != null && existing.phone != null && existing.phone.replaceAll("[^0-9]", "").length() >= 9) {
                    ownerPhone = existing.phone.trim();
                }
            }
            if (ownerPhone.replaceAll("[^0-9]", "").length() < 9) {
                if (etOwnerPhone != null) {
                    etOwnerPhone.setError("Nhập theo dạng: Chủ cửa hàng · Số điện thoại");
                    etOwnerPhone.requestFocus();
                }
                return;
            }

            String address = etAddress != null ? etAddress.getText().toString().trim() : "";
            String hours = etHours != null ? etHours.getText().toString().trim() : "";
            if (hours.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn giờ mở cửa & bán kính giao nhận", Toast.LENGTH_SHORT).show();
                showHoursAndRadiusSheet();
                return;
            }
            String capacity = etCapacity != null ? etCapacity.getText().toString().trim() : "";

            long savedId = AppDatabaseHelper.getInstance(this)
                    .submitPartnerApplicationForUser(userId, "SHOP", shopName, ownerPhone, address);

            int targetId = savedId > 0 ? (int) savedId : userId;
            String keyPrefix = "u_" + targetId + "_";
            getSharedPreferences(PREFS_SHOP_ONBOARDING, MODE_PRIVATE).edit()
                    .putString(keyPrefix + "shop_name", shopName)
                    .putString(keyPrefix + "owner_phone", ownerRaw)
                    .putString(keyPrefix + "address", address)
                    .putBoolean(keyPrefix + "pinned", hasPinnedCoords)
                    .putFloat(keyPrefix + "lat", (float) pinnedLat)
                    .putFloat(keyPrefix + "lon", (float) pinnedLon)
                    .putInt(keyPrefix + "open_hour", openHour)
                    .putInt(keyPrefix + "open_min", openMinute)
                    .putInt(keyPrefix + "close_hour", closeHour)
                    .putInt(keyPrefix + "close_min", closeMinute)
                    .putInt(keyPrefix + "radius_km", deliveryRadiusKm)
                    .putString(keyPrefix + "hours", hours)
                    .putString(keyPrefix + "capacity", capacity)
                    .putString(keyPrefix + "doc_path", businessDocPath)
                    .putString(keyPrefix + "photo_path", storePhotoPath)
                    .putBoolean(keyPrefix + "doc_img", businessDocAttached)
                    .putBoolean(keyPrefix + "photo_img", storePhotoAttached)
                    .putBoolean(keyPrefix + "submitted", true)
                    .apply();

            Toast.makeText(this, "Đã gửi hồ sơ · chờ admin duyệt", Toast.LENGTH_SHORT).show();
            if ("SHOP".equals(SessionManager.getRole(this))) Flow.openScreen(this, "SHOP11");
            else Flow.openScreen(this, "ECO01");
            finish();
        });
    }
}
