package org.telegram.ui.Components.StatusBar;

import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telephony.PhoneStateListener;
import android.telephony.SignalStrength;
import android.telephony.ServiceState;
import android.telephony.TelephonyManager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Collects REAL device state for the iOS status bar: clock, cellular signal,
 * Wi-Fi connectivity/validation, ringer mode, next alarm, VPN transport and battery.
 *
 * Honesty rules enforced here:
 *  - cellular signal falls back to "unknown" (-1) when the platform does not let us
 *    read it (no READ_PHONE_STATE grant) — never rendered as a full signal;
 *  - Wi-Fi is only "connected" when ConnectivityManager reports an actual
 *    TRANSPORT_WIFI network, with a separate "validated" (has internet) flag;
 *  - VPN comes from TRANSPORT_VPN network availability, not from any setting;
 *  - alarm comes from AlarmManager.getNextAlarmClock(), hidden when null.
 *
 * Receivers and callbacks are registered once on the application context and only
 * notify when the state actually changed (no per-frame work).
 */
public final class StatusBarStateProvider {

    public static final int CELLULAR_UNKNOWN = -1;

    public static class State {
        public String timeText = "";
        public int cellularBars = CELLULAR_UNKNOWN; // 0..4 filled bars, -1 unknown
        public boolean cellularAirplane;
        public boolean cellularNoService;
        public boolean wifiConnected;
        public boolean wifiValidated;
        public boolean silent;
        public boolean vibration;
        public boolean alarm;
        public boolean vpn;
        public int batteryLevel = -1; // 0..100, -1 unknown
        public boolean batteryCharging;
        public boolean batteryFull;

        public boolean sameAs(State o) {
            return o != null
                && timeText.equals(o.timeText)
                && cellularBars == o.cellularBars
                && cellularAirplane == o.cellularAirplane
                && cellularNoService == o.cellularNoService
                && wifiConnected == o.wifiConnected
                && wifiValidated == o.wifiValidated
                && silent == o.silent
                && vibration == o.vibration
                && alarm == o.alarm
                && vpn == o.vpn
                && batteryLevel == o.batteryLevel
                && batteryCharging == o.batteryCharging
                && batteryFull == o.batteryFull;
        }

        public State copy() {
            State s = new State();
            s.timeText = timeText;
            s.cellularBars = cellularBars;
            s.cellularAirplane = cellularAirplane;
            s.cellularNoService = cellularNoService;
            s.wifiConnected = wifiConnected;
            s.wifiValidated = wifiValidated;
            s.silent = silent;
            s.vibration = vibration;
            s.alarm = alarm;
            s.vpn = vpn;
            s.batteryLevel = batteryLevel;
            s.batteryCharging = batteryCharging;
            s.batteryFull = batteryFull;
            return s;
        }
    }

    public interface StateListener {
        void onStatusBarStateChanged();
    }

    private static final StatusBarStateProvider instance = new StatusBarStateProvider();

