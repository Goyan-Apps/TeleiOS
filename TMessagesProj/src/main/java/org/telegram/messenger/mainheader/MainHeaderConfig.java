package org.telegram.messenger.mainheader;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * Tele iOS — Main Chat List Header (floating liquid glass capsules) configuration.
 *
 * Mirrors StatusBarConfig: values are cached in memory, SharedPreferences is only
 * written on change (never read during draw), the singleton is created lazily and
 * a broken store must never crash the app (defaults-only fallback).
 *
 * The header is two independent floating capsules over the dialogs list:
 *   - leading capsule: Edit button (glass pill, real Edit action)
 *   - trailing capsule: Stories + New Chat icons (glass pill, real Telegram actions)
 * Everything (position, size, material) is configurable per capsule, independently
 * for light and dark themes, and persists across restarts.
 */
public final class MainHeaderConfig {

    private static volatile MainHeaderConfig instance;

    public static MainHeaderConfig get() {
        MainHeaderConfig local = instance;
        if (local == null) {
            synchronized (MainHeaderConfig.class) {
                local = instance;
                if (local == null) {
                    try {
                        local = new MainHeaderConfig();
                    } catch (Throwable t) {
                        local = new MainHeaderConfig(true);
                    }
                    instance = local;
                }
            }
        }
        return local;
    }

    public static final String PREF_NAME = "iosmainheader";

    // ---- master ----
    public static final String K_ENABLED = "mh_enabled";

    // ---- general ----
    public static final String K_HEADER_HEIGHT = "mh_header_height";   // dp, 0 = auto (56)
    public static final String K_OFFSET_V = "mh_offset_v";             // dp below status bar
    public static final String K_EDGE_INSET = "mh_edge_inset";         // dp from screen edges
    public static final String K_GAP = "mh_gap";                       // dp min gap between capsules
    public static final String K_HEADER_BG_OPACITY = "mh_header_bg";   // 0 = fully transparent main bar

    // ---- leading (Edit) capsule ----
    public static final String K_L_ENABLED = "mh_l_enabled";
    public static final String K_L_TEXT = "mh_l_text";                 // empty = "Edit"
    public static final String K_L_TEXT_SIZE = "mh_l_text_size";       // dp
    public static final String K_L_WIDTH = "mh_l_width";               // dp, 0 = wrap content
    public static final String K_L_HEIGHT = "mh_l_height";             // dp
    public static final String K_L_X = "mh_l_x";                       // dp from the leading edge
    public static final String K_L_Y = "mh_l_y";                       // dp extra vertical offset
    public static final String K_L_PAD = "mh_l_pad";                   // dp internal horizontal padding
    public static final String K_L_RADIUS = "mh_l_radius";             // dp
    public static final String K_L_BG_OPACITY = "mh_l_bg";             // 0..100 (%)
    public static final String K_L_BLUR = "mh_l_blur";                 // 0..100 (%)
    public static final String K_L_TINT_LIGHT = "mh_l_tint_light";     // argb
    public static final String K_L_TINT_DARK = "mh_l_tint_dark";       // argb
    public static final String K_L_BORDER_OPACITY = "mh_l_border";     // 0..100 (%)
    public static final String K_L_BORDER_WIDTH = "mh_l_border_w";     // dp
    public static final String K_L_SHADOW = "mh_l_shadow";             // 0..100 (%)
    public static final String K_L_HIGHLIGHT = "mh_l_highlight";       // 0..100 (%)
    public static final String K_L_TOUCH = "mh_l_touch";               // dp extra touch area

