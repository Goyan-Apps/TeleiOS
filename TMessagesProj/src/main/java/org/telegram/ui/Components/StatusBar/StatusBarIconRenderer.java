package org.telegram.ui.Components.StatusBar;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * iOS-styled status bar icons drawn as vector shapes on canvas — crisp at any size,
 * fully tintable. Every draw method renders STRICTLY inside [x, x + returnedWidth],
 * so callers can reserve exactly that slot and icons can never overlap.
 *
 * Tele iOS — geometry follows the project's HTML icon specification (24-unit viewBox):
 *  - cellular: 4 ascending rounded bars, each grounded by a small dot below it;
 *    filled = real system signal level 0..4, unfilled bars/dots are dimmed;
 *  - wifi: EXACTLY three curved arcs + dot (HTML paths M3 9a13 13… / M6 12.5a8.5… / M9.2 16a4…);
 *  - silent: bell outline + clapper + diagonal slash (HTML path);
 *  - vibration: phone outline with two wave lines on each side (HTML path);
 *  - alarm: clock face with bells (unchanged);
 *  - vpn: rounded filled badge pill with inverse "VPN" text (HTML badge);
 *  - network: "5G"/"4G"/"3G"/"E"/"G" label, enlarged for readability;
 *  - gps: solid navigation arrow (HTML path M12 2l8 19-8-4-8 4z);
 *  - battery: rounded outline + PROPORTIONAL fill (real level) + nub; the level
 *    number is drawn INSIDE the body with a contrast halo, iOS style.
 */
public final class StatusBarIconRenderer {

    private static final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private static final Path path = new Path();
    private static final RectF rect = new RectF();
    private static final RectF arcRect = new RectF();

    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private StatusBarIconRenderer() {}

    private static Paint stroke(int color, float widthPx) {
        strokePaint.reset();
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setColor(color);
        strokePaint.setStrokeWidth(Math.max(1f, widthPx));
        return strokePaint;
    }

    private static Paint fill(int color) {
        fillPaint.reset();
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setAntiAlias(true);
        fillPaint.setColor(color);
        return fillPaint;
    }

    /** Slot width of the cellular icon at the given drawn size. */
    public static float cellularWidth(float size) {
        // bars share the battery body's visual band (0.72 * size) — one alignment line
        float maxH = size * 0.72f;
        float barWidth = maxH / 4.6f;
        return 4 * barWidth + 3 * barWidth * 0.55f;
    }

    /**
     * Tele iOS — cellular strength per the HTML spec: 4 ascending rounded bars with a
     * grounding dot under each one. filled = real level 0..4; -1 (unknown) dims all
     * bars and dots, so an unknown state is never rendered as full.
     */
    public static float drawCellular(Canvas canvas, float x, float centerY, float size, int color, int filled, float dimAlpha) {
        float maxH = size * 0.72f;
        float barWidth = maxH / 4.6f;
        float gap = barWidth * 0.55f;
        float dotR = Math.max(dp(0.6f), barWidth * 0.30f);
        float dotGap = barWidth * 0.45f;
        float glyphH = maxH + dotGap + dotR * 2f; // dots sit close under the bars
        float glyphTop = centerY - glyphH / 2f;
        float baseline = glyphTop + maxH;      // common bottom edge of the bars
        float dotCY = baseline + dotGap + dotR;
        Paint active = fill(color);
        Paint dim = fill(color);
        dim.setAlpha((int) (255 * dimAlpha));
        for (int i = 0; i < 4; i++) {
            float hFraction = (4f + 3f * i) / 13f; // HTML bars: 4/13, 7/13, 10/13, 13/13
            float h = maxH * hFraction;
            float left = x + i * (barWidth + gap);
            rect.set(left, baseline - h, left + barWidth, baseline);
            canvas.drawRoundRect(rect, Math.min(dp(1.4f), barWidth / 2f), Math.min(dp(1.4f), barWidth / 2f), (filled == -1 || i < filled) ? active : dim);
            rect.set(left + barWidth / 2f - dotR, dotCY - dotR, left + barWidth / 2f + dotR, dotCY + dotR);
            canvas.drawRoundRect(rect, dotR, dotR, (filled == -1 || i < filled) ? active : dim);
        }
        return cellularWidth(size);
    }

