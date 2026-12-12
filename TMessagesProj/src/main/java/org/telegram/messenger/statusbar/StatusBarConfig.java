package org.telegram.messenger.statusbar;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * iOS Status Bar — configuration store.
 * Values are cached in memory,
 * SharedPreferences is only written on change (never read during draw), and the
 * singleton is created LAZILY (an eager static instance would run its constructor
 * before the defaults map is populated — the exact crash loop we fixed before).
 */
public final class StatusBarConfig {

    private static volatile StatusBarConfig instance;

    public static StatusBarConfig get() {
        StatusBarConfig local = instance;
        if (local == null) {
            synchronized (StatusBarConfig.class) {
                local = instance;
                if (local == null) {
                    try {
                        local = new StatusBarConfig();
                    } catch (Throwable t) {
                        // A config bug must never crash the app: fall back to defaults-only.
                        local = new StatusBarConfig(true);
                    }
                    instance = local;
                }
            }
        }
        return local;
    }

    public static final String PREF_NAME = "iosstatusbar";

    // ---- master ----
    public static final String K_ENABLED = "sb_enabled";
    public static final String K_SHOW_CLOCK = "sb_show_clock";
    public static final String K_SHOW_BATTERY_PERCENT = "sb_show_battery_percent";
    public static final String K_CLOCK_BOLD = "sb_clock_bold"; // 0 = regular, 1 = bold clock font
    public static final String K_CLOCK_BOLD = "sb_clock_bold"; // 0 = regular, 1 = bold clock font

    // ---- icon visibility ----
    public static final String K_SHOW_CELLULAR = "sb_show_cellular";
    public static final String K_SHOW_WIFI = "sb_show_wifi";
    public static final String K_SHOW_SILENT = "sb_show_silent";
    public static final String K_SHOW_VIBRATION = "sb_show_vibration";
    public static final String K_SHOW_ALARM = "sb_show_alarm";
    public static final String K_SHOW_VPN = "sb_show_vpn";
    public static final String K_SHOW_BATTERY = "sb_show_battery";
    public static final String K_SHOW_NETWORK = "sb_show_network";  // 3G / 4G / 5G label
    public static final String K_SHOW_GPS = "sb_show_gps";          // location arrow

    // ---- layout ----
    public static final String K_CLOCK_POS = "sb_clock_pos";     // 0 = left (iOS), 1 = right
    public static final String K_ICONS_POS = "sb_icons_pos";     // 0 = right (iOS), 1 = left
    public static final String K_PADDING_H = "sb_padding_h";     // dp
    public static final String K_OFFSET_V = "sb_offset_v";       // dp
    public static final String K_ICON_SPACING = "sb_icon_spacing"; // dp
    public static final String K_CLOCK_SIZE = "sb_clock_size";   // dp
    public static final String K_ICON_SIZE = "sb_icon_size";     // dp
    public static final String K_BAR_HEIGHT = "sb_bar_height";   // dp, 0 = follow device

    // ---- appearance ----
    public static final String K_COLOR_LIGHT = "sb_color_light"; // argb for light theme
    public static final String K_COLOR_DARK = "sb_color_dark";   // argb for dark theme
    public static final String K_CLOCK_CUSTOM = "sb_clock_custom"; // 0 = auto (theme), else argb
    public static final String K_ICON_CUSTOM = "sb_icon_custom";   // 0 = auto (theme), else argb

    // ---- per icon: order / scale / color override ----
    public static final String K_ORDER_PREFIX = "sb_order_";
    public static final String K_SCALE_PREFIX = "sb_scale_";
    public static final String K_COLOR_PREFIX = "sb_iconcolor_";

    public static final int ICON_CELLULAR = 0;
    public static final int ICON_WIFI = 1;
    public static final int ICON_SILENT = 2;
    public static final int ICON_VIBRATION = 3;
    public static final int ICON_ALARM = 4;
    public static final int ICON_VPN = 5;
    public static final int ICON_BATTERY = 6;
    public static final int ICON_NETWORK = 7;
    public static final int ICON_GPS = 8;
    public static final int ICON_COUNT = 9;
    public static final String[] ICON_NAMES = { "cellular", "wifi", "silent", "vibration", "alarm", "vpn", "battery", "network", "gps" };
    /**
     * Default order follows the standard iPhone status bar cluster (left to right):
     * alarm, quiet/silent, vibration, location arrow, VPN, Wi-Fi, network type,
     * cellular bars, battery. Values map ICON_* index -> order; lower order draws first.
     */
    public static final int[] ICON_DEFAULT_ORDER = { 7, 5, 1, 2, 0, 4, 8, 6, 3 };

    /** Bumped when the built-in default order changes so existing installs migrate once. */
    public static final String K_DEFAULTS_VERSION = "sb_defaults_version";
    public static final int DEFAULTS_VERSION = 2;

    private static final HashMap<String, Integer> DEFAULTS = new HashMap<>();

    private static void d(String key, int value) {
        DEFAULTS.put(key, value);
    }

