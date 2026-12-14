package com.example.studentmanagement.model

import com.google.firebase.firestore.DocumentId

data class Certificate(
    @DocumentId
    val id: String = "",
    val studentId: String = "",         // Mã sinh viên sở hữu chứng chỉ
    val certName: String = "",          // Tên chứng chỉ (VD: IELTS 7.5, AWS SAA)
    val issuer: String = "",            // Đơn vị cấp chứng chỉ (VD: IDP, Amazon)
    val issueDate: String = "",         // Ngày cấp
    val expiryDate: String = "",        // Ngày hết hạn
    val certCode: String = "",          // Số hiệu / Mã tra cứu chứng chỉ
    val score: String = ""              // Điểm / Xếp loại
)