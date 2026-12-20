package com.myapp.autoreply;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.service.notification.NotificationListenerService;

/** Runs every 15 minutes, also after a restart, and asks Android to reconnect the reply service if it was dropped. */
public class WatchDog extends JobService {
    static void schedule(Context c) {
        try {
            JobScheduler js = c.getSystemService(JobScheduler.class);
            if (js.getPendingJob(11) != null) return;
            js.schedule(new JobInfo.Builder(11, new ComponentName(c, WatchDog.class))
                    .setPeriodic(15 * 60 * 1000L)
                    .setPersisted(true)
                    .build());
        } catch (Exception ignored) { }
    }

    @Override public boolean onStartJob(JobParameters params) {
        try {
            NotificationListenerService.requestRebind(new ComponentName(this, ReplyService.class));
        } catch (Exception ignored) { }
        // also look for a new version of the app (at most every 6 hours)
        new Thread(() -> {
            try { UpdateChecker.checkIfDue(getApplicationContext()); } catch (Throwable ignored) { }
            jobFinished(params, false);
        }).start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) { return false; }
}
