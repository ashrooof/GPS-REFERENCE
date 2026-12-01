package com.ashgps.app;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import java.util.Locale;

public class MainActivity extends FragmentActivity {
    private static final int REQUEST_LOCATION = 41;
    private static final int BLUE = Color.rgb(35, 105, 225);
    private static final int DARK = Color.rgb(24, 29, 38);
    private static final LatLng DEFAULT_POINT = new LatLng(28.124537, 30.845554);

    private GoogleMap map;
    private Marker marker;
    private EditText coordinatesField;
    private TextView statusView;
    private Button applyButton;
    private double latitude = DEFAULT_POINT.latitude;
    private double longitude = DEFAULT_POINT.longitude;
    private boolean running;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        buildScreen();
    }

    private void buildScreen() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(238, 242, 246));

        int mapId = View.generateViewId();
        FrameLayout mapHost = new FrameLayout(this);
        mapHost.setId(mapId);
        root.addView(mapHost, new FrameLayout.LayoutParams(-1, -1));

        SupportMapFragment fragment = SupportMapFragment.newInstance();
        getSupportFragmentManager().beginTransaction().replace(mapId, fragment).commit();
        fragment.getMapAsync(this::onMapReady);

        TextView brand = new TextView(this);
        brand.setText("ASH GPS");
        brand.setTextColor(DARK);
        brand.setTextSize(21);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setPadding(dp(18), dp(12), dp(18), dp(12));
        brand.setBackground(card());
        FrameLayout.LayoutParams brandParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        brandParams.setMargins(dp(16), dp(16), dp(16), 0);
        root.addView(brand, brandParams);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(16), dp(16), dp(15));
        panel.setBackground(card());

        TextView label = new TextView(this);
        label.setText("Enter coordinates");
        label.setTextColor(DARK);
        label.setTextSize(14);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        panel.addView(label);

        coordinatesField = new EditText(this);
        coordinatesField.setSingleLine(true);
        coordinatesField.setText(String.format(Locale.US, "%.6f, %.6f", latitude, longitude));
        coordinatesField.setHint("Latitude, longitude");
        coordinatesField.setTextColor(DARK);
        coordinatesField.setHintTextColor(Color.rgb(145, 151, 160));
        coordinatesField.setTextSize(16);
        coordinatesField.setSelectAllOnFocus(true);
        coordinatesField.setInputType(2 | 8192 | 4096);
        coordinatesField.setPadding(dp(12), dp(11), dp(12), dp(11));
        coordinatesField.setBackground(round(Color.rgb(246, 248, 251), 10));
        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(-1, dp(52));
        fieldParams.topMargin = dp(9);
        panel.addView(coordinatesField, fieldParams);

        applyButton = new Button(this);
        applyButton.setText("APPLY LOCATION");
        applyButton.setTextColor(Color.WHITE);
        applyButton.setTextSize(14);
        applyButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        applyButton.setAllCaps(false);
        applyButton.setBackground(round(BLUE, 10));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(50));
        buttonParams.topMargin = dp(11);
        panel.addView(applyButton, buttonParams);
        applyButton.setOnClickListener(v -> {
            if (running) stopMock();
            else applyLocation();
        });

        statusView = new TextView(this);
        statusView.setText("Ready");
        statusView.setTextColor(Color.rgb(105, 112, 123));
        statusView.setTextSize(12);
        statusView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(8);
        panel.addView(statusView, statusParams);

        TextView hint = new TextView(this);
        hint.setText("First use: choose ASH GPS in Developer options → Select mock location app.");
        hint.setTextColor(Color.rgb(125, 131, 140));
        hint.setTextSize(10);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(5);
        panel.addView(hint, hintParams);

        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        panelParams.setMargins(dp(12), 0, dp(12), dp(14));
        root.addView(panel, panelParams);
        setContentView(root);
    }

    private void onMapReady(GoogleMap googleMap) {
        map = googleMap;
        map.getUiSettings().setZoomControlsEnabled(false);
        map.getUiSettings().setCompassEnabled(true);
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(DEFAULT_POINT, 14f));
        marker = map.addMarker(new MarkerOptions().position(DEFAULT_POINT).title("Selected location"));
        map.setOnMapClickListener(point -> {
            latitude = point.latitude;
            longitude = point.longitude;
            coordinatesField.setText(String.format(Locale.US, "%.6f, %.6f", latitude, longitude));
            marker.setPosition(point);
            map.animateCamera(CameraUpdateFactory.newLatLng(point));
        });
    }

    private void applyLocation() {
        String[] parts = coordinatesField.getText().toString().trim().split("\\s*[,;]\\s*");
        if (parts.length != 2) {
            showInvalidCoordinates();
            return;
        }
        try {
            double lat = Double.parseDouble(parts[0]);
            double lon = Double.parseDouble(parts[1]);
            if (Double.isNaN(lat) || Double.isInfinite(lat) || Double.isNaN(lon) || Double.isInfinite(lon)
                    || lat < -90 || lat > 90 || lon < -180 || lon > 180) {
                showInvalidCoordinates();
                return;
            }
            latitude = lat;
            longitude = lon;
        } catch (NumberFormatException error) {
            showInvalidCoordinates();
            return;
        }

        LatLng point = new LatLng(latitude, longitude);
        if (map != null) {
            if (marker == null) marker = map.addMarker(new MarkerOptions().position(point).title("Selected location"));
            else marker.setPosition(point);
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(point, 16f));
        }

        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQUEST_LOCATION);
            return;
        }
        startMock();
    }

    private void startMock() {
        Intent intent = new Intent(this, MockLocationService.class);
        intent.putExtra(MockLocationService.EXTRA_LATITUDE, latitude);
        intent.putExtra(MockLocationService.EXTRA_LONGITUDE, longitude);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
            else startService(intent);
            running = true;
            applyButton.setText("STOP LOCATION");
            statusView.setText("Starting location service…");
            statusView.setTextColor(BLUE);
        } catch (SecurityException error) {
            running = false;
            applyButton.setText("APPLY LOCATION");
            showMockAppHelp();
        }
    }

    private void stopMock() {
        stopService(new Intent(this, MockLocationService.class));
        running = false;
        applyButton.setText("APPLY LOCATION");
        statusView.setText("Location stopped");
        statusView.setTextColor(Color.rgb(105, 112, 123));
    }

    private void showInvalidCoordinates() {
        Toast.makeText(this, "Enter valid coordinates: latitude, longitude", Toast.LENGTH_LONG).show();
    }

    private void showMockAppHelp() {
        new AlertDialog.Builder(this)
                .setTitle("One more step")
                .setMessage("Open Developer options and select ASH GPS under “Select mock location app”, then try again.")
                .setPositiveButton("Developer options", (dialog, which) -> {
                    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
                    catch (Exception ignored) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_LOCATION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            startMock();
        } else if (requestCode == REQUEST_LOCATION) {
            Toast.makeText(this, "Location permission is required.", Toast.LENGTH_LONG).show();
        }
    }

    private GradientDrawable card() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.WHITE);
        drawable.setCornerRadius(dp(16));
        drawable.setStroke(dp(1), Color.rgb(231, 235, 240));
        return drawable;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
