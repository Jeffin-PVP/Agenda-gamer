package com.agendagamer.app;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

public class AutoBackupService extends Service {
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Reminders.ensureChannel(this);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, Reminders.CH) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_notif).setContentTitle("📦 Fazendo backup...").setContentText("Salvando suas tarefas, notas e fotos");
        if (Build.VERSION.SDK_INT >= 29) startForeground(555003, b.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        else startForeground(555003, b.build());
        new Thread(() -> {
            try { AutoBackup.run(this); }
            finally { stopForeground(true); stopSelf(); }
        }).start();
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
