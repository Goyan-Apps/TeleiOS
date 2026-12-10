package tw.nekomimi.nekogram.helpers;

import android.graphics.Typeface;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Tele iOS — app-wide default font.
 *
 * Applies the bundled Noto Naskh Arabic (Regular + Bold) as the default font for
 * EVERY text in the app by swapping the system "sans-serif" font families at
 * runtime. All Telegram code paths that build typefaces through
 * Typeface.create("sans-serif...") or use the platform default paint typeface
 * then render with Naskh, while emoji, monospace and serif stay untouched.
 *
 * Everything is wrapped in try/catch: if the reflection is blocked by the
 * platform (hidden API enforcement), the app simply keeps the system font —
 * the per-category defaults in TypefaceHelper still apply the Naskh assets to
 * Telegram's medium/bold typefaces.
 */
public final class TeleiosFonts {

    private static boolean applied;

    private TeleiosFonts() {
    }

    public static void apply() {
        if (applied) {
            return;
        }
        applied = true;
        try {
            Typeface regular = TypefaceHelper.getTeleiosDefaultFont(false);
            Typeface bold = TypefaceHelper.getTeleiosDefaultFont(true);
            if (regular == null) {
                return;
            }
            swapSystemFamilies(regular, bold != null ? bold : regular);
        } catch (Throwable t) {
            FileLog.e("TeleiOS: system font swap skipped", t);
        }
    }

    private static void swapSystemFamilies(Typeface regular, Typeface bold) throws Throwable {
        // meta-reflection (getDeclaredField resolved through java.lang.Class) to
        // bypass the hidden-API blocklist on Typeface.sSystemFontMap
        Method getDeclaredField = Class.class.getDeclaredMethod("getDeclaredField", String.class);

        Field mapField = (Field) getDeclaredField.invoke(Typeface.class, "sSystemFontMap");
        mapField.setAccessible(true);
        Object mapObject = mapField.get(null);
        if (mapObject instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Typeface> map = (Map<String, Typeface>) mapObject;
            for (String family : new String[]{
                    "sans-serif", "sans-serif-light", "sans-serif-thin", "sans-serif-extra-thin",
                    "sans-serif-condensed", "sans-serif-condensed-light", "sans-serif-display",
                    "sans-serif-medium", "sans-serif-black", "sans-serif-condensed-medium"
            }) {
                map.put(family, family.contains("medium") || family.contains("black") ? bold : regular);
            }
            FileLog.d("TeleiOS: system font families swapped to Noto Naskh Arabic");
        }

        // also retarget the public Typeface constants for code holding them directly
        setStaticTypeface(getDeclaredField, "DEFAULT", regular);
        setStaticTypeface(getDeclaredField, "DEFAULT_NORMAL", regular);
        setStaticTypeface(getDeclaredField, "DEFAULT_BOLD", bold);
        setStaticTypeface(getDeclaredField, "SANS_SERIF", regular);
    }

    private static void setStaticTypeface(Method getDeclaredField, String name, Typeface value) {
        try {
            Field field = (Field) getDeclaredField.invoke(Typeface.class, name);
            field.setAccessible(true);
            field.set(null, value);
        } catch (Throwable t) {
            // final-field writes can be blocked on newer Android versions — not fatal
        }
    }

    /** Re-applies the swap (e.g. after a theme recreate that rebuilds paints). */
    public static void ensureApplied() {
        applied = false;
        apply();
        TypefaceHelper.clearAllFontCaches();
    }
}
