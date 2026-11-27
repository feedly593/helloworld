package com.feedly.helloworld

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Posts a "new message received" flag to the configured WordPress endpoint
 * whenever a matching SMS arrives. Runs on a background thread so it's safe
 * to call from a BroadcastReceiver (paired with goAsync()) or an Activity.
 */
object NetworkClient {
    private const val TAG = "NetworkClient"

    // Adjust this path to match your actual WordPress REST route,
    // e.g. "/wp-json/feedly/v1/sms-flag"
    private const val NEW_MESSAGE_PATH = "/new-message"

    private val executor = Executors.newSingleThreadExecutor()

    fun postNewMessageFlag(
        context: Context,
        sender: String,
        body: String,
        timestampMillis: Long,
        onDone: (() -> Unit)? = null
    ) {
        val apiBaseUrl = Prefs.getApiBaseUrl(context).trimEnd('/')
        val phoneNumber = Prefs.getPhoneNumber(context)

        if (apiBaseUrl.isEmpty()) {
            Log.w(TAG, "API base URL not set; skipping POST")
            onDone?.invoke()
            return
        }

        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(apiBaseUrl + NEW_MESSAGE_PATH)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }

                val payload = JSONObject().apply {
                    put("phone_number", phoneNumber)
                    put("new_message", true)
                    put("sender", sender)
                    put("body", body)
                    put("timestamp", timestampMillis)
                }

                connection.outputStream.use { os ->
                    os.write(payload.toString().toByteArray(Charsets.UTF_8))
                }

                val responseCode = connection.responseCode
                if (responseCode in 200..299) {
                    Log.i(TAG, "New-message flag posted successfully ($responseCode)")
                } else {
                    Log.w(TAG, "New-message flag POST failed: HTTP $responseCode")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to POST new-message flag", e)
            } finally {
                connection?.disconnect()
                onDone?.invoke()
            }
        }
    }
}
