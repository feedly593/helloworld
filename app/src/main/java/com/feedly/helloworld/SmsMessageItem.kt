package com.feedly.helloworld

data class SmsMessageItem(
    val sender: String,
    val body: String,
    val timestampMillis: Long
)
