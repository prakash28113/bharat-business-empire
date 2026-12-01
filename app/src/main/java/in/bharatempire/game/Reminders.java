package in.bharatempire.game;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Optional reminders (Settings → Reminders): full tijori, tax bill due, shop about to close, festival start. No server, no tracking. What to say and when is decided by {@link ReminderPlan}. */
public final class Reminders extends BroadcastReceiver {
    static final String CHANNEL = "reminders";
    static final int ID = 7;

    /** Sets the saved reminders again after the phone restarts. */
    public static final class Boot extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) { if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) restore(context); }
    }

    @Override public void onReceive(Context context, Intent intent) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        int kind = intent == null ? ReminderPlan.TIJORI : intent.getIntExtra("k", ReminderPlan.TIJORI);
        String title = intent == null ? null : intent.getStringExtra("t"), text = intent == null ? null : intent.getStringExtra("x");
        if (title == null) title = "Your tijori is full, Seth!";
        if (text == null) text = "Your shops earned all they can while you were away. Come and collect.";
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT));
        Intent open = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        b.setSmallIcon(R.drawable.ic_stat_chai).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(pi);
        try { nm.notify(ID + kind, b.build()); } catch (SecurityException ignored) { }
    }

    static PendingIntent intent(Context c, int kind, String title, String text) {
        Intent i = new Intent(c, Reminders.class);
        if (title != null) i.putExtra("k", kind).putExtra("t", title).putExtra("x", text);
        return PendingIntent.getBroadcast(c, 1 + kind, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Replaces every pending reminder with the planned ones. Wake-up alarms, so they are not held back until the phone is next used. */
    static void scheduleAll(Context c, java.util.List<ReminderPlan.Item> items) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        cancel(c);
        save(c, items);
        for (ReminderPlan.Item it : items) {
            try {
                if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, it.at, intent(c, it.kind, it.title, it.text));
                else am.set(AlarmManager.RTC_WAKEUP, it.at, intent(c, it.kind, it.title, it.text));
            } catch (RuntimeException ignored) { }
        }
    }

    /** The planned reminders are kept so they can be set again after the phone restarts (alarms are lost on reboot). */
    static void save(Context c, java.util.List<ReminderPlan.Item> items) {
        StringBuilder sb = new StringBuilder();
        for (ReminderPlan.Item it : items) sb.append(it.kind).append('\t').append(it.at).append('\t').append(it.title.replace('\t', ' ').replace('\n', ' ')).append('\t').append(it.text.replace('\t', ' ').replace('\n', ' ')).append('\n');
        c.getSharedPreferences("reminder_plan", Context.MODE_PRIVATE).edit().putString("items", sb.toString()).apply();
    }

    /** After a restart: set the saved reminders that are still in the future. */
    static void restore(Context c) {
        android.content.SharedPreferences p = c.getSharedPreferences("reminder_plan", Context.MODE_PRIVATE);
        String raw = p.getString("items", "");
        if (raw == null || raw.isEmpty()) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long now = System.currentTimeMillis();
        for (String line : raw.split("\n")) {
            String[] f = line.split("\t");
            if (f.length < 4) continue;
            try {
                int kind = Integer.parseInt(f[0]); long at = Long.parseLong(f[1]);
                if (at <= now) continue;
                if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(c, kind, f[2], f[3]));
                else am.set(AlarmManager.RTC_WAKEUP, at, intent(c, kind, f[2], f[3]));
            } catch (RuntimeException ignored) { }
        }
    }

    /** Settings: shows one reminder right now so the player can check that notifications reach this phone. */
    static void test(Context c) {
        Intent i = new Intent(c, Reminders.class).putExtra("k", ReminderPlan.KINDS).putExtra("t", "Reminders are working").putExtra("x", "Munim-ji will nudge you like this, Seth.");
        c.sendBroadcast(i);
    }

    static boolean allowed(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm != null && nm.areNotificationsEnabled();
    }

    static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        for (int k = 0; k < ReminderPlan.KINDS; k++) {
            if (am != null) am.cancel(intent(c, k, null, null));
            if (nm != null) nm.cancel(ID + k);
        }
    }
}
