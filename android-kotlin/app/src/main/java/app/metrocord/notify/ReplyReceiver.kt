package app.metrocord.notify

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.metrocord.Client

/** Recebe a resposta direta (ou "marcar como lida") digitada na notificação. */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Client.init(context)
        val channel = intent.getLongExtra("channel", 0L).takeIf { it != 0L } ?: return
        if (intent.getBooleanExtra("read", false)) {
            Client.markRead(channel)
            Notifier.cancel(context, channel)
            return
        }
        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(Notifier.KEY_REPLY)?.toString()?.trim()
        if (!text.isNullOrEmpty()) {
            Client.send(channel, text)
            Client.markRead(channel)
        }
        Notifier.cancel(context, channel)
    }
}
