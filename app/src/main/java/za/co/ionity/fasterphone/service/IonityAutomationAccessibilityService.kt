package za.co.ionity.fasterphone.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque

/**
 * Optional Tier-2 Accessibility Automation Service.
 * Allows unrooted Android 6–16 phones to automate Force Stop & Clear Cache in System Settings
 * while strictly skipping Protected Apps & Protected Caches.
 */
class IonityAutomationAccessibilityService : AccessibilityService() {

    enum class QueueMode { IDLE, FORCE_STOP, CLEAR_CACHE }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (currentMode == QueueMode.IDLE || pendingPackages.isEmpty()) return
        val root = rootInActiveWindow ?: return

        when (currentMode) {
            QueueMode.FORCE_STOP -> handleForceStopScreen(root)
            QueueMode.CLEAR_CACHE -> handleClearCacheScreen(root)
            QueueMode.IDLE -> Unit
        }
    }

    private fun handleForceStopScreen(root: AccessibilityNodeInfo) {
        val confirmLabels = listOf("OK", "Force stop", "Stop")
        if (clickFirstMatching(root, listOf("Force stop", "FORCE STOP"))) {
            return
        }
        if (clickFirstMatching(root, confirmLabels)) {
            advanceQueue()
        }
    }

    private fun handleClearCacheScreen(root: AccessibilityNodeInfo) {
        if (clickFirstMatching(root, listOf("Storage & cache", "Storage", "Storage usage"))) {
            return
        }
        if (clickFirstMatching(root, listOf("Clear cache", "CLEAR CACHE"))) {
            advanceQueue()
        }
    }

    private fun clickFirstMatching(root: AccessibilityNodeInfo, labels: List<String>): Boolean {
        for (label in labels) {
            val nodes = root.findAccessibilityNodeInfosByText(label) ?: continue
            for (node in nodes) {
                val target = findClickableParent(node)
                if (target != null && target.isEnabled) {
                    target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    return true
                }
            }
        }
        return false
    }

    private fun findClickableParent(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var cur = node
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur.isClickable) return cur
            cur = cur.parent
            depth++
        }
        return null
    }

    private fun advanceQueue() {
        val next = pendingPackages.pollFirst()
        if (next == null) {
            currentMode = QueueMode.IDLE
            _statusText.value = "Automation batch complete."
            performGlobalAction(GLOBAL_ACTION_BACK)
            return
        }
        _statusText.value = "Automating ${currentMode.name.lowercase()}: $next (${pendingPackages.size} left)"
        openAppDetails(next)
    }

    private fun openAppDetails(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        runCatching { startActivity(intent) }
    }

    override fun onInterrupt() {
        currentMode = QueueMode.IDLE
        pendingPackages.clear()
    }

    override fun onDestroy() {
        _isConnected.value = false
        currentMode = QueueMode.IDLE
        pendingPackages.clear()
        super.onDestroy()
    }

    companion object {
        private val pendingPackages = ArrayDeque<String>()
        private var currentMode: QueueMode = QueueMode.IDLE

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _statusText = MutableStateFlow("Idle")
        val statusText: StateFlow<String> = _statusText.asStateFlow()

        fun enqueueBatch(packages: List<String>, mode: QueueMode) {
            pendingPackages.clear()
            pendingPackages.addAll(packages)
            currentMode = if (packages.isNotEmpty()) mode else QueueMode.IDLE
            _statusText.value = if (packages.isNotEmpty()) {
                "Queued ${packages.size} apps for ${mode.name.lowercase()}."
            } else {
                "No eligible apps in queue."
            }
        }
    }
}
