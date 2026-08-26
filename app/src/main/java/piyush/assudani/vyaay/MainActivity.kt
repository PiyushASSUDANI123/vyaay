package piyush.assudani.vyaay

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.accessibilityservice.AccessibilityServiceInfo
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import piyush.assudani.vyaay.adapters.ExpenseAdapter
import piyush.assudani.vyaay.models.Expense

class MainActivity : AppCompatActivity() {

    private lateinit var llSetupContainer: View
    private lateinit var llDashboardContainer: View
    private lateinit var tvAccessibilityStatus: TextView
    private lateinit var tvOverlayStatus: TextView
    
    private lateinit var rvExpenses: RecyclerView
    private lateinit var adapter: ExpenseAdapter
    private val expenseList = mutableListOf<Expense>()
    
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        llSetupContainer = findViewById(R.id.llSetupContainer)
        llDashboardContainer = findViewById(R.id.llDashboardContainer)
        
        tvAccessibilityStatus = findViewById(R.id.tvAccessibilityStatus)
        tvOverlayStatus = findViewById(R.id.tvOverlayStatus)
        
        rvExpenses = findViewById(R.id.rvExpenses)
        rvExpenses.layoutManager = LinearLayoutManager(this)
        adapter = ExpenseAdapter(expenseList)
        rvExpenses.adapter = adapter

        findViewById<View>(R.id.btnEnableAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<View>(R.id.btnEnableOverlay).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }
        
        setupFirestoreListener()
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
    }

    private fun checkPermissions() {
        val overlayEnabled = Settings.canDrawOverlays(this)
        val accessibilityEnabled = isAccessibilityServiceEnabled(this, UpiMonitorService::class.java)

        if (overlayEnabled && accessibilityEnabled) {
            // Setup Complete! Show Dashboard
            llSetupContainer.visibility = View.GONE
            llDashboardContainer.visibility = View.VISIBLE
        } else {
            // Show Setup
            llSetupContainer.visibility = View.VISIBLE
            llDashboardContainer.visibility = View.GONE

            if (overlayEnabled) {
                tvOverlayStatus.text = "Display Over Other Apps: Enabled"
                tvOverlayStatus.setTextColor(android.graphics.Color.parseColor("#10B981"))
            } else {
                tvOverlayStatus.text = "Display Over Other Apps: Disabled"
                tvOverlayStatus.setTextColor(android.graphics.Color.parseColor("#64748B"))
            }

            if (accessibilityEnabled) {
                tvAccessibilityStatus.text = "Accessibility Service: Enabled"
                tvAccessibilityStatus.setTextColor(android.graphics.Color.parseColor("#10B981"))
            } else {
                tvAccessibilityStatus.text = "Accessibility Service: Disabled"
                tvAccessibilityStatus.setTextColor(android.graphics.Color.parseColor("#64748B"))
            }
        }
    }

    private fun setupFirestoreListener() {
        db.collection("expenses")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("MainActivity", "Listen failed.", e)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    expenseList.clear()
                    for (document in snapshot.documents) {
                        val expense = document.toObject(Expense::class.java)
                        if (expense != null) {
                            expenseList.add(expense)
                        }
                    }
                    adapter.notifyDataSetChanged()
                }
            }
    }

    private fun isAccessibilityServiceEnabled(context: Context, accessibilityService: Class<*>): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        for (service in enabledServices) {
            val serviceInfo = service.resolveInfo.serviceInfo
            if (serviceInfo.packageName == context.packageName && serviceInfo.name == accessibilityService.name) {
                return true
            }
        }
        return false
    }
}
