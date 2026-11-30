package com.mimo.companion

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Graph.init(context)
            AlarmScheduler.scheduleAll(context)
            context.startForegroundService(Intent(context, FloatingService::class.java))
        }
    }
}
