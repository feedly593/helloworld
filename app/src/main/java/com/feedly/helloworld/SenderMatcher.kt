package com.feedly.helloworld

/**
 * Matches an incoming SMS "address" (which may be an alphanumeric sender ID
 * like "GERRYS." or a phone number like "03167806298") against the user's
 * allowed-senders list.
 *
 * Phone numbers are compared on their last 10 digits so that 03167806298,
 * +923167806298 and 923167806298 are all treated as the same sender.
 */
object SenderMatcher {

    fun isAllowed(address: String?, allowedSenders: List<String>): Boolean {
        if (address.isNullOrBlank() || allowedSenders.isEmpty()) return false

        val normalizedAddress = normalize(address)

        return allowedSenders.any { allowed ->
            val normalizedAllowed = normalize(allowed)
            if (normalizedAllowed.isEmpty()) return@any false

            // Alphanumeric sender ID (e.g. "GERRYS."): compare case-insensitively.
            if (!normalizedAllowed.all { it.isDigit() }) {
                return@any normalizedAddress.equals(normalizedAllowed, ignoreCase = true) ||
                    address.trim().equals(allowed.trim(), ignoreCase = true)
            }

            // Numeric sender (phone number): compare by last 10 digits so
            // country-code / leading-zero differences don't matter.
            val addressDigits = address.filter { it.isDigit() }
            val allowedDigits = allowed.filter { it.isDigit() }
            if (addressDigits.isEmpty() || allowedDigits.isEmpty()) return@any false

            val tail = { s: String -> if (s.length >= 10) s.takeLast(10) else s }
            tail(addressDigits) == tail(allowedDigits)
        }
    }

    private fun normalize(value: String): String =
        value.trim().uppercase()
}
