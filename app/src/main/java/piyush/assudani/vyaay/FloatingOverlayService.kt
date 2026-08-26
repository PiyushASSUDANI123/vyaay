package piyush.assudani.vyaay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import piyush.assudani.vyaay.network.ApiClient

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private val serviceScope = CoroutineScope(Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val amount = intent?.getStringExtra("AMOUNT") ?: "₹0.00"
        val sourceApp = intent?.getStringExtra("SOURCE_APP") ?: "UPI App"

        if (!::windowManager.isInitialized) {
            showFloatingWindow(amount, sourceApp)
        } else {
            floatingView.findViewById<TextView>(R.id.tvAmount).text = amount
            // Optionally show sourceApp in UI if you add a TextView for it later
        }
        
        return START_NOT_STICKY
    }

    private fun showFloatingWindow(amount: String, sourceApp: String) {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        
        // Fix: Use ContextThemeWrapper for Material Components in WindowManager
        val contextThemeWrapper = android.view.ContextThemeWrapper(this, R.style.Theme_Vyaay)
        val inflater = android.view.LayoutInflater.from(contextThemeWrapper)
        floatingView = inflater.inflate(R.layout.overlay_expense_popup, null)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        params.y = 100 // Slight offset from top

        val tvAmount = floatingView.findViewById<TextView>(R.id.tvAmount)
        tvAmount.text = amount

        val btnSave = floatingView.findViewById<View>(R.id.btnSave)
        val btnDismiss = floatingView.findViewById<View>(R.id.btnDismiss)

        btnDismiss.setOnClickListener {
            stopSelf()
        }

        btnSave.setOnClickListener {
            btnSave.isEnabled = false // Prevent double clicks
            Toast.makeText(this, "Saving expense from $sourceApp...", Toast.LENGTH_SHORT).show()
            
            serviceScope.launch {
                val success = ApiClient.saveExpense(amount, sourceApp)
                withContext(Dispatchers.Main) {
                    if (success) {
                        Toast.makeText(this@FloatingOverlayService, "Expense Saved Successfully!", Toast.LENGTH_SHORT).show()
                        stopSelf()
                    } else {
                        Toast.makeText(this@FloatingOverlayService, "Failed to save. Try again.", Toast.LENGTH_SHORT).show()
                        btnSave.isEnabled = true
                    }
                }
            }
        }

        windowManager.addView(floatingView, params)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::windowManager.isInitialized && ::floatingView.isInitialized) {
            windowManager.removeView(floatingView)
        }
    }
}
