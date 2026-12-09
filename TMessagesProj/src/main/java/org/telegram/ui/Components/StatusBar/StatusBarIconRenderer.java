package org.telegram.ui.Components.StatusBar;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * iOS-styled status bar icons drawn as vector shapes on canvas — crisp at any size,
 * fully tintable. Shapes follow the iPhone status bar proportions:
 *  - cellular: 4 ascending rounded bars;
 *  - wifi: 3 concentric arc segments + dot;
 *  - silent: bell with a diagonal slash;
 *  - vibration: phone outline with side waves;
 *  - alarm: clock face with bells;
 *  - vpn: "VPN" letter badge (exactly how iOS renders it);
 *  - battery: rounded outline, rounded fill, side nub, optional percent inside,
 *    green + lightning when charging, red when low.
 */
public final class StatusBarIconRenderer {

    private static final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();
    private static final RectF rect = new RectF();
    private static final RectF arcRect = new RectF();

    private StatusBarIconRenderer() {}

    private static Paint stroke(int color, float widthDp) {
        strokePaint.reset();
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setColor(color);
        strokePaint.setStrokeWidth(dp(widthDp));
        return strokePaint;
    }

    private static Paint fill(int color) {
        fillPaint.reset();
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(color);
        return fillPaint;
    }

    /** Cellular: 4 ascending bars, filled count 0..4; -1 (unknown) renders all bars empty. */
    public static float drawCellular(Canvas canvas, float x, float centerY, float size, int color, int filled, float dimAlpha) {
        float barWidth = size / 4.6f;
        float gap = barWidth * 0.55f;
        float maxH = size;
        Paint active = fill(color);
        Paint dim = fill(color);
        dim.setAlpha((int) (255 * dimAlpha));
        for (int i = 0; i < 4; i++) {
            float hFraction = 0.36f + 0.2133f * i; // iOS-like ascending heights
            float h = maxH * hFraction;
            float left = x + i * (barWidth + gap);
            float top = centerY - h / 2f;
            rect.set(left, top, left + barWidth, top + h);
            canvas.drawRoundRect(rect, dp(1.2f), dp(1.2f), (filled == -1 || i < filled) ? active : dim);
        }
        return 4 * barWidth + 3 * gap;
    }

    /** Wi-Fi: 3 arcs + dot; level 0..3 (0 = only dot). dimmed when connected without internet. */
    public static float drawWifi(Canvas canvas, float x, float centerY, float size, int color, int level, boolean dimmed) {
        float r = size / 2f;
        float cx = x + r;
        Paint paint = stroke(color, size * 0.185f);
        if (dimmed) {
            paint.setAlpha((int) (255 * 0.55f));
        }
        // arcs are drawn with increasing radius; each filled if level >= index+1
        for (int i = 2; i >= 1; i--) {
            float radius = r * (0.55f + 0.35f * i / 2f);
            arcRect.set(cx - radius, centerY - radius, cx + radius, centerY + radius);
            paint.setAlpha((level >= i ? (dimmed ? (int) (255 * 0.55f) : 255) : (int) (255 * 0.35f)));
            canvas.drawArc(arcRect, 228f, 84f, false, paint);
        }
        float dotR = dp(1.35f) * (size / dp(14));
        canvas.drawCircle(cx, centerY + r * 0.42f, dotR, fill(color));
        return size;
    }

    /** Silent: bell with slash. */
    public static float drawSilent(Canvas canvas, float x, float centerY, float size, int color) {
        float cx = x + size / 2f;
        float top = centerY - size / 2f;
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
        return size;
    }

