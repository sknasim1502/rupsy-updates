package com.myapp.autoreply;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.app.Person;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.os.PowerManager;
import android.os.Process;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class ReplyService extends NotificationListenerService {
    private static final List<String> APPS = Arrays.asList(
            "com.whatsapp", "com.whatsapp.w4b", "com.facebook.orca", "com.facebook.mlite");
    // codes and passwords are never sent to the AI
    static final Pattern SECRET = Pattern.compile(
            "\\b(otp|pin|password)\\b|পাসওয়ার্ড|ওটিপি", Pattern.CASE_INSENSITIVE);
    // still replied to, but you also get an alert
    private static final Pattern URGENT = Pattern.compile(
            "\\b(urgent|emergency|hospital|accident)\\b|জরুরি|হাসপাতাল", Pattern.CASE_INSENSITIVE);
    // money, addresses and meeting up: you answer these yourself
    static final Pattern SENSITIVE = Pattern.compile(
            "\\b(taka|tk|loan|bkash|bikash|nagad|rocket|money|dhar|address|thikana|location|lokation|meet|dekha|order|orders|buy|purchase|price|dam|delivery|cod|booking|payment|advance|invoice)\\b"
            + "|\\u0985\\u09b0\\u09cd\\u09a1\\u09be\\u09b0|\\u09a6\\u09be\\u09ae|\\u09a1\\u09c7\\u09b2\\u09bf\\u09ad\\u09be\\u09b0\\u09bf|\\u0995\\u09bf\\u09a8\\u09ac|\\u0995\\u09bf\\u09a8\\u09a4\\u09c7|\\u09aa\\u09c7\\u09ae\\u09c7\\u09a8\\u09cd\\u099f|\\u09ac\\u09c1\\u0995\\u09bf\\u0982|\\u098f\\u09a1\\u09ad\\u09be\\u09a8\\u09cd\\u09b8|\\u0985\\u0997\\u09cd\\u09b0\\u09bf\\u09ae"
            + "|\u099f\u09be\u0995\u09be|\u09a7\u09be\u09b0|\u09ac\u09bf\u0995\u09be\u09b6|\u09a8\u0997\u09a6"
            + "|\u09a0\u09bf\u0995\u09be\u09a8\u09be|\u09b2\u09cb\u0995\u09c7\u09b6\u09a8|\u09a6\u09c7\u0996\u09be",
            Pattern.CASE_INSENSITIVE);
    // silent brake against two bots looping; replying resumes by itself
    private static final int MAX_REPLIES = 30;
    private static final long WINDOW_MS = 300_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Deque<Long>> sentTimes = new HashMap<>();
    private final Map<String, String> lastSeen = new HashMap<>();
    private final Map<String, String> lastReply = new HashMap<>();
    private static final Random random = new Random();
    private long lastErrorAlert;
    private final Map<String, List<String[]>> history = new HashMap<>();
    private final Map<String, Notification.Action> actions = new HashMap<>();
    private final Set<String> busy = new HashSet<>();
    private final Map<String, String> keys = new HashMap<>();
    private final Map<String, String> drafts = new HashMap<>();
    private final Map<String, Deque<Long>> burst = new HashMap<>();
    private final Map<String, Long> burstAlerted = new HashMap<>();
    private final ExecutorService network = Executors.newCachedThreadPool();
    private static ReplyService running;

    @Override public void onListenerDisconnected() {
        running = null;
        Store.debug(this, "Service disconnected");
        handler.removeCallbacksAndMessages(null);
        busy.clear();
        // ask Android to connect us again
        try { requestRebind(new ComponentName(this, ReplyService.class)); } catch (Exception ignored) { }
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (!Store.handles(this, pkg)) return;
        Store.touchSeen(this);
        Notification n = sbn.getNotification();
        if ((n.flags & (Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_ONGOING_EVENT)) != 0) return;
        Bundle x = n.extras;
        Notification.Action action = replyAction(n);
        CharSequence title = x.getCharSequence(Notification.EXTRA_TITLE);
        if (title == null) return;
        if (action == null) {
            Store.debug(this, title + ": no Reply button in this notification (" + Store.label(this, pkg) + ")");
            return;
        }
        boolean group = isGroup(x, title);

        CharSequence conversation = group ? x.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) : null;
        String name = (conversation != null ? conversation : title).toString()
                .replaceAll("\\s*\\(\\d+[^)]*\\)\\s*$", "");
        if (group && conversation == null && name.contains(": ")) name = name.substring(0, name.indexOf(": "));
        // a cloned (dual) app runs under another Android profile
        String app = sbn.getUser().equals(Process.myUserHandle()) ? pkg : pkg + "#2";
        String key = app + (group ? "|group:" : "|") + name;
        Store.addChat(this, key);
        keys.put(sbn.getKey(), key);
        if (!Store.isOn(this, key)) {
            int m = Store.mode(this, key);
            Store.debug(this, name + ": no reply - " + (!Store.appOn(this, Store.groupOf(pkg)) ? "this app's switch is off"
                    : m == Store.OFF ? (group ? "this group is Off (tap it in the list to turn it on)" : "this person is set to Off")
                    : Store.paused(this, key) ? "paused for a while (you replied yourself, opened the chat, or paused it)"
                    : "Rupsy is OFF right now (start it on the home screen, or mark this person VIP)"));
            return;
        }

        CharSequence text = x.getCharSequence(Notification.EXTRA_TEXT);
        long time = n.when;
        Bundle latest = null;
        Parcelable[] messages = x.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (messages != null && messages.length > 0) {
            Bundle last = (Bundle) messages[messages.length - 1];
            // no sender means this is your own message: remember it, do not answer it
            if (last.get("sender") == null && last.get("sender_person") == null) {
                Store.debug(this, name + ": notification has no sender, treated as your own message");
                if (rememberOwn(key, last.getCharSequence("text"))) ownReply(key, name);
                return;
            }
            text = last.getCharSequence("text");
            time = last.getLong("time");
            latest = last;
        }
        if (text == null) return;
        // ignore old notifications
        if (System.currentTimeMillis() - time > 120_000) {
            Store.debug(this, name + ": old notification ignored");
            return;
        }
        String photo = photo(latest, x);
        if (photo != null) Store.debug(this, name + ": photo received");
        else if (latest != null && String.valueOf(latest.get("type")).startsWith("image/")) {
            Store.debug(this, name + ": photo in message, but Android gave no access to it");
        }
        String base = time + ":" + text;
        String id = base + (photo != null);
        String before = lastSeen.get(key);
        // same message again, unless the photo has just arrived
        if (id.equals(before) || (base + true).equals(before)) return;
        lastSeen.put(key, id);
        String mine = lastReply.get(key);
        if (mine != null && mine.contentEquals(text)) return;

        // three messages in a row: tell you, it may be urgent
        Deque<Long> recent = burst.computeIfAbsent(key, k -> new ArrayDeque<>());
        long nowMs = System.currentTimeMillis();
        recent.add(nowMs);
        while (!recent.isEmpty() && nowMs - recent.peek() > 180_000) recent.poll();
        if (recent.size() >= 3 && nowMs - burstAlerted.getOrDefault(key, 0L) > 600_000) {
            burstAlerted.put(key, nowMs);
            alert(name, "Sent " + recent.size() + " messages in a row. It may be urgent.", key);
        }
        if (SECRET.matcher(text).find()) {
            Store.debug(this, name + ": has a code/password word, not sent to the AI");
            return;
        }
        if (Store.alertSensitive(this) && SENSITIVE.matcher(text).find()) {
            Store.debug(this, name + ": money / address / meeting / order word, not answered (you get an alert)");
            alert(name, "Money, address, meeting or an order: answer this one yourself.", key);
            return;
        }
        if (URGENT.matcher(text).find()) alert(name, "This message looks urgent.");
        String words = text.toString();
        if (group && latest != null && senderName(latest) != null) words = senderName(latest) + ": " + words;
        List<String[]> past = turns(key);
        String[] last = past.isEmpty() ? null : past.get(past.size() - 1);
        if ((base + false).equals(before)) {
            // photo arrived late: only useful if we have not replied yet
            if (last == null || !last[0].equals("user")) return;
            past.set(past.size() - 1, new String[]{"user", words, photo});
        } else {
            addTurn(key, "user", words, photo);
        }
        actions.put(key, action);
        if (!busy.contains(key)) answer(key, name);
    }

    /** A real person types a short reply quickly and a long one slowly. */
    static long humanDelay(String reply) {
        return reply.length() <= 40 ? 2500 + random.nextInt(1500) : 4000 + random.nextInt(3500);
    }

    /** Gets the answer (a keyword reply, or from the AI), waits a human amount of time and sends it. */
    private void answer(String key, String name) {
        List<String[]> turns = new ArrayList<>(turns(key));
        String[] asked = turns.get(turns.size() - 1);
        // a keyword you set up is sent as it is, without the AI
        String fixed = null;
        String apiKey = Store.apiKey(this);
        if (fixed == null && !Store.aiReady(this)) {
            Store.debug(this, name + ": no reply - API key is empty");
            alert(name, "Add your API key in the app.");
            return;
        }
        Deque<Long> times = sentTimes.computeIfAbsent(key, k -> new ArrayDeque<>());
        while (!times.isEmpty() && System.currentTimeMillis() - times.peek() > WINDOW_MS) times.poll();
        if (times.size() >= MAX_REPLIES) {
            Store.debug(this, name + ": paused for a few minutes (too many replies)");
            return;
        }
        busy.add(key);
        // keeps the phone awake until the reply is sent, even with the screen off
        PowerManager.WakeLock lock = getSystemService(PowerManager.class)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mynah:reply");
        lock.acquire(300_000);
        PowerManager pm = getSystemService(PowerManager.class);
        Store.debug(this, name + ": working on it (" + (pm.isInteractive() ? "screen on" : "screen off")
                + (pm.isDeviceIdleMode() ? ", doze" : "") + (pm.isIgnoringBatteryOptimizations(getPackageName()) ? "" : ", battery NOT free") + ")");
        String notes = Store.notes(this);
        boolean group = Store.isGroup(key);
        boolean partner = !group && Store.mode(this, key) == Store.PARTNER;
        String style = Store.style(this, key);
        String newest = lastSeen.get(key);
        long started = System.currentTimeMillis();
        network.execute(() -> {
            String reply = fixed;
            String error = null;
            // the network can be slow to wake up with the screen off, so try a few times
            for (int attempt = 0; attempt < 5 && reply == null; attempt++) {
                try {
                    if (attempt > 0) Thread.sleep(attempt * 6000L);
                    reply = Brain.reply(this, apiKey, notes, partner, group, style, turns);
                } catch (Throwable e) {
                    error = e.getMessage();
                }
            }
            String result = reply, problem = error;
            long wait = result == null ? 0
                    : Math.max(500, humanDelay(result) - (System.currentTimeMillis() - started));
            handler.postDelayed(() -> {
                busy.remove(key);
                try {
                    if (!Store.isOn(this, key)) return;
                    if (result == null) {
                        Store.debug(this, name + ": AI failed - " + problem);
                        // at most one error alert every 30 minutes
                        if (System.currentTimeMillis() - lastErrorAlert > 1_800_000) {
                            lastErrorAlert = System.currentTimeMillis();
                            alert(name, "Reply not sent: " + problem);
                        }
                        return;
                    }
                    String safetyIssue = ReplySafety.rejectionReason(result);
                    if (safetyIssue != null) {
                        Store.debug(this, name + ": AI reply held by safety check - " + safetyIssue);
                        alert(name, "Rupsy held this reply for your review. Please answer this message yourself.");
                        return;
                    }
                    // a newer message came in while waiting: answer again
                    if (!newest.equals(lastSeen.get(key))) {
                        List<String[]> now = turns(key);
                        if (!now.isEmpty() && now.get(now.size() - 1) != asked) answer(key, name);
                        return;
                    }
                    if (Store.mode(this, key) == Store.ASK) {
                        draft(key, name, result, asked[1]);
                        return;
                    }
                    boolean sent = send(actions.get(key), result);
                    Store.debug(this, name + (sent ? ": reply sent" : ": could not press Reply (notification expired?)"));
                    if (sent) {
                        for (String[] t : turns(key)) t[2] = null;
                        addTurn(key, "model", result, null);
                        lastReply.put(key, result);
                        Store.log(this, name, asked[1], result);
                        times.add(System.currentTimeMillis());
                    }
                } finally {
                    if (lock.isHeld()) lock.release();
                }
            }, wait);
        });
    }

    private List<String[]> turns(String key) {
        return history.computeIfAbsent(key, k -> Memory.load(this, k));
    }

    /** Remembers recent messages so replies stay in context. */
    private void addTurn(String key, String role, String text, String photo) {
        List<String[]> turns = turns(key);
        turns.add(new String[]{role, text, photo});
        while (turns.size() > Memory.LIMIT) turns.remove(0);
        Memory.save(this, key, turns);
    }

    /** Messages you typed yourself, when the notification shows them. True if it was really typed by you. */
    private boolean rememberOwn(String key, CharSequence text) {
        if (text == null) return false;
        String own = text.toString().trim();
        for (String[] t : turns(key)) {
            if (t[0].equals("model") && t[1].trim().equals(own)) return false;
        }
        addTurn(key, "model", text.toString(), null);
        return true;
    }

    /** You answered a chat yourself: stay quiet there for a while. */
    private void ownReply(String key, String name) {
        int minutes = Store.ownPause(this);
        if (minutes <= 0) return;
        Store.pause(this, key, minutes * 60_000L);
        Store.debug(this, name + ": you replied yourself, Rupsy is quiet there for " + minutes + " min");
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn, RankingMap rankingMap, int reason) {
        String key = keys.get(sbn.getKey());
        if (key == null || reason != REASON_CLICK) return;
        // you tapped the notification, so you are looking at the chat
        int minutes = Store.ownPause(this);
        if (minutes <= 0) return;
        Store.pause(this, key, minutes * 60_000L);
        Store.debug(this, key.substring(key.indexOf('|') + 1) + ": you opened the chat, Rupsy is quiet for " + minutes + " min");
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        Store.debug(this, "Rupsy was swiped away from recent apps (do not swipe it, lock it instead)");
        try { requestRebind(new ComponentName(this, ReplyService.class)); } catch (Exception ignored) { }
        super.onTaskRemoved(rootIntent);
    }

    // ---------- "Ask me first" ----------
    private PendingIntent button(String act, String key) {
        Intent i = new Intent(this, ApproveReceiver.class).putExtra("act", act).putExtra("key", key);
        return PendingIntent.getBroadcast(this, (act + key).hashCode(), i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private void draft(String key, String name, String reply, String asked) {
        drafts.put(key, reply);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("draft", "Replies to approve", NotificationManager.IMPORTANCE_HIGH));
        android.graphics.drawable.Icon icon = android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_tile);
        android.app.RemoteInput editInput = new android.app.RemoteInput.Builder("edited_reply")
                .setLabel("Type your revised reply").build();
        Notification.Action edit = new Notification.Action.Builder(icon, "Edit", button("edit", key))
                .addRemoteInput(editInput).build();
        nm.notify(("draft" + key).hashCode(), new Notification.Builder(this, "draft")
                .setSmallIcon(R.drawable.ic_tile)
                .setContentTitle("Reply for " + name + "?")
                .setContentText(reply)
                .setStyle(new Notification.BigTextStyle().bigText("They: " + asked + "\nReply: " + reply))
                .addAction(new Notification.Action.Builder(icon, "Approve", button("send", key)).build())
                .addAction(edit)
                .addAction(new Notification.Action.Builder(icon, "Skip", button("skip", key)).build())
                .addAction(new Notification.Action.Builder(icon, "Pause 1h", button("pause", key)).build())
                .build());
        Store.debug(this, name + ": reply is ready, waiting for your OK (notification)");
    }

    /** Called from the notification buttons. */
    static void action(android.content.Context c, String act, String key, String editedText) {
        if (running != null) running.doAction(act, key, editedText);
        else Store.debug(c, "A notification button was pressed but the service is not running");
    }

    private void doAction(String act, String key, String editedText) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        String name = key.substring(key.indexOf('|') + 1);
        if (act.equals("pause")) {
            nm.cancel(("draft" + key).hashCode());
            Store.pause(this, key, 3_600_000L);
            drafts.remove(key);
            Store.debug(this, name + ": paused for 1 hour");
            return;
        }
        if (act.equals("skip")) {
            nm.cancel(("draft" + key).hashCode());
            drafts.remove(key);
            Store.debug(this, name + ": draft skipped");
            return;
        }
        String text = drafts.get(key);
        if (act.equals("edit")) {
            if (editedText == null || editedText.trim().isEmpty()) {
                Store.debug(this, name + ": edit was empty; draft kept for review");
                return;
            }
            text = editedText.trim();
        }
        Notification.Action a = actions.get(key);
        if (text == null || a == null) {
            nm.cancel(("draft" + key).hashCode());
            drafts.remove(key);
            Store.debug(this, name + ": the draft expired, answer it yourself");
            return;
        }
        String rejection = ReplySafety.rejectionReason(text);
        if (rejection != null) {
            nm.cancel(("draft" + key).hashCode());
            drafts.remove(key);
            alert(name, "Reply not sent: " + rejection, key);
            Store.debug(this, name + ": approved draft blocked by safety check");
            return;
        }
        nm.cancel(("draft" + key).hashCode());
        drafts.remove(key);
        boolean sent = send(a, text);
        Store.debug(this, name + (sent ? ": approved reply sent" : ": could not press Reply (notification expired?)"));
        if (sent) {
            addTurn(key, "model", text, null);
            lastReply.put(key, text);
            List<String[]> now = turns(key);
            String asked = "";
            for (int i = now.size() - 1; i >= 0; i--) if (now.get(i)[0].equals("user")) { asked = now.get(i)[1]; break; }
            Store.log(this, name, asked, text);
        }
    }

    static boolean connected() { return running != null; }

    private static long lastToggle;

    /** Asks Android to reconnect. If that does nothing, switches the service off and on, which forces a reconnect. */
    static void forceRebind(Context ctx) {
        final Context c = ctx.getApplicationContext();
        final ComponentName cn = new ComponentName(c, ReplyService.class);
        try { NotificationListenerService.requestRebind(cn); } catch (Exception ignored) { }
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (running != null) return;
            long now = System.currentTimeMillis();
            if (now - lastToggle < 20_000) return;
            lastToggle = now;
            try {
                android.content.pm.PackageManager pm = c.getPackageManager();
                pm.setComponentEnabledSetting(cn, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        android.content.pm.PackageManager.DONT_KILL_APP);
                pm.setComponentEnabledSetting(cn, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        android.content.pm.PackageManager.DONT_KILL_APP);
                Store.debug(c, "Forced reconnect (service switched off and on)");
            } catch (Exception ignored) { }
        }, 2500);
    }

    /** Used by "Clear chat memory". */
    static void forget() {
        if (running != null) running.history.clear();
    }

    @Override public void onListenerConnected() {
        running = this;
        Store.debug(this, "Service connected");
        keepAlive();
        WatchDog.schedule(this);
    }

    /** A small ongoing notification tells Android not to kill the service. */
    private void keepAlive() {
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("running", "Running", NotificationManager.IMPORTANCE_LOW));
            Notification n = new Notification.Builder(this, "running")
                    .setSmallIcon(android.R.drawable.sym_action_chat)
                    .setContentTitle("Rupsy is running")
                    .setContentText("Tap to open")
                    .setOngoing(true)
                    .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                            PendingIntent.FLAG_IMMUTABLE))
                    .build();
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(7, n);
            }
        } catch (Exception ignored) { }
    }

    /** WhatsApp does not always set the group flag, so look at several signs. */
    private boolean isGroup(Bundle x, CharSequence title) {
        if (x.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)) return true;
        if (x.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) != null) return true;
        Parcelable[] messages = x.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (messages == null || messages.length == 0) return title.toString().matches(".+: .+");
        for (Parcelable p : messages) {
            String sender = senderName((Bundle) p);
            String t = title.toString();
            // in a private chat the sender is the person in the title
            if (sender != null && !sender.isEmpty() && !t.contains(sender) && !sender.contains(t)) return true;
        }
        return false;
    }

    private String senderName(Bundle message) {
        Object person = message.get("sender_person");
        if (Build.VERSION.SDK_INT >= 28 && person instanceof Person && ((Person) person).getName() != null) return ((Person) person).getName().toString();
        CharSequence sender = message.getCharSequence("sender");
        return sender == null ? null : sender.toString();
    }

    private Notification.Action replyAction(Notification n) {
        if (n.actions != null) {
            for (Notification.Action a : n.actions) if (canType(a)) return a;
        }
        for (Notification.Action a : new Notification.WearableExtender(n).getActions()) {
            if (canType(a)) return a;
        }
        return null;
    }

    private boolean canType(Notification.Action a) {
        if (a.getRemoteInputs() == null) return false;
        for (RemoteInput r : a.getRemoteInputs()) if (r.getAllowFreeFormInput()) return true;
        return false;
    }

    private boolean send(Notification.Action action, String reply) {
        Bundle results = new Bundle();
        for (RemoteInput r : action.getRemoteInputs()) results.putCharSequence(r.getResultKey(), reply);
        Intent intent = new Intent();
        RemoteInput.addResultsToIntent(action.getRemoteInputs(), intent, results);
        try {
            action.actionIntent.send(this, 0, intent);
            return true;
        } catch (PendingIntent.CanceledException e) {
            return false;
        }
    }

    private void alert(String name, String why) { alert(name, why, null); }

    private void alert(String name, String why, String key) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("alert", "Check yourself", NotificationManager.IMPORTANCE_HIGH));
        Notification.Builder b = new Notification.Builder(this, "alert")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Check the message from " + name)
                .setContentText(why)
                .setAutoCancel(true);
        if (key != null) {
            b.addAction(new Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_tile),
                    "Pause 1h", button("pause", key)).build());
        }
        nm.notify(name.hashCode(), b.build());
    }

    /** The photo in a message as small base64 JPEG, or null if Android does not give access to it. */
    private String photo(Bundle message, Bundle extras) {
        try {
            Bitmap image = null;
            if (message != null && message.get("uri") instanceof Uri
                    && String.valueOf(message.get("type")).startsWith("image/")) {
                try (InputStream in = getContentResolver().openInputStream((Uri) message.get("uri"))) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = 2;
                    image = BitmapFactory.decodeStream(in, null, options);
                }
            }
            if (image == null && extras.get(Notification.EXTRA_PICTURE) instanceof Bitmap) {
                image = (Bitmap) extras.get(Notification.EXTRA_PICTURE);
            }
            if (image == null) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            image.compress(Bitmap.CompressFormat.JPEG, 80, out);
            return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }
}
