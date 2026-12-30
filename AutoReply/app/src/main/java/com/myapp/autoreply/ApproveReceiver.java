package com.myapp.autoreply;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/** Handles approval, inline edit, skip, and pause actions for reply notifications. */
public class ApproveReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        String key = intent.getStringExtra("key");
        String act = intent.getStringExtra("act");
        if (key == null || act == null) return;
        Bundle results = RemoteInput.getResultsFromIntent(intent);
        CharSequence edited = results == null ? null : results.getCharSequence("edited_reply");
        ReplyService.action(c, act, key, edited == null ? null : edited.toString());
    }
}
