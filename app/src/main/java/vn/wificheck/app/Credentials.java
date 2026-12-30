package vn.wificheck.app;

import java.nio.charset.StandardCharsets;

final class Credentials {
    static boolean validName(String ssid) {
        return !ssid.isEmpty() && ssid.getBytes(StandardCharsets.UTF_8).length <= 32
                && ssid.indexOf('\0') < 0 && StandardCharsets.UTF_8.newEncoder().canEncode(ssid);
    }

    static boolean validPassword(String value, boolean sae) {
        if (value.length() < (sae ? 1 : 8) || value.length() > 63) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 32 || c > 126) return false;
        }
        return true;
    }
}