    /** Slot width of the Wi-Fi icon at the given drawn size. */
    public static float wifiWidth(float size) {
        return size;
    }

    /**
     * Wi-Fi: EXACTLY three arcs + dot, ported from the HTML spec (24-unit viewBox,
     * stroke 2, round caps). All three arcs are always present; when connected
     * without internet (dimmed) they soften to 55% alpha instead of disappearing.
     */
    public static float drawWifi(Canvas canvas, float x, float centerY, float size, int color, int level, boolean dimmed) {
        float k = size / 24f; // HTML viewBox scale
        float cx = x + 12f * k;
        Paint paint = stroke(color, 2f * k);
        int baseAlpha = dimmed ? (int) (255 * 0.55f) : 255;
        int litAlpha = level >= 3 ? baseAlpha : (int) (255 * 0.30f);
        // arc centers/radii measured from the HTML paths (center x = 12)
        float[][] arcs = {
            {13f, 18.4f, 226f, 88f},   // M3 9a13 13 0 0 1 18 0
            {8.5f, 18.52f, 225f, 90f}, // M6 12.5a8.5 8.5 0 0 1 12 0
            {4f, 18.86f, 226f, 88f},   // M9.2 16a4 4 0 0 1 5.6 0
        };
        for (int i = 0; i < arcs.length; i++) {
            float radius = arcs[i][0] * k;
            float cy = centerY + (arcs[i][1] - 13.2f) * k; // HTML glyph vertical center = 13.2
            arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius);
            paint.setAlpha(i == arcs.length - 1 ? litAlpha : baseAlpha);
            canvas.drawArc(arcRect, arcs[i][2], arcs[i][3], false, paint);
        }
        float dotR = Math.max(1f, 1.5f * k);
        paint.setAlpha(baseAlpha);
        canvas.drawCircle(cx, centerY + (19.5f - 13.2f) * k, dotR, paint);
        return wifiWidth(size);
    }

    /** Slot width of the silent icon. */
    public static float silentWidth(float size) {
        return size;
    }

    /** Silent: bell outline + clapper + diagonal slash, ported from the HTML spec. */
    public static float drawSilent(Canvas canvas, float x, float centerY, float size, int color) {
        float k = size / 24f;
        Paint paint = stroke(color, 2f * k);
        // vertical mapping: HTML bell spans y 3..21 (center 12)
        float py = centerY - 12f * k;
        path.reset();
        rect.set(x + 7f * k, py + 3f * k, x + 17f * k, py + 13f * k); // bell dome (HTML a5 5 arcs)
        path.moveTo(x + 12f * k, py + 3f * k);
        path.arcTo(rect, 270f, -90f);
        path.lineTo(x + 7f * k, py + 12f * k);
        path.lineTo(x + 5f * k, py + 15f * k);
        path.lineTo(x + 19f * k, py + 15f * k);
        path.lineTo(x + 17f * k, py + 12f * k);
        path.lineTo(x + 17f * k, py + 8f * k);
        path.arcTo(rect, 0f, -90f);
        path.close();
        canvas.drawPath(path, paint);
        // clapper: bottom half-circle M10 19a2 2 0 0 0 4 0
        path.reset();
        path.moveTo(x + 10f * k, py + 19f * k);
        rect.set(x + 10f * k, py + 17f * k, x + 14f * k, py + 21f * k);
        path.arcTo(rect, 180f, -180f);
        canvas.drawPath(path, paint);
        // slash M3 3l18 18
        canvas.drawLine(x + 3f * k, py + 3f * k, x + 21f * k, py + 21f * k, paint);
        return silentWidth(size);
    }

    /** Slot width of the vibration icon. */
    public static float vibrationWidth(float size) {
        return size;
    }

    /** Vibration: phone outline + two wave lines on each side, ported from the HTML spec. */
    public static float drawVibration(Canvas canvas, float x, float centerY, float size, int color) {
        float k = size / 24f;
        Paint paint = stroke(color, 2f * k);
        float py = centerY - 12f * k; // HTML spans y 3..21 (center 12)
        rect.set(x + 7f * k, py + 3f * k, x + 17f * k, py + 21f * k);
        canvas.drawRoundRect(rect, 2f * k, 2f * k, paint);
        // M4 7v10  M1.5 9.5v5  M20 7v10  M22.5 9.5v5
        canvas.drawLine(x + 4f * k, py + 7f * k, x + 4f * k, py + 17f * k, paint);
        canvas.drawLine(x + 1.5f * k, py + 9.5f * k, x + 1.5f * k, py + 14.5f * k, paint);
        canvas.drawLine(x + 20f * k, py + 7f * k, x + 20f * k, py + 17f * k, paint);
        canvas.drawLine(x + 22.5f * k, py + 9.5f * k, x + 22.5f * k, py + 14.5f * k, paint);
        return vibrationWidth(size);
    }

    /** Slot width of the alarm icon. */
    public static float alarmWidth(float size) {
        return size;
    }

    /** Alarm: clock face with top bells and hands. */
    public static float drawAlarm(Canvas canvas, float x, float centerY, float size, int color) {
        float r = size * 0.38f;
        float cx = x + size / 2f;
        float cy = centerY + size * 0.03f;
        canvas.drawCircle(cx, cy, r, stroke(color, size * 0.115f));
        Paint paint = stroke(color, size * 0.10f);
        // hands: minute up, hour right-down
        canvas.drawLine(cx, cy, cx, cy - r * 0.62f, paint);
        canvas.drawLine(cx, cy, cx + r * 0.52f, cy + r * 0.28f, paint);
        // bells
        canvas.drawLine(cx - r * 0.85f, cy - r * 0.72f, cx - r * 0.45f, cy - r * 1.02f, paint);
        canvas.drawLine(cx + r * 0.45f, cy - r * 1.02f, cx + r * 0.85f, cy - r * 0.72f, paint);
        return alarmWidth(size);
    }

    /** VPN badge height/width used for both measuring and drawing, so slots always match. */
    public static float vpnBadgeHeight(float size) {
        return size * 0.62f;
    }

    /** Slot width of the VPN badge pill (HTML: 30x16 rounded pill with inverse text). */
    public static float vpnWidth(float size) {
        return (float) Math.ceil(vpnBadgeHeight(size) * (30f / 16f));
    }

    /** VPN: filled rounded badge with the inverse-tone "VPN" letters, per the HTML spec. */
    public static float drawVpnText(Canvas canvas, float x, float centerY, float size, int color) {
        float h = vpnBadgeHeight(size);
        float w = h * (30f / 16f);
        rect.set(x, centerY - h / 2f, x + w, centerY + h / 2f);
        canvas.drawRoundRect(rect, h * 0.25f, h * 0.25f, fill(color));
        Paint text = fillPaint;
        text.reset();
        text.setAntiAlias(true);
        text.setStyle(Paint.Style.FILL);
        float lum = (0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color));
        text.setColor(lum < 140f ? 0xFFFFFFFF : 0xFF1C1C1E);
        text.setTextSize(h * (9f / 16f));
        text.setTypeface(MEDIUM);
        float baseline = centerY + (text.descent() - text.ascent()) / 2f - text.descent();
        canvas.drawText("VPN", x + (w - text.measureText("VPN")) / 2f, baseline, text);
        return vpnWidth(size);
    }

    /** Network technology label size shared by measuring and drawing (enlarged for readability). */
    public static float networkTextSize(float size) {
        return size * 0.72f;
    }

    /** Slot width of the network label ("5G", "4G", "3G", "E", "G") — text size in px. */
    public static float networkWidth(float size, String label) {
        if (label == null || label.isEmpty()) {
            return 0;
        }
        Paint text = fillPaint;
        text.reset();
        text.setAntiAlias(true);
        text.setTextSize(networkTextSize(size));
        text.setTypeface(MEDIUM);
        return (float) Math.ceil(text.measureText(label));
    }

    /** Network technology label, drawn exactly like the iOS indicator. */
    public static float drawNetworkText(Canvas canvas, float x, float centerY, float size, int color, String label) {
        if (label == null || label.isEmpty()) {
            return 0;
        }
        Paint text = fillPaint;
        text.reset();
        text.setAntiAlias(true);
        text.setStyle(Paint.Style.FILL);
        text.setColor(color);
        float textSize = networkTextSize(size);
        text.setTextSize(textSize);
        text.setTypeface(MEDIUM);
        float width = text.measureText(label);
        float baseline = centerY + (text.descent() - text.ascent()) / 2f - text.descent();
        canvas.drawText(label, x, baseline, text);
        return (float) Math.ceil(width);
    }

    /** Slot width of the GPS arrow (HTML: 16/24 of the viewBox wide). */
    public static float gpsWidth(float size) {
        return size * 0.667f;
    }

    /**
     * GPS: solid navigation arrow ported from the HTML path M12 2l8 19-8-4-8 4z.
     */
    public static float drawGpsArrow(Canvas canvas, float x, float centerY, float size, int color) {
        float k = size / 24f;
        float w = 16f * k;  // HTML glyph spans x 4..20
        float py = centerY - 11.5f * k; // HTML glyph spans y 2..21 (center 11.5)
        path.reset();
        path.moveTo(x + 12f * k, py + 2f * k);
        path.lineTo(x + 20f * k, py + 21f * k);
        path.lineTo(x + 12f * k, py + 17f * k);
        path.lineTo(x + 4f * k, py + 21f * k);
        path.close();
        canvas.drawPath(path, fill(color));
        return w;
    }

    /** Battery slot width at the given drawn size (body + nub). */
    public static float batteryWidth(float size) {
        return size * 1.48f + dp(1) + size * 0.10f;
    }

    /**
     * Battery: iOS rounded outline + PROPORTIONAL fill + nub, sized to visually match
     * the other status icons. The fill fraction is exactly the real level/100, so a
     * 46% battery is drawn 46% filled — never more. Green when charging, red when low.
     * The percentage (iOS 15 style, drawn next to the glyph) is handled by the caller.
     */
    public static float drawBattery(Canvas canvas, float x, float centerY, float size, int color,
                                    int levelPercent, boolean charging, float dimAlpha) {
        float bodyH = size * 0.72f;
        float bodyW = size * 1.48f;
        float nubW = size * 0.10f;
        float radius = bodyH * 0.32f;
        float top = centerY - bodyH / 2f;
        float left = x;
        // outline (dimmed like iOS) — same stroke weight family as the alarm/wifi glyphs
        Paint outline = stroke(color, Math.max(1f, size * 0.115f));
        outline.setAlpha((int) (255 * dimAlpha));
        rect.set(left, top, left + bodyW, top + bodyH);
        canvas.drawRoundRect(rect, radius, radius, outline);
        // fill
        int fillColor = charging ? 0xFF34C759 : (levelPercent <= 20 && levelPercent >= 0 ? 0xFFFF3B30 : color);
        float fillFraction = Math.max(0f, Math.min(1f, levelPercent / 100f));
        if (fillFraction > 0.04f) {
            float inset = Math.max(dp(1.8f), size * 0.105f);
            float fillW = (bodyW - inset * 2) * fillFraction;
            Paint fillPaint2 = fill(fillColor);
            rect.set(left + inset, top + inset, left + inset + fillW, top + bodyH - inset);
            canvas.drawRoundRect(rect, radius * 0.72f, radius * 0.72f, fillPaint2);
        }
        // nub
        Paint nub = fill(color);
        nub.setAlpha((int) (255 * dimAlpha));
        rect.set(left + bodyW + dp(1), centerY - bodyH * 0.22f, left + bodyW + dp(1) + nubW, centerY + bodyH * 0.22f);
        canvas.drawRoundRect(rect, nubW / 2f, nubW / 2f, nub);
        // charging bolt
        if (charging) {
            path.reset();
            float bx = left + bodyW / 2f;
            float by = centerY;
            float s = bodyH * 0.30f;
            path.moveTo(bx + s * 0.15f, by - s);
            path.lineTo(bx - s * 0.42f, by + s * 0.12f);
            path.lineTo(bx - s * 0.02f, by + s * 0.12f);
            path.lineTo(bx - s * 0.15f, by + s);
            path.lineTo(bx + s * 0.42f, by - s * 0.12f);
            path.lineTo(bx + s * 0.02f, by - s * 0.12f);
            path.close();
            canvas.drawPath(path, fill(0xFFFFFFFF));
        }
        return batteryWidth(size);
    }

    /**
     * Tele iOS — battery with the level number INSIDE the body and a PROPORTIONAL
     * fill: dimmed outline, real level/100 fill, nub, then the number centered in the
     * body. The number is drawn in the inverse tone of the fill color with a thin
     * halo in the fill color, so it stays readable over both the filled and the empty
     * portion at any battery level (e.g. "46" on a 46% fill). The "%" sign is never
     * drawn.
     */
    public static float drawBatteryWithLevelText(Canvas canvas, float x, float centerY, float size, int color,
                                                 int levelPercent, boolean charging, float dimAlpha, String levelText) {
        float bodyH = size * 0.72f;
        float bodyW = size * 1.48f;
        float nubW = size * 0.10f;
        float radius = bodyH * 0.32f;
        float top = centerY - bodyH / 2f;
        float left = x;
        // dimmed outline body (HTML: thin stroke, interior transparent)
        Paint outline = stroke(color, Math.max(1f, size * 0.115f));
        outline.setAlpha((int) (255 * dimAlpha));
        rect.set(left, top, left + bodyW, top + bodyH);
        canvas.drawRoundRect(rect, radius, radius, outline);
        // proportional fill from the REAL level
        int fillColor = charging ? 0xFF34C759 : (levelPercent <= 20 && levelPercent >= 0 ? 0xFFFF3B30 : color);
        float fillFraction = Math.max(0f, Math.min(1f, levelPercent / 100f));
        float inset = Math.max(dp(1.8f), size * 0.105f);
        if (fillFraction > 0.04f) {
            float fillW = (bodyW - inset * 2) * fillFraction;
            rect.set(left + inset, top + inset, left + inset + fillW, top + bodyH - inset);
            canvas.drawRoundRect(rect, radius * 0.72f, radius * 0.72f, fill(fillColor));
        }
        // nub
        Paint nub = fill(color);
        nub.setAlpha((int) (255 * dimAlpha));
        rect.set(left + bodyW + dp(1), centerY - bodyH * 0.22f, left + bodyW + dp(1) + nubW, centerY + bodyH * 0.22f);
        canvas.drawRoundRect(rect, nubW / 2f, nubW / 2f, nub);
        // level number centered inside the body, readable over fill AND empty area
        if (levelText != null && !levelText.isEmpty()) {
            float lum = (0.299f * Color.red(fillColor) + 0.587f * Color.green(fillColor) + 0.114f * Color.blue(fillColor));
            int textForeground = lum < 140f ? 0xFFFFFFFF : 0xFF1C1C1E;
            Paint text = fillPaint;
            text.reset();
            text.setAntiAlias(true);
            text.setTextSize(Math.min(size * 0.52f, (bodyW - inset * 2f) / (0.62f * levelText.length())));
            text.setTypeface(MEDIUM);
            float tw = text.measureText(levelText);
            float baseline = centerY + (text.descent() - text.ascent()) / 2f - text.descent();
            float tx = left + (bodyW - tw) / 2f;
            // halo pass in the fill color keeps the digits visible over the empty part
            text.setStyle(Paint.Style.STROKE);
            text.setStrokeWidth(Math.max(1f, size * 0.09f));
            text.setStrokeJoin(Paint.Join.ROUND);
            text.setColor(fillColor);
            canvas.drawText(levelText, tx, baseline, text);
            text.setStyle(Paint.Style.FILL);
            text.setColor(textForeground);
            canvas.drawText(levelText, tx, baseline, text);
        }
        return batteryWidth(size);
    }
}
