package com.example.broadcastreceiverlogger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

public class MobileDataMonitorService extends Service {
    private static final String CHANNEL_ID = "mobile_data_monitor";
    private static final int NOTIFICATION_ID = 101;
    private static final long CHECK_INTERVAL_MS = 2000L;

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private Handler handler;
    private boolean mobileDataConnected;
    private boolean hasKnownState;

    private final Runnable stateChecker = new Runnable() {
        @Override
        public void run() {
            handleMobileDataState(isMobileDataConnected(), "Mobile data connected", "Mobile data disconnected");
            handler.postDelayed(this, CHECK_INTERVAL_MS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        connectivityManager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        handler = new Handler(Looper.getMainLooper());
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!LogStore.isEnabled(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(NOTIFICATION_ID, buildNotification());
        registerNetworkCallback();
        updateInitialState();
        startPeriodicCheck();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        stopPeriodicCheck();
        unregisterNetworkCallback();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void registerNetworkCallback() {
        if (networkCallback != null || connectivityManager == null) {
            return;
        }

        NetworkRequest request = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                handleMobileDataState(true, "Mobile data connected", "Mobile data disconnected");
            }

            @Override
            public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
                boolean hasMobileInternet = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                        && networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
                handleMobileDataState(hasMobileInternet, "Mobile data connected", "Mobile data disconnected");
            }

            @Override
            public void onLost(Network network) {
                handleMobileDataState(isMobileDataConnected(), "Mobile data connected", "Mobile data disconnected");
            }
        };

        connectivityManager.registerNetworkCallback(request, networkCallback);
    }

    private void unregisterNetworkCallback() {
        if (connectivityManager != null && networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
            networkCallback = null;
        }
    }

    private void updateInitialState() {
        boolean connected = isMobileDataConnected();
        hasKnownState = true;
        mobileDataConnected = connected;
        writeEvent(connected ? "Monitoring started. Mobile data is ON"
                : "Monitoring started. Mobile data is OFF");
    }

    private void handleMobileDataState(boolean connected, String connectedMessage, String disconnectedMessage) {
        if (hasKnownState && mobileDataConnected == connected) {
            return;
        }

        hasKnownState = true;
        mobileDataConnected = connected;
        writeEvent(connected ? connectedMessage : disconnectedMessage);
    }

    private void startPeriodicCheck() {
        handler.removeCallbacks(stateChecker);
        handler.postDelayed(stateChecker, CHECK_INTERVAL_MS);
    }

    private void stopPeriodicCheck() {
        handler.removeCallbacks(stateChecker);
    }

    private boolean isMobileDataConnected() {
        if (connectivityManager == null) {
            return false;
        }

        for (Network network : connectivityManager.getAllNetworks()) {
            NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
            if (capabilities != null
                    && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                    && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return true;
            }
        }
        return false;
    }

    private void writeEvent(String message) {
        LogStore.append(this, message);
        sendBroadcast(new Intent(LogStore.ACTION_LOG_CHANGED).setPackage(getPackageName()));
    }

    private Notification buildNotification() {
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        return builder
                .setContentTitle("Mobile Data Logger")
                .setContentText("Recording mobile data connect and disconnect events")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Mobile data monitor",
                NotificationManager.IMPORTANCE_LOW
        );
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }
}
