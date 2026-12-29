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
import java.text.NumberFormat
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.HashMap

class ListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var searchBox: EditText
    private lateinit var emptyView: TextView
    private lateinit var filterSpinner: Spinner
    private lateinit var totalCountTv: TextView
    private lateinit var totalAmountTv: TextView

    private val list = ArrayList<HashMap<String, Any>>()
    private val fullList = ArrayList<HashMap<String, Any>>()

    private lateinit var adapter: ItemAdapter
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // Filter selection: 0: All, 1: Investments, 2: Insurance, 3: Bank Name, 4: Ref Number, 5: Amount
    private var selectedFilterIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)

        recyclerView = findViewById(R.id.recyclerView)
        searchBox = findViewById(R.id.searchBox)
        emptyView = findViewById(R.id.emptyView)
        filterSpinner = findViewById(R.id.filterSpinner)
        totalCountTv = findViewById(R.id.totalCountTv)
        totalAmountTv = findViewById(R.id.totalAmountTv)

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

    private fun setupSpinner() {
        val options = arrayOf(
            "All Records",
            "Investments",
            "Insurance",
            "Bank / Inst",
            "Ref Number",
            "Amount"
        )

        val adapterSpinner = ArrayAdapter(
            this,
            R.layout.spinner_item,
            options
        )
        adapterSpinner.setDropDownViewResource(R.layout.spinner_item)
        filterSpinner.adapter = adapterSpinner

        filterSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedFilterIndex = position
                filter(searchBox.text.toString())
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun loadData() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            auth.signInAnonymously()
                .addOnSuccessListener { result ->
                    fetchItems(result.user?.uid ?: "guest")
                }
                .addOnFailureListener {
                    fetchItemsWithoutFilter()
                }
        } else {
            fetchItems(currentUser.uid)
        }
    }

    private fun fetchItems(userId: String) {
        db.collection("items")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { result ->
                fullList.clear()

                for (doc in result) {
                    val data = doc.data as HashMap<String, Any>
                    data["id"] = doc.id
                    fullList.add(data)
                }

                if (fullList.isEmpty() && userId != "guest") {
                    db.collection("items")
                        .whereEqualTo("userId", "guest")
                        .get()
                        .addOnSuccessListener { guestResult ->
                            for (doc in guestResult) {
                                val data = doc.data as HashMap<String, Any>
                                data["id"] = doc.id
                                fullList.add(data)
                            }
                            sortAndFilterList()
                        }
                        .addOnFailureListener {
                            sortAndFilterList()
                        }
                } else {
                    sortAndFilterList()
                }
            }
            .addOnFailureListener {
                fetchItemsWithoutFilter()
            }
    }

    private fun fetchItemsWithoutFilter() {
        db.collection("items").get()
            .addOnSuccessListener { result ->
                fullList.clear()
                for (doc in result) {
                    val data = doc.data as HashMap<String, Any>
                    data["id"] = doc.id
                    fullList.add(data)
                }
                sortAndFilterList()
            }
            .addOnFailureListener {
                fullList.clear()
                sortAndFilterList()
            }
    }

    private fun sortAndFilterList() {
        fullList.sortBy { (it["maturityDate"] as? Long) ?: 0L }
        list.clear()
        list.addAll(fullList)
        filter(searchBox.text.toString())
    }

    private fun filter(query: String) {
        val q = query.trim()

        val filtered = fullList.filter { item ->
            val type = item["type"]?.toString() ?: "Investment"
            val bankName = item["bankName"]?.toString() ?: ""
            val fdNo = item["fdNo"]?.toString() ?: ""
            val principal = item["principalAmount"]?.toString() ?: ""

            // Category filter check first
            val matchesCategory = when (selectedFilterIndex) {
                1 -> type.equals("Investment", true)
                2 -> type.equals("Insurance", true)
                else -> true
            }

            if (!matchesCategory) return@filter false

            if (q.isEmpty()) return@filter true

            // Field-specific or all fields query check
            when (selectedFilterIndex) {
                3 -> bankName.contains(q, true)
                4 -> fdNo.contains(q, true)
                5 -> principal.contains(q, true)
                else -> {
                    // All fields match
                    val normalMatch = item.filterKeys { it != "extraFields" }.values.any {
                        it.toString().contains(q, true)
                    }
                    val extraMap = item["extraFields"] as? Map<*, *>
                    val extraMatch = extraMap?.values?.any {
                        it.toString().contains(q, true)
                    } ?: false

                    normalMatch || extraMatch
                }
            }
        }

        list.clear()
        list.addAll(filtered)
        updateUI()
    }

    private fun updateUI() {
        totalCountTv.text = list.size.toString()

        var totalAmount = 0.0
        for (item in list) {
            val amtStr = item["principalAmount"]?.toString()?.replace(",", "") ?: "0"
            val amt = amtStr.toDoubleOrNull() ?: 0.0
            totalAmount += amt
        }

        val formattedAmount = NumberFormat.getNumberInstance(Locale("en", "IN")).format(totalAmount)
        totalAmountTv.text = "₹ $formattedAmount"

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
