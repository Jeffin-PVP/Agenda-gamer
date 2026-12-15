package com.agendagamer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AutoBackupReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        AutoBackup.schedule(c); // agenda a próxima semana
        try {
            Intent s = new Intent(c, AutoBackupService.class);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
        } catch (Exception e) {
            final PendingResult pr = goAsync();
            new Thread(() -> { try { AutoBackup.run(c); } finally { pr.finish(); } }).start();
        }
    }
}
