package tw.nekomimi.nekogram.helpers;

import org.telegram.messenger.LocaleController;
import xyz.nextalone.nagram.NaConfig;

import java.util.Calendar;
import java.util.Locale;

/**
 * Tele iOS — Jalali (Persian) calendar formatting for chat date separators.
 * <p>
 * The Gregorian→Jalali conversion is the arithmetic algorithm from jalaali-js
 * (Kazimierz M. Borkowski), correct for Jalali years 1178..1633 including all
 * leap years and Gregorian/Jalali year boundaries. When the Jalali Calendar
 * setting is OFF every call passes through to Telegram's own formatter
 * unchanged. Weekday names are always Persian while enabled; month names and
 * numerals follow the application language (Persian: ۲۱ آذر / other: 21 Azar).
 */
public class JalaliDateHelper {

    private static final int[] BREAKS = {-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1637, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178};

    private static final String[] MONTHS_FA = {"فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"};
    private static final String[] MONTHS_EN = {"Farvardin", "Ordibehesht", "Khordad", "Tir", "Mordad", "Shahrivar", "Mehr", "Aban", "Azar", "Dey", "Bahman", "Esfand"};

    // Indexed by Calendar.DAY_OF_WEEK (SUNDAY=1 .. SATURDAY=7); weekday names are ALWAYS Persian
    private static final String[] WEEKDAYS_FA = {"یک‌شنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه"};
    private static final String[] PERSIAN_DIGITS = {"۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹"};

    // truncation toward zero, matching the reference implementation's ~~ operator
    private static int div(int a, int b) {
        int q = Math.abs(a) / Math.abs(b);
        return (a >= 0) == (b >= 0) ? q : -q;
    }

    private static int mod(int a, int b) {
        return a - b * div(a, b);
    }

    private static int[] jalCal(int jy) {
        int gy = jy + 621;
        int leapJ = -14;
        int jp = BREAKS[0];
        int jump = 0;
        for (int i = 1; i < BREAKS.length; i++) {
            int jm = BREAKS[i];
            jump = jm - jp;
            if (jy < jm) {
                break;
            }
            leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4);
            jp = jm;
        }
        int n = jy - jp;
        leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4);
        if (mod(jump, 33) == 4 && jump - n == 4) {
            leapJ += 1;
        }
        int leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150;
        int march = 20 + leapJ - leapG;
        if (jump - n < 6) {
            n = n - jump + div(jump + 4, 33) * 33;
        }
        int leap = mod(mod(n + 1, 33) - 1, 4);
        if (leap == -1) {
            leap = 4;
        }
        return new int[]{leap, gy, march};
    }

    private static int g2d(int gy, int gm, int gd) {
        int d = div((gy + div(gm - 8, 6) + 100100) * 1461, 4)
                + div(153 * mod(gm + 9, 12) + 2, 5)
                + gd - 34840408;
        d = d - div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) + 752;
        return d;
    }

    private static int[] d2g(int jdn) {
        int j = 4 * jdn + 139361631;
        j += div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908;
        int i = div(mod(j, 1461), 4) * 5 + 308;
        int gd = div(mod(i, 153), 5) + 1;
        int gm = mod(div(i, 153), 12) + 1;
        int gy = div(j, 1461) - 100100 + div(8 - gm, 6);
        return new int[]{gy, gm, gd};
    }

    private static int[] toJalali(int gy, int gm, int gd) {
        int jdn = g2d(gy, gm, gd);
        int gy2 = d2g(jdn)[0];
        int jy = gy2 - 621;
        int[] cal = jalCal(jy);
        int jdn1f = g2d(gy2, 3, cal[2]);
        int k = jdn - jdn1f;
        int jm, jd;
        if (k >= 0) {
            if (k <= 185) {
                jm = 1 + div(k, 31);
                jd = mod(k, 31) + 1;
                return new int[]{jy, jm, jd};
            }
            k -= 186;
        } else {
            jy -= 1;
            k += 179;
            if (cal[0] == 1) {
                k += 1;
            }
        }
        jm = 7 + div(k, 30);
        jd = mod(k, 30) + 1;
        return new int[]{jy, jm, jd};
    }

    private static String persianDigits(int n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            b.append(c >= '0' && c <= '9' ? PERSIAN_DIGITS[c - '0'] : String.valueOf(c));
        }
        return b.toString();
    }

    private static boolean isPersianAppLanguage() {
        try {
            Locale locale = LocaleController.getInstance().currentLocale;
            return locale != null && "fa".equals(locale.getLanguage());
        } catch (Exception e) {
            return false;
        }
    }

    /** Chat date separator text: Jalali when enabled, Telegram's own formatting otherwise. */
    public static String formatChatDate(long unixSeconds) {
        return formatChatDate(unixSeconds, false);
    }

    public static String formatChatDate(long unixSeconds, boolean checkYear) {
        if (!NaConfig.INSTANCE.getJalaliCalendar().Bool()) {
            return LocaleController.formatDateChat(unixSeconds, checkYear);
        }
        try {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(unixSeconds * 1000L);
            int[] j = toJalali(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH));
            Calendar now = Calendar.getInstance();
            int[] jNow = toJalali(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
            boolean fa = isPersianAppLanguage();
            String[] months = fa ? MONTHS_FA : MONTHS_EN;
            StringBuilder sb = new StringBuilder(32);
            sb.append(WEEKDAYS_FA[calendar.get(Calendar.DAY_OF_WEEK) - 1]).append("، ");
            sb.append(fa ? persianDigits(j[2]) : String.valueOf(j[2]));
            sb.append(' ').append(months[j[1] - 1]);
            if (j[0] != jNow[0]) {
                sb.append(' ').append(fa ? persianDigits(j[0]) : String.valueOf(j[0]));
            }
            return sb.toString();
        } catch (Exception e) {
            return LocaleController.formatDateChat(unixSeconds, checkYear);
        }
    }
}
