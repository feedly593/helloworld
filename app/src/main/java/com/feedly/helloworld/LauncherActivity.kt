package com.feedly.helloworld

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Entry point. Decides whether to show Setup (first run, or after the
 * app's storage/cache has been cleared) or go straight to the message list.
 */
class LauncherActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val next = if (Prefs.isSetupComplete(this)) {
            MessageListActivity::class.java
        } else {
            SetupActivity::class.java
        }
        startActivity(Intent(this, next))
        finish()
    }
}
