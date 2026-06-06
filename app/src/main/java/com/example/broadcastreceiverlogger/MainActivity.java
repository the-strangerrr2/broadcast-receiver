package com.example.broadcastreceiverlogger;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView statusText;
    private TextView logText;
    private Button toggleButton;

    private final BroadcastReceiver logReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshUi();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        logText = findViewById(R.id.logText);
        toggleButton = findViewById(R.id.toggleButton);

        toggleButton.setOnClickListener(view -> {
            if (LogStore.isEnabled(this)) {
                stopMonitoring();
            } else {
                startMonitoring();
            }
            refreshUi();
        });

        askNotificationPermission();
        refreshUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(LogStore.ACTION_LOG_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(logReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(logReceiver, filter);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        unregisterReceiver(logReceiver);
    }

    private void startMonitoring() {
        LogStore.setEnabled(this, true);
        Intent intent = new Intent(this, MobileDataMonitorService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void stopMonitoring() {
        LogStore.setEnabled(this, false);
        stopService(new Intent(this, MobileDataMonitorService.class));
        LogStore.append(this, "Monitoring stopped");
        sendBroadcast(new Intent(LogStore.ACTION_LOG_CHANGED).setPackage(getPackageName()));
    }

    private void refreshUi() {
        boolean enabled = LogStore.isEnabled(this);
        statusText.setText(enabled ? "Service is ON" : "Service is OFF");
        toggleButton.setText(enabled ? "Turn service OFF" : "Turn service ON");

        String log = LogStore.getLog(this);
        logText.setText(log.isEmpty() ? "No events yet." : log);
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
        }
    }
}
