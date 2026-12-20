package com.myapp.autoreply;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Buttons on the "Ask me first" draft notification (Send / Skip) and on alerts (Pause 1 hour). */
public class ApproveReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        String key = intent.getStringExtra("key");
        String act = intent.getStringExtra("act");
        if (key == null || act == null) return;
        ReplyService.action(c, act, key);
    }
}
