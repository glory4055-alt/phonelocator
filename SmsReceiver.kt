package ir.phonelocator.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val from = msgs.firstOrNull()?.originatingAddress ?: return
        val body = msgs.joinToString("") { it.messageBody ?: "" }
        val role = Prefs.role(ctx) ?: return

        if (role == "ward" && body.trim().startsWith(Sms.REQ)) {
            if (Prefs.isCaregiver(ctx, from)) {
                val pending = goAsync()
                LocationHelper.get(ctx) { l ->
                    Sms.send(ctx, from, Sms.locBody(Sms.LOC, l))
                    pending.finish()
                }
            } else {
                Notify.askShare(ctx, from)
            }
        } else if (role == "guardian") {
            val b = body.trim()
            if (b.startsWith(Sms.LOC)) {
                val loc = Sms.parse(b, Sms.LOC) ?: return
                Prefs.saveLoc(ctx, from, loc)
                Notify.location(ctx, from, loc)
            } else if (b.startsWith(Sms.SOS)) {
                val loc = Sms.parse(b, Sms.SOS)
                if (loc != null) Prefs.saveLoc(ctx, from, loc)
                Notify.sos(ctx, from, loc)
            }
        }
    }
}

class ShareReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val to = intent.getStringExtra("to") ?: return
        val pending = goAsync()
        LocationHelper.get(ctx) { l ->
            Sms.send(ctx, to, Sms.locBody(Sms.LOC, l))
            pending.finish()
        }
    }
}
