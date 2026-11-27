package com.example.myapplication.core.map;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;

import androidx.core.content.ContextCompat;

import com.example.myapplication.R;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Xanh SM Real Map integration helper using OpenStreetMap (OSMDroid).
 * Provides authentic live tiles, GPS location, vehicle markers, and route tracking.
 */
public class XanhMapManager {

    // Default center: 12 Nguyễn Gia Trí, Phường 25, Bình Thạnh, TP. Hồ Chí Minh
    public static final GeoPoint DEFAULT_CUSTOMER_LOCATION = new GeoPoint(10.8031, 106.7147);
    public static final GeoPoint DEFAULT_SHOP_LOCATION = new GeoPoint(10.7995, 106.7118);

    /**
     * Carto Voyager: Modern, sleek ride-hailing map tiles (Fastly CDN, zero API key required).
     * Soft background palette allows Xanh SM cyan routes and electric vehicle pins to pop vividly.
     * Optimal for visibility, readability, and modern UX.
     */
    public static final OnlineTileSourceBase CARTO_VOYAGER = new XYTileSource(
            "CartoVoyager",
            0, 20, 256, ".png",
            new String[]{
                    "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
                    "https://b.basemaps.cartocdn.com/rastertiles/voyager/",
                    "https://c.basemaps.cartocdn.com/rastertiles/voyager/",
                    "https://d.basemaps.cartocdn.com/rastertiles/voyager/"
            },
            "© CARTO, © OpenStreetMap contributors"
    );

    /**
     * OpenStreetMap France: Detailed colorful topographic & urban tiles with localized labels.
     */
    public static final OnlineTileSourceBase OSM_FR = new XYTileSource(
            "OSM_FR",
            0, 20, 256, ".png",
            new String[]{
                    "https://a.tile.openstreetmap.fr/osmfr/",
                    "https://b.tile.openstreetmap.fr/osmfr/",
                    "https://c.tile.openstreetmap.fr/osmfr/"
            },
            "© OpenStreetMap France, © OpenStreetMap contributors"
    );

