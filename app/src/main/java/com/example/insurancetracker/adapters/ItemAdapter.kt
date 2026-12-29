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
        val typeBadge: TextView = itemView.findViewById(R.id.typeBadge)
        val amount: TextView = itemView.findViewById(R.id.amount)
        val refNo: TextView = itemView.findViewById(R.id.refNo)
        val openDate: TextView = itemView.findViewById(R.id.openDate)
        val maturityDate: TextView = itemView.findViewById(R.id.maturityDate)
        val extraFieldsTv: TextView = itemView.findViewById(R.id.extraFieldsTv)
        val days: TextView = itemView.findViewById(R.id.daysLeft)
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
        val type = item["type"]?.toString() ?: "Investment"
        val fd = item["fdNo"]?.toString() ?: "-"
        val amount = item["principalAmount"]?.toString() ?: "0"
        val maturity = item["maturityDate"] as? Long ?: 0L
        val opening = item["openingDate"] as? Long ?: 0L
        val id = item["id"]?.toString() ?: ""

        holder.title.text = bank
        holder.typeBadge.text = type
        if (type.equals("Insurance", true)) {
            holder.typeBadge.setBackgroundColor(Color.parseColor("#7B1FA2")) // Purple for Insurance
        } else {
            holder.typeBadge.setBackgroundColor(Color.parseColor("#1976D2")) // Blue for Investment
        }

        holder.amount.text = "₹ $amount"
        holder.refNo.text = "Ref No: $fd"

        // ✅ DATE FORMAT
        holder.openDate.text = "Opening: ${formatDate(opening)}"
        holder.maturityDate.text = "Maturity: ${formatDate(maturity)}"

        // ✅ DYNAMIC / EXTRA FIELDS
        val extraMap = item["extraFields"] as? Map<*, *>
        if (!extraMap.isNullOrEmpty()) {
            val sb = StringBuilder()
            for ((k, v) in extraMap) {
                if (v != null && v.toString().isNotBlank()) {
                    if (sb.isNotEmpty()) sb.append(" | ")
                    sb.append("$k: $v")
                }
            }
            if (sb.isNotEmpty()) {
                holder.extraFieldsTv.text = sb.toString()
                holder.extraFieldsTv.visibility = View.VISIBLE
            } else {
                holder.extraFieldsTv.visibility = View.GONE
            }
        } else {
            holder.extraFieldsTv.visibility = View.GONE
        }

        // ✅ DAYS LEFT
        val todayCal = Calendar.getInstance()
        val maturityCal = Calendar.getInstance()
        maturityCal.timeInMillis = maturity

        if (maturity == 0L) {
            holder.days.text = "No maturity date"
            holder.days.setTextColor(Color.parseColor("#666666"))
        } else if (maturity < System.currentTimeMillis()) {
            holder.days.text = "Expired"
            holder.days.setTextColor(Color.parseColor("#D32F2F"))
        } else {
            val diff = getDateDifference(todayCal, maturityCal)
            holder.days.text = "${diff.first}y ${diff.second}m ${diff.third}d left"
            holder.days.setTextColor(Color.parseColor("#2E7D32"))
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
            intent.putExtra("type", type)
            intent.putExtra("fd", fd)
            intent.putExtra("amount", amount)
            intent.putExtra("maturity", maturity)
            intent.putExtra("open", opening)
            context.startActivity(intent)
        }
    }

    override fun getItemCount() = list.size

    private fun formatDate(millis: Long): String {
        if (millis == 0L) return "-"
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.YEAR)}"
    }

    private fun getDateDifference(start: Calendar, end: Calendar): Triple<Int, Int, Int> {
        var years = end.get(Calendar.YEAR) - start.get(Calendar.YEAR)
        var months = end.get(Calendar.MONTH) - start.get(Calendar.MONTH)
        var days = end.get(Calendar.DAY_OF_MONTH) - start.get(Calendar.DAY_OF_MONTH)

        if (days < 0) {
            months--
            val temp = start.clone() as Calendar
            temp.add(Calendar.MONTH, 1)
            days += temp.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        if (months < 0) {
            years--
            months += 12
        }

        return Triple(years, months, days)
    }
}
