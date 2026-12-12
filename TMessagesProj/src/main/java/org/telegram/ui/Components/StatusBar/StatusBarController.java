package org.telegram.ui.Components.StatusBar;

import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.statusbar.StatusBarConfig;
import org.telegram.ui.LaunchActivity;

/**
 * Wires the custom iOS status bar into LaunchActivity:
 *  - hides the Android system status bar while the feature is enabled;
 *  - adds StatusBarOverlayView into the activity root, on top of everything,
 *    sized exactly to the region reserved by WindowInsets (see
 *    StatusBarConfig.applyCustomTopInset — the single insets hook);
 *  - hides itself when another component (photo viewer, story recorder…) goes
 *    fullscreen so system chrome and our chrome never show together;
 *  - restores the Android status bar instantly when the feature is disabled;
 *  - any unexpected error auto-disables the feature instead of crashing.
 */
public final class StatusBarController implements StatusBarConfig.Listener {

    private static StatusBarController instance;

    public static StatusBarController get() {
        if (instance == null) {
            synchronized (StatusBarController.class) {
                if (instance == null) {
                    instance = new StatusBarController();
                }
            }
        }
        return instance;
    }

    private LaunchActivity activity;
    private StatusBarOverlayView overlay;
    private boolean systemBarHidden;
    private View.OnSystemUiVisibilityChangeListener externalFullscreenListener;
    /**
     * Timestamp of the last bar-visibility change WE performed. Hiding the system bar
     * through WindowInsetsController (API 30+) makes the system translate the new insets
     * state back into the legacy systemUiVisibility and dispatch a change event that
     * contains SYSTEM_UI_FLAG_FULLSCREEN — exactly what a PhotoViewer-style external
     * fullscreen request also produces. Without this window the controller interpreted
     * its OWN hide as an external fullscreen and hid the freshly installed overlay,
     * which made the custom bar disappear at every launch and only reappear after a
     * Studio toggle re-ran apply(). Events inside this window are our own echoes.
     */
    private long ownChangeAtMs;
    private static final long OWN_CHANGE_SUPPRESS_MS = 450;
    private Runnable pendingHideRunnable;

    private StatusBarController() {}

    public void attach(LaunchActivity launchActivity) {
        activity = launchActivity;
        StatusBarConfig.get().addListener(this);
        try {
            apply(false);
        } catch (Throwable t) {
            FileLog.e(t);
            disableAfterError();
        }
    }

    public void detach(LaunchActivity launchActivity) {
        if (activity != launchActivity) {
            return;
        }
        try {
            removeOverlay();
            showSystemBar();
        } catch (Throwable ignore) {}
        StatusBarConfig.get().removeListener(this);
        StatusBarStateProvider.get().detach();
        activity = null;
    }

