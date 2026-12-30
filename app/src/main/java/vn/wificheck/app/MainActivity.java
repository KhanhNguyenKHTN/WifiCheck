package vn.wificheck.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSpecifier;
import android.net.wifi.WifiNetworkSuggestion;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public final class MainActivity extends Activity {
    private static final int ACCESS = 10, SAVE = 11, TIMEOUT = 60000;
    private static final int INFO = 0, WAIT = 1, OK = 2, WARN = 3;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WifiManager wifi;
    private ConnectivityManager connectivity;
    private EditText ssid, password;
    private TextView wifiState, title, message;
    private ImageButton eye;
    private ImageView symbol;
    private RadioButton wpa2, wpa3;
    private Button connect, extra;
    private ScrollView scroll;
    private Attempt current;
    private boolean awaitingPermission, saving, ready;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        wifi = getApplicationContext().getSystemService(WifiManager.class);
        connectivity = getSystemService(ConnectivityManager.class);
        ssid = findViewById(R.id.ssid);
        password = findViewById(R.id.password);
        wifiState = findViewById(R.id.wifiState);
        title = findViewById(R.id.title);
        message = findViewById(R.id.message);
        symbol = findViewById(R.id.symbol);
        eye = findViewById(R.id.eye);
        wpa2 = findViewById(R.id.wpa2);
        wpa3 = findViewById(R.id.wpa3);
        connect = findViewById(R.id.connect);
        extra = findViewById(R.id.extra);
        scroll = findViewById(R.id.scroll);
        eye.setOnClickListener(v -> reveal(password.getTransformationMethod() != null));
        connect.setOnClickListener(v -> {
            if (current == null) startCheck();
            else {
                boolean wasConnected = current.connected;
                release();
                password.setText("");
                show(INFO, wasConnected ? "Đã kết thúc kiểm tra" : "Đã hủy",
                        wasConnected ? "Ứng dụng đã dừng kết nối thử." : "Mật khẩu chưa được xác nhận.");
            }
        });
        password.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            if (current == null) startCheck();
            return true;
        });
        TextWatcher watcher = new TextWatcher() {
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void afterTextChanged(Editable s) { resetResult(); }
        };
        ssid.addTextChangedListener(watcher);
        password.addTextChangedListener(watcher);
        ((RadioGroup)findViewById(R.id.security)).setOnCheckedChangeListener((g, id) -> resetResult());
        initial();
    }

    private void resetResult() {
        if (!ready && current == null && !saving && !awaitingPermission) initial();
    }

    private void initial() {
        show(INFO, "Kết nối thử", "Chọn Kết nối nếu Android hỏi. Nếu máy đã lưu mạng này, Android có thể dùng lại thông tin cũ.");
        ready = true;
    }

    private void reveal(boolean visible) {
        int pos = password.getSelectionEnd();
        password.setTransformationMethod(visible ? null : PasswordTransformationMethod.getInstance());
        password.setSelection(Math.max(0, pos));
        eye.setImageResource(visible ? R.drawable.eye_off : R.drawable.eye);
        eye.setContentDescription(visible ? "Ẩn mật khẩu" : "Hiện mật khẩu");
    }

    @Override protected void onResume() {
        super.onResume();
        updateWifi();
    }

    private boolean updateWifi() {
        boolean enabled = wifi != null && wifi.isWifiEnabled();
        wifiState.setText(enabled ? "●  Wi-Fi bật" : "●  Wi-Fi tắt");
        wifiState.setTextColor(enabled ? 0xff006058 : 0xff944313);
        wifiState.setBackgroundTintList(android.content.res.ColorStateList.valueOf(enabled ? 0xffd9f3ec : 0xffffebd6));
        return enabled;
    }

    private void show(int type, String heading, String body) {
        ready = false;
        extra.setVisibility(View.GONE);
        int ink = type == WARN ? 0xff954311 : type == OK ? 0xff006058 : 0xff235377;
        GradientDrawable panel = new GradientDrawable();
        panel.setColor(type == WARN ? 0xffffefdf : type == OK ? 0xffd9f3ec : 0xffe3eff9);
        panel.setCornerRadius(17 * getResources().getDisplayMetrics().density);
        findViewById(R.id.status).setBackground(panel);
        symbol.setImageResource(type == WARN ? R.drawable.warning : type == OK ? R.drawable.check : R.drawable.info);
        symbol.setColorFilter(ink);
        symbol.setVisibility(type == WAIT ? View.GONE : View.VISIBLE);
        findViewById(R.id.progress).setVisibility(type == WAIT ? View.VISIBLE : View.GONE);
        title.setTextColor(ink);
        title.setText(heading);
        message.setText(body);
        if (type != INFO) scroll.post(() -> scroll.smoothScrollTo(0, scroll.getChildAt(0).getHeight()));
    }

    private void option(String label, Runnable action) {
        extra.setText(label);
        extra.setOnClickListener(v -> action.run());
        extra.setVisibility(View.VISIBLE);
    }

    private void settings(String action) {
        Intent intent = new Intent(action);
        if (Settings.ACTION_APPLICATION_DETAILS_SETTINGS.equals(action))
            intent.setData(Uri.parse("package:" + getPackageName()));
        try { startActivity(intent); }
        catch (RuntimeException e) { Toast.makeText(this, "Hãy mở Cài đặt trên điện thoại.", Toast.LENGTH_LONG).show(); }
    }

    private void lockInputs(boolean locked) {
        for (View field : new View[]{ssid, password, eye, wpa2, wpa3}) field.setEnabled(!locked);
        connect.setText(locked ? "Hủy kiểm tra" : "Kết nối và kiểm tra");
    }

    private boolean hasAccess() {
        String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.NEARBY_WIFI_DEVICES
                : Manifest.permission.ACCESS_FINE_LOCATION;
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void needAccess() {
        show(WARN, "Thiếu quyền kết nối", Build.VERSION.SDK_INT >= 33
                ? "Cho phép ứng dụng tìm thiết bị ở gần để thử kết nối Wi-Fi."
                : "Android cần quyền vị trí chính xác để tìm Wi-Fi. Ứng dụng không thu thập vị trí.");
        option("Mở quyền ứng dụng", () -> settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS));
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code != ACCESS || !awaitingPermission) return;
        awaitingPermission = false;
        if (hasAccess()) startCheck();
        else needAccess();
    }

    private void startCheck() {
        if (current != null || awaitingPermission || saving) return;
        String name = ssid.getText().toString();
        String key = password.getText().toString();
        boolean sae = wpa3.isChecked();
        if (!Credentials.validName(name)) {
            ssid.requestFocus();
            ssid.setError("Nhập tên mạng từ 1 đến 32 byte UTF-8.");
            return;
        }
        if (!Credentials.validPassword(key, sae)) {
            password.requestFocus();
            password.setError("Dùng " + (sae ? "1" : "8") + "–63 ký tự ASCII, ví dụ chữ không dấu, số và ký hiệu.");
            return;
        }
        reveal(false);
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(password.getWindowToken(), 0);
        if (!updateWifi()) {
            show(WARN, "Wi-Fi đang tắt", "Bật Wi-Fi trong Cài đặt rồi thử lại.");
            option("Mở cài đặt Wi-Fi", () -> settings(Settings.ACTION_WIFI_SETTINGS));
            return;
        }
        if (sae && !wifi.isWpa3SaeSupported()) {
            show(WARN, "Máy không hỗ trợ WPA3", "Chỉ chọn WPA2 nếu bộ phát cũng hỗ trợ chế độ đó.");
            return;
        }
        if (!hasAccess()) {
            awaitingPermission = true;
            requestPermissions(Build.VERSION.SDK_INT >= 33
                    ? new String[]{Manifest.permission.NEARBY_WIFI_DEVICES}
                    : new String[]{Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, ACCESS);
            return;
        }
        if (Build.VERSION.SDK_INT < 33 && !getSystemService(LocationManager.class).isLocationEnabled()) {
            show(WARN, "Vị trí đang tắt", "Phiên bản Android này cần bật Vị trí để tìm mạng Wi-Fi.");
            option("Mở cài đặt vị trí", () -> settings(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            return;
        }
        try {
            WifiNetworkSpecifier.Builder builder = new WifiNetworkSpecifier.Builder().setSsid(name);
            if (sae) builder.setWpa3Passphrase(key);
            else builder.setWpa2Passphrase(key);
            WifiNetworkSpecifier target = builder.build();
            NetworkRequest request = new NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .setNetworkSpecifier(target).build();
            lockInputs(true);
            show(WAIT, "Đang thử kết nối…", "Xác nhận trên hộp thoại Android nếu được hỏi. Thời gian chờ tối đa 60 giây.");
            current = new Attempt();
            current.begin(target, request);
        } catch (SecurityException ex) {
            release();
            needAccess();
        } catch (RuntimeException ex) {
            release();
            show(WARN, "Không thể gửi yêu cầu", "Kiểm tra tên mạng, kiểu bảo mật và cài đặt Wi-Fi rồi thử lại.");
        }
    }

    private final class Attempt extends ConnectivityManager.NetworkCallback {
        boolean connected;
        int reason = WifiManager.STATUS_LOCAL_ONLY_CONNECTION_FAILURE_UNKNOWN;
        Runnable removeDetails;
        final Runnable finishFailure = () -> {
            if (current == this && !connected) {
                release();
                report(reason);
            }
        };

        void begin(WifiNetworkSpecifier target, NetworkRequest request) {
            if (Build.VERSION.SDK_INT >= 34) {
                try {
                    removeDetails = FailureDetails.install(wifi, getMainExecutor(), target, code -> {
                        if (current == this && !connected) reason = code;
                    });
                } catch (RuntimeException ignored) {
                    // Some vendors only implement the basic NetworkCallback.
                }
            }
            connectivity.requestNetwork(request, this, main, TIMEOUT);
        }

        @Override public void onAvailable(Network network) {
            if (current != this) return;
            main.removeCallbacks(finishFailure);
            connected = true;
            connect.setText("Kết thúc kiểm tra");
            show(OK, "Đã kết nối Wi-Fi", "Android đã kết nối thành công. Nếu máy đã lưu mạng này, hãy quên mạng rồi thử lại để xác nhận mật khẩu vừa nhập.");
            if (Build.VERSION.SDK_INT >= 30) option("Lưu mạng vào điện thoại", MainActivity.this::save);
            else option("Mở cài đặt Wi-Fi", () -> { release(); initial(); settings(Settings.ACTION_WIFI_SETTINGS); });
        }

        @Override public void onUnavailable() {
            if (current != this || connected) return;
            // Android can deliver the reason and the terminal callback in either order.
            main.postDelayed(finishFailure, Build.VERSION.SDK_INT >= 34 ? 600 : 0);
        }

        @Override public void onLost(Network network) {
            if (current != this) return;
            release();
            show(WARN, "Đã mất kết nối", "Kết nối thử bị ngắt. Kiểm tra tín hiệu Wi-Fi rồi thử lại.");
        }
    }

    private void release() {
        Attempt old = current;
        current = null;
        if (old == null) return;
        main.removeCallbacks(old.finishFailure);
        try { connectivity.unregisterNetworkCallback(old); } catch (RuntimeException ignored) {}
        if (old.removeDetails != null) {
            try { old.removeDetails.run(); } catch (RuntimeException ignored) {}
        }
        lockInputs(false);
    }

    private void report(int reason) {
        updateWifi();
        switch (reason) {
            case WifiManager.STATUS_LOCAL_ONLY_CONNECTION_FAILURE_AUTHENTICATION:
                show(WARN, "Xác thực thất bại", "Mật khẩu có thể sai. Kiểm tra chữ hoa, chữ thường, khoảng trắng và chế độ WPA2 hoặc WPA3.");
                break;
            case WifiManager.STATUS_LOCAL_ONLY_CONNECTION_FAILURE_NOT_FOUND:
                show(WARN, "Không tìm thấy mạng", "Kiểm tra tên Wi-Fi, kiểu bảo mật và khoảng cách tới bộ phát.");
                break;
            case WifiManager.STATUS_LOCAL_ONLY_CONNECTION_FAILURE_IP_PROVISIONING:
                show(WARN, "Không nhận được địa chỉ IP", "Kiểm tra cấu hình DHCP trên bộ phát rồi thử lại.");
                break;
            case WifiManager.STATUS_LOCAL_ONLY_CONNECTION_FAILURE_ASSOCIATION:
            case WifiManager.STATUS_LOCAL_ONLY_CONNECTION_FAILURE_NO_RESPONSE:
                show(WARN, "Bộ phát chưa chấp nhận kết nối", "Kiểm tra tín hiệu và cấu hình bộ phát. Chưa thể kết luận về mật khẩu.");
                break;
            default:
                show(WARN, "Chưa xác nhận được mật khẩu", "Kết nối thất bại, đã bị hủy hoặc hết thời gian chờ. Kiểm tra tên mạng, mật khẩu và kiểu bảo mật rồi thử lại.");
        }
    }

    @android.annotation.TargetApi(30)
    private void save() {
        if (current == null || !current.connected || saving) return;
        try {
            WifiNetworkSuggestion.Builder b = new WifiNetworkSuggestion.Builder().setSsid(ssid.getText().toString());
            if (wpa3.isChecked()) b.setWpa3Passphrase(password.getText().toString());
            else b.setWpa2Passphrase(password.getText().toString());
            java.util.ArrayList<WifiNetworkSuggestion> list = new java.util.ArrayList<>();
            list.add(b.build());
            Intent intent = new Intent(Settings.ACTION_WIFI_ADD_NETWORKS)
                    .putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, list);
            saving = true;
            startActivityForResult(intent, SAVE);
            release();
        } catch (RuntimeException ex) {
            saving = false;
            release();
            show(WARN, "Không mở được màn hình lưu", "Bạn có thể thêm mạng trong cài đặt Wi-Fi.");
            option("Mở cài đặt Wi-Fi", () -> settings(Settings.ACTION_WIFI_SETTINGS));
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != SAVE) return;
        saving = false;
        java.util.ArrayList<Integer> codes = data == null ? null : data.getIntegerArrayListExtra(Settings.EXTRA_WIFI_NETWORK_RESULT_LIST);
        int code = result == RESULT_OK && codes != null && !codes.isEmpty() ? codes.get(0) : -1;
        if (code == Settings.ADD_WIFI_RESULT_SUCCESS || code == Settings.ADD_WIFI_RESULT_ALREADY_EXISTS) {
            password.setText("");
            show(OK, code == Settings.ADD_WIFI_RESULT_SUCCESS ? "Đã lưu mạng" : "Mạng đã có trong điện thoại",
                    "Mở cài đặt Wi-Fi để xem mạng mà điện thoại đang sử dụng.");
            option("Mở cài đặt Wi-Fi", () -> settings(Settings.ACTION_WIFI_SETTINGS));
        } else {
            show(WARN, "Chưa lưu mạng", "Kết nối thử đã kết thúc. Bạn có thể thử lại hoặc thêm mạng trong Cài đặt.");
        }
    }

    @Override protected void onStop() {
        reveal(false);
        if (current != null && current.connected) {
            release();
            password.setText("");
            show(INFO, "Đã kết thúc kiểm tra", "Kết nối thử đã dừng khi bạn rời ứng dụng.");
        }
        super.onStop();
    }

    @Override protected void onDestroy() {
        release();
        super.onDestroy();
    }
}