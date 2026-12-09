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

    private StatusBarController() {}

    public void attach(LaunchActivity launchActivity) {
        activity = launchActivity;
        StatusBarConfig.get().addListener(this);
        try {
            apply();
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

    private void apply() {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (!StatusBarConfig.get().getBool(StatusBarConfig.K_ENABLED)) {
            removeOverlay();
            showSystemBar();
            return;
        }
        installOverlay();
        hideSystemBar();
        installExternalFullscreenListener();
    }

    private void installOverlay() {
        if (overlay != null) {
            overlay.setVisibility(View.VISIBLE);
            return;
        }
        // android.R.id.content hosts the activity root; adding there puts the overlay
        // above every fragment container, bulletin and tab overlay.
        FrameLayout root = (FrameLayout) activity.getWindow().getDecorView().findViewById(android.R.id.content);
        if (root == null) {
            return;
        }
        overlay = new StatusBarOverlayView(activity, false);
        root.addView(overlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            android.view.Gravity.TOP));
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

    private void hideSystemBar() {
        if (systemBarHidden) {
            return;
        }
        final Window window = activity.getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            final View decor = window.getDecorView();
            decor.postDelayed(() -> {
                try {
                    android.view.WindowInsetsController controller = window.getInsetsController();
                    if (controller != null) {
                        controller.hide(WindowInsets.Type.statusBars());
                        systemBarHidden = true;
                    }
                } catch (Throwable t) {
                    FileLog.e(t);
                }
            }, 120);
        } else {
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
                android.view.WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    controller.show(WindowInsets.Type.statusBars());
                }
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            }
        } catch (Throwable ignore) {}
    }

    /**
     * PhotoViewer / StoryRecorder / GroupCall request fullscreen through the legacy
     * systemUiVisibility flags — hide our overlay while those are active.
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
                boolean externalFullscreen = (visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0
                    || (visibility & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) != 0;
                overlay.setVisibility(externalFullscreen ? View.GONE : View.VISIBLE);
            } catch (Throwable ignore) {}
        };
        decor.setOnSystemUiVisibilityChangeListener(externalFullscreenListener);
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
            apply();
        } catch (Throwable t) {
            FileLog.e(t);
            disableAfterError();
        }
    }
}
