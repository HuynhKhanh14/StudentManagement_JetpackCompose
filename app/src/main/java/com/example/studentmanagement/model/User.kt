package com.example.studentmanagement.model

import com.google.firebase.firestore.DocumentId

enum class UserRole {
    ADMIN,      // Quyền cao nhất: Toàn quyền mọi tính năng
    MANAGER,    // Quản lý sinh viên & chứng chỉ, xuất/nhập dữ liệu
    EMPLOYEE    // Chỉ xem thông tin sinh viên, chỉ được sửa ảnh đại diện của mình
}

enum class UserStatus {
    NORMAL,     // Bình thường
    LOCKED      // Bị khóa (không thể đăng nhập)
}

data class User(
    @DocumentId
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val age: Int = 0,
    val phoneNumber: String = "",
    val role: UserRole = UserRole.EMPLOYEE,
    val status: UserStatus = UserStatus.NORMAL,
    val avatarUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)