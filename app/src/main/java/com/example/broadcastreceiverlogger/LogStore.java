package com.example.broadcastreceiverlogger;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class LogStore {
    static final String ACTION_LOG_CHANGED = "com.example.broadcastreceiverlogger.LOG_CHANGED";

    private static final String PREFS = "mobile_data_logger";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_LOG = "log";
    private static final int MAX_LOG_CHARS = 12000;

    private LogStore() {
    }

    static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false);
    }

    static void setEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    static String getLog(Context context) {
        return prefs(context).getString(KEY_LOG, "");
    }

    static void append(Context context, String message) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        String line = timestamp + " - " + message + "\n";
        String oldLog = getLog(context);
        String newLog = line + oldLog;
        if (newLog.length() > MAX_LOG_CHARS) {
            newLog = newLog.substring(0, MAX_LOG_CHARS);
        }
        prefs(context).edit().putString(KEY_LOG, newLog).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
