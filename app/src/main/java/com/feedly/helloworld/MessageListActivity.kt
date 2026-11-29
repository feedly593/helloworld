package com.feedly.helloworld

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.provider.Telephony
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MessageListActivity : AppCompatActivity() {

    private lateinit var adapter: MessageAdapter
    private lateinit var emptyView: TextView
    private lateinit var batteryOptButton: Button

    private val smsReceiverLocal = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val sender = intent.getStringExtra(SmsReceiver.EXTRA_SENDER) ?: return
            val body = intent.getStringExtra(SmsReceiver.EXTRA_BODY) ?: ""
            val timestamp = intent.getLongExtra(SmsReceiver.EXTRA_TIMESTAMP, System.currentTimeMillis())
            adapter.addOnTop(SmsMessageItem(sender, body, timestamp))
            emptyView.visibility = android.view.View.GONE
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            loadExistingMatchingMessages()
        } else {
            Toast.makeText(
                this,
                "SMS permission is required to read messages from allowed senders",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val batteryOptLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) {
        updateBatteryOptButtonVisibility()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_message_list)

        emptyView = findViewById(R.id.emptyView)
        batteryOptButton = findViewById(R.id.batteryOptButton)
        val recyclerView = findViewById<RecyclerView>(R.id.messageRecyclerView)
        adapter = MessageAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        findViewById<Button>(R.id.editSetupButton).setOnClickListener {
            startActivity(Intent(this, SetupActivity::class.java))
        }

        batteryOptButton.setOnClickListener { requestIgnoreBatteryOptimizations() }

        ensurePermissionsThenLoad()
    }

    override fun onStart() {
        super.onStart()
        LocalBroadcastManager.getInstance(this).registerReceiver(
            smsReceiverLocal,
            IntentFilter(SmsReceiver.ACTION_SMS_RECEIVED_FILTERED)
        )
        updateBatteryOptButtonVisibility()
    }

    override fun onStop() {
        super.onStop()
        LocalBroadcastManager.getInstance(this).unregisterReceiver(smsReceiverLocal)
    }

    private fun ensurePermissionsThenLoad() {
        val needed = listOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
            .filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }

        if (needed.isEmpty()) {
            loadExistingMatchingMessages()
        } else {
            requestPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    /**
     * Shows a one-tap button to exclude this app from battery optimization.
     * Without this, some phones (Xiaomi, Oppo, Vivo, Huawei, some Samsung models
     * in particular) can kill the app's background process and stop it from
     * reacting to incoming SMS reliably when the app hasn't been opened recently.
     */
    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimizations() {
        val packageName = packageName
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        try {
            batteryOptLauncher.launch(intent)
        } catch (e: Exception) {
            // Some OEM ROMs block this intent; send the user to the general settings screen instead.
            try {
                batteryOptLauncher.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (e2: Exception) {
                Toast.makeText(this, "Please disable battery optimization for this app manually in Settings", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateBatteryOptButtonVisibility() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            batteryOptButton.visibility = android.view.View.GONE
            return
        }
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        val alreadyIgnoring = powerManager.isIgnoringBatteryOptimizations(packageName)
        batteryOptButton.visibility = if (alreadyIgnoring) android.view.View.GONE else android.view.View.VISIBLE
    }

    /** Reads the device's SMS inbox once and keeps only messages from allowed senders. */
    private fun loadExistingMatchingMessages() {
        val allowedSenders = Prefs.getAllowedSenders(this)
        val matched = mutableListOf<SmsMessageItem>()

        val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)

        contentResolver.query(uri, projection, null, null, "${Telephony.Sms.DATE} DESC")?.use { cursor ->
            val addressIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

            while (cursor.moveToNext()) {
                val address = cursor.getString(addressIndex)
                if (!SenderMatcher.isAllowed(address, allowedSenders)) continue

                matched.add(
                    SmsMessageItem(
                        sender = address ?: "",
                        body = cursor.getString(bodyIndex) ?: "",
                        timestampMillis = cursor.getLong(dateIndex)
                    )
                )
            }
        }

        adapter.replaceAll(matched)
        emptyView.visibility = if (matched.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }
}
