package com.agendagamer.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AgendaWidget extends AppWidgetProvider {
    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, AgendaWidget.class))) update(c, m, id);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id);
    }

    static void update(Context c, AppWidgetManager m, int id) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_agenda);
        try { fill(c, v); } catch (Exception e) { v.setTextViewText(R.id.w_title, "🎮 Agenda Gamer"); }
        Intent open = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        m.updateAppWidget(id, v);
    }

    private static void fill(Context c, RemoteViews v) throws Exception {
        JSONObject d = new JSONObject(c.getSharedPreferences("widget", 0).getString("data", "{}"));
        boolean show = d.optBoolean("show", true);
        JSONArray tasks = d.optJSONArray("tasks"), classes = d.optJSONArray("classes");
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Calendar cal = Calendar.getInstance();
        String today = f.format(cal.getTime());
        String nowHm = String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE));
        int dow = cal.get(Calendar.DAY_OF_WEEK) - 1;

        List<JSONObject> hoje = new ArrayList<>();
        int atrasadas = 0;
        JSONObject exam = null;
        for (int i = 0; tasks != null && i < tasks.length(); i++) {
            JSONObject o = tasks.getJSONObject(i);
            String dt = o.getString("d");
            int cmp = dt.compareTo(today);
            if (cmp < 0) atrasadas++;
            else if (cmp == 0) hoje.add(o);
            if (o.optInt("x") == 1 && cmp >= 0 && (exam == null || dt.compareTo(exam.getString("d")) < 0)) exam = o;
        }
        Collections.sort(hoje, (a, b) -> a.optString("tm").compareTo(b.optString("tm")));

        v.setTextViewText(R.id.w_title, "🎮 Hoje · " + hoje.size() + (hoje.size() == 1 ? " tarefa" : " tarefas")
                + (atrasadas > 0 ? " · " + atrasadas + (atrasadas == 1 ? " atrasada" : " atrasadas") : ""));

        int[] ids = {R.id.w_l1, R.id.w_l2, R.id.w_l3, R.id.w_l4};
        String[] lines = new String[4];
        if (hoje.isEmpty()) lines[0] = "🎉 Nada para hoje!";
        else if (!show) lines[0] = "Toque para ver suas tarefas";
        else {
            int max = hoje.size() > 4 ? 3 : hoje.size();
            for (int i = 0; i < max; i++) {
                JSONObject o = hoje.get(i);
                String tm = o.optString("tm");
                lines[i] = "• " + (tm.isEmpty() ? "" : tm + " ") + o.getString("t");
            }
            if (hoje.size() > 4) lines[3] = "+ " + (hoje.size() - 3) + " mais";
        }
        for (int i = 0; i < 4; i++) {
            v.setViewVisibility(ids[i], lines[i] == null ? View.GONE : View.VISIBLE);
            if (lines[i] != null) v.setTextViewText(ids[i], lines[i]);
        }

        if (exam != null) {
            long days = Math.round((f.parse(exam.getString("d")).getTime() - f.parse(today).getTime()) / 86400000.0);
            String s = exam.optString("s");
            String nome = s.isEmpty() ? exam.getString("t") : s;
            v.setTextViewText(R.id.w_exam, "⚔️ Prova de " + nome + ": " + (days == 0 ? "hoje!" : days == 1 ? "amanhã" : "em " + days + " dias"));
            v.setViewVisibility(R.id.w_exam, View.VISIBLE);
        } else v.setViewVisibility(R.id.w_exam, View.GONE);

        JSONObject next = null;
        for (int i = 0; classes != null && i < classes.length(); i++) {
            JSONObject o = classes.getJSONObject(i);
            if (o.getInt("day") != dow || o.getString("en").compareTo(nowHm) <= 0) continue;
            if (next == null || o.getString("st").compareTo(next.getString("st")) < 0) next = o;
        }
        if (next != null) {
            boolean agora = next.getString("st").compareTo(nowHm) <= 0;
            String r = next.optString("r");
            v.setTextViewText(R.id.w_class, "📚 " + (agora ? "Agora: " + next.getString("s") + " até " + next.getString("en")
                    : "Próxima aula: " + next.getString("s") + " às " + next.getString("st")) + (r.isEmpty() ? "" : " · sala " + r));
            v.setViewVisibility(R.id.w_class, View.VISIBLE);
        } else v.setViewVisibility(R.id.w_class, View.GONE);
    }
}
