package com.example.insurancetracker.activities

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.insurancetracker.R
import com.example.insurancetracker.adapters.ItemAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var searchBox: EditText
    private lateinit var emptyView: TextView
    private lateinit var filterSpinner: Spinner

    private val list = ArrayList<HashMap<String, Any>>()
    private val fullList = ArrayList<HashMap<String, Any>>()



    private lateinit var adapter: ItemAdapter
    private val db = FirebaseFirestore.getInstance()

    // 🔥 Selected filter field
    private var selectedField = "all"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)

        recyclerView = findViewById(R.id.recyclerView)
        searchBox = findViewById(R.id.searchBox)
        emptyView = findViewById(R.id.emptyView)
        filterSpinner = findViewById(R.id.filterSpinner)

        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = ItemAdapter(this, list) {
            loadData()
        }
        recyclerView.adapter = adapter

        setupSpinner()
        loadData()

        // 🔍 SEARCH
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                filter(text.toString())
            }
        })
    }

    // 🔥 SPINNER SETUP
    private fun setupSpinner() {

        val options = arrayOf(
            "All Fields",
            "Bank Name",
            "Ref Number",
            "Amount"
        )

        val adapterSpinner = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            options
        )

        filterSpinner.adapter = adapterSpinner

        filterSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {

            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {

                selectedField = when (position) {
                    0 -> "all"
                    1 -> "bankName"
                    2 -> "fdNo"
                    3 -> "principalAmount"
                    else -> "all"
                }

                filter(searchBox.text.toString())
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun loadData() {

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        db.collection("items")
            .whereEqualTo("userId", userId)
            .get()   // ❌ removed orderBy (important)
            .addOnSuccessListener { result ->

                fullList.clear()

                for (doc in result) {
                    val data = doc.data as HashMap<String, Any>
                    data["id"] = doc.id
                    fullList.add(data)
                }

                // ✅ SORT manually (instead of Firestore)
                fullList.sortBy {
                    (it["maturityDate"] as? Long) ?: 0L
                }

                list.clear()
                list.addAll(fullList)

                updateUI()
            }
    }

    // 🔥 FILTER BASED ON SELECTED FIELD
    private fun filter(query: String) {

        val filtered = fullList.filter { item ->

            if (selectedField == "all") {

                // 🔥 Search all top-level fields EXCEPT extraFields
                val normalMatch = item
                    .filterKeys { it != "extraFields" }
                    .values.any {
                        it.toString().contains(query, true)
                    }

                // 🔥 Search inside dynamic fields
                val extraMap = item["extraFields"] as? Map<*, *>

                val extraMatch = extraMap?.values?.any {
                    it.toString().contains(query, true)
                } ?: false

                normalMatch || extraMatch

            } else {
                item[selectedField]?.toString()?.contains(query, true) == true
            }
        }

        list.clear()
        list.addAll(filtered)

        updateUI()
    }

    private fun updateUI() {

        if (list.isEmpty()) {
            emptyView.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyView.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            adapter.notifyDataSetChanged()
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }
}