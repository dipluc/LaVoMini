package com.example.myapplication.feature.customer;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.map.OsrmRoutingService;
import com.example.myapplication.core.map.XanhMapManager;
import com.example.myapplication.core.navigation.Flow;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.List;

/**
 * KH22 · Đang giao trả - Mô hình Live Tracking Xanh SM với OSRM Routing Engine (https://project-osrm.org/).
 * Tính toán lộ trình đường đi thực tế trên mạng lưới OpenStreetMap không cần API Key.
 */
public class Kh22Activity extends AppCompatActivity {

    private MapView mapView;
    private Marker shipperMarker;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int currentRouteIndex = 0;
    private List<GeoPoint> routePoints;
    private ValueAnimator currentAnimator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        XanhMapManager.initialize(this);
        setContentView(R.layout.activity_customer_order_delivery_tracking);

        setupMap();
        setupActions();
    }

    private void setupMap() {
        mapView = findViewById(R.id.mapView);
        if (mapView == null) return;

        GeoPoint centerPoint = new GeoPoint(10.8013, 106.7132);
        XanhMapManager.setupMapView(mapView, centerPoint, 16.5);

        // 1. Add Shop pickup marker
        Marker shopMarker = new Marker(mapView);
        shopMarker.setPosition(XanhMapManager.DEFAULT_SHOP_LOCATION);
        shopMarker.setTitle("Tiệm Giặt Sạch 24h · Điểm lấy đồ");
        shopMarker.setIcon(XanhMapManager.createPinIcon(this, "Shop", Color.parseColor("#075058"), 48));
        shopMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlayManager().add(shopMarker);

        // 2. Add Customer dropoff marker
        Marker customerMarker = new Marker(mapView);
        customerMarker.setPosition(XanhMapManager.DEFAULT_CUSTOMER_LOCATION);
        customerMarker.setTitle("12 Nguyễn Gia Trí · Điểm nhận đồ");
        customerMarker.setIcon(XanhMapManager.createPinIcon(this, "Khách", Color.parseColor("#E53935"), 48));
        customerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlayManager().add(customerMarker);

        // 3. Add Xanh SM Shipper bike marker
        shipperMarker = new Marker(mapView);
        shipperMarker.setPosition(XanhMapManager.DEFAULT_SHOP_LOCATION);
        shipperMarker.setTitle("Trần Quốc Huy · Xe máy điện Xanh SM (59-G1 123.45)");
        shipperMarker.setIcon(XanhMapManager.createXanhVehicleIcon(this, R.drawable.ic_support_shipper,
                Color.parseColor("#00D2B4"), 72));
        shipperMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        mapView.getOverlayManager().add(shipperMarker);

        mapView.invalidate();

        // 4. Query Project OSRM (https://project-osrm.org/) for real turn-by-turn road geometry
        XanhMapManager.getOsrmRoute(XanhMapManager.DEFAULT_SHOP_LOCATION, XanhMapManager.DEFAULT_CUSTOMER_LOCATION,
                new OsrmRoutingService.RouteCallback() {
                    @Override
                    public void onSuccess(OsrmRoutingService.RouteResult result) {
                        if (isFinishing() || isDestroyed()) return;
                        routePoints = result.points;
                        XanhMapManager.drawRoute(mapView, routePoints, Color.parseColor("#00D2B4"), 14f);

                        TextView driverInfo = findViewById(R.id.tranQuocHuy59G1123452);
                        if (driverInfo != null) {
                            driverInfo.setText("Trần Quốc Huy · 59-G1 123.45 (" + result.getFormattedDuration() + " · " + result.getFormattedDistance() + ")");
                        }

                        TextView subTitle = findViewById(R.id.doSachDangDuocGiaoVe2);
                        if (subTitle != null) {
                            subTitle.setText("Đang giao về 12 Nguyễn Gia Trí · " + result.getFormattedDuration());
                        }

                        startDeliverySimulation();
                    }

                    @Override
                    public void onFailure(Throwable error) {
                        if (isFinishing() || isDestroyed()) return;
                        routePoints = XanhMapManager.getSampleDeliveryRoute();
                        XanhMapManager.drawRoute(mapView, routePoints, Color.parseColor("#00D2B4"), 14f);
                        startDeliverySimulation();
                    }
                });
    }

    private void startDeliverySimulation() {
        if (isFinishing() || isDestroyed()) return;
        if (routePoints == null || routePoints.size() < 2) return;

        if (currentRouteIndex >= routePoints.size() - 1) {
            // Reached destination, pause 3s and restart trip loop
            handler.postDelayed(() -> {
                currentRouteIndex = 0;
                if (shipperMarker != null) {
                    shipperMarker.setPosition(routePoints.get(0));
                    mapView.invalidate();
                }
                startDeliverySimulation();
            }, 3000);
            return;
        }

        GeoPoint start = routePoints.get(currentRouteIndex);
        GeoPoint end = routePoints.get(currentRouteIndex + 1);

        // Calculate smooth duration based on number of road segments
        int stepDuration = Math.max(350, 18000 / Math.max(1, routePoints.size()));

        currentAnimator = XanhMapManager.animateMarker(mapView, shipperMarker, start, end, stepDuration, () -> {
            currentRouteIndex++;
            startDeliverySimulation();
        });
    }

    private void setupActions() {
        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> finish());
        }

        View btnRecenter = findViewById(R.id.btnRecenter);
        if (btnRecenter != null) {
            btnRecenter.setOnClickListener(v -> {
                if (mapView != null && shipperMarker != null) {
                    mapView.getController().animateTo(shipperMarker.getPosition());
                }
            });
        }

        View goiShipper = findViewById(R.id.goiShipper);
        if (goiShipper != null) {
            goiShipper.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_DIAL);
                    intent.setData(Uri.parse("tel:0908123456"));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Gọi tài xế Trần Quốc Huy: 0908.123.456", Toast.LENGTH_SHORT).show();
                }
            });
        }

        View nhanTin = findViewById(R.id.nhanTin);
        if (nhanTin != null) {
            nhanTin.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setData(Uri.parse("sms:0908123456"));
                    intent.putExtra("sms_body", "Chào bạn, đơn giặt Lavo Mini của tôi đã tới đâu rồi?");
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Nhắn tin cho tài xế Trần Quốc Huy", Toast.LENGTH_SHORT).show();
                }
            });
        }

        View xemInfo = findViewById(R.id.xemThongTinGiaoNhan);
        if (xemInfo != null) {
            xemInfo.setOnClickListener(v -> Flow.openScreen(this, "KH05"));
        }

        View reportBtn = findViewById(R.id.baoSuCoGiaoTra);
        if (reportBtn != null) {
            reportBtn.setOnClickListener(v -> Flow.openScreen(this, "KH10"));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
        if (currentAnimator != null) currentAnimator.cancel();
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mapView != null) mapView.onDetach();
    }
}