    // ---- trailing (Stories + New Chat) capsule ----
    public static final String K_R_ENABLED = "mh_r_enabled";
    public static final String K_R_STORY_SIZE = "mh_r_story_size";     // dp
    public static final String K_R_CHAT_SIZE = "mh_r_chat_size";       // dp
    public static final String K_R_SPACING = "mh_r_spacing";           // dp between icons
    public static final String K_R_WIDTH = "mh_r_width";
    public static final String K_R_HEIGHT = "mh_r_height";
    public static final String K_R_X = "mh_r_x";
    public static final String K_R_Y = "mh_r_y";
    public static final String K_R_PAD = "mh_r_pad";
    public static final String K_R_RADIUS = "mh_r_radius";
    public static final String K_R_BG_OPACITY = "mh_r_bg";
    public static final String K_R_BLUR = "mh_r_blur";
    public static final String K_R_TINT_LIGHT = "mh_r_tint_light";
    public static final String K_R_TINT_DARK = "mh_r_tint_dark";
    public static final String K_R_BORDER_OPACITY = "mh_r_border";
    public static final String K_R_BORDER_WIDTH = "mh_r_border_w";
    public static final String K_R_SHADOW = "mh_r_shadow";
    public static final String K_R_HIGHLIGHT = "mh_r_highlight";
    public static final String K_R_TOUCH = "mh_r_touch";

    /** All string-valued keys (stored separately from the int store). */
    private static final HashMap<String, String> STRING_DEFAULTS = new HashMap<>();

    private static final HashMap<String, Integer> DEFAULTS = new HashMap<>();

    private static void d(String key, int value) {
        DEFAULTS.put(key, value);
    }

    static {
        d(K_ENABLED, 0);

        d(K_HEADER_HEIGHT, 0);   // auto
        d(K_OFFSET_V, 0);
        d(K_EDGE_INSET, 8);
        d(K_GAP, 8);
        d(K_HEADER_BG_OPACITY, 0); // main bar fully transparent when capsules are on

        // leading capsule — iPhone-like proportions
        d(K_L_ENABLED, 1);
        d(K_L_TEXT_SIZE, 16);
        d(K_L_WIDTH, 72);
        d(K_L_HEIGHT, 36);
        d(K_L_X, 0);
        d(K_L_Y, 0);
        d(K_L_PAD, 16);
        d(K_L_RADIUS, 18);       // fully rounded
        d(K_L_BG_OPACITY, 72);
        d(K_L_BLUR, 100);
        d(K_L_TINT_LIGHT, 0);
        d(K_L_TINT_DARK, 0);
        d(K_L_BORDER_OPACITY, 18);
        d(K_L_BORDER_WIDTH, 1);
        d(K_L_SHADOW, 25);
        d(K_L_HIGHLIGHT, 30);
        d(K_L_TOUCH, 0);

        // trailing capsule — two icons
        d(K_R_ENABLED, 1);
        d(K_R_STORY_SIZE, 20);
        d(K_R_CHAT_SIZE, 20);
        d(K_R_SPACING, 18);
        d(K_R_WIDTH, 88);
        d(K_R_HEIGHT, 36);
        d(K_R_X, 0);
        d(K_R_Y, 0);
        d(K_R_PAD, 14);
        d(K_R_RADIUS, 18);
        d(K_R_BG_OPACITY, 72);
        d(K_R_BLUR, 100);
        d(K_R_TINT_LIGHT, 0);
        d(K_R_TINT_DARK, 0);
        d(K_R_BORDER_OPACITY, 18);
        d(K_R_BORDER_WIDTH, 1);
        d(K_R_SHADOW, 25);
        d(K_R_HIGHLIGHT, 30);
        d(K_R_TOUCH, 0);

        STRING_DEFAULTS.put(K_L_TEXT, "");
    }

    public interface Listener {
        void onMainHeaderConfigChanged();
    }

    private final SharedPreferences preferences;
    private final HashMap<String, Integer> values = new HashMap<>();
    private final HashMap<String, String> stringValues = new HashMap<>();
    private final ArrayList<Listener> listeners = new ArrayList<>();

    private MainHeaderConfig() {
        this(false);
    }

