package com.nadir.agent;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** زر «إيقاف» اللي في الإشعار */
public class StopReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Runnable r = KeepAlive.onStop;
        if (r != null) {
            try { r.run(); } catch (Throwable ignored) { }
        }
        Run.finish(c, false, "وقفتها بطلب منك");
        KeepAlive.stop(c);
    }
}
