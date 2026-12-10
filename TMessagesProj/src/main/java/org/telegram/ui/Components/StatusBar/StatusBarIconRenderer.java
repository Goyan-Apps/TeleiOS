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
 * Shapes follow the iPhone status bar proportions:
 *  - cellular: 4 ascending rounded bars, bottom-aligned on a common baseline
 *    (exactly like the iPhone indicator);
 *  - wifi: 3 concentric arc segments + dot, clipped to the slot;
 *  - silent: bell with a diagonal slash;
 *  - vibration: phone outline with side waves, inside the slot;
 *  - alarm: clock face with bells;
 *  - vpn: "VPN" letter badge (exactly how iOS renders it);
 *  - network: "5G" / "4G" / "3G" / "E" / "G" label (how iOS renders the technology);
 *  - gps: the iOS location arrow (solid, pointing north-east);
 *  - battery: rounded outline, rounded fill, side nub; green + lightning when
 *    charging, red when low. The optional percentage is drawn next to the glyph
 *    by the caller (iOS 15 style) — see StatusBarOverlayView.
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
     * Cellular: 4 ascending bars sitting on one common BASELINE (iOS geometry —
     * shortest bar left, tallest right, never mirrored regardless of locale).
     * filled count 0..4; -1 (unknown) renders all bars empty.
     */
    public static float drawCellular(Canvas canvas, float x, float centerY, float size, int color, int filled, float dimAlpha) {
        float maxH = size * 0.72f; // same visual band as the battery body — all icons align
        float barWidth = maxH / 4.6f;
        float gap = barWidth * 0.55f;
        float baseline = centerY + maxH / 2f; // common bottom edge, like the iPhone icon
        Paint active = fill(color);
        Paint dim = fill(color);
        dim.setAlpha((int) (255 * dimAlpha));
        for (int i = 0; i < 4; i++) {
            float hFraction = 0.40f + 0.20f * i; // 40% / 60% / 80% / 100% — iOS ascending heights
            float h = maxH * hFraction;
            float left = x + i * (barWidth + gap);
            float top = baseline - h;
            rect.set(left, top, left + barWidth, baseline);
            canvas.drawRoundRect(rect, Math.min(dp(1.4f), barWidth / 2f), Math.min(dp(1.4f), barWidth / 2f), (filled == -1 || i < filled) ? active : dim);
        }
        return cellularWidth(size);
    }

    /** Slot width of the Wi-Fi icon at the given drawn size. */
    public static float wifiWidth(float size) {
        return size;
    }

    /** Wi-Fi: 3 arcs + dot; level 0..3 (0 = only dot). dimmed when connected without internet. */
    public static float drawWifi(Canvas canvas, float x, float centerY, float size, int color, int level, boolean dimmed) {
        float r = size * 0.40f; // kept small enough that arcs + stroke stay inside the slot
        float cx = x + size / 2f;
        Paint paint = stroke(color, size * 0.155f);
        int baseAlpha = dimmed ? (int) (255 * 0.55f) : 255;
        for (int i = 2; i >= 1; i--) {
            float radius = r * (0.52f + 0.40f * i / 2f); // i=2 -> 0.92r, still inside the slot
            arcRect.set(cx - radius, centerY - radius, cx + radius, centerY + radius);
            paint.setAlpha(level >= i ? baseAlpha : (int) (255 * 0.30f));
            canvas.drawArc(arcRect, 222f, 96f, false, paint);
        }
        float dotR = Math.max(1f, size * 0.085f);
        paint.setAlpha(baseAlpha);
        canvas.drawCircle(cx, centerY + size * 0.17f, dotR, paint);
        return wifiWidth(size);
    }

    /** Slot width of the silent icon. */
    public static float silentWidth(float size) {
        return size;
    }

    /** Silent: bell with slash. */
    public static float drawSilent(Canvas canvas, float x, float centerY, float size, int color) {
        float cx = x + size / 2f;
        float top = centerY - size * 0.44f;
        Paint paint = stroke(color, size * 0.13f);
        float bellW = size * 0.62f;
        float bellH = size * 0.62f;
        path.reset();
        path.moveTo(cx - bellW / 2f, top + bellH * 0.78f);
        path.lineTo(cx - bellW / 2f, top + bellH * 0.62f);
        path.quadTo(cx - bellW / 2f, top + bellH * 0.30f, cx, top + bellH * 0.26f);
        path.quadTo(cx + bellW / 2f, top + bellH * 0.30f, cx + bellW / 2f, top + bellH * 0.62f);
        path.lineTo(cx + bellW / 2f, top + bellH * 0.78f);
        canvas.drawPath(path, paint);
        // bottom line + clapper
        canvas.drawLine(cx - bellW * 0.38f, top + bellH * 0.86f, cx + bellW * 0.38f, top + bellH * 0.86f, paint);
        path.reset();
        path.moveTo(cx - size * 0.10f, top + bellH * 0.98f);
        path.quadTo(cx, top + size * 1.06f, cx + size * 0.10f, top + bellH * 0.98f);
        canvas.drawPath(path, paint);
        // slash
        canvas.drawLine(x + size * 0.10f, top + size * 0.95f, x + size * 0.92f, top + size * 0.05f, stroke(color, size * 0.12f));
        return silentWidth(size);
    }

    /** Slot width of the vibration icon. */
    public static float vibrationWidth(float size) {
        return size;
    }

    /** Vibration: phone with waves on both sides — everything inside the slot. */
    public static float drawVibration(Canvas canvas, float x, float centerY, float size, int color) {
        float phoneW = size * 0.42f;
        float phoneH = size * 0.78f;
        float left = x + (size - phoneW) / 2f;
        float top = centerY - phoneH / 2f;
        rect.set(left, top, left + phoneW, top + phoneH);
        canvas.drawRoundRect(rect, dp(2.2f), dp(2.2f), stroke(color, size * 0.10f));
        Paint paint = stroke(color, size * 0.09f);
        float waveOffset = size * 0.18f;
        float waveL = left - waveOffset;
        float waveR = left + phoneW + waveOffset;
        canvas.drawLine(waveL, centerY - phoneH * 0.20f, waveL, centerY + phoneH * 0.20f, paint);
        canvas.drawLine(waveR, centerY - phoneH * 0.20f, waveR, centerY + phoneH * 0.20f, paint);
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

    /** VPN label size used for both measuring and drawing, so slots always match. */
    public static float vpnTextSize(float size) {
        return size * 0.62f;
    }

    /** Slot width of the VPN letter badge (text size in px — size is already px). */
    public static float vpnWidth(float size) {
        Paint text = fillPaint;
        text.reset();
        text.setAntiAlias(true);
        text.setTextSize(vpnTextSize(size));
        text.setTypeface(MEDIUM);
        return (float) Math.ceil(text.measureText("VPN"));
    }

    /** VPN: iOS renders the letters "VPN" — width returned matches vpnWidth(). */
    public static float drawVpnText(Canvas canvas, float x, float centerY, float size, int color) {
        Paint text = fillPaint;
        text.reset();
        text.setAntiAlias(true);
        text.setStyle(Paint.Style.FILL);
        text.setColor(color);
        float textSize = vpnTextSize(size);
        text.setTextSize(textSize);
        text.setTypeface(MEDIUM);
        float width = text.measureText("VPN");
        float baseline = centerY + (text.descent() - text.ascent()) / 2f - text.descent();
        canvas.drawText("VPN", x, baseline, text);
        return (float) Math.ceil(width);
    }

    /** Network technology label size shared by measuring and drawing. */
    public static float networkTextSize(float size) {
        return size * 0.62f;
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

    /** Slot width of the GPS arrow. */
    public static float gpsWidth(float size) {
        return size * 0.78f;
    }

    /**
     * GPS: the iOS location arrow — a solid, slender arrowhead pointing north-east
     * with a slightly concave base. Drawn from vector geometry, no bitmap involved.
     */
    public static float drawGpsArrow(Canvas canvas, float x, float centerY, float size, int color) {
        float w = gpsWidth(size);
        // geometry designed on a unit box: tip on the NE diagonal (x+y=1), symmetric base
        float tipX = 0.97f, tipY = 0.03f;
        float rlX = 0.28f, rlY = 0.52f;   // rear-left corner
        float rrX = 0.48f, rrY = 0.72f;   // rear-right corner (mirror of rl across the diagonal)
        float notchX = 0.45f, notchY = 0.55f; // concave base control (pulled toward the tip)
        float s = w / (tipX - rlX); // scale so the arrow spans exactly the reserved slot
        float ox = x - rlX * s;                         // drawn bbox starts exactly at x
        float oy = centerY - ((tipY + rrY) / 2f) * s;   // vertical centering of the drawn bbox

        path.reset();
        path.moveTo(ox + tipX * s, oy + tipY * s);
        path.lineTo(ox + rlX * s, oy + rlY * s);
        path.quadTo(ox + notchX * s, oy + notchY * s, ox + rrX * s, oy + rrY * s);
        path.close();
        canvas.drawPath(path, fill(color));
        return w;
    }

    /** Battery slot width at the given drawn size (body + nub). */
    public static float batteryWidth(float size) {
        return size * 1.48f + dp(1) + size * 0.10f;
    }

    /**
     * Battery: iOS rounded outline + fill + nub, sized to visually match the other
     * status icons: body height 72% of the icon size (comparable to the Wi-Fi, alarm
     * and vibration glyphs), body:height ratio ≈ 2:1 like the iPhone indicator, and
     * an outline stroke consistent with the neighboring icons. Green + lightning when
     * charging, red when low. The percentage (iOS 15 style, drawn next to the glyph)
     * is handled by the caller.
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
     * Battery with the remaining charge drawn INSIDE the body (Tele iOS): the body is
     * a solid pill in the level color (charging green / low red / icon color) and the
     * number sits centered inside it with the inverse tone, exactly like the iPhone
     * status bar. The "%" sign is never drawn.
     */
    public static float drawBatteryWithLevelText(Canvas canvas, float x, float centerY, float size, int color,
                                                 int levelPercent, boolean charging, float dimAlpha, String levelText) {
        float bodyH = size * 0.72f;
        float bodyW = size * 1.48f;
        float nubW = size * 0.10f;
        float radius = bodyH * 0.32f;
        float top = centerY - bodyH / 2f;
        float left = x;
        int bodyColor = charging ? 0xFF34C759 : (levelPercent <= 20 && levelPercent >= 0 ? 0xFFFF3B30 : color);
        rect.set(left, top, left + bodyW, top + bodyH);
        canvas.drawRoundRect(rect, radius, radius, fill(bodyColor));
        // nub
        Paint nub = fill(color);
        nub.setAlpha((int) (255 * dimAlpha));
        rect.set(left + bodyW + dp(1), centerY - bodyH * 0.22f, left + bodyW + dp(1) + nubW, centerY + bodyH * 0.22f);
        canvas.drawRoundRect(rect, nubW / 2f, nubW / 2f, nub);
        // level number centered inside the body, always readable (inverse of the body tone)
        if (levelText != null && !levelText.isEmpty()) {
            float lum = (0.299f * Color.red(bodyColor) + 0.587f * Color.green(bodyColor) + 0.114f * Color.blue(bodyColor));
            Paint text = fillPaint;
            text.reset();
            text.setAntiAlias(true);
            text.setStyle(Paint.Style.FILL);
            text.setColor(lum < 140f ? 0xFFFFFFFF : 0xFF1C1C1E);
            text.setTextSize(size * 0.60f);
            text.setTypeface(MEDIUM);
            float tw = text.measureText(levelText);
            float baseline = centerY + (text.descent() - text.ascent()) / 2f - text.descent();
            canvas.drawText(levelText, left + (bodyW - tw) / 2f, baseline, text);
        }
        return batteryWidth(size);
    }
}
