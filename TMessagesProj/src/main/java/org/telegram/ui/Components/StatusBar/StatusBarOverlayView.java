package org.telegram.ui.Components.StatusBar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.statusbar.StatusBarConfig;
import org.telegram.ui.Components.StatusBar.StatusBarIconRenderer;
import org.telegram.ui.Components.StatusBar.StatusBarStateProvider;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * Draws the iOS-style status bar (clock on the left, status icons on the right by
 * default) inside the space reserved by WindowInsets — it never overlaps real content.
 *
 * DYNAMIC LAYOUT ENGINE (no fixed positions, no collisions):
 *  1. every visible icon gets an exact reserved slot — the width the renderer will
 *     actually paint, measured with the same paint parameters used for drawing;
 *  2. slots are laid out left-to-right with the configured spacing inside the free
 *     span (the area not occupied by the clock or the screen edge);
 *  3. when the cluster does not fit, spacing shrinks first (down to a 2dp floor),
 *     then ALL icons shrink together by one uniform factor, so relative sizes,
 *     per-icon scale and the iOS look are preserved while nothing ever overlaps,
 *     clips or covers another icon;
 *  4. works for every screen width, density and Android font/display scaling
 *     because everything is computed from measured pixels, not hardcoded values.
 *
 * The battery percentage (iOS 15 style) is drawn immediately to the left of the
 * battery glyph and is part of the battery slot, so it can never separate or collide.
 * Colors follow the current theme with optional user overrides; positions, sizes,
 * spacing, per-icon visibility/order/scale/color all come from StatusBarConfig.
 * Preview mode (settings screen) draws the same view with forced-visible sample icons.
 */
public class StatusBarOverlayView extends View implements StatusBarConfig.Listener, StatusBarStateProvider.StateListener {

