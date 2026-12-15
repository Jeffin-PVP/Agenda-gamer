package com.agendagamer.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String title = i.getStringExtra("title"), text = i.getStringExtra("text");
        if (title != null) Reminders.show(c, i.getIntExtra("id", 1), title, text == null ? "" : text);
    }
}
