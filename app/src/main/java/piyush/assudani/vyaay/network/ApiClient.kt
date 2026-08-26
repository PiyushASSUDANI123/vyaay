package piyush.assudani.vyaay.network

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object ApiClient {
    private val db = FirebaseFirestore.getInstance()

    suspend fun saveExpense(amount: String, sourceApp: String = "UPI App"): Boolean {
        return try {
            val cleanAmount = amount.replace(Regex("[^0-9.]"), "")
            
            val expenseData = hashMapOf(
                "amount" to cleanAmount,
                "app" to sourceApp,
                "timestamp" to System.currentTimeMillis(),
                "formattedAmount" to amount
            )

            // 'expenses' naam ke collection mein data save karega
            db.collection("expenses")
                .add(expenseData)
                .await() // Coroutine wait karega jab tak data upload na ho jaye
                
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
