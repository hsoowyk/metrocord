package app.metrocord.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.app.Notification
import android.app.Person
import android.app.RemoteInput
import app.metrocord.MainActivity
import app.metrocord.R
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Notificações de mensagens (menções e DMs) com resposta direta. */
object Notifier {
    const val CH_MESSAGES = "messages"
    const val CH_SERVICE = "service"
    const val KEY_REPLY = "reply"
    private val history = HashMap<Long, MutableList<Triple<String, String, Long>>>()

    fun init(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_MESSAGES, "Mensagens e menções", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CH_SERVICE, "Conexão em segundo plano", NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) })
    }

    fun openIntent(ctx: Context, channelId: Long, guildId: Long?): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java).apply {
            action = "open_channel"
            putExtra("channel", channelId); putExtra("guild", guildId ?: 0L)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(ctx, channelId.toInt(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun message(ctx: Context, channelId: Long, guildId: Long?, title: String, author: String, text: String, avatar: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val bmp: Bitmap? = runCatching {
                val r = SingletonImageLoader.get(ctx).execute(ImageRequest.Builder(ctx).data(avatar).allowHardware(false).size(128).build())
                r.image?.toBitmap()
            }.getOrNull()
            val list = synchronized(history) { history.getOrPut(channelId) { mutableListOf() }.apply { add(Triple(author, text, System.currentTimeMillis())); while (size > 8) removeAt(0) }.toList() }
            val me = Person.Builder().setName("Você").build()
            val style = Notification.MessagingStyle(me).setConversationTitle(if (guildId != null) title else null).setGroupConversation(guildId != null)
            list.forEach { (a, t, w) ->
                val p = Person.Builder().setName(a).apply { if (a == author && bmp != null) setIcon(Icon.createWithBitmap(bmp)) }.build()
                style.addMessage(t, w, p)
            }
            val reply = Intent(ctx, ReplyReceiver::class.java).putExtra("channel", channelId)
            val replyPi = PendingIntent.getBroadcast(ctx, channelId.toInt(), reply, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            val readPi = PendingIntent.getBroadcast(ctx, channelId.toInt() + 1, Intent(ctx, ReplyReceiver::class.java).putExtra("channel", channelId).putExtra("read", true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val n = Notification.Builder(ctx, CH_MESSAGES)
                .setSmallIcon(R.drawable.ic_notification)
                .setStyle(style)
                .setContentIntent(openIntent(ctx, channelId, guildId))
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_MESSAGE)
                .apply { if (bmp != null) setLargeIcon(bmp) }
                .addAction(Notification.Action.Builder(null, "Responder", replyPi)
                    .addRemoteInput(RemoteInput.Builder(KEY_REPLY).setLabel("Mensagem").build()).build())
                .addAction(Notification.Action.Builder(null, "Marcar como lida", readPi).build())
                .build()
            ctx.getSystemService(NotificationManager::class.java).notify(channelId.hashCode(), n)
        }
    }

    fun cancel(ctx: Context, channelId: Long) {
        synchronized(history) { history.remove(channelId) }
        ctx.getSystemService(NotificationManager::class.java).cancel(channelId.hashCode())
    }

    fun canPost(ctx: Context) = Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
}