    static {
        d(K_ENABLED, 1);
        d(K_SHOW_CLOCK, 1);
        d(K_SHOW_BATTERY_PERCENT, 1);
        d(K_CLOCK_BOLD, 0);
        d(K_CLOCK_BOLD, 0);
        d(K_SHOW_CELLULAR, 1);
        d(K_SHOW_WIFI, 1);
        d(K_SHOW_SILENT, 1);
        d(K_SHOW_VIBRATION, 1);
        d(K_SHOW_ALARM, 1);
        d(K_SHOW_VPN, 1);
        d(K_SHOW_BATTERY, 1);
        d(K_SHOW_NETWORK, 1);
        d(K_SHOW_GPS, 1);
        d(K_DEFAULTS_VERSION, DEFAULTS_VERSION);
        d(K_CLOCK_POS, 0);
        d(K_ICONS_POS, 0);
        d(K_PADDING_H, 22);
        d(K_OFFSET_V, 0);
        d(K_ICON_SPACING, 7);
        d(K_CLOCK_SIZE, 15);
        d(K_ICON_SIZE, 14);
        d(K_BAR_HEIGHT, 0); // 0 = keep the device's own status bar height (zero layout shift)
        d(K_COLOR_LIGHT, 0xFF1A1D21);
        d(K_COLOR_DARK, 0xFFFFFFFF);
        d(K_CLOCK_CUSTOM, 0);
        d(K_ICON_CUSTOM, 0);
        for (int i = 0; i < ICON_NAMES.length; i++) {
            d(K_ORDER_PREFIX + ICON_NAMES[i], ICON_DEFAULT_ORDER[i]);
            d(K_SCALE_PREFIX + ICON_NAMES[i], 100);
            d(K_COLOR_PREFIX + ICON_NAMES[i], 0);
        }
    }

    public interface Listener {
        void onStatusBarConfigChanged();
    }

    private final SharedPreferences preferences;
    private final HashMap<String, Integer> values = new HashMap<>();
    private final ArrayList<WeakReference<Listener>> listeners = new ArrayList<>();

    /** Last real system status bar height reported by WindowInsets while the system bar was visible. */
    private static volatile int deviceStatusBarHeight = 0;

    public static void setDeviceStatusBarHeight(int px) {
        if (px > deviceStatusBarHeight) {
            deviceStatusBarHeight = px;
        }
    }

    public static int getDeviceStatusBarHeight() {
        return deviceStatusBarHeight > 0 ? deviceStatusBarHeight : dp(24);
    }

    /**
     * Called from DrawerLayoutContainer.onApplyWindowInsets — the single place the app
     * assigns AndroidUtilities.statusBarHeight. While the custom bar is active the system
     * status bar is hidden (its inset top becomes 0), so we substitute our own height:
     * never smaller than the real cutout inset, so content never goes under the camera,
     * and never smaller than the device's original bar (default "auto" mode = zero shift).
     */
    public static int applyCustomTopInset(int systemTop) {
        int remembered = systemTop;
        if (systemTop > 0) {
            setDeviceStatusBarHeight(systemTop);
        }
        try {
            if (!get().getBool(K_ENABLED)) {
                return systemTop;
            }
            int custom = getIntStatic(K_BAR_HEIGHT);
            int base = custom > 0 ? dp(custom) : getDeviceStatusBarHeight();
            return Math.max(systemTop, base);
        } catch (Throwable t) {
            return remembered;
        }
    }

    private static int getIntStatic(String key) {
        return get().getInt(key);
    }

    private StatusBarConfig() {
        this(false);
    }

    private StatusBarConfig(boolean safeMode) {
        SharedPreferences prefs = null;
        try {
            prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        } catch (Throwable t) {
            // defaults-only mode
        }
        preferences = prefs;
        if (safeMode || prefs == null || DEFAULTS == null) {
            return;
        }
        for (String key : DEFAULTS.keySet()) {
            values.put(key, prefs.getInt(key, def(key)));
        }
        migrateOrderIfNeeded(prefs);
    }

    /**
     * Installs updated built-in icon orders exactly once per version bump. Users who
     * customized the order themselves get the new iOS default once, too — the previous
     * version never persisted whether an order was customized or stock, so this is the
     * only way to bring existing installs onto the standard iPhone layout.
     */
    private void migrateOrderIfNeeded(SharedPreferences prefs) {
        try {
            int stored = prefs.getInt(K_DEFAULTS_VERSION, 0);
            if (stored >= DEFAULTS_VERSION) {
                return;
            }
            SharedPreferences.Editor editor = prefs.edit();
            for (int i = 0; i < ICON_NAMES.length; i++) {
                int order = i < ICON_DEFAULT_ORDER.length ? ICON_DEFAULT_ORDER[i] : i;
                values.put(K_ORDER_PREFIX + ICON_NAMES[i], order);
                editor.putInt(K_ORDER_PREFIX + ICON_NAMES[i], order);
            }
            values.put(K_DEFAULTS_VERSION, DEFAULTS_VERSION);
            editor.putInt(K_DEFAULTS_VERSION, DEFAULTS_VERSION);
            editor.apply();
        } catch (Throwable ignore) {}
    }