    /**
     * Esri World Imagery: Real high-resolution satellite imagery from orbit (Free, no API key).
     */
    public static final OnlineTileSourceBase ESRI_SATELLITE = new OnlineTileSourceBase(
            "EsriSatellite",
            0, 19, 256, "",
            new String[]{"https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"},
            "© Esri, Maxar, Earthstar Geographics"
    ) {
        @Override
        public String getTileURLString(long pMapTileIndex) {
            return getBaseUrl() + org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex) + "/"
                    + org.osmdroid.util.MapTileIndex.getY(pMapTileIndex) + "/"
                    + org.osmdroid.util.MapTileIndex.getX(pMapTileIndex);
        }
    };

    /**
     * Carto Dark: Sleek night mode map with high-contrast glowing elements.
     */
    public static final OnlineTileSourceBase CARTO_DARK = new XYTileSource(
            "CartoDark",
            0, 20, 256, ".png",
            new String[]{
                    "https://a.basemaps.cartocdn.com/rastertiles/dark_all/",
                    "https://b.basemaps.cartocdn.com/rastertiles/dark_all/",
                    "https://c.basemaps.cartocdn.com/rastertiles/dark_all/",
                    "https://d.basemaps.cartocdn.com/rastertiles/dark_all/"
            },
            "© CARTO, © OpenStreetMap contributors"
    );

    public static void initialize(Context context) {
        Configuration.getInstance().load(context, context.getSharedPreferences("osm_prefs", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(context.getPackageName() + "/1.0 (Android; XanhSM-Delivery)");

        File basePath = new File(context.getCacheDir(), "osmdroid");
        File tilePath = new File(basePath, "tiles");
        if (!tilePath.exists()) {
            tilePath.mkdirs();
        }

        // Clean up legacy blocked 'Mapnik' tiles so 403 caution images never display
        File legacyMapnik = new File(tilePath, "Mapnik");
        if (legacyMapnik.exists()) {
            deleteRecursive(legacyMapnik);
        }

        Configuration.getInstance().setOsmdroidBasePath(basePath);
        Configuration.getInstance().setOsmdroidTileCache(tilePath);
    }

    private static void deleteRecursive(File fileOrDir) {
        if (fileOrDir != null && fileOrDir.isDirectory()) {
            File[] files = fileOrDir.listFiles();
            if (files != null) {
                for (File child : files) {
                    deleteRecursive(child);
                }
            }
        }
        if (fileOrDir != null) {
            fileOrDir.delete();
        }
    }

    public static void setupMapView(MapView mapView, GeoPoint center, double zoomLevel) {
        // Carto's keyless raster basemap was retired (tiles now return "API KEY
        // REQUIRED"); OSM France serves colourful, labelled tiles with no key.
        mapView.setTileSource(OSM_FR);
        mapView.setMultiTouchControls(true);
        mapView.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        mapView.getController().setZoom(zoomLevel);
        mapView.getController().setCenter(center);
    }

    /**
     * Creates a circular badge marker styled like Xanh SM (Cyan circle with white vehicle icon).
     */
    public static Drawable createXanhVehicleIcon(Context context, int iconResId, int bgColor, int sizePx) {
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadowPaint.setColor(Color.parseColor("#33000000"));
        canvas.drawCircle(sizePx / 2f, sizePx / 2f + 4, sizePx / 2f - 4, shadowPaint);

        if (iconResId == R.drawable.ic_support_shipper) {
            Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setColor(Color.WHITE);
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 6, bgPaint);

            Drawable icon = ContextCompat.getDrawable(context, iconResId);
            if (icon != null) {
                canvas.save();
                android.graphics.Path clip = new android.graphics.Path();
                clip.addCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 6, android.graphics.Path.Direction.CW);
                canvas.clipPath(clip);
                int pad = Math.max(4, sizePx / 10);
                icon.setBounds(pad, pad, sizePx - pad, sizePx - pad);
                icon.draw(canvas);
                canvas.restore();
            }

            Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            borderPaint.setColor(bgColor);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(4f);
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 6, borderPaint);

            return new BitmapDrawable(context.getResources(), bitmap);
        }

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(bgColor);
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 6, bgPaint);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(4f);
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 6, borderPaint);

        Drawable icon = ContextCompat.getDrawable(context, iconResId);
        if (icon != null) {
            int padding = sizePx / 4;
            icon.setBounds(padding, padding, sizePx - padding, sizePx - padding);
            icon.setTint(Color.WHITE);
            icon.draw(canvas);
        }

        return new BitmapDrawable(context.getResources(), bitmap);
    }

    /**
     * Creates a pin marker for pickup or delivery locations.
     */
    public static Drawable createPinIcon(Context context, String label, int pinColor, int sizePx) {
        int width = sizePx;
        int height = (int) (sizePx * 1.25f);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(pinColor);

        // Draw pin head
        float radius = width / 2.2f;
        canvas.drawCircle(width / 2f, radius + 4, radius, paint);

        // Draw pin needle / pointer
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(width / 2f - radius * 0.6f, radius + 4);
        path.lineTo(width / 2f + radius * 0.6f, radius + 4);
        path.lineTo(width / 2f, height - 4);
        path.close();
        canvas.drawPath(path, paint);

        // White inner circle
        Paint innerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        innerPaint.setColor(Color.WHITE);
        canvas.drawCircle(width / 2f, radius + 4, radius * 0.45f, innerPaint);

        return new BitmapDrawable(context.getResources(), bitmap);
    }

    /**
     * Draws a cyan route polyline between coordinates matching Xanh SM's signature style.
     */
    public static Polyline drawRoute(MapView mapView, List<GeoPoint> points, int color, float width) {
        Polyline polyline = new Polyline(mapView);
        polyline.setPoints(points);
        polyline.getOutlinePaint().setColor(color);
        polyline.getOutlinePaint().setStrokeWidth(width);
        polyline.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);
        polyline.getOutlinePaint().setStrokeJoin(Paint.Join.ROUND);
        mapView.getOverlayManager().add(polyline);
        mapView.invalidate();
        return polyline;
    }

    /**
     * Fetches real street route from Project OSRM (https://project-osrm.org/)
     * with offline fallback.
     */
    public static void getOsrmRoute(GeoPoint start, GeoPoint end, OsrmRoutingService.RouteCallback callback) {
        OsrmRoutingService.fetchRoute(start, end, new OsrmRoutingService.RouteCallback() {
            @Override
            public void onSuccess(OsrmRoutingService.RouteResult result) {
                if (callback != null) {
                    callback.onSuccess(result);
                }
            }

            @Override
            public void onFailure(Throwable error) {
                // If offline or timeout, use fallback road geometry
                List<GeoPoint> fallbackPoints = getSampleDeliveryRoute();
                OsrmRoutingService.RouteResult fallback = new OsrmRoutingService.RouteResult(1675.0, 164.0, fallbackPoints);
                if (callback != null) {
                    callback.onSuccess(fallback);
                }
            }
        });
    }

    /**
     * Generates a sample route between the laundry shop and the customer's delivery address.
     */
    public static List<GeoPoint> getSampleDeliveryRoute() {
        List<GeoPoint> route = new ArrayList<>();
        route.add(new GeoPoint(10.7995, 106.7118)); // Shop Giặt Sạch 24h
        route.add(new GeoPoint(10.8003, 106.7125)); // Đường Điện Biên Phủ rẽ D2
        route.add(new GeoPoint(10.8012, 106.7132)); // Đầu đường Nguyễn Gia Trí
        route.add(new GeoPoint(10.8020, 106.7138)); // Nguyễn Gia Trí giao D5
        route.add(new GeoPoint(10.8026, 106.7143)); // Nguyễn Gia Trí giao D1
        route.add(new GeoPoint(10.8031, 106.7147)); // 12 Nguyễn Gia Trí (Khách hàng)
        return route;
    }

    /**
     * Generates simulated nearby Xanh SM electric vehicles.
     */
    public static List<GeoPoint> getNearbyElectricVehicles() {
        List<GeoPoint> vehicles = new ArrayList<>();
        vehicles.add(new GeoPoint(10.8020, 106.7135)); // Xe 1 (D2)
        vehicles.add(new GeoPoint(10.8039, 106.7158)); // Xe 2 (Ung Văn Khiêm)
        vehicles.add(new GeoPoint(10.8015, 106.7155)); // Xe 3 (D5)
        vehicles.add(new GeoPoint(10.8040, 106.7135)); // Xe 4 (Đường 26)
        vehicles.add(new GeoPoint(10.8008, 106.7115)); // Xe 5 (Điện Biên Phủ)
        return vehicles;
    }

    /**
     * Smoothly animates a vehicle marker between two points.
     */
    public static ValueAnimator animateMarker(MapView mapView, Marker marker, GeoPoint start, GeoPoint end,
                                              long duration, Runnable onComplete) {
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(duration);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            double lat = start.getLatitude() + (end.getLatitude() - start.getLatitude()) * fraction;
            double lon = start.getLongitude() + (end.getLongitude() - start.getLongitude()) * fraction;
            marker.setPosition(new GeoPoint(lat, lon));
            if (mapView != null) {
                mapView.invalidate();
            }
        });
        if (onComplete != null) {
            animator.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    onComplete.run();
                }
            });
        }
        animator.start();
        return animator;
    }
}
