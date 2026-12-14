package com.example.studentmanagement.model

import com.google.firebase.firestore.DocumentId

data class LoginHistory(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val userRole: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val ipAddress: String = "127.0.0.1",
    val deviceInfo: String = "Android Device",
    val status: String = "Thành công" // "Thành công" hoặc "Tài khoản bị khóa"
)