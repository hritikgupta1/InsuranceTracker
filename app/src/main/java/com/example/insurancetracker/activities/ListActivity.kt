package com.example.insurancetracker.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.insurancetracker.R
import com.example.insurancetracker.adapters.ItemAdapter
import com.google.firebase.firestore.FirebaseFirestore

class ListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private val list = ArrayList<HashMap<String, Any>>()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        loadData()
    }

    private fun loadData() {
        db.collection("items")
            .get()
            .addOnSuccessListener { result ->
                list.clear()

                for (doc in result) {
                    val data = doc.data as HashMap<String, Any>
                    data["id"] = doc.id   // 🔥 important for delete later
                    list.add(data)
                }

                recyclerView.adapter = ItemAdapter(this, list) {
                    loadData()   // 🔥 refresh after delete
                }
            }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }
}