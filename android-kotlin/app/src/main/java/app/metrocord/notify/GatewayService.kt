package app.metrocord.notify

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import app.metrocord.Client
import app.metrocord.R

/**
 * Serviço opcional em primeiro plano que mantém o Gateway conectado com o app fechado,
 * para receber notificações (o Discord não entrega push para clientes de terceiros).
 */
class GatewayService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Client.init(this)
        val n = Notification.Builder(this, Notifier.CH_SERVICE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Metrocord conectado")
            .setContentText("Recebendo mensagens em segundo plano")
            .setContentIntent(Notifier.openIntent(this, 0, null))
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING)
        else startForeground(1, n)
        Client.reconnect()
        return START_STICKY
    }

    companion object {
        fun start(ctx: Context) = runCatching { ctx.startForegroundService(Intent(ctx, GatewayService::class.java)) }
        fun stop(ctx: Context) = ctx.stopService(Intent(ctx, GatewayService::class.java))
    }
}
