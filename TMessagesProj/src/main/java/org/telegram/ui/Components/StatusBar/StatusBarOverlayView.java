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
            // exactly the space the insets system reserved — no double padding, no overlap
            height = AndroidUtilities.statusBarHeight;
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
            if (state.cellularBars == StatusBarStateProvider.CELLULAR_UNKNOWN && !state.cellularAirplane) {
                state.cellularBars = 3;
            }
            if (state.batteryLevel < 0) {
                state.batteryLevel = 80;
            }
            state.wifiConnected = true;
            state.wifiValidated = true;
            state.silent = true;
            state.alarm = true;
            state.vpn = true;
        } else {
            state = StatusBarStateProvider.get().getState();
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

        int clockColor = c.clockColor();
        int iconColor = c.baseColor();

        textPaint.setColor(clockColor);
        textPaint.setTextSize(clockSize);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        textPaint.setFakeBoldText(true);

        float centerY = height / 2f + offsetV;
        float minCenter = iconSize * 0.62f;
        float maxCenter = height - iconSize * 0.62f;
        centerY = Math.max(minCenter, Math.min(maxCenter, centerY));

        boolean clockLeft = StatusBarConfig.isClockOnLeft();
        boolean iconsRight = StatusBarConfig.isIconsOnRight();

        // ----- clock -----
        String timeText = state.timeText == null ? "" : state.timeText;
        if (c.getBool(StatusBarConfig.K_SHOW_CLOCK) && !timeText.isEmpty()) {
            float tw = textPaint.measureText(timeText);
            if (clockLeft) {
                canvas.drawText(timeText, padding, centerY + clockSize * 0.35f, textPaint);
            } else {
                canvas.drawText(timeText, width - padding - tw, centerY + clockSize * 0.35f, textPaint);
            }
        }

        // ----- icons, sorted by user order, drawn outward from the edge -----
        int[] enabled = collectEnabledIcons(c, state);
        if (enabled.length == 0) {
            return;
        }
        // sort ascending by configured order
        for (int i = 1; i < enabled.length; i++) {
            int key = enabled[i];
            int keyOrder = c.orderOf(key);
            int j = i - 1;
            while (j >= 0 && c.orderOf(enabled[j]) > keyOrder) {
                enabled[j + 1] = enabled[j];
                j--;
            }
            enabled[j + 1] = key;
        }

        float[] widths = new float[enabled.length];
        float total = 0;
        for (int i = 0; i < enabled.length; i++) {
            widths[i] = measureWidth(enabled[i], iconSize, c);
            total += widths[i];
        }
        total += spacing * (enabled.length - 1);

        float x;
        if (iconsRight) {
            float startX = width - padding - total;
            if (clockLeft) {
                // avoid drawing over the clock on narrow screens
                float clockEnd = c.getBool(StatusBarConfig.K_SHOW_CLOCK) && !timeText.isEmpty()
                    ? padding + textPaint.measureText(timeText) + dp(12) : padding;
                startX = Math.max(startX, clockEnd);
            }
            x = startX;
        } else {
            x = padding;
        }

        percentPaint.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < enabled.length; i++) {
            drawIcon(canvas, enabled[i], x, centerY, iconSize, c, state, clockColor, iconColor);
            if (iconsRight) {
                x += widths[i] + spacing;
            } else {
                x += widths[i] + spacing;
            }
        }
    }

    private int[] collectEnabledIcons(StatusBarConfig c, StatusBarStateProvider.State state) {
        int[] all = new int[7];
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
        int[] result = new int[n];
        System.arraycopy(all, 0, result, 0, n);
        return result;
    }

    private float measureWidth(int icon, float iconSize, StatusBarConfig c) {
        float size = iconSize * c.scaleOf(icon);
        switch (icon) {
            case StatusBarConfig.ICON_CELLULAR:
                float barW = size / 4.6f;
                return 4 * barW + 3 * barW * 0.55f;
            case StatusBarConfig.ICON_WIFI:
            case StatusBarConfig.ICON_SILENT:
            case StatusBarConfig.ICON_VIBRATION:
            case StatusBarConfig.ICON_ALARM:
                return size;
            case StatusBarConfig.ICON_VPN:
                textPaint.setTextSize(size * 0.72f);
                float w = textPaint.measureText("VPN");
                textPaint.setTextSize(dp(c.getInt(StatusBarConfig.K_CLOCK_SIZE)));
                return w;
            case StatusBarConfig.ICON_BATTERY:
                float bodyW = size * 1.22f;
                return bodyW + dp(1) + size * 0.09f;
            default:
                return size;
        }
    }

    private void drawIcon(Canvas canvas, int icon, float x, float centerY, float iconSize,
                          StatusBarConfig c, StatusBarStateProvider.State state, int clockColor, int iconColor) {
        int color = c.iconColor(icon);
        float scale = c.scaleOf(icon);
        switch (icon) {
            case StatusBarConfig.ICON_CELLULAR:
                StatusBarIconRenderer.drawCellular(canvas, x, centerY, iconSize * scale, color,
                    state.cellularBars, 0.28f);
                break;
            case StatusBarConfig.ICON_WIFI:
                StatusBarIconRenderer.drawWifi(canvas, x, centerY, iconSize * scale, color,
                    state.wifiValidated ? 3 : 1, !state.wifiValidated);
                break;
            case StatusBarConfig.ICON_SILENT:
                StatusBarIconRenderer.drawSilent(canvas, x, centerY, iconSize * scale, color);
                break;
            case StatusBarConfig.ICON_VIBRATION:
                StatusBarIconRenderer.drawVibration(canvas, x, centerY, iconSize * scale, color);
                break;
            case StatusBarConfig.ICON_ALARM:
                StatusBarIconRenderer.drawAlarm(canvas, x, centerY, iconSize * scale, color);
                break;
            case StatusBarConfig.ICON_VPN:
                StatusBarIconRenderer.drawVpnText(canvas, x, centerY, iconSize * scale * 0.62f, color,
                    Typeface.create("sans-serif-medium", Typeface.BOLD));
                break;
            case StatusBarConfig.ICON_BATTERY: {
                int level = state.batteryLevel;
                boolean showPercent = c.getBool(StatusBarConfig.K_SHOW_BATTERY_PERCENT);
                float bodyH = iconSize * scale * 0.58f;
                percentPaint.setColor(contrastPercentColor(c, iconColor, level));
                percentPaint.setTextSize(bodyH * 0.62f);
                percentPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                percentPaint.setFakeBoldText(true);
                StatusBarIconRenderer.drawBattery(canvas, x, centerY, iconSize * scale, color,
                    level, state.batteryCharging, showPercent,
                    showPercent ? String.valueOf(level) : null, percentPaint, 0.32f);
                break;
            }
        }
    }

    private int contrastPercentColor(StatusBarConfig c, int iconColor, int level) {
        // over the green/red fill the iOS percentage is white; otherwise it matches the icon color
        if (level >= 0 && (level > 62)) {
            int bg = StatusBarConfig.isDarkTheme() ? 0xFF000000 : 0xFFFFFFFF;
            return bg;
        }
        return iconColor;
    }
}
