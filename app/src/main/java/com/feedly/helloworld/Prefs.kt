package com.feedly.helloworld

import android.content.Context

/**
 * Thin wrapper around SharedPreferences for the setup data.
 * Survives app restarts; only cleared if the user clears app storage/cache
 * or uninstalls the app, in which case Setup screen is shown again.
 */
object Prefs {
    private const val FILE_NAME = "feedly_sms_prefs"
    private const val KEY_API_BASE_URL = "api_base_url"
    private const val KEY_PHONE_NUMBER = "phone_number"
    private const val KEY_ALLOWED_SENDERS = "allowed_senders"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun isSetupComplete(context: Context): Boolean {
        val p = prefs(context)
        return !p.getString(KEY_API_BASE_URL, null).isNullOrBlank() &&
            !p.getString(KEY_PHONE_NUMBER, null).isNullOrBlank() &&
            !p.getString(KEY_ALLOWED_SENDERS, null).isNullOrBlank()
    }

    fun save(context: Context, apiBaseUrl: String, phoneNumber: String, allowedSendersCsv: String) {
        prefs(context).edit()
            .putString(KEY_API_BASE_URL, apiBaseUrl.trim())
            .putString(KEY_PHONE_NUMBER, phoneNumber.trim())
            .putString(KEY_ALLOWED_SENDERS, allowedSendersCsv.trim())
            .apply()
    }

    fun getApiBaseUrl(context: Context): String =
        prefs(context).getString(KEY_API_BASE_URL, "") ?: ""

    fun getPhoneNumber(context: Context): String =
        prefs(context).getString(KEY_PHONE_NUMBER, "") ?: ""

    fun getAllowedSendersCsv(context: Context): String =
        prefs(context).getString(KEY_ALLOWED_SENDERS, "") ?: ""

    /** Parsed, trimmed, non-empty, uppercased list of allowed sender identifiers. */
    fun getAllowedSenders(context: Context): List<String> =
        getAllowedSendersCsv(context)
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}
