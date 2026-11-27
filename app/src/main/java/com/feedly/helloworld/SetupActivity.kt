package com.feedly.helloworld

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SetupActivity : AppCompatActivity() {

    private lateinit var apiBaseUrlInput: EditText
    private lateinit var phoneNumberInput: EditText
    private lateinit var allowedSendersInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)

        apiBaseUrlInput = findViewById(R.id.apiBaseUrlInput)
        phoneNumberInput = findViewById(R.id.phoneNumberInput)
        allowedSendersInput = findViewById(R.id.allowedSendersInput)

        // Pre-fill if values already exist (e.g. user came back to edit setup).
        apiBaseUrlInput.setText(Prefs.getApiBaseUrl(this))
        phoneNumberInput.setText(Prefs.getPhoneNumber(this))
        allowedSendersInput.setText(Prefs.getAllowedSendersCsv(this))

        findViewById<Button>(R.id.saveButton).setOnClickListener {
            val apiBaseUrl = apiBaseUrlInput.text.toString().trim()
            val phoneNumber = phoneNumberInput.text.toString().trim()
            val allowedSenders = allowedSendersInput.text.toString().trim()

            if (apiBaseUrl.isEmpty() || phoneNumber.isEmpty() || allowedSenders.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            Prefs.save(this, apiBaseUrl, phoneNumber, allowedSenders)

            startActivity(Intent(this, MessageListActivity::class.java))
            finish()
        }
    }
}