    private int def(String key) {
        Integer v = DEFAULTS.get(key);
        return v == null ? 0 : v;
    }

    public boolean getBool(String key) {
        return getInt(key) != 0;
    }

    public int getInt(String key) {
        Integer v = values.get(key);
        return v == null ? def(key) : v;
    }

    public void setBool(String key, boolean value) {
        setInt(key, value ? 1 : 0);
    }

    public void setInt(String key, int value) {
        values.put(key, value);
        try {
            if (preferences != null) {
                preferences.edit().putInt(key, value).apply();
            }
        } catch (Throwable ignore) {}
        notifyListeners();
    }

    public void resetKey(String key) {
        setInt(key, def(key));
    }

    /** Reset layout/appearance to iOS defaults; keeps the master switch and icon visibility. */
    public void resetVisualKeys() {
        String[] keys = {
            K_CLOCK_POS, K_ICONS_POS, K_PADDING_H, K_OFFSET_V, K_ICON_SPACING,
            K_CLOCK_SIZE, K_ICON_SIZE, K_BAR_HEIGHT,
            K_COLOR_LIGHT, K_COLOR_DARK, K_CLOCK_CUSTOM, K_ICON_CUSTOM,
            K_SHOW_BATTERY_PERCENT
        };
        for (String key : keys) {
            values.put(key, def(key));
            try {
                if (preferences != null) {
                    preferences.edit().putInt(key, def(key)).apply();
                }
            } catch (Throwable ignore) {}
        }
        for (String name : ICON_NAMES) {
            String[] perIcon = { K_ORDER_PREFIX, K_SCALE_PREFIX, K_COLOR_PREFIX };
            for (String prefix : perIcon) {
                String key = prefix + name;
                values.put(key, def(key));
                try {
                    if (preferences != null) {
                        preferences.edit().putInt(key, def(key)).apply();
                    }
                } catch (Throwable ignore) {}
            }
        }
        notifyListeners();
    }

    public void resetAll() {
        try {
            if (preferences != null) {
                preferences.edit().clear().apply();
            }
        } catch (Throwable ignore) {}
        values.clear();
        for (String key : DEFAULTS.keySet()) {
            values.put(key, def(key));
        }
        notifyListeners();
    }

    public static boolean isDarkTheme() {
        try {
            return Theme.isCurrentThemeDark();
        } catch (Exception e) {
            return false;
        }
    }

    /** Resolved icon/text color for the current theme, honoring per-icon custom overrides. */
    public int baseColor() {
        int custom = getInt(K_ICON_CUSTOM);
        if (custom != 0) {
            return custom;
        }
        return isDarkTheme() ? getInt(K_COLOR_DARK) : getInt(K_COLOR_LIGHT);
    }

    public int clockColor() {
        int custom = getInt(K_CLOCK_CUSTOM);
        if (custom != 0) {
            return custom;
        }
        return baseColor();
    }

    public int iconColor(int iconIndex) {
        int custom = getInt(K_COLOR_PREFIX + ICON_NAMES[iconIndex]);
        if (custom != 0) {
            return custom;
        }
        return baseColor();
    }

    public int orderOf(int iconIndex) {
        return getInt(K_ORDER_PREFIX + ICON_NAMES[iconIndex]);
    }

    public void setOrderOf(int iconIndex, int order) {
        setInt(K_ORDER_PREFIX + ICON_NAMES[iconIndex], Math.max(0, Math.min(16, order)));
    }

    public float scaleOf(int iconIndex) {
        return Math.max(50, Math.min(160, getInt(K_SCALE_PREFIX + ICON_NAMES[iconIndex]))) / 100f;
    }

    public static boolean isClockOnLeft() {
        return get().getInt(K_CLOCK_POS) == 0;
    }

    public static boolean isIconsOnRight() {
        return get().getInt(K_ICONS_POS) == 0;
    }

    public void addListener(Listener listener) {
        if (listener == null) {
            return;
        }
        for (WeakReference<Listener> ref : listeners) {
            if (ref.get() == listener) {
                return;
            }
        }
        listeners.add(new WeakReference<>(listener));
    }

    public void removeListener(Listener listener) {
        for (int i = listeners.size() - 1; i >= 0; i--) {
            Listener l = listeners.get(i).get();
            if (l == null || l == listener) {
                listeners.remove(i);
            }
        }
    }

    public void notifyListeners() {
        for (int i = listeners.size() - 1; i >= 0; i--) {
            Listener l = listeners.get(i).get();
            if (l == null) {
                listeners.remove(i);
                continue;
            }
            try {
                l.onStatusBarConfigChanged();
            } catch (Throwable t) {
                // a broken listener must not break the others
            }
        }
    }
}