    /** Vibration: phone with waves on both sides. */
    public static float drawVibration(Canvas canvas, float x, float centerY, float size, int color) {
        float phoneW = size * 0.46f;
        float phoneH = size * 0.86f;
        float left = x + (size - phoneW) / 2f;
        float top = centerY - phoneH / 2f;
        rect.set(left, top, left + phoneW, top + phoneH);
        canvas.drawRoundRect(rect, dp(2f), dp(2f), stroke(color, size * 0.115f));
        Paint paint = stroke(color, size * 0.10f);
        float waveOffset = phoneW / 2f + size * 0.14f;
        canvas.drawLine(left - waveOffset, centerY - phoneH * 0.22f, left - waveOffset, centerY + phoneH * 0.22f, paint);
        canvas.drawLine(left + phoneW + waveOffset, centerY - phoneH * 0.22f, left + phoneW + waveOffset, centerY + phoneH * 0.22f, paint);
        return size;
    }

    /** Alarm: clock face with top bells and hands. */
    public static float drawAlarm(Canvas canvas, float x, float centerY, float size, int color) {
        float r = size * 0.40f;
        float cx = x + size / 2f;
        float cy = centerY + size * 0.04f;
        canvas.drawCircle(cx, cy, r, stroke(color, size * 0.115f));
        Paint paint = stroke(color, size * 0.10f);
        // hands: minute up, hour right-down
        canvas.drawLine(cx, cy, cx, cy - r * 0.62f, paint);
        canvas.drawLine(cx, cy, cx + r * 0.52f, cy + r * 0.28f, paint);
        // bells
        float bellR = r * 0.30f;
        canvas.drawLine(cx - r * 0.85f, cy - r * 0.72f, cx - r * 0.45f, cy - r * 1.02f, paint);
        canvas.drawLine(cx + r * 0.45f, cy - r * 1.02f, cx + r * 0.85f, cy - r * 0.72f, paint);
        return size;
    }

    /** VPN: iOS renders the letters "VPN" — width depends on text size. */
    public static float drawVpnText(Canvas canvas, float x, float centerY, float textSizeDp, int color, android.graphics.Typeface typeface) {
        Paint text = fillPaint;
        text.reset();
        text.setAntiAlias(true);
        text.setStyle(Paint.Style.FILL);
        text.setColor(color);
        text.setTextSize(dp(textSizeDp));
        text.setTypeface(typeface);
        float width = text.measureText("VPN");
        canvas.drawText("VPN", x, centerY + dp(textSizeDp) * 0.36f, text);
        return width;
    }

    /**
     * Battery: iOS rounded outline + fill + nub; percent drawn inside like iOS 16.
     * Returns total width including the nub.
     */
    public static float drawBattery(Canvas canvas, float x, float centerY, float size, int color,
                                    int levelPercent, boolean charging, boolean showPercent, String percentText,
                                    android.graphics.Paint percentPaint, float dimAlpha) {
        float bodyH = size * 0.58f;
        float bodyW = size * 1.22f;
        float nubW = size * 0.09f;
        float radius = bodyH * 0.34f;
        float top = centerY - bodyH / 2f;
        float left = x;
        // outline (dimmed like iOS)
        Paint outline = stroke(color, size * 0.10f);
        outline.setAlpha((int) (255 * dimAlpha));
        rect.set(left, top, left + bodyW, top + bodyH);
        canvas.drawRoundRect(rect, radius, radius, outline);
        // fill
        int fillColor = charging ? 0xFF34C759 : (levelPercent <= 20 ? 0xFFFF3B30 : color);
        float fillFraction = Math.max(0f, Math.min(1f, levelPercent / 100f));
        if (fillFraction > 0.04f) {
            float inset = size * 0.095f;
            float fillW = (bodyW - inset * 2) * fillFraction;
            Paint fill = fill(fillColor);
            rect.set(left + inset, top + inset, left + inset + fillW, top + bodyH - inset);
            canvas.drawRoundRect(rect, radius * 0.72f, radius * 0.72f, fill);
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
        // percent inside (iOS 16 style)
        if (showPercent && percentText != null && percentPaint != null) {
            float tw = percentPaint.measureText(percentText);
            if (tw < bodyW - size * 0.16f) {
                canvas.drawText(percentText, left + (bodyW - tw) / 2f, centerY + percentPaint.getFontMetrics().bottom * 0.72f, percentPaint);
            }
        }
        return bodyW + dp(1) + nubW;
    }
}