    private void apply(boolean fromResume) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (!StatusBarConfig.get().getBool(StatusBarConfig.K_ENABLED)) {
            removeOverlay();
            showSystemBar();
            return;
        }
        installOverlay();
        hideSystemBar(fromResume);
        installExternalFullscreenListener();
    }

    private void installOverlay() {
        if (overlay != null) {
            // a stale view can survive while the window content is rebuilt (theme/config
            // change): re-attach it whenever it is no longer inside THIS window's content
            if (overlay.getParent() instanceof FrameLayout
                    && overlay.getRootView() == activity.getWindow().getDecorView()) {
                updateOverlayVisibility();
                return;
            }
            try {
                ((FrameLayout) overlay.getParent()).removeView(overlay);
            } catch (Throwable ignore) {}
            overlay = null;
        }
        // android.R.id.content hosts the activity root; adding there puts the overlay
        // above every fragment container, bulletin and tab overlay.
        View content = activity.getWindow().getDecorView().findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) {
            // the content view can briefly be unavailable at the very start of onCreate:
            // retry as soon as it exists instead of silently giving up for the session
            scheduleInstallRetry();
            return;
        }
        FrameLayout root = (FrameLayout) content;
        overlay = new StatusBarOverlayView(activity, false);
        root.addView(overlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            android.view.Gravity.TOP));
        overlay.bringToFront();
        updateOverlayVisibility();
        overlay.post(this::updateOverlayVisibility);
    }

    /** Tele iOS — cold-launch guarantee: the bar renders on every launch, no Studio toggle needed. */
    private void scheduleInstallRetry() {
        try {
            activity.getWindow().getDecorView().postDelayed(() -> {
                if (activity == null || activity.isFinishing() || overlay != null) {
                    return;
                }
                if (!StatusBarConfig.get().getBool(StatusBarConfig.K_ENABLED)) {
                    return;
                }
                try {
                    installOverlay();
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            }, 120);
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    /**
     * Shows the overlay unless an external component (photo viewer, story recorder…)
     * currently requests fullscreen — decided from the CURRENT legacy systemUiVisibility
     * state, never from change events, so re-asserting visibility during config changes
     * or resumes can never fight an active fullscreen surface.
     */
    private void updateOverlayVisibility() {
        if (overlay == null) {
            return;
        }
        boolean externalFullscreen = isExternalFullscreenActive();
        if (overlay.getVisibility() != (externalFullscreen ? View.GONE : View.VISIBLE)) {
            overlay.setVisibility(externalFullscreen ? View.GONE : View.VISIBLE);
        }
    }

    private boolean isExternalFullscreenActive() {
        if (activity == null) {
            return false;
        }
        try {
            int vis = activity.getWindow().getDecorView().getSystemUiVisibility();
            return (vis & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0
                || (vis & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private void removeOverlay() {
        if (overlay == null) {
            return;
        }
        try {
            ((FrameLayout) overlay.getParent()).removeView(overlay);
        } catch (Throwable ignore) {}
        overlay = null;
    }

    /**
     * @param force true when re-asserting after resume: the system may have re-shown
     *              the real status bar while backgrounded, so the hide is re-issued
     *              even if we believe it is already hidden. Regular config changes
     *              keep the guard to avoid needless insets churn.
     */
    private void hideSystemBar(boolean force) {
        if (!force && systemBarHidden) {
            return;
        }
        final Window window = activity.getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            final View decor = window.getDecorView();
            if (pendingHideRunnable != null) {
                decor.removeCallbacks(pendingHideRunnable);
            }
            // On first install the overlay must be visible immediately; the system bar
            // is dismissed right after, without a visible gap.
            pendingHideRunnable = () -> {
                try {
                    android.view.WindowInsetsController controller = window.getInsetsController();
                    if (controller != null) {
                        ownChangeAtMs = android.os.SystemClock.elapsedRealtime();
                        controller.hide(WindowInsets.Type.statusBars());
                        systemBarHidden = true;
                    }
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            };
            decor.postDelayed(pendingHideRunnable, 120);
        } else {
            ownChangeAtMs = android.os.SystemClock.elapsedRealtime();
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            systemBarHidden = true;
        }
    }

    private void showSystemBar() {
        if (!systemBarHidden) {
            return;
        }
        systemBarHidden = false;
        final Window window = activity.getWindow();
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                if (pendingHideRunnable != null) {
                    window.getDecorView().removeCallbacks(pendingHideRunnable);
                    pendingHideRunnable = null;
                }
                android.view.WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    ownChangeAtMs = android.os.SystemClock.elapsedRealtime();
                    controller.show(WindowInsets.Type.statusBars());
                }
            } else {
                ownChangeAtMs = android.os.SystemClock.elapsedRealtime();
                window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            }
        } catch (Throwable ignore) {}
    }

    /**
     * PhotoViewer / StoryRecorder / GroupCall request fullscreen through the legacy
     * systemUiVisibility flags — hide our overlay while those are active.
     * Events that are merely the system's echo of OUR OWN hide()/show() are recognized
     * by the timestamp window and never treated as external fullscreen requests.
     */
    private void installExternalFullscreenListener() {
        if (externalFullscreenListener != null) {
            return;
        }
        final View decor = activity.getWindow().getDecorView();
        externalFullscreenListener = visibility -> {
            try {
                if (overlay == null) {
                    return;
                }
                if (android.os.SystemClock.elapsedRealtime() - ownChangeAtMs < OWN_CHANGE_SUPPRESS_MS) {
                    // echo of our own bar-visibility change: our overlay must stay shown
                    updateOverlayVisibility();
                    return;
                }
                boolean externalFullscreen = (visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0
                    || (visibility & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) != 0;
                if (overlay.getVisibility() != (externalFullscreen ? View.GONE : View.VISIBLE)) {
                    overlay.setVisibility(externalFullscreen ? View.GONE : View.VISIBLE);
                }
            } catch (Throwable ignore) {}
        };
        decor.setOnSystemUiVisibilityChangeListener(externalFullscreenListener);
    }

    /**
     * Re-asserts the whole feature when the activity resumes: the system (or another
     * app surface such as a permission dialog) may have re-shown the real status bar
     * while we were backgrounded, and the overlay may have been torn down implicitly.
     * This makes the custom bar recover after returning from the background without
     * any user interaction.
     */
    public void onLaunchActivityResumed() {
        LaunchActivity current = activity;
        if (current == null || current.isFinishing()) {
            return;
        }
        try {
            apply(true);
        } catch (Throwable t) {
            FileLog.e(t);
            disableAfterError();
        }
    }

    private void disableAfterError() {
        try {
            StatusBarConfig.get().setBool(StatusBarConfig.K_ENABLED, false);
        } catch (Throwable t) {
            try {
                removeOverlay();
                showSystemBar();
            } catch (Throwable ignore) {}
        }
    }

    @Override
    public void onStatusBarConfigChanged() {
        if (activity == null) {
            return;
        }
        try {
            apply(false);
        } catch (Throwable t) {
            FileLog.e(t);
            disableAfterError();
        }
    }
}
