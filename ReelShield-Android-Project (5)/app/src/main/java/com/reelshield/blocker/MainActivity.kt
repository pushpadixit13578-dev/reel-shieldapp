package com.reelshield.blocker

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var blockedCountText: TextView
    private lateinit var toggleButton: Button
    private lateinit var accessibilityButton: Button
    private lateinit var restrictedSettingsButton: Button

    companion object {
        private const val STRICT_PIN_ENABLED = true
        private const val STRICT_PIN = "4820"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.tvServiceStatus)
        blockedCountText = findViewById(R.id.tvBlockedCount)
        toggleButton = findViewById(R.id.btnToggleBlocker)
        accessibilityButton = findViewById(R.id.btnOpenAccessibility)
        restrictedSettingsButton = findViewById(R.id.btnAppInfo)

        accessibilityButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        restrictedSettingsButton.setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        }

        toggleButton.setOnClickListener {
            val prefs = getSharedPreferences("reelshield_prefs", MODE_PRIVATE)
            val currentlyEnabled = prefs.getBoolean("blocker_enabled", true)
            if (currentlyEnabled && STRICT_PIN_ENABLED) {
                promptPinToDisable()
            } else {
                prefs.edit().putBoolean("blocker_enabled", !currentlyEnabled).apply()
                refreshUi()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    private fun promptPinToDisable() {
        val input = EditText(this)
        input.hint = "Enter 4-digit Strict PIN"
        AlertDialog.Builder(this)
            .setTitle("Strict Mode Locked")
            .setMessage("Enter your ReelShield PIN to pause blocking.")
            .setView(input)
            .setPositiveButton("Unlock") { _, _ ->
                if (input.text.toString().trim() == STRICT_PIN) {
                    val prefs = getSharedPreferences("reelshield_prefs", MODE_PRIVATE)
                    prefs.edit().putBoolean("blocker_enabled", false).apply()
                    refreshUi()
                } else {
                    Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun refreshUi() {
        val prefs = getSharedPreferences("reelshield_prefs", MODE_PRIVATE)
        val blockerEnabled = prefs.getBoolean("blocker_enabled", true)
        val serviceActive = isAccessibilityServiceEnabled(this)
        val blockedCount = prefs.getInt("blocked_count", 0)

        statusText.text = when {
            !serviceActive -> "Accessibility Service: OFF (Tap button below to enable)"
            blockerEnabled -> "ReelShield Protection: ACTIVE"
            else -> "ReelShield Protection: PAUSED"
        }

        blockedCountText.text = "Reels & Shorts Blocked: $blockedCount"
        toggleButton.text = if (blockerEnabled) "Pause Blocker" else "Resume Blocker"
    }

    private fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedId = packageName + "/" + ReelBlockerAccessibilityService::class.java.name
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedId, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}
