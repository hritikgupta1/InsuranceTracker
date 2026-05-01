package com.example.insurancetracker.models

data class Item(
    var id: String = "",
    var title: String = "",
    var amount: String = "",
    var expiryDate: Long = 0
)