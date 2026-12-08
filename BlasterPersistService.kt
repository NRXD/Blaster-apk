package com.blaster.app

import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder

class BlasterPersistService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val main = Intent(this, BlasterService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(main)
        else startService(main)
        stopSelf()
        return START_NOT_STICKY
    }
}
