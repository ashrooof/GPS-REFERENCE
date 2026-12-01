package com.ashgps.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQUEST_LOCATION = 41;
    private WebView webView;
    private boolean receiverRegistered;
    private boolean connected;
    private boolean pendingStart;
    private double latitude;
    private double longitude;
    private boolean coordinatesSet;

    private final BroadcastReceiver serviceReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String action = intent.getAction();
            if (MockLocationService.ACTION_CONNECTED.equals(action)) {
                connected = true;
                pendingStart = false;
                updateWeb("CONNECTED", "Your mock location is active.");
            } else if (MockLocationService.ACTION_ERROR.equals(action)) {
                connected = false;
                pendingStart = false;
                String reason = intent.getStringExtra(MockLocationService.EXTRA_STATUS_MESSAGE);
                updateWeb("NOT CONNECTED", reason == null ? "Could not start location service." : reason);
                showMockAppHelp();
            } else if (MockLocationService.ACTION_STOPPED.equals(action)) {
                connected = false;
                pendingStart = false;
                updateWeb("STOPPED", "Your mock location is inactive.");
            }
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10, 47, 168));
        getWindow().setNavigationBarColor(Color.rgb(10, 47, 168));
        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(246, 249, 255));
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, android.webkit.WebResourceRequest request) {
                return openExternalLink(request.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return openExternalLink(url);
            }
        });
        webView.addJavascriptInterface(new Bridge(), "ASHGPS");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/ashgps.html");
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

    private final class Bridge {
        @JavascriptInterface public void toggleLocation(boolean enable) {
            runOnUiThread(() -> {
                if (enable) startMock();
                else stopMock();
            });
        }

        @JavascriptInterface public void applyCoordinates(String value) {
            runOnUiThread(() -> {
                String[] parts = value == null ? new String[0] : value.trim().split("[,;\\s]+");
                if (parts.length != 2) { toast("Enter latitude, longitude"); return; }
                try {
                    double lat = Double.parseDouble(parts[0]);
                    double lon = Double.parseDouble(parts[1]);
                    if (!Double.isFinite(lat) || !Double.isFinite(lon) || lat < -90 || lat > 90 || lon < -180 || lon > 180) {
                        toast("Invalid coordinates"); return;
                    }
                    latitude = lat;
                    longitude = lon;
                    coordinatesSet = true;
                    if (connected) startMock();
                    else updateWeb("STOPPED", "Coordinates saved. Start location when ready.");
                } catch (NumberFormatException e) {
                    toast("Invalid coordinates");
                }
            });
        }

        @JavascriptInterface public void openExternalLink(String url) {
            runOnUiThread(() -> MainActivity.this.openExternalLink(url));
        }

        @JavascriptInterface public void copyCoordinates(String value) {
            runOnUiThread(() -> {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("ASH GPS coordinates", value));
                toast("Coordinates copied");
            });
        }
    }

    private void startMock() {
        if (!coordinatesSet) {
            toast("Enter coordinates first");
            updateWeb("COORDINATES REQUIRED", "Enter latitude and longitude before starting.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            pendingStart = true;
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
            updateWeb("CONNECTING…", "Precise location permission is required.");
            return;
        }
        pendingStart = true;
        connected = false;
        updateWeb("CONNECTING…", "Waiting for Android location provider.");
        Intent intent = new Intent(this, MockLocationService.class);
        intent.putExtra(MockLocationService.EXTRA_LATITUDE, latitude);
        intent.putExtra(MockLocationService.EXTRA_LONGITUDE, longitude);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
            else startService(intent);
        } catch (RuntimeException error) {
            pendingStart = false;
            updateWeb("CONNECTION FAILED", "Android could not start the location service.");
        }
    }

    private void stopMock() {
        stopService(new Intent(this, MockLocationService.class));
        pendingStart = false;
        connected = false;
        updateWeb("STOPPED", "Your mock location is inactive.");
    }

    private void updateWeb(String status, String detail) {
        if (webView == null) return;
        String safeStatus = status.replace("\\", "\\\\").replace("'", "\\'");
        String safeDetail = detail.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ");
        String coordinateArgs = coordinatesSet ? String.format(Locale.US, "%.8f,%.8f", latitude, longitude) : "null,null";
        String script = "if(window.onNativeStatus)window.onNativeStatus('" + safeStatus + "','" + safeDetail + "'," + coordinateArgs + ");";
        webView.post(() -> webView.evaluateJavascript(script, null));
    }

    private void showMockAppHelp() {
        new AlertDialog.Builder(this)
            .setTitle("Mock location is not enabled")
            .setMessage("Open Developer options and choose ASH GPS under “Select mock location app”, then try again.")
            .setPositiveButton("Developer options", (dialog, which) -> {
                try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
                catch (Exception ignored) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            })
            .setNegativeButton("Later", null).show();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_LOCATION) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED && pendingStart) startMock();
            else {
                pendingStart = false;
                updateWeb("PERMISSION REQUIRED", "Allow precise location to continue.");
            }
        }
    }

    private boolean openExternalLink(String url) {
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) return false;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
            startActivity(intent);
            return true;
        } catch (Exception error) {
            toast("No app available to open this link");
            return true;
        }
    }

    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
