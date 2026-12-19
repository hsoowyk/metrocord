package app.metrocord.voice

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import app.metrocord.Client
import app.metrocord.R
import app.metrocord.notify.Notifier

/** Mantém a chamada viva (microfone e rede) com a tela apagada ou o app em segundo plano. */
class CallService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HANG_UP) { Calls.leave(); stopSelf(); return START_NOT_STICKY }
        val name = Calls.channelId?.let { Client.store.channels[it] }?.let { Client.store.channelName(it) } ?: "chamada"
        val hangUp = android.app.PendingIntent.getService(this, 1, Intent(this, CallService::class.java).setAction(ACTION_HANG_UP), android.app.PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, Notifier.CH_SERVICE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Em chamada")
            .setContentText(name)
            .setContentIntent(Notifier.openIntent(this, Calls.channelId ?: 0L, Calls.guildId))
            .addAction(Notification.Action.Builder(null, "Desligar", hangUp).build())
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_CALL)
            .build()
        if (Build.VERSION.SDK_INT >= 30) startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(2, n)
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) { Calls.leave(); stopSelf() }

    companion object {
        private const val ACTION_HANG_UP = "app.metrocord.HANG_UP"
        fun start(ctx: Context) = runCatching { ctx.startForegroundService(Intent(ctx, CallService::class.java)) }
        fun stop(ctx: Context) = runCatching { ctx.stopService(Intent(ctx, CallService::class.java)) }
    }
}
