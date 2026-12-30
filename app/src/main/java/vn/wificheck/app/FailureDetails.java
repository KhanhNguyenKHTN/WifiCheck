package vn.wificheck.app;

import android.annotation.TargetApi;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSpecifier;
import java.util.concurrent.Executor;
import java.util.function.IntConsumer;

// Keep the API 34 listener type out of the Activity on older devices.
@TargetApi(34)
final class FailureDetails {
    static Runnable install(WifiManager wifi, Executor executor, WifiNetworkSpecifier target, IntConsumer receive) {
        WifiManager.LocalOnlyConnectionFailureListener listener = (spec, reason) -> {
            if (target.equals(spec)) receive.accept(reason);
        };
        wifi.addLocalOnlyConnectionFailureListener(executor, listener);
        return () -> wifi.removeLocalOnlyConnectionFailureListener(listener);
    }
}