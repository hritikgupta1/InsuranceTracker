package com.example.insurancetracker.activities

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.insurancetracker.R
import com.google.firebase.firestore.FirebaseFirestore

class DynamicTableActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dynamic_table)

        val fieldInput = findViewById<EditText>(R.id.fieldInput)
        val addFieldBtn = findViewById<Button>(R.id.addFieldBtn)
        val spinner = findViewById<Spinner>(R.id.typeSpinner)

        val types = arrayOf("text", "date")

        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            types
        )

        addFieldBtn.setOnClickListener {

            val fieldName = fieldInput.text.toString().trim()
            val selectedType = spinner.selectedItem.toString()  // ✅ FIX

            if (fieldName.isEmpty()) {
                Toast.makeText(this, "Enter field name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val data = hashMapOf(
                "name" to fieldName,
                "type" to selectedType   // now works
            )

            db.collection("dynamic_fields")
                .add(data)
                .addOnSuccessListener {
                    Toast.makeText(this, "Field Added", Toast.LENGTH_SHORT).show()
                    fieldInput.text.clear()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }
}