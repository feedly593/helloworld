package com.feedly.helloworld

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsMessage
import androidx.localbroadcastmanager.content.LocalBroadcastManager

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

        for ((sender, bodyBuilder) in messagesBySender) {
            if (!SenderMatcher.isAllowed(sender, allowedSenders)) continue

            val localIntent = Intent(ACTION_SMS_RECEIVED_FILTERED).apply {
                putExtra(EXTRA_SENDER, sender)
                putExtra(EXTRA_BODY, bodyBuilder.toString())
                putExtra(EXTRA_TIMESTAMP, latestTimestamp)
            }
            LocalBroadcastManager.getInstance(context).sendBroadcast(localIntent)
        }
    }
}
