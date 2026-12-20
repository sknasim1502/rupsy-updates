package com.myapp.autoreply;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.service.notification.NotificationListenerService;

/** After the phone restarts or the app is updated: start the watchdog and reconnect the reply service. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        try {
            WatchDog.schedule(c);
            NotificationListenerService.requestRebind(new ComponentName(c, ReplyService.class));
            Store.debug(c, "Phone restarted or app updated: reconnecting");
        } catch (Throwable ignored) { }
    }
}
