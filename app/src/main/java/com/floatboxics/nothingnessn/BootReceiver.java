package com.floatboxics.nothingnessn;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SharedPreferences prefs = context.getSharedPreferences("FloatBoxPrefs", Context.MODE_PRIVATE);
            boolean autoStart = prefs.getBoolean("auto_start", false);
            
            if (autoStart) {
                Intent serviceIntent = new Intent(context, OverlayService.class);
                context.startService(serviceIntent);
            }
        }
    }
}

