package com.example.studentmanagement.model

import com.google.firebase.firestore.DocumentId

data class Student(
    @DocumentId
    val id: String = "",
    val studentCode: String = "",       // Mã số sinh viên (MSSV)
    val fullName: String = "",          // Họ và tên
    val dateOfBirth: String = "",       // Ngày sinh (dd/MM/yyyy)
    val email: String = "",             // Email
    val phoneNumber: String = "",       // Số điện thoại
    val major: String = "",             // Ngành học (VD: KTPM, KHMT, HTTT)
    val gpa: Double = 0.0,              // Điểm trung bình tích lũy (0.0 - 4.0)
    val address: String = "",           // Địa chỉ thường trú
    val avatarUrl: String = "",         // URL ảnh thẻ
    val status: String = "Đang học",    // Đang học, Tốt nghiệp, Bảo lưu
    val enrollmentYear: Int = 2023,     // Khóa nhập học
    val createdAt: Long = System.currentTimeMillis()
)