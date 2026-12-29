package com.example.insurancetracker.activities

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.insurancetracker.R
import com.google.firebase.firestore.FirebaseFirestore

class DynamicTableActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private lateinit var columnsRecyclerView: RecyclerView
    private val columnList = ArrayList<HashMap<String, String>>()
    private lateinit var columnAdapter: ColumnAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dynamic_table)

        val fieldInput = findViewById<EditText>(R.id.fieldInput)
        val addFieldBtn = findViewById<Button>(R.id.addFieldBtn)
        val spinner = findViewById<Spinner>(R.id.typeSpinner)
        columnsRecyclerView = findViewById(R.id.columnsRecyclerView)

        val types = arrayOf("Select Column Type", "text", "date")
        val spinnerAdapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            types
        )
        spinnerAdapter.setDropDownViewResource(R.layout.spinner_item)
        spinner.adapter = spinnerAdapter

        columnsRecyclerView.layoutManager = LinearLayoutManager(this)
        columnAdapter = ColumnAdapter(this, columnList) {
            loadColumns()
        }
        columnsRecyclerView.adapter = columnAdapter

        loadColumns()

        addFieldBtn.setOnClickListener {
            val fieldName = fieldInput.text.toString().trim()
            val selectedType = spinner.selectedItem.toString()

            if (fieldName.isEmpty()) {
                Toast.makeText(this, "Enter column name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedType == "Select Column Type") {
                Toast.makeText(this, "Please select column type", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val data = hashMapOf(
                "name" to fieldName,
                "type" to selectedType
            )

            db.collection("dynamic_fields")
                .add(data)
                .addOnSuccessListener {
                    Toast.makeText(this, "Column Added", Toast.LENGTH_SHORT).show()
                    fieldInput.text.clear()
                    spinner.setSelection(0)
                    loadColumns()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun loadColumns() {
        db.collection("dynamic_fields").get()
            .addOnSuccessListener { result ->
                columnList.clear()
                for (doc in result) {
                    val map = hashMapOf(
                        "id" to doc.id,
                        "name" to (doc.getString("name") ?: ""),
                        "type" to (doc.getString("type") ?: "text")
                    )
                    columnList.add(map)
                }
                columnAdapter.notifyDataSetChanged()
            }
    }

    class ColumnAdapter(
        private val context: Context,
        private val list: List<HashMap<String, String>>,
        private val onDelete: () -> Unit
    ) : RecyclerView.Adapter<ColumnAdapter.ViewHolder>() {

        private val db = FirebaseFirestore.getInstance()

        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val nameTv: TextView = itemView.findViewById(R.id.columnNameTv)
            val typeTv: TextView = itemView.findViewById(R.id.columnTypeTv)
            val deleteBtn: Button = itemView.findViewById(R.id.deleteColumnBtn)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.column_row, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            val id = item["id"] ?: ""
            val name = item["name"] ?: ""
            val type = item["type"] ?: "text"

            holder.nameTv.text = name
            holder.typeTv.text = "Type: $type"

            holder.deleteBtn.setOnClickListener {
                if (id.isNotEmpty()) {
                    db.collection("dynamic_fields").document(id).delete()
                        .addOnSuccessListener {
                            Toast.makeText(context, "Column Deleted", Toast.LENGTH_SHORT).show()
                            onDelete()
                        }
                        .addOnFailureListener {
                            Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                }
            }
        }

        override fun getItemCount() = list.size
    }
}
