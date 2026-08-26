package piyush.assudani.vyaay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.util.Log

class UpiMonitorService : AccessibilityService() {

    private val upiApps = mapOf(
        "com.google.android.apps.nbu.paisa.user" to "Google Pay",
        "com.phonepe.app" to "PhonePe",
        "net.one97.paytm" to "Paytm",
        "com.dreamplug.androidapp" to "CRED",
        "in.org.npci.upiapp" to "BHIM",
        "in.amazon.mShop.android.shopping" to "Amazon Pay",
        "com.whatsapp" to "WhatsApp Pay",
        "com.supermoney" to "Supermoney", // Generic match base
        "club.pop" to "Pop" // Generic match base
    )

    private val successKeywords = listOf(
        "successful", "success", "paid to", "sent to", "payment of", "paid successfully"
    )

    private var lastProcessedAmount: String = ""
    private var lastProcessedTime: Long = 0

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString() ?: return
        
        // 1. Check if the event is from a payment app
        val appName = identifyApp(packageName)
        if (appName == null) return

        val rootNode = rootInActiveWindow ?: return
        
        val textNodes = mutableListOf<String>()
        extractTextFromNodes(rootNode, textNodes)
        
        val fullText = textNodes.joinToString(" ").lowercase()
        
        // 2. Resilient check: Look for any success keyword instead of exact sentences
        val isSuccessScreen = successKeywords.any { fullText.contains(it) }
        
        if (isSuccessScreen) {
            // 3. Extract amount using Regex (supports ₹, Rs, INR)
            val amountRegex = Regex("(?:₹|rs\\.?|inr)\\s?(\\d+(?:,\\d+)*(?:\\.\\d{1,2})?)")
            val matchResult = amountRegex.find(fullText)
            
            if (matchResult != null) {
                // The actual number without the currency symbol is in group 1
                val amountValue = matchResult.groupValues[1]
                val amountStr = "₹$amountValue"
                
                // Prevent duplicate triggers for the same transaction within 10 seconds
                val currentTime = System.currentTimeMillis()
                if (amountStr == lastProcessedAmount && (currentTime - lastProcessedTime) < 10000) {
                    return
                }

                lastProcessedAmount = amountStr
                lastProcessedTime = currentTime

                Log.d("UpiMonitor", "Payment Detected! App: $appName, Amount: $amountStr")
                
                showOverlay(amountStr, appName)
            }
        }
    }

    private fun identifyApp(packageName: String): String? {
        // Exact match
        if (upiApps.containsKey(packageName)) return upiApps[packageName]
        
        // Fuzzy match for resilience against package changes
        val lowerPackage = packageName.lowercase()
        if (lowerPackage.contains("phonepe")) return "PhonePe"
        if (lowerPackage.contains("paytm")) return "Paytm"
        if (lowerPackage.contains("supermoney")) return "Supermoney"
        if (lowerPackage.contains("pop")) return "Pop"
        if (lowerPackage.contains("gpay") || lowerPackage.contains("paisa.user")) return "Google Pay"
        if (lowerPackage.contains("upi")) return "UPI App"
        
        return null
    }
    
    private fun extractTextFromNodes(node: AccessibilityNodeInfo?, textNodes: MutableList<String>) {
        if (node == null) return
        
        if (node.text != null) {
            textNodes.add(node.text.toString())
        } else if (node.contentDescription != null) {
            textNodes.add(node.contentDescription.toString())
        }
        
        for (i in 0 until node.childCount) {
            extractTextFromNodes(node.getChild(i), textNodes)
        }
    }

    private fun showOverlay(amount: String, sourceApp: String) {
        val intent = Intent(this, FloatingOverlayService::class.java)
        intent.putExtra("AMOUNT", amount)
        intent.putExtra("SOURCE_APP", sourceApp)
        startService(intent)
    }

    override fun onInterrupt() {
        // Service interrupted
    }
}
