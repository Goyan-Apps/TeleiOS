package org.telegram.ui.Components.HeaderStudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.mainheader.MainHeaderConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProviderBuilder;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * Tele iOS — Main Chat List Header: two independent floating liquid glass capsules
 * over the dialogs list.
 *
 *  - leading capsule: Edit button (real Telegram edit action, configurable text)
 *  - trailing capsule: Stories + New Chat icons (real Telegram actions, user assets)
 *
 * Material: real blur sampling through the chat header glass pipeline
 * (BlurredBackgroundDrawableViewFactory) when attached to the dialogs screen, a
 * software blurred snapshot in the customizer preview. Tint, border, highlight and
 * shadow are drawn by this view itself so every MainHeaderConfig slider applies
 * live, in both themes, and persists through MainHeaderConfig (SharedPreferences).
 *
 * Empty header areas pass all touches through to the dialogs list underneath; only
 * the capsule areas (plus their optional touch expansion) are interactive.
 */
public class MainHeaderCapsulesView extends FrameLayout implements MainHeaderConfig.Listener {

    public interface Delegate {
        void onEditClicked();

        default boolean onEditLongPressed() {
            return false;
        }
        void onStoriesClicked();
        void onNewChatClicked();
    }

    private final BlurredBackgroundDrawableViewFactory glassFactory;
    private final Theme.ResourcesProvider resourcesProvider;
    private final boolean previewMode;

    private final GlassCapsuleView leadingCapsule;   // Edit (left in LTR, right in RTL)
    private final GlassCapsuleView trailingCapsule;  // Stories + New Chat

    private Delegate delegate;
    private final RectF touchRect = new RectF();
    private final RectF shadowRect = new RectF();
    // the top inset used by the last layout — when the real one arrives (cold start:
    // the first layout can run while AndroidUtilities.statusBarHeight is still 0 and
    // the capsules would fly to the very top), re-layout immediately
    private int usedTopInset = -1;

    /** Simulated status bar height for the customizer preview strip (real one on the main screen). */
    public int previewStatusBarHeight;

    public MainHeaderCapsulesView(Context context, BlurredBackgroundDrawableViewFactory factory, Theme.ResourcesProvider resourcesProvider, boolean previewMode) {
        super(context);
        this.glassFactory = factory;
        this.resourcesProvider = resourcesProvider;
        this.previewMode = previewMode;
        this.previewStatusBarHeight = dp(24);
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);

        leadingCapsule = new GlassCapsuleView(context, GlassCapsuleMode.TEXT);
        trailingCapsule = new GlassCapsuleView(context, GlassCapsuleMode.ICONS);
        addView(leadingCapsule);
        addView(trailingCapsule);