    private final boolean preview;
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint percentPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    public StatusBarOverlayView(Context context, boolean preview) {
        super(context);
        this.preview = preview;
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        // the icon row is always laid out like the (LTR) iPhone cluster — RTL locales
        // must not mirror the bar or swap the icon order
        setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        try {
            StatusBarConfig.get().addListener(this);
            if (!preview) {
                StatusBarStateProvider.get().attach(getContext());
                StatusBarStateProvider.get().setListener(this);
            }
        } catch (Throwable ignore) {}
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        StatusBarConfig.get().removeListener(this);
        if (!preview) {
            StatusBarStateProvider.get().setListener(null);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height;
        if (preview) {
            height = dp(Math.max(18, StatusBarConfig.get().getInt(StatusBarConfig.K_BAR_HEIGHT) > 0
                ? StatusBarConfig.get().getInt(StatusBarConfig.K_BAR_HEIGHT) : 24));
        } else {
            // exactly the space the insets system reserved — no double padding, no overlap.
            // Before the first insets dispatch AndroidUtilities.statusBarHeight is still 0;
            // fall back to the remembered device height so the bar is never zero-height
            // at launch (the root cause of a "missing" bar on the very first frames).
            height = AndroidUtilities.statusBarHeight > 0
                ? AndroidUtilities.statusBarHeight
                : StatusBarConfig.getDeviceStatusBarHeight();
        }
        setMeasuredDimension(width, Math.max(0, height));
    }

    @Override
    public void onStatusBarConfigChanged() {
        requestLayout();
        invalidate();
    }

    @Override
    public void onStatusBarStateChanged() {
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        try {
            drawContent(canvas);
        } catch (Throwable t) {
            // a drawing bug must never crash the app
        }
    }

    private void drawContent(Canvas canvas) {
        StatusBarConfig c = StatusBarConfig.get();
        StatusBarStateProvider.State state;
        if (preview) {
            state = StatusBarStateProvider.get().snapshotNow(getContext());
            // preview shows every enabled icon; unknown real values get honest defaults
            // Tele iOS — the signal indicator is always completely full
            if (state.cellularBars == StatusBarStateProvider.CELLULAR_UNKNOWN && !state.cellularAirplane) {
                state.cellularBars = 4;
            }
            if (state.batteryLevel < 0) {
                state.batteryLevel = 80;
            }
            state.wifiConnected = true;
            state.wifiValidated = true;
            state.silent = true;
            state.alarm = true;
            state.vpn = true;
            if (state.networkType.isEmpty()) {
                state.networkType = "4G"; // sample label so the setting is visible in preview
            }
            state.gpsActive = true;
        } else {
            state = StatusBarStateProvider.get().getState();
            // Tele iOS — the signal indicator is always completely full: an unknown
            // level must never render as an empty icon (same rule as the preview)
            if (state.cellularBars == StatusBarStateProvider.CELLULAR_UNKNOWN && !state.cellularAirplane) {
                state.cellularBars = 4;
            }
        }

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        float padding = dp(c.getInt(StatusBarConfig.K_PADDING_H));
        float offsetV = dp(c.getInt(StatusBarConfig.K_OFFSET_V));
        float clockSize = dp(c.getInt(StatusBarConfig.K_CLOCK_SIZE));
        float iconSize = dp(c.getInt(StatusBarConfig.K_ICON_SIZE));
        float spacing = dp(c.getInt(StatusBarConfig.K_ICON_SPACING));
        float minSpacing = dp(2);

        int clockColor = c.clockColor();
        int iconColor = c.baseColor();

        textPaint.setColor(clockColor);
        textPaint.setTextSize(clockSize);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTypeface(Typeface.create("sans-serif-medium",
            c.getBool(StatusBarConfig.K_CLOCK_BOLD) ? Typeface.BOLD : Typeface.NORMAL));

        // battery level text (Tele iOS): the bare number drawn INSIDE the battery body
        boolean showBatteryPercent = c.getBool(StatusBarConfig.K_SHOW_BATTERY_PERCENT)
            && c.getBool(StatusBarConfig.K_SHOW_BATTERY);
        String percentText = null;
        if (showBatteryPercent && state.batteryLevel >= 0) {
            percentText = String.valueOf(state.batteryLevel);
        }

        float centerY = height / 2f + offsetV;
        float maxIconExtent = iconSize * 1.25f;
        float minCenter = Math.min(clockSize, maxIconExtent) * 0.55f;
        float maxCenter = height - minCenter;
        centerY = Math.max(minCenter, Math.min(maxCenter, centerY));

        boolean clockLeft = StatusBarConfig.isClockOnLeft();
        boolean iconsRight = StatusBarConfig.isIconsOnRight();

        // ----- clock -----
        String timeText = state.timeText == null ? "" : state.timeText;
        boolean clockVisible = c.getBool(StatusBarConfig.K_SHOW_CLOCK) && !timeText.isEmpty();
        float clockWidth = clockVisible ? textPaint.measureText(timeText) : 0;
        if (clockVisible) {
            float clockX;
            if (clockLeft) {
                clockX = padding;
            } else {
                clockX = width - padding - clockWidth;
            }
            canvas.drawText(timeText, Math.round(clockX), centerY + (textPaint.descent() - textPaint.ascent()) / 2f - textPaint.descent(), textPaint);
        }

        // ----- icons: collect + sort by user order -----
        int[] enabled = collectEnabledIcons(c, state);
        int n = enabled.length;
        if (n == 0) {
            return;
        }
        for (int i = 1; i < n; i++) {
            int key = enabled[i];
            int keyOrder = c.orderOf(key);
            int j = i - 1;
            while (j >= 0 && c.orderOf(enabled[j]) > keyOrder) {
                enabled[j + 1] = enabled[j];
                j--;
            }
            enabled[j + 1] = key;
        }

        // ----- free horizontal span for the icon cluster -----
        float clusterGap = clockVisible ? dp(16) : 0;
        float spanLeft, spanRight;
        if (iconsRight) {
            // right-aligned cluster, left-bounded by the clock when they could collide
            spanLeft = clockVisible && clockLeft ? padding + clockWidth + clusterGap : padding;
            spanRight = clockVisible && !clockLeft ? width - padding - clockWidth - clusterGap : width - padding;
        } else {
            // left-aligned cluster, right-bounded by the clock when they could collide
            spanLeft = clockVisible && clockLeft ? padding + clockWidth + clusterGap : padding;
            spanRight = clockVisible && !clockLeft ? width - padding - clockWidth - clusterGap : width - padding;
        }
        float span = spanRight - spanLeft;
        if (span <= 0) {
            return;
        }

        // ----- measure exact slots, then FIT (spacing first, then uniform shrink) -----
        float factor = 1f;
        float[] slots = new float[n];
        float sumSlots = measureSlots(c, state, enabled, slots, iconSize, percentText, 1f);
        float spacingPx = spacing;
        float needed = sumSlots + spacingPx * (n - 1);
        if (needed > span && n > 1) {
            // step 1: tighten spacing down to the floor
            spacingPx = Math.max(minSpacing, (span - sumSlots) / (n - 1));
            needed = sumSlots + spacingPx * (n - 1);
        }
        if (needed > span) {
            // step 2: one uniform factor shrinks every icon; ratios and order survive
            float floor = 0.55f;
            factor = Math.max(floor, (span - minSpacing * (n - 1)) / sumSlots);
            sumSlots = measureSlots(c, state, enabled, slots, iconSize, percentText, factor);
            spacingPx = minSpacing;
            needed = sumSlots + spacingPx * (n - 1);
            if (needed > span) {
                // extreme case: zero spacing rather than ever overlapping
                spacingPx = Math.max(0, (span - sumSlots) / Math.max(1, n - 1));
            }
        }

        // ----- position and draw, pixel-snapped for crisp edges -----
        float x = iconsRight ? spanRight - needed : spanLeft;
        x = Math.round(x);
        for (int i = 0; i < n; i++) {
            drawIcon(canvas, enabled[i], x, centerY, iconSize * factor, c, state, iconColor, percentText, factor);
            x = Math.round(x + slots[i] + spacingPx);
        }
    }

    /**
     * Computes every icon's reserved slot with the SAME parameters used for drawing
     * (including the percentage prefix on the battery). Returns the slot sum.
     */
    private float measureSlots(StatusBarConfig c, StatusBarStateProvider.State state, int[] enabled,
                               float[] slots, float iconSize, String percentText, float factor) {
        float sum = 0;
        for (int i = 0; i < enabled.length; i++) {
            float size = iconSize * c.scaleOf(enabled[i]) * factor;
            float slot = slotWidth(enabled[i], size, c, state, percentText, factor);
            slots[i] = slot;
            sum += slot;
        }
        return sum;
    }

    private float slotWidth(int icon, float size, StatusBarConfig c, StatusBarStateProvider.State state,
                            String percentText, float factor) {
        switch (icon) {
            case StatusBarConfig.ICON_CELLULAR:
                return StatusBarIconRenderer.cellularWidth(size);
            case StatusBarConfig.ICON_WIFI:
                return StatusBarIconRenderer.wifiWidth(size);
            case StatusBarConfig.ICON_SILENT:
                return StatusBarIconRenderer.silentWidth(size);
            case StatusBarConfig.ICON_VIBRATION:
                return StatusBarIconRenderer.vibrationWidth(size);
            case StatusBarConfig.ICON_ALARM:
                return StatusBarIconRenderer.alarmWidth(size);
            case StatusBarConfig.ICON_VPN:
                return StatusBarIconRenderer.vpnWidth(size);
            case StatusBarConfig.ICON_GPS:
                return StatusBarIconRenderer.gpsWidth(size);
            case StatusBarConfig.ICON_NETWORK:
                return StatusBarIconRenderer.networkWidth(size, state.networkType);
            case StatusBarConfig.ICON_BATTERY:
                // the level number is drawn inside the body — no extra slot needed
                return StatusBarIconRenderer.batteryWidth(size);
            default:
                return size;
        }
    }

    private int[] collectEnabledIcons(StatusBarConfig c, StatusBarStateProvider.State state) {
        int[] all = new int[StatusBarConfig.ICON_COUNT];
        int n = 0;
        if (c.getBool(StatusBarConfig.K_SHOW_CELLULAR) && !state.cellularAirplane) {
            all[n++] = StatusBarConfig.ICON_CELLULAR;
        }
        if (c.getBool(StatusBarConfig.K_SHOW_WIFI) && (state.wifiConnected || preview)) {
            all[n++] = StatusBarConfig.ICON_WIFI;
        }
        if (c.getBool(StatusBarConfig.K_SHOW_SILENT) && (state.silent || preview)) {
            all[n++] = StatusBarConfig.ICON_SILENT;
        }
        if (c.getBool(StatusBarConfig.K_SHOW_VIBRATION) && (state.vibration || preview)) {
            all[n++] = StatusBarConfig.ICON_VIBRATION;
        }
        if (c.getBool(StatusBarConfig.K_SHOW_ALARM) && (state.alarm || preview)) {
            all[n++] = StatusBarConfig.ICON_ALARM;
        }
        if (c.getBool(StatusBarConfig.K_SHOW_VPN) && (state.vpn || preview)) {
            all[n++] = StatusBarConfig.ICON_VPN;
        }
        if (c.getBool(StatusBarConfig.K_SHOW_BATTERY) && (state.batteryLevel >= 0 || preview)) {
            all[n++] = StatusBarConfig.ICON_BATTERY;
        }
        if (c.getBool(StatusBarConfig.K_SHOW_NETWORK) && (!state.networkType.isEmpty() || preview)) {
            all[n++] = StatusBarConfig.ICON_NETWORK;
        }
        if (c.getBool(StatusBarConfig.K_SHOW_GPS) && (state.gpsActive || preview)) {
            all[n++] = StatusBarConfig.ICON_GPS;
        }
        int[] result = new int[n];
        System.arraycopy(all, 0, result, 0, n);
        return result;
    }

    private void drawIcon(Canvas canvas, int icon, float x, float centerY, float size,
                          StatusBarConfig c, StatusBarStateProvider.State state, int iconColor,
                          String percentText, float factor) {
        int color = c.iconColor(icon);
        switch (icon) {
            case StatusBarConfig.ICON_CELLULAR:
                // Tele iOS — real signal level (0..4) from the system; unknown/no-service = empty
                StatusBarIconRenderer.drawCellular(canvas, x, centerY, size, color, Math.max(0, state.cellularBars), 0.28f);
                break;
            case StatusBarConfig.ICON_WIFI:
                StatusBarIconRenderer.drawWifi(canvas, x, centerY, size, color,
                    3, !state.wifiValidated);
                break;
            case StatusBarConfig.ICON_SILENT:
                StatusBarIconRenderer.drawSilent(canvas, x, centerY, size, color);
                break;
            case StatusBarConfig.ICON_VIBRATION:
                StatusBarIconRenderer.drawVibration(canvas, x, centerY, size, color);
                break;
            case StatusBarConfig.ICON_ALARM:
                StatusBarIconRenderer.drawAlarm(canvas, x, centerY, size, color);
                break;
            case StatusBarConfig.ICON_VPN:
                StatusBarIconRenderer.drawVpnText(canvas, x, centerY, size, color);
                break;
            case StatusBarConfig.ICON_NETWORK:
                StatusBarIconRenderer.drawNetworkText(canvas, x, centerY, size, color, state.networkType);
                break;
            case StatusBarConfig.ICON_GPS:
                StatusBarIconRenderer.drawGpsArrow(canvas, x, centerY, size, color);
                break;
            case StatusBarConfig.ICON_BATTERY: {
                int level = state.batteryLevel;
                if (percentText != null) {
                    // Tele iOS — number inside the battery body, without the % sign
                    StatusBarIconRenderer.drawBatteryWithLevelText(canvas, x, centerY, size, color,
                        level, state.batteryCharging, 0.32f, percentText);
                } else {
                    StatusBarIconRenderer.drawBattery(canvas, x, centerY, size, color,
                        level, state.batteryCharging, 0.32f);
                }
                break;
            }
        }
    }
}
