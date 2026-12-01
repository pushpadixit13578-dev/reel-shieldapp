package com.reelshield.blocker

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class BlockOverlayActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_block_overlay)

        val appName = intent.getStringExtra("APP_NAME") ?: "Short Video"
        val titleView = findViewById<TextView>(R.id.tvBlockTitle)
        val messageView = findViewById<TextView>(R.id.tvBlockMessage)
        val closeButton = findViewById<Button>(R.id.btnReturnFocus)

        titleView.text = "$appName Reels Blocked"
        messageView.text = "Reels blocked. Stay focused on what matters."

        closeButton.setOnClickListener {
            finish()
        }
    }
}
