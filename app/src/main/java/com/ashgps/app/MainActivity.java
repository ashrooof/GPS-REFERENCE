package com.ashgps.app;

import android.Manifest;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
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
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;
import java.util.Locale;

public class MainActivity extends FragmentActivity {
    private static final int REQUEST_LOCATION = 41;
    private static final int BLUE = Color.rgb(37, 99, 235);
    private static final int TEXT = Color.rgb(25, 35, 52);
    private static final int MUTED = Color.rgb(112, 124, 143);
    private static final int GREEN = Color.rgb(22, 163, 74);
    private static final int RED = Color.rgb(220, 53, 69);

    private EditText coordinatesField;
    private TextView connectionView;
    private TextView detailView;
    private Button actionButton;
    private boolean starting;
    private boolean connected;
    private boolean receiverRegistered;
    private double latitude = 28.124537;
    private double longitude = 30.845554;

    private final BroadcastReceiver serviceReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String action = intent.getAction();
            if (MockLocationService.ACTION_CONNECTED.equals(action)) {
                starting = false;
                connected = true;
                showState("CONNECTED", "Your mock location is active.", GREEN);
                actionButton.setText("STOP LOCATION");
            } else if (MockLocationService.ACTION_ERROR.equals(action)) {
                starting = false;
                connected = false;
                String reason = intent.getStringExtra(MockLocationService.EXTRA_STATUS_MESSAGE);
                showState("NOT CONNECTED", reason == null ? "Could not start location service." : reason, RED);
                actionButton.setText("APPLY LOCATION");
                showMockAppHelp();
            } else if (MockLocationService.ACTION_STOPPED.equals(action)) {
                starting = false;
                connected = false;
                showState("NOT CONNECTED", "Location service stopped.", MUTED);
                actionButton.setText("APPLY LOCATION");
            }
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        buildScreen();
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter();
        filter.addAction(MockLocationService.ACTION_CONNECTED);
        filter.addAction(MockLocationService.ACTION_ERROR);
        filter.addAction(MockLocationService.ACTION_STOPPED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(serviceReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(serviceReceiver, filter);
        receiverRegistered = true;
    }

    @Override protected void onStop() {
        if (receiverRegistered) {
            unregisterReceiver(serviceReceiver);
            receiverRegistered = false;
        }
        super.onStop();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(22), dp(34), dp(22), dp(24));
        root.setBackgroundColor(Color.rgb(247, 249, 252));

        TextView brand = new TextView(this);
        brand.setText("ASH GPS");
        brand.setTextColor(TEXT);
        brand.setTextSize(27);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setGravity(Gravity.CENTER);
        root.addView(brand, new LinearLayout.LayoutParams(-1, dp(42)));

        TextView subtitle = new TextView(this);
        subtitle.setText("LOCATION CONTROLLER");
        subtitle.setTextColor(MUTED);
        subtitle.setTextSize(11);
        subtitle.setLetterSpacing(0.13f);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(3);
        root.addView(subtitle, subtitleParams);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(20), dp(18), dp(19));
        panel.setBackground(card());
        LinearLayout.LayoutParams panelParams = new LinearLayout.LayoutParams(-1, -2);
        panelParams.topMargin = dp(34);
        root.addView(panel, panelParams);

        TextView statusLabel = new TextView(this);
        statusLabel.setText("CONNECTION STATUS");
        statusLabel.setTextColor(MUTED);
        statusLabel.setTextSize(11);
        statusLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        panel.addView(statusLabel);

        connectionView = new TextView(this);
        connectionView.setTextSize(16);
        connectionView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        connectionView.setPadding(dp(13), dp(12), dp(13), dp(12));
        connectionView.setBackground(round(Color.rgb(242, 245, 249), 10));
        LinearLayout.LayoutParams connectionParams = new LinearLayout.LayoutParams(-1, -2);
        connectionParams.topMargin = dp(10);
        panel.addView(connectionView, connectionParams);

        detailView = new TextView(this);
        detailView.setTextSize(12);
        detailView.setTextColor(MUTED);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(8);
        panel.addView(detailView, detailParams);
        showState("NOT CONNECTED", "Enter coordinates to start.", MUTED);

