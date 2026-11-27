package com.example.myapplication.core.map;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.util.GeoPoint;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Client for Open Source Routing Machine (OSRM) API (https://project-osrm.org/).
 * Calculates real-time road routes, distance (meters), and duration (seconds)
 * using OpenStreetMap road network data with zero API key required.
 */
public class OsrmRoutingService {

    private static final String OSRM_BASE_URL = "https://router.project-osrm.org/route/v1/driving/";
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static class RouteResult {
        public final double distanceMeters;
        public final double durationSeconds;
        public final List<GeoPoint> points;

        public RouteResult(double distanceMeters, double durationSeconds, List<GeoPoint> points) {
            this.distanceMeters = distanceMeters;
            this.durationSeconds = durationSeconds;
            this.points = points;
        }

        public String getFormattedDistance() {
            if (distanceMeters < 1000) {
                return Math.round(distanceMeters) + " m";
            }
            return String.format(Locale.US, "%.1f km", distanceMeters / 1000.0);
        }

        public String getFormattedDuration() {
            int minutes = (int) Math.ceil(durationSeconds / 60.0);
            if (minutes <= 1) {
                return "1 phút";
            }
            return minutes + " phút";
        }
    }

    public interface RouteCallback {
        void onSuccess(RouteResult result);
        void onFailure(Throwable error);
    }

    /**
     * Calculates real street route from start to end using Project OSRM.
     */
    public static void fetchRoute(GeoPoint start, GeoPoint end, RouteCallback callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                // OSRM format: /route/v1/driving/{lon1},{lat1};{lon2},{lat2}?overview=full&geometries=geojson
                String urlString = String.format(Locale.US,
                        "%s%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
                        OSRM_BASE_URL,
                        start.getLongitude(), start.getLatitude(),
                        end.getLongitude(), end.getLatitude());

                URL url = new URL(urlString);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "LavoMini-OSRM-Client/1.0");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) {
                        response.append(line);
                    }
                    in.close();

                    JSONObject json = new JSONObject(response.toString());
                    String code = json.optString("code", "");
                    if ("Ok".equalsIgnoreCase(code)) {
                        JSONArray routes = json.getJSONArray("routes");
                        if (routes.length() > 0) {
                            JSONObject firstRoute = routes.getJSONObject(0);
                            double distance = firstRoute.optDouble("distance", 0.0);
                            double duration = firstRoute.optDouble("duration", 0.0);

                            JSONObject geometry = firstRoute.getJSONObject("geometry");
                            JSONArray coordinates = geometry.getJSONArray("coordinates");
                            List<GeoPoint> points = new ArrayList<>();
                            for (int i = 0; i < coordinates.length(); i++) {
                                JSONArray coord = coordinates.getJSONArray(i);
                                double lon = coord.getDouble(0);
                                double lat = coord.getDouble(1);
                                points.add(new GeoPoint(lat, lon));
                            }

                            RouteResult result = new RouteResult(distance, duration, points);
                            mainHandler.post(() -> callback.onSuccess(result));
                            return;
                        }
                    }
                }

                throw new RuntimeException("OSRM server returned code: " + responseCode);
            } catch (Exception e) {
                mainHandler.post(() -> callback.onFailure(e));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }
}
