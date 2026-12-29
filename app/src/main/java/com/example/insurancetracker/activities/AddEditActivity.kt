package com.example.insurancetracker.activities

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.insurancetracker.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import java.util.*
import kotlin.collections.HashMap

class AddEditActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val dynamicInputs = HashMap<String, EditText>()
    private val dynamicDateValues = HashMap<String, Long>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit)

        val typeSpinner = findViewById<Spinner>(R.id.typeSpinner)
        val bank = findViewById<EditText>(R.id.bankName)
        val fd = findViewById<EditText>(R.id.fdNo)
        val principal = findViewById<EditText>(R.id.principal)
        val open = findViewById<EditText>(R.id.openDate)
        val maturity = findViewById<EditText>(R.id.maturityDate)
        val dynamicContainer = findViewById<LinearLayout>(R.id.dynamicFieldsContainer)
        val save = findViewById<Button>(R.id.saveBtn)

        val types = arrayOf("Select Category", "Investment", "Insurance")
        val spinnerAdapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            types
        )
        spinnerAdapter.setDropDownViewResource(R.layout.spinner_item)
        typeSpinner.adapter = spinnerAdapter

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

        // 🔄 Load dynamic fields from Firestore and then prefill if editing
        db.collection("dynamic_fields").get()
            .addOnSuccessListener { fieldsSnapshot ->
                for (doc in fieldsSnapshot) {
                    val fieldName = doc.getString("name") ?: continue
                    val fieldType = doc.getString("type") ?: "text"

                    val input = EditText(this).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            52.dpToPx()
                        ).apply {
                            setMargins(0, 0, 0, 12)
                        }
                        hint = fieldName
                        setTextColor(resources.getColor(android.R.color.black, theme))
                        setHintTextColor(resources.getColor(android.R.color.darker_gray, theme))
                        textSize = 16f
                        setBackgroundResource(android.R.drawable.editbox_background_normal)
                        setPadding(12, 12, 12, 12)
                    }

                    if (fieldType.equals("date", true)) {
                        input.isFocusable = false
                        input.isClickable = true
                        var dateMillis = 0L
                        input.setOnClickListener {
                            showDatePicker(input) { selectedMillis ->
                                dateMillis = selectedMillis
                                dynamicDateValues[fieldName] = selectedMillis
                            }
                        }
                    }

                    dynamicInputs[fieldName] = input
                    dynamicContainer.addView(input)
                }

                // If editing, fetch document data
                if (id != null) {
                    db.collection("items").document(id).get()
                        .addOnSuccessListener { document ->
                            if (document.exists()) {
                                bank.setText(document.getString("bankName") ?: "")
                                fd.setText(document.getString("fdNo") ?: "")
                                principal.setText(document.getString("principalAmount") ?: "")

                                val existingType = document.getString("type") ?: "Investment"
                                val spinnerIndex = if (existingType.equals("Insurance", true)) 2 else 1
                                typeSpinner.setSelection(spinnerIndex)

                                openMillis = document.getLong("openingDate") ?: 0L
                                maturityMillis = document.getLong("maturityDate") ?: 0L

                                val cal = Calendar.getInstance()
                                if (openMillis != 0L) {
                                    cal.timeInMillis = openMillis
                                    open.setText("${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH)+1}/${cal.get(Calendar.YEAR)}")
                                }
                                if (maturityMillis != 0L) {
                                    cal.timeInMillis = maturityMillis
                                    maturity.setText("${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH)+1}/${cal.get(Calendar.YEAR)}")
                                }

                                // Populate extraFields
                                val extraMap = document.get("extraFields") as? Map<*, *>
                                if (extraMap != null) {
                                    for ((key, value) in extraMap) {
                                        val kStr = key?.toString() ?: continue
                                        val vStr = value?.toString() ?: ""
                                        dynamicInputs[kStr]?.setText(vStr)
                                    }
                                }
                            }
                        }
                }
            }

        save.setOnClickListener {
            val bankNameStr = bank.text.toString().trim()
            if (bankNameStr.isEmpty()) {
                bank.error = "Please enter institution/bank name"
                bank.requestFocus()
                return@setOnClickListener
            }

            val selectedType = typeSpinner.selectedItem?.toString() ?: "Select Category"
            if (selectedType == "Select Category") {
                Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fdNoStr = fd.text.toString().trim()
            val principalStr = principal.text.toString().trim()

            val extraFields = hashMapOf<String, Any>()
            for ((fieldName, editText) in dynamicInputs) {
                extraFields[fieldName] = editText.text.toString().trim()
            }

            val currentUser = auth.currentUser
            if (currentUser == null) {
                auth.signInAnonymously()
                    .addOnSuccessListener { result ->
                        val userId = result.user?.uid ?: "guest"
                        saveRecord(userId, selectedType, bankNameStr, fdNoStr, principalStr, openMillis, maturityMillis, extraFields, id)
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Auth error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            } else {
                saveRecord(currentUser.uid, selectedType, bankNameStr, fdNoStr, principalStr, openMillis, maturityMillis, extraFields, id)
            }
        }
    }

    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }

    private fun saveRecord(
        userId: String,
        type: String,
        bankName: String,
        fdNo: String,
        principalAmount: String,
        openingDate: Long,
        maturityDate: Long,
        extraFields: HashMap<String, Any>,
        id: String?
    ) {
        val data = hashMapOf(
            "userId" to userId,
            "type" to type,
            "bankName" to bankName,
            "fdNo" to fdNo,
            "principalAmount" to principalAmount,
            "openingDate" to openingDate,
            "maturityDate" to maturityDate,
            "extraFields" to extraFields
        )

        if (id != null) {
            db.collection("items").document(id).set(data)
                .addOnSuccessListener {
                    Toast.makeText(this, "Updated Successfully", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Save Failed: ${it.message}", Toast.LENGTH_LONG).show()
                }
        } else {
            db.collection("items").add(data)
                .addOnSuccessListener {
                    Toast.makeText(this, "Saved Successfully", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Save Failed: ${it.message}", Toast.LENGTH_LONG).show()
                }
        }
    }
}
