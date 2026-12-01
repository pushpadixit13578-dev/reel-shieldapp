package com.reelshield.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Calendar

data class AppRule(
    val packageName: String,
    val appName: String,
    val blockedViewIds: List<String>,
    val blockedDescriptions: List<String>
)

class ReelBlockerAccessibilityService : AccessibilityService() {

    companion object {
        const val ACTION_BACK = "ACTION_BACK"
        const val ACTION_HOME = "ACTION_HOME"
        const val ACTION_OVERLAY = "ACTION_OVERLAY"

        private const val ACTION_MODE = "ACTION_BACK"
        private const val ALWAYS_ON = true
        private const val START_TIME = "06:00"
        private const val END_TIME = "23:30"
        private const val COOLDOWN_MS = 2000L
    }

    private var lastBlockTimestamp = 0L

    private val rules = listOf(
        AppRule(
            packageName = "com.instagram.android",
            appName = "Instagram",
            blockedViewIds = listOf("com.instagram.android:id/clips_viewer_view_pager", "com.instagram.android:id/reel_viewer_root", "com.instagram.android:id/clips_video_container", "com.instagram.android:id/clips_tab"),
            blockedDescriptions = listOf("Reels", "Reel")
        ),
        AppRule(
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            blockedViewIds = listOf("com.google.android.youtube:id/reel_watch_fragment_root", "com.google.android.youtube:id/reel_recycler", "com.google.android.youtube:id/shorts_player_view"),
            blockedDescriptions = listOf("Shorts")
        ),
        AppRule(
            packageName = "com.facebook.katana",
            appName = "Facebook",
            blockedViewIds = listOf("com.facebook.katana:id/fb_reels_container", "com.facebook.katana:id/reels_viewer_root"),
            blockedDescriptions = listOf("Reels")
        )
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return

        val prefs = getSharedPreferences("reelshield_prefs", MODE_PRIVATE)
        if (!prefs.getBoolean("blocker_enabled", true)) return
        if (!isWithinActiveSchedule()) return

        val rule = rules.firstOrNull { it.packageName == pkg } ?: return
        val rootNode = rootInActiveWindow ?: return

        val now = SystemClock.elapsedRealtime()
        if (now - lastBlockTimestamp < COOLDOWN_MS) return

        val matched = containsBlockedNode(rootNode, rule)
        if (matched) {
            lastBlockTimestamp = now
            val count = prefs.getInt("blocked_count", 0) + 1
            prefs.edit().putInt("blocked_count", count).apply()
            executeBlockAction(rule.appName)
        }
    }

    private fun containsBlockedNode(node: AccessibilityNodeInfo?, rule: AppRule): Boolean {
        if (node == null) return false

        val viewId = node.viewIdResourceName
        if (viewId != null && rule.blockedViewIds.any { viewId.equals(it, ignoreCase = true) }) {
            return true
        }

        val desc = node.contentDescription?.toString()
        if (desc != null && node.isSelected && rule.blockedDescriptions.any { desc.equals(it, ignoreCase = true) }) {
            return true
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (containsBlockedNode(child, rule)) {
                return true
            }
        }
        return false
    }

    private fun executeBlockAction(appName: String) {
        when (ACTION_MODE) {
            ACTION_HOME -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
            ACTION_OVERLAY -> {
                performGlobalAction(GLOBAL_ACTION_BACK)
                val intent = Intent(this, BlockOverlayActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra("APP_NAME", appName)
                }
                startActivity(intent)
            }
            else -> {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    private fun isWithinActiveSchedule(): Boolean {
        if (ALWAYS_ON) return true
        val cal = Calendar.getInstance()
        val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startParts = START_TIME.split(":").mapNotNull { it.toIntOrNull() }
        val endParts = END_TIME.split(":").mapNotNull { it.toIntOrNull() }
        if (startParts.size != 2 || endParts.size != 2) return true
        val startMin = startParts[0] * 60 + startParts[1]
        val endMin = endParts[0] * 60 + endParts[1]
        return if (startMin <= endMin) {
            currentMinutes in startMin..endMin
        } else {
            currentMinutes >= startMin || currentMinutes <= endMin
        }
    }

    override fun onInterrupt() {
        // Required override for AccessibilityService
    }
}