        applyConfig();
        MainHeaderConfig.get().addListener(this);
    }

    public void setDelegate(Delegate delegate) {
        this.delegate = delegate;
    }

    /** Only the customizer preview uses this: the fake dialogs list to sample behind the glass. */
    public void setPreviewSource(View source) {
        leadingCapsule.previewSource = source;
        trailingCapsule.previewSource = source;
    }

    public GlassCapsuleView getLeadingCapsule() {
        return leadingCapsule;
    }

    public GlassCapsuleView getTrailingCapsule() {
        return trailingCapsule;
    }

    public void release() {
        MainHeaderConfig.get().removeListener(this);
    }

    @Override
    public void onMainHeaderConfigChanged() {
        applyConfig();
    }

    // =============================================================================================
    // config application
    // =============================================================================================

    public void applyConfig() {
        MainHeaderConfig c = MainHeaderConfig.get();
        boolean l = c.getBool(MainHeaderConfig.K_L_ENABLED);
        boolean r = c.getBool(MainHeaderConfig.K_R_ENABLED);
        boolean dark = Theme.isCurrentThemeDark();

        leadingCapsule.setVisibility(l ? VISIBLE : GONE);
        trailingCapsule.setVisibility(r ? VISIBLE : GONE);

        if (l) {
            if (leadingCapsule.glassDrawable == null && glassFactory != null) {
                leadingCapsule.setupGlass(glassFactory, resourcesProvider);
            }
            leadingCapsule.applyConfig(
                c.getInt(MainHeaderConfig.K_L_WIDTH),
                c.getInt(MainHeaderConfig.K_L_HEIGHT),
                c.getInt(MainHeaderConfig.K_L_RADIUS),
                c.getInt(MainHeaderConfig.K_L_PAD),
                dark ? c.getInt(MainHeaderConfig.K_L_TINT_DARK) : c.getInt(MainHeaderConfig.K_L_TINT_LIGHT),
                c.getInt(MainHeaderConfig.K_L_BG_OPACITY),
                c.getInt(MainHeaderConfig.K_L_BLUR),
                c.getInt(MainHeaderConfig.K_L_BORDER_OPACITY),
                c.getInt(MainHeaderConfig.K_L_BORDER_WIDTH),
                c.getInt(MainHeaderConfig.K_L_SHADOW),
                c.getInt(MainHeaderConfig.K_L_HIGHLIGHT),
                c.getInt(MainHeaderConfig.K_L_TOUCH));
            leadingCapsule.setText(c.editText(), c.getInt(MainHeaderConfig.K_L_TEXT_SIZE));
        }
        if (r) {
            if (trailingCapsule.glassDrawable == null && glassFactory != null) {
                trailingCapsule.setupGlass(glassFactory, resourcesProvider);
            }
            trailingCapsule.applyConfig(
                c.getInt(MainHeaderConfig.K_R_WIDTH),
                c.getInt(MainHeaderConfig.K_R_HEIGHT),
                c.getInt(MainHeaderConfig.K_R_RADIUS),
                c.getInt(MainHeaderConfig.K_R_PAD),
                dark ? c.getInt(MainHeaderConfig.K_R_TINT_DARK) : c.getInt(MainHeaderConfig.K_R_TINT_LIGHT),
                c.getInt(MainHeaderConfig.K_R_BG_OPACITY),
                c.getInt(MainHeaderConfig.K_R_BLUR),
                c.getInt(MainHeaderConfig.K_R_BORDER_OPACITY),
                c.getInt(MainHeaderConfig.K_R_BORDER_WIDTH),
                c.getInt(MainHeaderConfig.K_R_SHADOW),
                c.getInt(MainHeaderConfig.K_R_HIGHLIGHT),
                c.getInt(MainHeaderConfig.K_R_TOUCH));
            trailingCapsule.setIcons(
                c.getInt(MainHeaderConfig.K_R_STORY_SIZE),
                c.getInt(MainHeaderConfig.K_R_CHAT_SIZE),
                c.getInt(MainHeaderConfig.K_R_SPACING));
        }

        requestLayout();
        invalidate();
    }

    // =============================================================================================
    // layout: leading/trailing anchoring, RTL aware, gap clamped
    // =============================================================================================

    private boolean isRtl() {
        return getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    }

    private int topInset() {
        return previewMode ? previewStatusBarHeight : AndroidUtilities.statusBarHeight;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec));
        int specH = MeasureSpec.makeMeasureSpec(Math.max(dp(20), getMeasuredHeight()), MeasureSpec.AT_MOST);
        if (leadingCapsule.getVisibility() == VISIBLE) {
            leadingCapsule.measure(MeasureSpec.makeMeasureSpec(getMeasuredWidth(), MeasureSpec.AT_MOST), specH);
        }
        if (trailingCapsule.getVisibility() == VISIBLE) {
            trailingCapsule.measure(MeasureSpec.makeMeasureSpec(getMeasuredWidth(), MeasureSpec.AT_MOST), specH);
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        MainHeaderConfig c = MainHeaderConfig.get();

        final int width = getMeasuredWidth();
        final int height = getMeasuredHeight();
        if (width == 0) {
            return;
        }

        final int edge = dp(c.getInt(MainHeaderConfig.K_EDGE_INSET));
        final int gap = dp(c.getInt(MainHeaderConfig.K_GAP));
        final boolean rtl = isRtl();

        int leadW = leadingCapsule.getVisibility() == VISIBLE ? Math.max(0, leadingCapsule.getMeasuredWidth()) : 0;
        int leadH = leadingCapsule.getVisibility() == VISIBLE ? Math.max(0, leadingCapsule.getMeasuredHeight()) : 0;
        int trailW = trailingCapsule.getVisibility() == VISIBLE ? Math.max(0, trailingCapsule.getMeasuredWidth()) : 0;
        int trailH = trailingCapsule.getVisibility() == VISIBLE ? Math.max(0, trailingCapsule.getMeasuredHeight()) : 0;

        // horizontal anchors: the leading capsule sits at the leading edge, the trailing
        // capsule at the trailing edge, each pushed further inboard by its own X offset.
        // All offsets are measured from their own screen edge, so the geometry is written
        // in absolute screen coordinates and RTL simply swaps which capsule owns which edge.
        int leadFixed, trailFixed;
        int leadX = dp(c.getInt(MainHeaderConfig.K_L_X));
        int trailX = dp(c.getInt(MainHeaderConfig.K_R_X));
        if (!rtl) {
            leadFixed = edge + leadX;                     // distance from the left edge
            trailFixed = width - edge - trailW - trailX;  // distance from the right edge
        } else {
            leadFixed = width - edge - leadW - leadX;     // distance from the right edge
            trailFixed = edge + trailX;                   // distance from the left edge
        }

        // the two capsules stay independent — but they must never overlap; keep the
        // configured gap between them when the geometry would collide
        if (leadW > 0 && trailW > 0) {
            if (!rtl) {
                if (trailFixed < leadFixed + leadW + gap) {
                    trailFixed = Math.min(width - edge - trailW, leadFixed + leadW + gap);
                }
            } else {
                if (leadFixed < trailFixed + trailW + gap) {
                    leadFixed = Math.min(width - edge - leadW, trailFixed + trailW + gap);
                }
            }
        }
        trailFixed = Math.max(0, Math.min(trailFixed, width - trailW));
        leadFixed = Math.max(0, Math.min(leadFixed, width - leadW));

        int baseTop = topInset() + dp(c.getInt(MainHeaderConfig.K_OFFSET_V));
        int leadY = dp(c.getInt(MainHeaderConfig.K_L_Y));
        int trailY = dp(c.getInt(MainHeaderConfig.K_R_Y));
        int leadTop = Math.max(0, Math.min(baseTop + leadY, height - leadH));
        int trailTop = Math.max(0, Math.min(baseTop + trailY, height - trailH));

        if (leadingCapsule.getVisibility() == VISIBLE && leadW > 0) {
            leadingCapsule.layout(leadFixed, leadTop, leadFixed + leadW, leadTop + leadH);
            leadingCapsule.updateOutline();
        }
        if (trailingCapsule.getVisibility() == VISIBLE && trailW > 0) {
            trailingCapsule.layout(trailFixed, trailTop, trailFixed + trailW, trailTop + trailH);
            trailingCapsule.updateOutline();
        }
        usedTopInset = topInset();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!previewMode) {
            post(() -> {
                if (isAttachedToWindow() && AndroidUtilities.statusBarHeight != usedTopInset) {
                    requestLayout();
                }
            });
        }
    }

    // =============================================================================================
    // touches: capsules (expanded by the touch-area setting) only — the rest passes through
    // =============================================================================================

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        MainHeaderConfig c = MainHeaderConfig.get();
        if (leadingCapsule.getVisibility() == VISIBLE
            && forwardTouch(leadingCapsule, ev, dp(c.getInt(MainHeaderConfig.K_L_TOUCH)))) {
            return true;
        }
        if (trailingCapsule.getVisibility() == VISIBLE
            && forwardTouch(trailingCapsule, ev, dp(c.getInt(MainHeaderConfig.K_R_TOUCH)))) {
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    private boolean forwardTouch(GlassCapsuleView capsule, MotionEvent event, int expandPx) {
        touchRect.set(
            capsule.getLeft() - expandPx,
            capsule.getTop() - expandPx,
            capsule.getRight() + expandPx,
            capsule.getBottom() + expandPx);
        if (!touchRect.contains(event.getX(), event.getY())) {
            return false;
        }
        MotionEvent transformed = MotionEvent.obtain(event);
        transformed.offsetLocation(-capsule.getLeft(), -capsule.getTop());
        try {
            return capsule.dispatchTouchEvent(transformed);
        } finally {
            transformed.recycle();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        // Tele iOS — cold-start self-heal: if the layout ran while the real status bar
        // inset was still unknown (0), re-layout as soon as it is known so the capsules
        // never stay parked at the very top of the screen
        if (!previewMode && isAttachedToWindow()) {
            int inset = AndroidUtilities.statusBarHeight;
            int wantedHeight = inset + MainHeaderConfig.headerAreaHeightPx();
            if (inset != usedTopInset || (getLayoutParams() != null && getLayoutParams().height != wantedHeight)) {
                usedTopInset = inset;
                ViewGroup.LayoutParams lp = getLayoutParams();
                if (lp != null && lp.height != wantedHeight) {
                    lp.height = wantedHeight;
                    setLayoutParams(lp);
                }
                requestLayout();
            }
        }
        // soft drop shadows behind each capsule (intensity configurable, 0 = off)
        if (leadingCapsule.getVisibility() == VISIBLE) {
            drawCapsuleShadow(canvas, leadingCapsule, MainHeaderConfig.K_L_SHADOW);
        }
        if (trailingCapsule.getVisibility() == VISIBLE) {
            drawCapsuleShadow(canvas, trailingCapsule, MainHeaderConfig.K_R_SHADOW);
        }
        super.dispatchDraw(canvas);
    }

    private void drawCapsuleShadow(Canvas canvas, GlassCapsuleView capsule, String shadowKey) {
        int intensity = MainHeaderConfig.get().getInt(shadowKey);
        if (intensity <= 0) {
            return;
        }
        int radius = capsule.cornerRadiusPx;
        boolean dark = Theme.isCurrentThemeDark();
        final float baseAlpha = (intensity / 100f) * (dark ? 0.55f : 0.30f);
        final int steps = 6;
        for (int i = steps; i >= 1; i--) {
            float inflate = dp(i * 1.15f);
            shadowRect.set(
                capsule.getLeft() - inflate,
                capsule.getTop() + inflate * 0.55f,
                capsule.getRight() + inflate,
                capsule.getBottom() + inflate * 1.35f);
            int alpha = (int) (255 * baseAlpha * (1f - (float) i / (steps + 1)));
            capsule.shadowPaint.setColor(Color.argb(Math.min(alpha, 255), 0, 0, 0));
            canvas.drawRoundRect(shadowRect, radius + inflate, radius + inflate, capsule.shadowPaint);
        }
    }

    // =============================================================================================
    // one glass capsule
    // =============================================================================================

    public enum GlassCapsuleMode { TEXT, ICONS }

    public class GlassCapsuleView extends FrameLayout {

        private final GlassCapsuleMode mode;
        private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF bounds = new RectF();

        private BlurredBackgroundDrawable glassDrawable;
        private View previewSource;
        private Bitmap previewBitmap;
        private boolean previewBitmapDirty = true;

        private TextView textView;
        private ImageView storyIcon;
        private ImageView chatIcon;

        private boolean holdFired; // nax — Tele iOS: 3s hold fired, consume the follow-up click
        private final Runnable holdOpenHiddenChats = () -> { // nax — Tele iOS: 3s hold opens hidden chats
            holdFired = true;
            if (delegate != null) {
                delegate.onEditLongPressed();
            }
        };

        int cornerRadiusPx;
        private int heightPx;
        private int fixedWidthDp;
        private int padPx;
        private int tintArgb;           // 0 = auto theme veil
        private int bgOpacity;          // 0..100
        private int blurStrength;       // 0..100
        private int borderOpacity;      // 0..100
        private int borderWidth;        // dp
        private int highlightIntensity; // 0..100
        private boolean wrapWidth;
        private boolean lastDark;

        GlassCapsuleView(Context context, GlassCapsuleMode mode) {
            super(context);
            this.mode = mode;
            setWillNotDraw(false);
            setClipChildren(false);
            setClipToPadding(false);
            if (mode == GlassCapsuleMode.TEXT) {
                textView = new TextView(context);
                textView.setIncludeFontPadding(false);
                textView.setGravity(Gravity.CENTER);
                textView.setSingleLine(true);
                addView(textView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
                setOnClickListener(v -> {
                    if (holdFired) { // Tele iOS — 3s hold already handled this gesture
                        holdFired = false;
                        return;
                    }
                    if (delegate != null) {
                        delegate.onEditClicked();
                    }
                });
                // Tele iOS — hold the Edit capsule for 3 seconds to open hidden chats;
                // a short tap keeps the normal Edit behaviour (the touch listener
                // returns false so regular press/click handling is untouched, and a
                // scroll cancels the hold via ACTION_CANCEL from the parent)
                setOnTouchListener((v, event) -> {
                    switch (event.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            postDelayed(holdOpenHiddenChats, 3000);
                            break;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            removeCallbacks(holdOpenHiddenChats);
                            break;
                    }
                    return false;
                });
            } else {
                storyIcon = new ImageView(context);
                storyIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                storyIcon.setImageResource(R.drawable.ic_ios_add_story);
                addView(storyIcon);
                chatIcon = new ImageView(context);
                chatIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                chatIcon.setImageResource(R.drawable.ic_ios_new_chat);
                addView(chatIcon);
                storyIcon.setOnClickListener(v -> {
                    if (delegate != null) {
                        delegate.onStoriesClicked();
                    }
                });
                chatIcon.setOnClickListener(v -> {
                    if (delegate != null) {
                        delegate.onNewChatClicked();
                    }
                });
                storyIcon.setContentDescription(getContext().getString(R.string.MH_Stories));
                chatIcon.setContentDescription(getContext().getString(R.string.NewMessageTitle));
            }
            setClickable(true);
            setFocusable(true);
        }

        void setupGlass(BlurredBackgroundDrawableViewFactory factory, Theme.ResourcesProvider provider) {
            try {
                BlurredBackgroundProviderBuilder builder = new BlurredBackgroundProviderBuilder(provider)
                    .setBackgroundColor((r, isDark) -> 0x00000000)
                    .setStrokeColorTop(0, 0)
                    .setStrokeColorBottom(0, 0)
                    .setShadowColor(0, 0)
                    .setShadowLayer(0, 0, 0)
                    .setStrokeWidth(0, 0);
                glassDrawable = factory.create(this, builder.build());
                glassDrawable.setAlpha((int) (255 * 0.72f));
                setBackground(glassDrawable);
            } catch (Throwable t) {
                glassDrawable = null;
                setBackground(null);
            }
        }

        void applyConfig(int widthDp, int heightDp, int radiusDp, int padDp,
                         int tint, int bgOpacityPercent, int blurPercent, int borderPercent,
                         int borderWidthDp, int shadowIntensity, int highlightPercent, int touchDp) {
            applyConfig(widthDp, heightDp, radiusDp, padDp, tint, bgOpacityPercent, blurPercent,
                borderPercent, borderWidthDp, shadowIntensity, highlightPercent, touchDp, true);
        }

        void applyConfig(int widthDp, int heightDp, int radiusDp, int padDp,
                         int tint, int bgOpacityPercent, int blurPercent, int borderPercent,
                         int borderWidthDp, int shadowIntensity, int highlightPercent, int touchDp,
                         boolean needsLayout) {
            final boolean dark = Theme.isCurrentThemeDark();
            lastDark = dark;

            fixedWidthDp = widthDp;
            heightPx = dp(Math.max(20, heightDp));
            cornerRadiusPx = dp(Math.min(radiusDp, heightDp / 2f));
            padPx = dp(padDp);
            tintArgb = tint;
            bgOpacity = Math.max(0, Math.min(100, bgOpacityPercent));
            blurStrength = Math.max(0, Math.min(100, blurPercent));
            borderOpacity = Math.max(0, Math.min(100, borderPercent));
            borderWidth = Math.max(0, borderWidthDp);
            highlightIntensity = Math.max(0, Math.min(100, highlightPercent));
            wrapWidth = widthDp <= 0;

            // glass sampling visibility follows the background opacity slider directly
            if (glassDrawable != null) {
                glassDrawable.setAlpha((int) (255 * (bgOpacity / 100f)));
                glassDrawable.setRadius(cornerRadiusPx);
            }
            if (previewMode) {
                previewBitmapDirty = true;
            } else {
                previewBitmap = null;
            }

            int contentColor = dark ? 0xFFFFFFFF : 0xF2171718;
            if (textView != null) {
                textView.setTextColor(contentColor);
            }
            if (storyIcon != null) {
                storyIcon.setColorFilter(contentColor, PorterDuff.Mode.SRC_IN);
            }
            if (chatIcon != null) {
                chatIcon.setColorFilter(contentColor, PorterDuff.Mode.SRC_IN);
            }

            if (needsLayout) {
                requestLayout();
            }
            invalidate();
        }

        void setText(String text, int sizeDp) {
            if (textView != null) {
                textView.setText(text);
                textView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, Math.max(9, sizeDp));
            }
        }

        void setIcons(int storySizeDp, int chatSizeDp, int spacingDp) {
            if (storyIcon != null && chatIcon != null) {
                LayoutParams lp = (LayoutParams) storyIcon.getLayoutParams();
                lp.width = dp(storySizeDp);
                lp.height = dp(storySizeDp);
                lp.rightMargin = dp(spacingDp) / 2;
                lp.leftMargin = 0;
                storyIcon.setLayoutParams(lp);

                LayoutParams lp2 = (LayoutParams) chatIcon.getLayoutParams();
                lp2.width = dp(chatSizeDp);
                lp2.height = dp(chatSizeDp);
                lp2.leftMargin = dp(spacingDp) / 2;
                lp2.rightMargin = 0;
                chatIcon.setLayoutParams(lp2);
            }
            requestLayout();
            invalidate();
        }

        void updateOutline() {
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), cornerRadiusPx);
                }
            });
            setClipToOutline(true);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int h = heightPx > 0 ? heightPx : dp(36);
            int w;
            if (wrapWidth) {
                int content;
                if (mode == GlassCapsuleMode.TEXT) {
                    textView.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                    content = textView.getMeasuredWidth() + padPx * 2;
                } else {
                    int storyW = storyIcon != null ? storyIcon.getLayoutParams().width : dp(20);
                    int chatW = chatIcon != null ? chatIcon.getLayoutParams().width : dp(20);
                    int spacing = (storyIcon != null && chatIcon != null)
                        ? ((MarginLayoutParams) storyIcon.getLayoutParams()).rightMargin
                        + ((MarginLayoutParams) chatIcon.getLayoutParams()).leftMargin
                        : dp(18);
                    content = storyW + chatW + spacing + padPx * 2;
                }
                w = Math.max(dp(44), content);
            } else {
                w = dp(fixedWidthDp);
            }
            setMeasuredDimension(w, h);

            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child == textView) {
                    child.measure(
                        MeasureSpec.makeMeasureSpec(Math.max(0, w - padPx * 2), MeasureSpec.UNSPECIFIED),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                } else {
                    LayoutParams lp = (LayoutParams) child.getLayoutParams();
                    child.measure(
                        MeasureSpec.makeMeasureSpec(Math.max(1, lp.width), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(Math.max(1, lp.height), MeasureSpec.EXACTLY));
                }
            }
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            final int w = right - left;
            final int h = bottom - top;
            if (mode == GlassCapsuleMode.TEXT) {
                if (textView != null) {
                    int tw = textView.getMeasuredWidth();
                    int th = textView.getMeasuredHeight();
                    int l = (w - tw) / 2;
                    int t = (h - th) / 2;
                    textView.layout(l, t, l + tw, t + th);
                }
            } else {
                int storyW = storyIcon != null ? storyIcon.getMeasuredWidth() : 0;
                int storyH = storyIcon != null ? storyIcon.getMeasuredHeight() : 0;
                int chatW = chatIcon != null ? chatIcon.getMeasuredWidth() : 0;
                int chatH = chatIcon != null ? chatIcon.getMeasuredHeight() : 0;
                int spacing = 0;
                if (storyIcon != null && chatIcon != null) {
                    spacing = ((MarginLayoutParams) storyIcon.getLayoutParams()).rightMargin
                        + ((MarginLayoutParams) chatIcon.getLayoutParams()).leftMargin;
                }
                int total = storyW + spacing + chatW;
                int x = (w - total) / 2;
                if (storyIcon != null) {
                    int y = (h - storyH) / 2;
                    storyIcon.layout(x, y, x + storyW, y + storyH);
                    x += storyW + spacing;
                }
                if (chatIcon != null) {
                    int y = (h - chatH) / 2;
                    chatIcon.layout(x, y, x + chatW, y + chatH);
                }
            }
            previewBitmapDirty = true;
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            final boolean dark = Theme.isCurrentThemeDark();
            if (dark != lastDark) {
                // theme flipped without a config change — refresh the material colors
                MainHeaderConfig c = MainHeaderConfig.get();
                if (mode == GlassCapsuleMode.TEXT) {
                    applyConfig(
                        c.getInt(MainHeaderConfig.K_L_WIDTH), c.getInt(MainHeaderConfig.K_L_HEIGHT),
                        c.getInt(MainHeaderConfig.K_L_RADIUS), c.getInt(MainHeaderConfig.K_L_PAD),
                        dark ? c.getInt(MainHeaderConfig.K_L_TINT_DARK) : c.getInt(MainHeaderConfig.K_L_TINT_LIGHT),
                        c.getInt(MainHeaderConfig.K_L_BG_OPACITY), c.getInt(MainHeaderConfig.K_L_BLUR),
                        c.getInt(MainHeaderConfig.K_L_BORDER_OPACITY), c.getInt(MainHeaderConfig.K_L_BORDER_WIDTH),
                        c.getInt(MainHeaderConfig.K_L_SHADOW), c.getInt(MainHeaderConfig.K_L_HIGHLIGHT),
                        c.getInt(MainHeaderConfig.K_L_TOUCH), false);
                    setText(c.editText(), c.getInt(MainHeaderConfig.K_L_TEXT_SIZE));
                } else {
                    applyConfig(
                        c.getInt(MainHeaderConfig.K_R_WIDTH), c.getInt(MainHeaderConfig.K_R_HEIGHT),
                        c.getInt(MainHeaderConfig.K_R_RADIUS), c.getInt(MainHeaderConfig.K_R_PAD),
                        dark ? c.getInt(MainHeaderConfig.K_R_TINT_DARK) : c.getInt(MainHeaderConfig.K_R_TINT_LIGHT),
                        c.getInt(MainHeaderConfig.K_R_BG_OPACITY), c.getInt(MainHeaderConfig.K_R_BLUR),
                        c.getInt(MainHeaderConfig.K_R_BORDER_OPACITY), c.getInt(MainHeaderConfig.K_R_BORDER_WIDTH),
                        c.getInt(MainHeaderConfig.K_R_SHADOW), c.getInt(MainHeaderConfig.K_R_HIGHLIGHT),
                        c.getInt(MainHeaderConfig.K_R_TOUCH), false);
                    setIcons(c.getInt(MainHeaderConfig.K_R_STORY_SIZE), c.getInt(MainHeaderConfig.K_R_CHAT_SIZE),
                        c.getInt(MainHeaderConfig.K_R_SPACING));
                }
            }

            bounds.set(0, 0, getWidth(), getHeight());
            clipPath.reset();
            clipPath.addRoundRect(bounds, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW);

            final int save = canvas.save();
            canvas.clipPath(clipPath);

            if (previewMode && previewSource != null && glassDrawable == null) {
                drawPreviewBlur(canvas);
            }

            // tint veil — the configured glass color; the blur slider drives how milky it reads
            int baseColor = tintArgb != 0 ? tintArgb : (dark ? 0xFF202124 : 0xFFFBFBFD);
            float veilAlpha = (blurStrength / 100f) * 0.82f * (bgOpacity / 100f);
            tintPaint.setColor(Color.argb((int) (255 * veilAlpha), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor)));
            canvas.drawRect(bounds, tintPaint);

            super.dispatchDraw(canvas);

            // glossy top highlight
            if (highlightIntensity > 0) {
                float hl = highlightIntensity / 100f * (isPressed() ? 0.95f : 0.6f);
                highlightPaint.setShader(new LinearGradient(0, 0, 0, getHeight() * 0.55f,
                    Color.argb((int) (255 * hl * 0.85f), 255, 255, 255),
                    Color.argb((int) (255 * hl * 0.10f), 255, 255, 255), Shader.TileMode.CLAMP));
                canvas.drawRect(bounds, highlightPaint);
            }

            // border
            if (borderOpacity > 0 && borderWidth > 0) {
                float strokeW = dp(borderWidth);
                int alpha = (int) (255 * (borderOpacity / 100f));
                borderPaint.setStyle(Paint.Style.STROKE);
                borderPaint.setStrokeWidth(strokeW);
                borderPaint.setColor(Color.argb(alpha, 255, 255, 255));
                float inset = strokeW / 2f;
                canvas.drawRoundRect(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset,
                    Math.max(0, cornerRadiusPx - inset), Math.max(0, cornerRadiusPx - inset), borderPaint);
                borderInnerPaint.setStyle(Paint.Style.STROKE);
                borderInnerPaint.setStrokeWidth(Math.max(1f, strokeW * 0.6f));
                borderInnerPaint.setColor(dark ? Color.argb(alpha / 3, 0, 0, 0) : Color.argb(alpha / 4, 0, 0, 0));
                float inset2 = strokeW + inset;
                canvas.drawRoundRect(bounds.left + inset2, bounds.top + inset2, bounds.right - inset2, bounds.bottom - inset2,
                    Math.max(0, cornerRadiusPx - inset2), Math.max(0, cornerRadiusPx - inset2), borderInnerPaint);
            }

            canvas.restoreToCount(save);
        }

        // ---- preview-only software blur of the fake dialogs list -------------------------

        private void drawPreviewBlur(Canvas canvas) {
            if (previewSource == null || previewSource.getWidth() == 0 || previewSource.getHeight() == 0) {
                return;
            }
            if (previewBitmapDirty || previewBitmap == null) {
                try {
                    int down = 8;
                    int srcW = previewSource.getWidth() / down;
                    int srcH = previewSource.getHeight() / down;
                    if (srcW <= 0 || srcH <= 0) {
                        return;
                    }
                    Bitmap small = Bitmap.createBitmap(srcW, srcH, Bitmap.Config.ARGB_8888);
                    Canvas smallCanvas = new Canvas(small);
                    smallCanvas.scale(1f / down, 1f / down);
                    previewSource.draw(smallCanvas);
                    previewBitmap = stackBlur(small, Math.max(2, blurStrength / 12 + 2));
                    previewBitmapDirty = false;
                } catch (Throwable ignore) {
                    return;
                }
            }
            if (previewBitmap == null) {
                return;
            }
            // map the capsule rect into the preview source coordinates and draw that region
            int[] thisLoc = new int[2];
            int[] srcLoc = new int[2];
            getLocationOnScreen(thisLoc);
            previewSource.getLocationOnScreen(srcLoc);
            float srcX = (thisLoc[0] - srcLoc[0]) / (float) previewSource.getWidth() * previewBitmap.getWidth();
            float srcY = (thisLoc[1] - srcLoc[1]) / (float) previewSource.getHeight() * previewBitmap.getHeight();
            float drawW = getWidth() / (float) previewSource.getWidth() * previewBitmap.getWidth();
            float drawH = getHeight() / (float) previewSource.getHeight() * previewBitmap.getHeight();
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            p.setAlpha((int) (255 * (bgOpacity / 100f)));
            canvas.drawBitmap(previewBitmap,
                new android.graphics.Rect(
                    (int) Math.max(0, srcX), (int) Math.max(0, srcY),
                    (int) Math.min(previewBitmap.getWidth(), srcX + drawW),
                    (int) Math.min(previewBitmap.getHeight(), srcY + drawH)),
                bounds, p);
        }

        private static Bitmap stackBlur(Bitmap src, int radius) {
            int w = src.getWidth();
            int h = src.getHeight();
            int[] pixels = new int[w * h];
            src.getPixels(pixels, 0, w, 0, 0, w, h);
            int[] temp = new int[w * h];
            for (int pass = 0; pass < 3; pass++) {
                boxBlurHorizontal(pixels, temp, w, h, radius);
                boxBlurVertical(temp, pixels, w, h, radius);
            }
            src.setPixels(pixels, 0, w, 0, 0, w, h);
            return src;
        }

        private static void boxBlurHorizontal(int[] src, int[] dst, int w, int h, int radius) {
            for (int y = 0; y < h; y++) {
                int a = 0, r = 0, g = 0, b = 0;
                for (int x = -radius; x <= radius; x++) {
                    int cx = Math.max(0, Math.min(w - 1, x));
                    int p = src[y * w + cx];
                    a += (p >>> 24); r += (p >> 16) & 0xFF; g += (p >> 8) & 0xFF; b += p & 0xFF;
                }
                int count = radius * 2 + 1;
                for (int x = 0; x < w; x++) {
                    dst[y * w + x] = (a / count << 24) | (r / count << 16) | (g / count << 8) | (b / count);
                    int out = Math.max(0, x - radius);
                    int in = Math.min(w - 1, x + radius + 1);
                    int po = src[y * w + out];
                    int pi = src[y * w + in];
                    a += ((pi >>> 24) - (po >>> 24));
                    r += (((pi >> 16) & 0xFF) - ((po >> 16) & 0xFF));
                    g += (((pi >> 8) & 0xFF) - ((po >> 8) & 0xFF));
                    b += ((pi & 0xFF) - (po & 0xFF));
                }
            }
        }

        private static void boxBlurVertical(int[] src, int[] dst, int w, int h, int radius) {
            for (int x = 0; x < w; x++) {
                int a = 0, r = 0, g = 0, b = 0;
                for (int y = -radius; y <= radius; y++) {
                    int cy = Math.max(0, Math.min(h - 1, y));
                    int p = src[cy * w + x];
                    a += (p >>> 24); r += (p >> 16) & 0xFF; g += (p >> 8) & 0xFF; b += p & 0xFF;
                }
                int count = radius * 2 + 1;
                for (int y = 0; y < h; y++) {
                    dst[y * w + x] = (a / count << 24) | (r / count << 16) | (g / count << 8) | (b / count);
                    int out = Math.max(0, y - radius);
                    int in = Math.min(h - 1, y + radius + 1);
                    int po = src[out * w + x];
                    int pi = src[in * w + x];
                    a += ((pi >>> 24) - (po >>> 24));
                    r += (((pi >> 16) & 0xFF) - ((po >> 16) & 0xFF));
                    g += (((pi >> 8) & 0xFF) - ((po >> 8) & 0xFF));
                    b += ((pi & 0xFF) - (po & 0xFF));
                }
            }
        }
    }
}
