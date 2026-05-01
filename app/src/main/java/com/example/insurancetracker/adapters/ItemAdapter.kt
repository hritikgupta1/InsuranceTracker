package com.example.insurancetracker.adapters

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.insurancetracker.R
import com.example.insurancetracker.activities.AddEditActivity
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class ItemAdapter(
    private val context: Context,
    private val list: List<HashMap<String, Any>>,
    private val onDelete: () -> Unit
) : RecyclerView.Adapter<ItemAdapter.ViewHolder>() {

    private val db = FirebaseFirestore.getInstance()

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title: TextView = itemView.findViewById(R.id.title)
        val amount: TextView = itemView.findViewById(R.id.amount)
        val days: TextView = itemView.findViewById(R.id.daysLeft)

        // ✅ NEW
        val openDate: TextView = itemView.findViewById(R.id.openDate)
        val maturityDate: TextView = itemView.findViewById(R.id.maturityDate)

        val edit: Button = itemView.findViewById(R.id.editBtn)
        val delete: Button = itemView.findViewById(R.id.deleteBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_row, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]

        val bank = item["bankName"]?.toString() ?: "Bank"
        val fd = item["fdNo"]?.toString() ?: "-"
        val amount = item["principalAmount"]?.toString() ?: "0"
        val maturity = item["maturityDate"] as? Long ?: 0L
        val opening = item["openingDate"] as? Long ?: 0L
        val id = item["id"]?.toString() ?: ""

        holder.title.text = "$bank (FD: $fd)"
        holder.amount.text = "₹ $amount"

        // ✅ DATE FORMAT
        holder.openDate.text = "Opening: ${formatDate(opening)}"
        holder.maturityDate.text = "Maturity: ${formatDate(maturity)}"

        // ✅ DAYS LEFT
        val today = System.currentTimeMillis()
        val daysLeft = (maturity - today) / (1000 * 60 * 60 * 24)

        holder.days.text = when {
            maturity == 0L -> "No maturity date"
            maturity < today -> "Expired"
            else -> "$daysLeft days left"
        }

        // ✅ LIGHT COLOR CODING
        if (maturity < today && maturity != 0L) {
            holder.itemView.setBackgroundColor(Color.parseColor("#FFCDD2")) // light red
        } else {
            holder.itemView.setBackgroundColor(Color.parseColor("#C8E6C9")) // light green
        }

        // 🔥 DELETE
        holder.delete.setOnClickListener {
            if (id.isNotEmpty()) {
                db.collection("items").document(id).delete()
                    .addOnSuccessListener {
                        onDelete()
                    }
            }
        }

        // 🔥 EDIT
        holder.edit.setOnClickListener {
            val intent = Intent(context, AddEditActivity::class.java)

            intent.putExtra("id", id)
            intent.putExtra("bank", bank)
            intent.putExtra("fd", fd)
            intent.putExtra("amount", amount)
            intent.putExtra("maturity", maturity)
            intent.putExtra("open", opening)

            context.startActivity(intent)
        }
    }

    override fun getItemCount() = list.size

    // ✅ HELPER FUNCTION
    private fun formatDate(millis: Long): String {
        if (millis == 0L) return "-"
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.YEAR)}"
    }
}