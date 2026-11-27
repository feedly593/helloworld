package com.feedly.helloworld

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsMessage
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import java.util.concurrent.atomic.AtomicInteger

class SmsReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SMS_RECEIVED_FILTERED = "com.feedly.helloworld.ACTION_SMS_RECEIVED_FILTERED"
        const val EXTRA_SENDER = "extra_sender"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_TIMESTAMP = "extra_timestamp"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.SMS_RECEIVED") return

        val allowedSenders = Prefs.getAllowedSenders(context)
        if (allowedSenders.isEmpty()) return

        val bundle = intent.extras ?: return
        @Suppress("DEPRECATION")
        val pdus = bundle.get("pdus") as? Array<*> ?: return
        val format = bundle.getString("format")

        // Concatenate multi-part messages that share the same sender.
        val messagesBySender = LinkedHashMap<String, StringBuilder>()
        var latestTimestamp = System.currentTimeMillis()

        for (pdu in pdus) {
            val sms = if (format != null) {
                SmsMessage.createFromPdu(pdu as ByteArray, format)
            } else {
                @Suppress("DEPRECATION")
                SmsMessage.createFromPdu(pdu as ByteArray)
            } ?: continue

            val sender = sms.originatingAddress ?: continue
            latestTimestamp = sms.timestampMillis
            messagesBySender.getOrPut(sender) { StringBuilder() }.append(sms.messageBody)
        }

        val matched = messagesBySender.filterKeys { SenderMatcher.isAllowed(it, allowedSenders) }
        if (matched.isEmpty()) return

        // Network calls outlive a normal BroadcastReceiver's execution window,
        // so we hold the system via goAsync() until every POST has finished
        // (or failed) and only then let the receiver's process be recycled.
        val pendingResult = goAsync()
        val remaining = AtomicInteger(matched.size)

        for ((sender, bodyBuilder) in matched) {
            val body = bodyBuilder.toString()

            val localIntent = Intent(ACTION_SMS_RECEIVED_FILTERED).apply {
                putExtra(EXTRA_SENDER, sender)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_TIMESTAMP, latestTimestamp)
            }
            LocalBroadcastManager.getInstance(context).sendBroadcast(localIntent)

            NetworkClient.postNewMessageFlag(
                context = context,
                sender = sender,
                body = body,
                timestampMillis = latestTimestamp
            ) {
                if (remaining.decrementAndGet() == 0) {
                    pendingResult.finish()
                }
            }
        }
    }
}
