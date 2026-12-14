package com.example.studentmanagement.utils

import android.content.Context
import android.net.Uri
import com.example.studentmanagement.model.Certificate
import com.example.studentmanagement.model.Student
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

object CsvHelper {

    fun exportStudentsToCsv(students: List<Student>): String {
        val builder = StringBuilder("\uFEFF")
        builder.append("MSSV,HoVaTen,NgaySinh,Email,SoDienThoai,NganhHoc,GPA,TrangThai,KhoaHoc\n")
        for (s in students) {
            builder.append("${escapeCsv(s.studentCode)},${escapeCsv(s.fullName)},${escapeCsv(s.dateOfBirth)},${escapeCsv(s.email)},${escapeCsv(s.phoneNumber)},${escapeCsv(s.major)},${s.gpa},${escapeCsv(s.status)},${s.enrollmentYear}\n")
        }
        return builder.toString()
    }

    fun exportCertificatesToCsv(certificates: List<Certificate>): String {
        val builder = StringBuilder("\uFEFF")
        builder.append("MaSinhVien,TenChungChi,DonViCap,NgayCap,NgayHetHan,SoHieu,DiemSo\n")
        for (c in certificates) {
            builder.append("${escapeCsv(c.studentId)},${escapeCsv(c.certName)},${escapeCsv(c.issuer)},${escapeCsv(c.issueDate)},${escapeCsv(c.expiryDate)},${escapeCsv(c.certCode)},${escapeCsv(c.score)}\n")
        }
        return builder.toString()
    }

    fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = try {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: throw IllegalStateException("Không thể ghi ra tệp đích")
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun parseStudentsFromCsv(inputStream: InputStream): List<Student> {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val lines = reader.readLines().map { it.trimStart('\uFEFF').trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        val startIndex = if (lines.first().contains("MSSV", ignoreCase = true) ||
            lines.first().contains("HoVaTen", ignoreCase = true) ||
            lines.first().contains("studentCode", ignoreCase = true)
        ) 1 else 0

        val result = mutableListOf<Student>()
        for (i in startIndex until lines.size) {
            val cols = parseCsvLine(lines[i])
            if (cols.size >= 2 && cols[0].isNotBlank() && cols[1].isNotBlank()) {
                result.add(
                    Student(
                        studentCode = cols.getOrElse(0) { "" }.trim(),
                        fullName = cols.getOrElse(1) { "" }.trim(),
                        dateOfBirth = cols.getOrElse(2) { "2003-01-01" }.ifBlank { "2003-01-01" },
                        email = cols.getOrElse(3) { "" }.ifBlank { "${cols[0].lowercase()}@student.edu.vn" },
                        phoneNumber = cols.getOrElse(4) { "0900000000" }.ifBlank { "0900000000" },
                        major = cols.getOrElse(5) { "Công nghệ Thông tin" }.ifBlank { "Công nghệ Thông tin" },
                        gpa = cols.getOrNull(6)?.toDoubleOrNull() ?: 3.0,
                        status = cols.getOrElse(7) { "Đang học" }.ifBlank { "Đang học" },
                        enrollmentYear = cols.getOrNull(8)?.toIntOrNull() ?: 2023,
                        address = cols.getOrElse(9) { "TP. Hồ Chí Minh" }.ifBlank { "TP. Hồ Chí Minh" }
                    )
                )
            }
        }
        return result
    }

    fun parseCertificatesFromCsv(
        inputStream: InputStream,
        studentCodeToIdMap: Map<String, String> = emptyMap()
    ): List<Certificate> {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val lines = reader.readLines().map { it.trimStart('\uFEFF').trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        val startIndex = if (lines.first().contains("TenChungChi", ignoreCase = true) ||
            lines.first().contains("MaSinhVien", ignoreCase = true) ||
            lines.first().contains("certName", ignoreCase = true)
        ) 1 else 0

        val result = mutableListOf<Certificate>()
        for (i in startIndex until lines.size) {
            val cols = parseCsvLine(lines[i])
            if (cols.size >= 3 && cols[0].isNotBlank() && cols[1].isNotBlank()) {
                val rawStudentRef = cols[0].trim()
                val resolvedStudentId = studentCodeToIdMap[rawStudentRef] ?: rawStudentRef
                result.add(
                    Certificate(
                        studentId = resolvedStudentId,
                        certName = cols.getOrElse(1) { "" }.trim(),
                        issuer = cols.getOrElse(2) { "" }.trim(),
                        issueDate = cols.getOrElse(3) { "" }.trim(),
                        expiryDate = cols.getOrElse(4) { "" }.trim(),
                        certCode = cols.getOrElse(5) { "" }.trim(),
                        score = cols.getOrElse(6) { "" }.trim()
                    )
                )
            }
        }
        return result
    }

    private fun parseCsvLine(line: String): List<String> {
        val values = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == ',' && !inQuotes) {
                values.add(current.toString().trim())
                current.clear()
            } else {
                current.append(ch)
            }
            i++
        }
        values.add(current.toString().trim())
        return values
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}