package com.example.insurancetracker.activities

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.insurancetracker.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import java.util.*

class AddEditActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit)

        val bank = findViewById<EditText>(R.id.bankName)
        val fd = findViewById<EditText>(R.id.fdNo)
        val principal = findViewById<EditText>(R.id.principal)
        val open = findViewById<EditText>(R.id.openDate)
        val maturity = findViewById<EditText>(R.id.maturityDate)
        val save = findViewById<Button>(R.id.saveBtn)

        val id = intent.getStringExtra("id")

        var openMillis = 0L
        var maturityMillis = 0L

        fun showDatePicker(target: EditText, callback: (Long) -> Unit) {
            val cal = Calendar.getInstance()
            DatePickerDialog(this,
                { _, y, m, d ->
                    cal.set(y, m, d)
                    target.setText("$d/${m+1}/$y")
                    callback(cal.timeInMillis)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        open.setOnClickListener {
            showDatePicker(open) { openMillis = it }
        }

        maturity.setOnClickListener {
            showDatePicker(maturity) { maturityMillis = it }
        }

        // 🔥 PREFILL
        if (id != null) {
            bank.setText(intent.getStringExtra("bank"))
            fd.setText(intent.getStringExtra("fd"))
            principal.setText(intent.getStringExtra("amount"))

            openMillis = intent.getLongExtra("open", 0)
            maturityMillis = intent.getLongExtra("maturity", 0)

            val cal = Calendar.getInstance()

            if (openMillis != 0L) {
                cal.timeInMillis = openMillis
                open.setText("${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH)+1}/${cal.get(Calendar.YEAR)}")
            }

            if (maturityMillis != 0L) {
                cal.timeInMillis = maturityMillis
                maturity.setText("${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH)+1}/${cal.get(Calendar.YEAR)}")
            }
        }

        save.setOnClickListener {

            val userId = FirebaseAuth.getInstance().currentUser?.uid

            if (userId == null) {
                Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val data = hashMapOf(
                "userId" to userId,   // 🔥 IMPORTANT
                "bankName" to bank.text.toString(),
                "fdNo" to fd.text.toString(),
                "principalAmount" to principal.text.toString(),
                "openingDate" to openMillis,
                "maturityDate" to maturityMillis
            )

            if (id != null) {
                db.collection("items").document(id).set(data)
            } else {
                db.collection("items").add(data)
            }

            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}