    private MainHeaderConfig(boolean safeMode) {
        SharedPreferences prefs = null;
        try {
            if (!safeMode) {
                Context ctx = ApplicationLoader.applicationContext;
                if (ctx != null) {
                    prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                }
            }
        } catch (Throwable ignore) {
        }
        preferences = prefs;
        values.putAll(DEFAULTS);
        stringValues.putAll(STRING_DEFAULTS);
        if (preferences != null) {
            try {
                Map<String, ?> all = preferences.getAll();
                for (Map.Entry<String, ?> e : all.entrySet()) {
                    Object v = e.getValue();
                    if (v instanceof Integer && DEFAULTS.containsKey(e.getKey())) {
                        values.put(e.getKey(), (Integer) v);
                    } else if (v instanceof String && STRING_DEFAULTS.containsKey(e.getKey())) {
                        stringValues.put(e.getKey(), (String) v);
                    }
                }
            } catch (Throwable ignore) {
            }
        }
    }

    public int getInt(String key) {
        Integer v = values.get(key);
        Integer def = DEFAULTS.get(key);
        return v != null ? v : (def != null ? def : 0);
    }

    public void setInt(String key, int value) {
        values.put(key, value);
        if (preferences != null) {
            try {
                preferences.edit().putInt(key, value).apply();
            } catch (Throwable ignore) {
            }
        }
        notifyChanged();
    }

    public String getString(String key) {
        String v = stringValues.get(key);
        return v != null ? v : "";
    }

    public void setString(String key, String value) {
        stringValues.put(key, value == null ? "" : value);
        if (preferences != null) {
            try {
                preferences.edit().putString(key, stringValues.get(key)).apply();
            } catch (Throwable ignore) {
            }
        }
        notifyChanged();
    }

    public boolean getBool(String key) {
        return getInt(key) != 0;
    }

    public void setBool(String key, boolean value) {
        setInt(key, value ? 1 : 0);
    }

    public void resetKey(String key) {
        Integer def = DEFAULTS.get(key);
        if (def != null) {
            setInt(key, def);
        } else {
            values.remove(key);
            stringValues.remove(key);
            if (preferences != null) {
                try {
                    preferences.edit().remove(key).apply();
                } catch (Throwable ignore) {
                }
            }
            notifyChanged();
        }
    }

    public void resetAll() {
        values.clear();
        stringValues.clear();
        values.putAll(DEFAULTS);
        stringValues.putAll(STRING_DEFAULTS);
        if (preferences != null) {
            try {
                preferences.edit().clear().apply();
                SharedPreferences.Editor editor = preferences.edit();
                for (Map.Entry<String, Integer> e : values.entrySet()) {
                    editor.putInt(e.getKey(), e.getValue());
                }
                for (Map.Entry<String, String> e : stringValues.entrySet()) {
                    if (!TextUtils.isEmpty(e.getValue())) {
                        editor.putString(e.getKey(), e.getValue());
                    }
                }
                editor.apply();
            } catch (Throwable ignore) {
            }
        }
        notifyChanged();
    }

    public void addListener(Listener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    private void notifyChanged() {
        for (int i = 0; i < listeners.size(); i++) {
            try {
                listeners.get(i).onMainHeaderConfigChanged();
            } catch (Throwable ignore) {
            }
        }
    }

    // ---- derived helpers ----

    /** The whole feature is active: master on and at least one capsule on. */
    public static boolean featureEnabled() {
        try {
            MainHeaderConfig c = get();
            return c.getBool(K_ENABLED) && (c.getBool(K_L_ENABLED) || c.getBool(K_R_ENABLED));
        } catch (Throwable t) {
            return false;
        }
    }

    public static int headerAreaHeightPx() {
        int h = dp(get().getInt(K_HEADER_HEIGHT));
        return h > 0 ? h : dp(56);
    }

    /** Edit text: configured value or the default iOS "Edit". */
    public String editText() {
        String s = getString(K_L_TEXT).trim();
        return s.isEmpty() ? "Edit" : s;
    }
}
