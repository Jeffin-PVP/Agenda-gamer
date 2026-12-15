package com.agendagamer.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

class AutoBackup {
    static final String PREFS = "auto";
    static final int ALARM_ID = 555001;

    private static PendingIntent pi(Context c) {
        return PendingIntent.getBroadcast(c, ALARM_ID, new Intent(c, AutoBackupReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (!p.getBoolean("on", false)) { am.cancel(pi(c)); return; }
        Reminders.set(am, next(p.getInt("day", 0), p.getInt("h", 20), p.getInt("m", 0)), pi(c));
    }

    static long next(int dow, int h, int m) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, h);
        c.set(Calendar.MINUTE, m);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_YEAR, ((dow - (c.get(Calendar.DAY_OF_WEEK) - 1)) + 7) % 7);
        if (c.getTimeInMillis() <= System.currentTimeMillis() + 60000) c.add(Calendar.DAY_OF_YEAR, 7);
        return c.getTimeInMillis();
    }

    static String status(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        try {
            return new JSONObject().put("folder", p.getString("folder", "")).put("last", p.getLong("last", 0))
                    .put("ok", p.getBoolean("ok", false)).put("msg", p.getString("msg", "")).toString();
        } catch (Exception e) { return "{}"; }
    }

    static void run(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        try {
            String tree = p.getString("tree", null);
            if (tree == null) throw new IOException("escolha a pasta do backup");
            File snap = new File(c.getFilesDir(), "snapshot.json");
            if (!snap.exists()) throw new IOException("abra o app uma vez para criar os dados");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (InputStream in = new FileInputStream(snap)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            }
            String json = new String(bo.toByteArray(), StandardCharsets.UTF_8);
            Uri t = Uri.parse(tree);
            ContentResolver cr = c.getContentResolver();
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(t, DocumentsContract.getTreeDocumentId(t));
            String name = "agenda-gamer-auto-" + new SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(new Date()) + ".zip";
            Uri doc = DocumentsContract.createDocument(cr, parent, "application/zip", name);
            if (doc == null) throw new IOException("não consegui criar o arquivo na pasta");
            try (OutputStream os = cr.openOutputStream(doc)) { BackupUtil.write(c, os, json); }
            trim(c, t, 4);
            p.edit().putLong("last", System.currentTimeMillis()).putBoolean("ok", true).putString("msg", name).apply();
            Reminders.show(c, 555002, "📦 Backup automático feito", name);
        } catch (Exception e) {
            String msg = e.getMessage() == null ? "erro desconhecido" : e.getMessage();
            p.edit().putLong("last", System.currentTimeMillis()).putBoolean("ok", false).putString("msg", msg).apply();
            Reminders.show(c, 555002, "⚠️ Backup automático falhou", msg);
        }
    }

    private static void trim(Context c, Uri tree, int keep) {
        ContentResolver cr = c.getContentResolver();
        Uri kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        List<String[]> list = new ArrayList<>();
        try (Cursor q = cr.query(kids, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            while (q != null && q.moveToNext()) {
                String n = q.getString(1);
                if (n != null && n.startsWith("agenda-gamer-auto-") && n.endsWith(".zip")) list.add(new String[]{q.getString(0), n});
            }
        } catch (Exception ignored) {}
        Collections.sort(list, (a, b) -> b[1].compareTo(a[1]));
        for (int i = keep; i < list.size(); i++) {
            try { DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, list.get(i)[0])); } catch (Exception ignored) {}
        }
    }
}
