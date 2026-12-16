package com.agendagamer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        AutoBackup.schedule(c);
        UpdateCheck.schedule(c);
        Reminders.apply(c, c.getSharedPreferences(Reminders.PREFS, 0).getString("list", "[]"));
    }
}