        View separator = new View(this);
        separator.setBackgroundColor(Color.rgb(235, 239, 245));
        LinearLayout.LayoutParams separatorParams = new LinearLayout.LayoutParams(-1, dp(1));
        separatorParams.topMargin = dp(20);
        separatorParams.bottomMargin = dp(18);
        panel.addView(separator, separatorParams);

        TextView coordinateLabel = new TextView(this);
        coordinateLabel.setText("COORDINATES");
        coordinateLabel.setTextColor(TEXT);
        coordinateLabel.setTextSize(12);
        coordinateLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        panel.addView(coordinateLabel);

        coordinatesField = new EditText(this);
        coordinatesField.setSingleLine(true);
        coordinatesField.setText(String.format(Locale.US, "%.6f, %.6f", latitude, longitude));
        coordinatesField.setHint("Latitude, longitude");
        coordinatesField.setTextColor(TEXT);
        coordinatesField.setHintTextColor(Color.rgb(155, 165, 180));
        coordinatesField.setTextSize(16);
        coordinatesField.setSelectAllOnFocus(true);
        coordinatesField.setInputType(2 | 8192 | 4096);
        coordinatesField.setPadding(dp(13), dp(11), dp(13), dp(11));
        coordinatesField.setBackground(round(Color.rgb(246, 248, 251), 10));
        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(-1, dp(54));
        fieldParams.topMargin = dp(10);
        panel.addView(coordinatesField, fieldParams);

        actionButton = new Button(this);
        actionButton.setText("APPLY LOCATION");
        actionButton.setTextColor(Color.WHITE);
        actionButton.setTextSize(14);
        actionButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        actionButton.setAllCaps(false);
        actionButton.setBackground(round(BLUE, 10));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(52));
        buttonParams.topMargin = dp(15);
        panel.addView(actionButton, buttonParams);
        actionButton.setOnClickListener(v -> {
            if (connected || starting) stopMock();
            else applyLocation();
        });

        TextView footer = new TextView(this);
        footer.setText("ASH GPS  •  SIMPLE LOCATION CONTROL");
        footer.setTextColor(Color.rgb(158, 168, 182));
        footer.setTextSize(10);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, -2);
        footerParams.topMargin = dp(22);
        root.addView(footer, footerParams);

        setContentView(root);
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

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
            return;
        }
        startMock();
    }

    private void startMock() {
        starting = true;
        connected = false;
        showState("CONNECTING…", "Waiting for Android location provider.", BLUE);
        actionButton.setText("CANCEL");
        Intent intent = new Intent(this, MockLocationService.class);
        intent.putExtra(MockLocationService.EXTRA_LATITUDE, latitude);
        intent.putExtra(MockLocationService.EXTRA_LONGITUDE, longitude);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
            else startService(intent);
        } catch (RuntimeException error) {
            starting = false;
            connected = false;
            actionButton.setText("APPLY LOCATION");
            showState("CONNECTION FAILED", "Android could not start the location service.", RED);
        }
    }

    private void stopMock() {
        stopService(new Intent(this, MockLocationService.class));
        starting = false;
        connected = false;
        actionButton.setText("APPLY LOCATION");
        showState("NOT CONNECTED", "Location service stopped.", MUTED);
    }

    private void showState(String title, String detail, int color) {
        connectionView.setText("●  " + title);
        connectionView.setTextColor(color);
        detailView.setText(detail);
    }

    private void showInvalidCoordinates() {
        Toast.makeText(this, "Enter valid coordinates: latitude, longitude", Toast.LENGTH_LONG).show();
    }

    private void showMockAppHelp() {
        new AlertDialog.Builder(this)
                .setTitle("Mock location is not enabled")
                .setMessage("Open Developer options and choose ASH GPS under “Select mock location app”, then try again.")
                .setPositiveButton("Developer options", (dialog, which) -> {
                    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
                    catch (Exception ignored) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                })
                .setNegativeButton("Later", null)
                .show();
    }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_LOCATION && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED) {
            startMock();
        } else if (requestCode == REQUEST_LOCATION) {
            showState("PERMISSION REQUIRED", "Allow precise location to continue.", RED);
            Toast.makeText(this, "Precise location permission is required.", Toast.LENGTH_LONG).show();
        }
    }

    private GradientDrawable card() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.WHITE);
        drawable.setCornerRadius(dp(18));
        drawable.setStroke(dp(1), Color.rgb(232, 237, 244));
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