    public static StatusBarStateProvider get() {
        return instance;
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Context appContext;
    private boolean attached;
    private StateListener listener;

    private final State current = new State();
    private State lastNotified;

    private SimpleDateFormat clockFormat;
    private String clockPattern = "";

    // cellular
    private TelephonyManager telephonyManager;
    private PhoneStateListener signalListener;
    private PhoneStateListener serviceListener;
    private boolean cellularSignalKnown;
    private int signalLevel = 0;
    private boolean serviceInService;

    // network
    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback wifiCallback;
    private ConnectivityManager.NetworkCallback vpnCallback;

    private final Runnable notifyRunnable = this::notifyChanged;

    private StatusBarStateProvider() {}

    public void setListener(StateListener l) {
        listener = l;
    }

    public State getState() {
        return current;
    }

    /** One-shot synchronous snapshot (used by the settings preview). */
    public State snapshotNow(Context context) {
        attach(context);
        updateClock();
        updateBattery(context, null);
        updateRinger();
        updateAlarm();
        updateAirplane();
        return current.copy();
    }

    public synchronized void attach(Context context) {
        if (attached || context == null) {
            if (attached) {
                updateClock();
            }
            return;
        }
        appContext = context.getApplicationContext();
        attached = true;
        try {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_TIME_TICK);
            filter.addAction(Intent.ACTION_TIME_CHANGED);
            filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
            filter.addAction(Intent.ACTION_LOCALE_CHANGED);
            filter.addAction(Intent.ACTION_DATE_CHANGED);
            filter.addAction(Intent.ACTION_BATTERY_CHANGED);
            filter.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED);
            filter.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
            if (Build.VERSION.SDK_INT >= 21) {
                filter.addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED);
            }
            appContext.registerReceiver(receiver, filter);
        } catch (Throwable t) {
            // receiver registration is best-effort
        }
        registerCellular();
        registerNetworkCallbacks();
        updateClock();
        updateBattery(appContext, null);
        updateRinger();
        updateAlarm();
        updateAirplane();
    }

    public synchronized void detach() {
        if (!attached) {
            return;
        }
        attached = false;
        try {
            appContext.unregisterReceiver(receiver);
        } catch (Throwable ignore) {}
        try {
            if (telephonyManager != null && signalListener != null) {
                telephonyManager.listen(signalListener, PhoneStateListener.LISTEN_NONE);
            }
        } catch (Throwable ignore) {}
        try {
            if (telephonyManager != null && serviceListener != null) {
                telephonyManager.listen(serviceListener, PhoneStateListener.LISTEN_NONE);
            }
        } catch (Throwable ignore) {}
        try {
            if (connectivityManager != null && wifiCallback != null) {
                connectivityManager.unregisterNetworkCallback(wifiCallback);
            }
        } catch (Throwable ignore) {}
        try {
            if (connectivityManager != null && vpnCallback != null) {
                connectivityManager.unregisterNetworkCallback(vpnCallback);
            }
        } catch (Throwable ignore) {}
        wifiCallback = null;
        vpnCallback = null;
        signalListener = null;
        serviceListener = null;
        telephonyManager = null;
        connectivityManager = null;
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            if (Intent.ACTION_TIME_TICK.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action) || Intent.ACTION_LOCALE_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)) {
                updateClock();
                notifyChanged();
            } else if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                updateBattery(context, intent);
                notifyChanged();
            } else if (Intent.ACTION_AIRPLANE_MODE_CHANGED.equals(action)) {
                updateAirplane();
                notifyChanged();
            } else if (AudioManager.RINGER_MODE_CHANGED_ACTION.equals(action)) {
                updateRinger();
                notifyChanged();
            } else if (AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED.equals(action)) {
                updateAlarm();
                notifyChanged();
            }
        }
    };

    private void registerCellular() {
        try {
            telephonyManager = (TelephonyManager) appContext.getSystemService(Context.TELEPHONY_SERVICE);
            if (telephonyManager == null) {
                return;
            }
            signalListener = new PhoneStateListener() {
                @Override
                public void onSignalStrengthsChanged(SignalStrength signalStrength) {
                    if (signalStrength == null) {
                        return;
                    }
                    try {
                        int level = signalStrength.getLevel(); // 0..4
                        cellularSignalKnown = level >= 0 && level <= 4;
                        signalLevel = cellularSignalKnown ? level : 0;
                    } catch (Throwable t) {
                        cellularSignalKnown = false;
                    }
                    updateCellular();
                    mainHandler.removeCallbacks(notifyRunnable);
                    mainHandler.post(notifyRunnable);
                }
            };
            // LISTEN_SIGNAL_STRENGTHS does not require a runtime permission;
            // wrap anyway so a vendor quirk can never crash the app.
            telephonyManager.listen(signalListener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS);
            serviceListener = new PhoneStateListener() {
                @Override
                public void onServiceStateChanged(ServiceState serviceState) {
                    serviceInService = serviceState != null && serviceState.getState() == ServiceState.STATE_IN_SERVICE;
                    updateCellular();
                    mainHandler.removeCallbacks(notifyRunnable);
                    mainHandler.post(notifyRunnable);
                }
            };
            try {
                telephonyManager.listen(serviceListener, PhoneStateListener.LISTEN_SERVICE_STATE);
            } catch (Throwable t) {
                // READ_PHONE_STATE not granted — service state stays unknown, honest fallback below
                serviceListener = null;
            }
        } catch (Throwable t) {
            cellularSignalKnown = false;
        }
    }

    private void registerNetworkCallbacks() {
        try {
            connectivityManager = (ConnectivityManager) appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (connectivityManager == null) {
                return;
            }
            wifiCallback = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    mainHandler.post(() -> {
                        current.wifiConnected = true;
                        notifyChanged();
                    });
                }

                @Override
                public void onCapabilitiesChanged(Network network, NetworkCapabilities capabilities) {
                    boolean validated = capabilities != null
                        && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                    mainHandler.post(() -> {
                        current.wifiConnected = true;
                        current.wifiValidated = validated;
                        notifyChanged();
                    });
                }

                @Override
                public void onLost(Network network) {
                    mainHandler.post(() -> {
                        current.wifiConnected = hasWifiNetworkNow();
                        current.wifiValidated = current.wifiConnected && current.wifiValidated;
                        notifyChanged();
                    });
                }
            };
            NetworkRequest wifiRequest = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
            connectivityManager.registerNetworkCallback(wifiRequest, wifiCallback);

            vpnCallback = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    mainHandler.post(() -> {
                        current.vpn = true;
                        notifyChanged();
                    });
                }

                @Override
                public void onLost(Network network) {
                    mainHandler.post(() -> {
                        current.vpn = hasVpnNetworkNow();
                        notifyChanged();
                    });
                }
            };
            NetworkRequest vpnRequest = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                .build();
            connectivityManager.registerNetworkCallback(vpnRequest, vpnCallback);

            // initial synchronous state
            current.wifiConnected = hasWifiNetworkNow();
            current.wifiValidated = current.wifiConnected && isWifiValidatedNow();
            current.vpn = hasVpnNetworkNow();
        } catch (Throwable t) {
            // connectivity callbacks are best-effort
        }
    }

    private boolean hasWifiNetworkNow() {
        try {
            if (connectivityManager == null) {
                return false;
            }
            Network[] networks = connectivityManager.getAllNetworks();
            for (Network network : networks) {
                NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(network);
                if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    && network != null && connectivityManager.getNetworkInfo(network) != null
                    && connectivityManager.getNetworkInfo(network).isConnectedOrConnecting()) {
                    return true;
                }
            }
        } catch (Throwable ignore) {}
        return false;
    }

    private boolean isWifiValidatedNow() {
        try {
            if (connectivityManager == null) {
                return false;
            }
            Network[] networks = connectivityManager.getAllNetworks();
            for (Network network : networks) {
                NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(network);
                if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                }
            }
        } catch (Throwable ignore) {}
        return false;
    }

    private boolean hasVpnNetworkNow() {
        try {
            if (connectivityManager == null) {
                return false;
            }
            Network[] networks = connectivityManager.getAllNetworks();
            for (Network network : networks) {
                NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(network);
                if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                    return true;
                }
            }
        } catch (Throwable ignore) {}
        return false;
    }

    private void updateClock() {
        try {
            boolean is24 = LocaleController.is24HourFormat;
            String pattern = is24 ? "HH:mm" : "h:mm";
            if (!pattern.equals(clockPattern) || clockFormat == null) {
                clockPattern = pattern;
                clockFormat = new SimpleDateFormat(pattern, Locale.getDefault());
            }
            current.timeText = clockFormat.format(new Date(System.currentTimeMillis()));
        } catch (Throwable t) {
            current.timeText = "";
        }
    }

    private void updateBattery(Context context, Intent intent) {
        try {
            if (intent == null) {
                IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
                intent = appContext.registerReceiver(null, filter); // sticky
            }
            if (intent == null) {
                current.batteryLevel = -1;
                return;
            }
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            if (level >= 0 && scale > 0) {
                current.batteryLevel = Math.min(100, Math.round(level * 100f / scale));
            }
            current.batteryCharging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
            current.batteryFull = status == BatteryManager.BATTERY_STATUS_FULL;
        } catch (Throwable t) {
            current.batteryLevel = -1;
        }
    }

    private void updateRinger() {
        try {
            AudioManager audio = (AudioManager) appContext.getSystemService(Context.AUDIO_SERVICE);
            if (audio == null) {
                current.silent = false;
                current.vibration = false;
                return;
            }
            int mode = audio.getRingerMode();
            current.silent = mode == AudioManager.RINGER_MODE_SILENT;
            current.vibration = mode == AudioManager.RINGER_MODE_VIBRATE;
        } catch (Throwable t) {
            current.silent = false;
            current.vibration = false;
        }
    }

    private void updateAlarm() {
        try {
            AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
            current.alarm = alarmManager != null && Build.VERSION.SDK_INT >= 21
                && alarmManager.getNextAlarmClock() != null;
        } catch (Throwable t) {
            current.alarm = false;
        }
    }

    private void updateAirplane() {
        try {
            int mode = Settings.Global.getInt(appContext.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0);
            current.cellularAirplane = mode != 0;
        } catch (Throwable t) {
            current.cellularAirplane = false;
        }
        updateCellular();
    }

    private void updateCellular() {
        try {
            if (current.cellularAirplane) {
                current.cellularNoService = false;
                current.cellularBars = CELLULAR_UNKNOWN;
                return;
            }
            boolean simReady = telephonyManager == null
                || telephonyManager.getSimState() != TelephonyManager.SIM_STATE_ABSENT;
            if (!simReady) {
                current.cellularNoService = true;
                current.cellularBars = 0;
                return;
            }
            current.cellularNoService = telephonyManager != null && serviceListener != null && !serviceInService;
            if (current.cellularNoService) {
                current.cellularBars = 0;
            } else {
                current.cellularBars = cellularSignalKnown ? signalLevel : CELLULAR_UNKNOWN;
            }
        } catch (Throwable t) {
            current.cellularBars = CELLULAR_UNKNOWN;
        }
    }

    private void notifyChanged() {
        if (lastNotified != null && lastNotified.sameAs(current)) {
            return;
        }
        lastNotified = current.copy();
        StateListener l = listener;
        if (l != null) {
            try {
                l.onStatusBarStateChanged();
            } catch (Throwable t) {
                // never crash from a listener
            }
        }
    }
}
