package piyush.assudani.vyaay.models

data class Expense(
    val amount: String = "",
    val app: String = "",
    val timestamp: Long = 0L,
    val formattedAmount: String = ""
)
