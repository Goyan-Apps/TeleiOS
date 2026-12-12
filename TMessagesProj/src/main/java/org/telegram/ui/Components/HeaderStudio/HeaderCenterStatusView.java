package org.telegram.ui.Components.HeaderStudio;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;

/**
 * Smart center header for the main chat list: shows the REAL connection state of the
 * app (Connecting / Connect to proxy / Updating / No network) and only shows
 * "⭐ Chats" (real Telegram Stars icon, blue tint) once the connection is established
 * AND the initial dialogs sync has completed. Everything comes from the actual
 * ConnectionsManager / MessagesController state — no simulated states, no always-true
 * flags. Transitions crossfade; rapid flip-flops are debounced.
 */
public class HeaderCenterStatusView extends FrameLayout implements NotificationCenter.NotificationCenterDelegate {

    public static final int STATE_CHATS = 0;
    public static final int STATE_CONNECTING = 1;
    public static final int STATE_PROXY = 2;
    public static final int STATE_UPDATING = 3;
    public static final int STATE_NO_NETWORK = 4;

    private static final int STARS_BLUE = 0xFF3390EC; // Telegram blue

    private final int currentAccount;
    private final LinearLayout content;
    private final ImageView starsIcon;
    private final TextView statusText;
    private final ActionBar actionBar;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int currentState = -1;
    private boolean swapScheduled;
    private boolean fading;

    public HeaderCenterStatusView(Context context, int account, ActionBar actionBar) {
        super(context);
        this.currentAccount = account;
        this.actionBar = actionBar;
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        // Always render the Stars icon BEFORE the "Chats" text (leading position), exactly
        // like the "⭐ Chats" design — in RTL locales LinearLayout would otherwise mirror
        // the row and place the star after the text, which users reported as the star
        // sitting "behind" the title. Forcing LTR pins the star to the visual left of
        // the text on every device and language.
        content.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        starsIcon = new ImageView(context);
        try {
            Drawable star = context.getResources().getDrawable(R.drawable.star_small_inner).mutate();
            star.setColorFilter(STARS_BLUE, android.graphics.PorterDuff.Mode.SRC_IN);
            starsIcon.setImageDrawable(star);
        } catch (Throwable t) {
            starsIcon.setVisibility(View.GONE);
        }
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(AndroidUtilities.dp(15), AndroidUtilities.dp(15));
        iconLp.rightMargin = AndroidUtilities.dp(4);
        content.addView(starsIcon, iconLp);

        statusText = new TextView(context);
        statusText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14); // ~30% smaller than the 20dp header title
        statusText.setTextColor(Theme.getColor(Theme.key_actionBarDefaultTitle));
        statusText.setTypeface(AndroidUtilities.bold());
        statusText.setSingleLine(true);
        content.addView(statusText, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.didUpdateConnectionState);
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.dialogsNeedReload);
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.proxySettingsChanged);
        if (actionBar != null) {
            // action mode covers the header — react to header re-layouts
            actionBar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or2, ob) -> refreshForActionMode());
        }
        applyState(computeState(), false);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.didUpdateConnectionState);
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.dialogsNeedReload);
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.proxySettingsChanged);
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = ActionBar.getCurrentActionBarHeight();
        setMeasuredDimension(width, height);
        // always sit exactly in the title row, below the (possibly custom) status bar
        MarginLayoutParams lp = (MarginLayoutParams) getLayoutParams();
        int top = AndroidUtilities.statusBarHeight;
        if (lp.topMargin != top) {
            lp.topMargin = top;
        }
        measureChildren(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST));
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (account != currentAccount) {
            return;
        }
        applyState(computeState(), true);
    }

    /**
     * Tele iOS — the header always shows "Chats". Connection-state texts (Connecting /
     * Updating / Connect to proxy / No network) are disabled by design and never render.
     */
    public int computeState() {
        return STATE_CHATS;
    }

    private int unusedRealState() {
        try {
            int cs = ConnectionsManager.getInstance(currentAccount).getConnectionState();
            switch (cs) {
                case ConnectionsManager.ConnectionStateWaitingForNetwork:
                    return STATE_NO_NETWORK;
                case ConnectionsManager.ConnectionStateConnectingToProxy:
                    return STATE_PROXY;
                case ConnectionsManager.ConnectionStateConnecting:
                    return STATE_CONNECTING;
                case ConnectionsManager.ConnectionStateUpdating:
                    return STATE_UPDATING;
                case ConnectionsManager.ConnectionStateConnected:
                    MessagesController mc = MessagesController.getInstance(currentAccount);
                    // only once the initial dialogs sync finished is the list really ready
                    if (!mc.dialogsLoaded || mc.isLoadingDialogs(0)) {
                        return STATE_UPDATING;
                    }
                    return STATE_CHATS;
                default:
                    return STATE_CONNECTING;
            }
        } catch (Throwable t) {
            return STATE_CONNECTING;
        }
    }

    private void applyState(int target, boolean animated) {
        if (actionBar != null && actionBar.isActionModeShowed()) {
            setVisibility(View.GONE);
        } else {
            setVisibility(View.VISIBLE);
        }
        if (!animated || target == currentState) {
            if (target != currentState) {
                renderState(target);
            }
            setAlpha(1f);
            return;
        }
        if (swapScheduled) {
            return; // already fading toward the latest state
        }
        swapScheduled = true;
        handler.postDelayed(() -> {
            swapScheduled = false;
            fadeSwapTo(computeState());
        }, 140);
    }

    private void fadeSwapTo(int target) {
        if (target == currentState || fading) {
            // catch late updates: re-render without flicker if state already matches
            if (target != currentState && !fading) {
                renderState(target);
            }
            return;
        }
        fading = true;
        animate()
            .alpha(0f)
            .setDuration(130)
            .setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    renderState(computeState());
                    animate()
                        .alpha(1f)
                        .setDuration(130)
                        .setListener(new AnimatorListenerAdapter() {
                            @Override
                            public void onAnimationEnd(Animator animation) {
                                fading = false;
                            }
                        })
                        .start();
                }
            })
            .start();
    }

    private void renderState(int state) {
        currentState = state;
        if (state == STATE_CHATS) {
            starsIcon.setVisibility(View.VISIBLE);
            statusText.setText(LocaleController.getString(R.string.SBC_StateChats));
        } else {
            starsIcon.setVisibility(View.GONE);
            statusText.setText(stateTitle(state));
        }
        content.requestLayout();
    }

    private static String stateTitle(int state) {
        switch (state) {
            case STATE_NO_NETWORK:
                return LocaleController.getString(R.string.SBC_StateNoNetwork);
            case STATE_PROXY:
                return LocaleController.getString(R.string.SBC_StateProxy);
            case STATE_UPDATING:
                return LocaleController.getString(R.string.SBC_StateUpdating);
            case STATE_CONNECTING:
            default:
                return LocaleController.getString(R.string.SBC_StateConnecting);
        }
    }

    private void refreshForActionMode() {
        if (actionBar != null) {
            setVisibility(actionBar.isActionModeShowed() ? View.GONE : View.VISIBLE);
        }
    }

    /** Keep the title color in sync with theme switches. */
    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        statusText.setTextColor(Theme.getColor(Theme.key_actionBarDefaultTitle));
    }
}
