package com.agendagamer.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

class Reminders {
    static final String PREFS = "rem", CH = "lembretes";

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CH, "Lembretes", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Avisos de entregas e resumo diário");
            c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }

    private static PendingIntent pi(Context c, int id, String title, String text) {
        Intent i = new Intent(c, AlarmReceiver.class);
        if (title != null) { i.putExtra("id", id); i.putExtra("title", title); i.putExtra("text", text); }
        return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void set(AlarmManager am, long at, PendingIntent pi) {
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    static void single(Context c, int id, long at, String title, String text) {
        set((AlarmManager) c.getSystemService(Context.ALARM_SERVICE), at, pi(c, id, title, text));
    }

    static void cancel(Context c, int id) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pi(c, id, null, null));
    }

    static void scheduleAll(Context c, String json) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        String old = p.getString("ids", "");
        if (!old.isEmpty()) for (String s : old.split(",")) {
            try { am.cancel(pi(c, Integer.parseInt(s), null, null)); } catch (Exception ignored) {}
        }
        p.edit().putString("list", json).apply();
        apply(c, json);
    }

    static void apply(Context c, String json) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        StringBuilder ids = new StringBuilder();
        long now = System.currentTimeMillis();
        try {
            JSONArray a = new JSONArray(json);
            for (int k = 0; k < a.length(); k++) {
                JSONObject o = a.getJSONObject(k);
                long at = o.getLong("at");
                if (at <= now + 1000) continue;
                int id = o.getInt("id");
                set(am, at, pi(c, id, o.getString("title"), o.getString("text")));
                if (ids.length() > 0) ids.append(',');
                ids.append(id);
            }
        } catch (Exception ignored) {}
        p.edit().putString("ids", ids.toString()).apply();
    }

    static void show(Context c, int id, String title, String text) { show(c, id, title, text, false); }

    static void show(Context c, int id, String title, String text, boolean update) {
        ensureChannel(c);
        Intent open = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (update) open.putExtra("update", true);
        PendingIntent pi = PendingIntent.getActivity(c, update ? 1 : 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_notif).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi).setAutoCancel(true).setColor(0xFFA855F7);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        c.getSystemService(NotificationManager.class).notify(id, b.build());
    }
}
