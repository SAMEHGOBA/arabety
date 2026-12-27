package com.sam.arabety;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.sam.arabety.backup.Backup;
import com.sam.arabety.data.Prefs;
import com.sam.arabety.notify.Notifications;
import com.sam.arabety.notify.ReminderWorker;
import com.sam.arabety.util.Crash;

import java.util.concurrent.TimeUnit;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Crash.install(this);
        Prefs.init(this);
        applyTheme();
        Notifications.createChannel(this);
        scheduleWorker();
        Backup.onAppStart(this);
    }

    public void applyTheme() {
        int mode = Prefs.getInt("theme_mode", 0);
        int m = mode == 1 ? AppCompatDelegate.MODE_NIGHT_NO
                : mode == 2 ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        AppCompatDelegate.setDefaultNightMode(m);
    }

    private void scheduleWorker() {
        try {
            PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(ReminderWorker.class, 1, TimeUnit.DAYS)
                    .setConstraints(new Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                            .build())
                    .build();
            WorkManager.getInstance(this)
                    .enqueueUniquePeriodicWork("arabety-reminders", ExistingPeriodicWorkPolicy.KEEP, req);
        } catch (Exception ignored) {
        }
    }
}
