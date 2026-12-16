package com.agendagamer.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateCheck extends BroadcastReceiver {
    static final String PREFS = "update";
    static final String API = "https://api.github.com/repos/Jeffin-PVP/agenda-gamer/releases/latest";
    static final String DL_PREFIX = "https://github.com/Jeffin-PVP/agenda-gamer/releases/download/";
    static final int NOTIF_ID = 880011;

    static PendingIntent pi(Context c) {
        return PendingIntent.getBroadcast(c, 880, new Intent(c, UpdateCheck.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Liga ou desliga a verificação em segundo plano (a cada ~12 h). */
    static void schedule(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(pi(c));
        if (!c.getSharedPreferences(PREFS, 0).getBoolean("notify", true)) return;
        long h12 = AlarmManager.INTERVAL_HALF_DAY;
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 60 * 60 * 1000L, h12, pi(c));
    }

    static String version(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception e) { return "0"; }
    }

    /** true se a for maior que b (ex.: "1.10" > "1.9"). */
    static boolean newer(String a, String b) {
        String[] x = a.replaceAll("[^0-9.]", "").split("\\."), y = b.replaceAll("[^0-9.]", "").split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length && !x[i].isEmpty() ? Integer.parseInt(x[i]) : 0;
            int q = i < y.length && !y[i].isEmpty() ? Integer.parseInt(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    static JSONObject fetchLatest() throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(API).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(15000);
        h.setRequestProperty("User-Agent", "AgendaGamer");
        h.setRequestProperty("Accept", "application/vnd.github+json");
        if (h.getResponseCode() != 200) throw new Exception("HTTP " + h.getResponseCode());
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"))) {
            String l;
            while ((l = r.readLine()) != null) sb.append(l);
        }
        return new JSONObject(sb.toString());
    }

    @Override
    public void onReceive(Context c, Intent i) {
        final PendingResult pr = goAsync();
        final Context app = c.getApplicationContext();
        new Thread(() -> {
            try {
                SharedPreferences sp = app.getSharedPreferences(PREFS, 0);
                if (!sp.getBoolean("notify", true)) return;
                JSONObject o = fetchLatest();
                String tag = o.optString("tag_name", "");
                if (tag.isEmpty() || !newer(tag, version(app))) return;
                if (tag.equals(sp.getString("notified", ""))) return;
                sp.edit().putString("notified", tag).apply();
                Reminders.show(app, NOTIF_ID, "⬆️ Nova versão do Agenda Gamer", "A versão " + tag.replace("v", "") + " está disponível. Toque para atualizar.", true);
            } catch (Exception ignored) {
            } finally {
                pr.finish();
            }
        }).start();
    }
}
