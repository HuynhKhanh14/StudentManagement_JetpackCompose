package com.example.studentmanagement.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentmanagement.model.Certificate
import com.example.studentmanagement.model.Student
import com.example.studentmanagement.repository.FirebaseRepository
import com.example.studentmanagement.utils.CsvHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SortOption {
    NAME_ASC,
    NAME_DESC,
    GPA_DESC,
    GPA_ASC,
    STUDENT_CODE_ASC
}

data class FilterCriteria(
    val query: String = "",
    val major: String = "Tất cả",
    val status: String = "Tất cả",
    val sort: SortOption = SortOption.NAME_ASC
)

class StudentViewModel(
    private val repository: FirebaseRepository = FirebaseRepository()
) : ViewModel() {

    private val _rawStudents = MutableStateFlow<List<Student>>(emptyList())
    private val _allCertificates = MutableStateFlow<List<Certificate>>(emptyList())
    val allCertificates: StateFlow<List<Certificate>> = _allCertificates.asStateFlow()

    private val _isUploadingStudentAvatar = MutableStateFlow(false)
    val isUploadingStudentAvatar: StateFlow<Boolean> = _isUploadingStudentAvatar.asStateFlow()

    private val _studentMessage = MutableStateFlow<String?>(null)
    val studentMessage: StateFlow<String?> = _studentMessage.asStateFlow()

    val searchQuery = MutableStateFlow("")
    val filterMajor = MutableStateFlow("Tất cả")
    val filterStatus = MutableStateFlow("Tất cả")
    val sortOption = MutableStateFlow(SortOption.NAME_ASC)

    private val filterCriteria: Flow<FilterCriteria> = combine(
        searchQuery,
        filterMajor,
        filterStatus,
        sortOption
    ) { q, m, st, s -> FilterCriteria(q, m, st, s) }

    val displayedStudents: StateFlow<List<Student>> = combine(
        _rawStudents,
        filterCriteria
    ) { students, filter ->
        students.filter { stu ->
            val matchQuery = filter.query.isBlank() || 
                stu.fullName.contains(filter.query, ignoreCase = true) ||
                stu.studentCode.contains(filter.query, ignoreCase = true) ||
                stu.email.contains(filter.query, ignoreCase = true)
            
            val matchMajor = filter.major == "Tất cả" || stu.major == filter.major
            val matchStatus = filter.status == "Tất cả" || stu.status == filter.status

            matchQuery && matchMajor && matchStatus
        }.let { filtered ->
            when (filter.sort) {
                SortOption.NAME_ASC -> filtered.sortedBy { it.fullName }
                SortOption.NAME_DESC -> filtered.sortedByDescending { it.fullName }
                SortOption.GPA_DESC -> filtered.sortedByDescending { it.gpa }
                SortOption.GPA_ASC -> filtered.sortedBy { it.gpa }
                SortOption.STUDENT_CODE_ASC -> filtered.sortedBy { it.studentCode }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.getStudentsFlow().collect { students ->
                _rawStudents.value = students
            }
        }
        viewModelScope.launch {
            repository.getAllCertificatesFlow().collect { certs ->
                _allCertificates.value = certs
            }
        }
    }

    fun addStudent(student: Student, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.addStudent(student)
            onResult(result.isSuccess)
        }
    }

    fun updateStudent(student: Student, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateStudent(student)
            onResult(result.isSuccess)
        }
    }

    fun saveStudentWithOptionalPhoto(
        student: Student,
        isNew: Boolean,
        pendingAvatarUri: Uri?,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isUploadingStudentAvatar.value = pendingAvatarUri != null
            if (isNew) {
                val addResult = repository.addStudent(student)
                val createdId = addResult.getOrNull()
                if (createdId != null && pendingAvatarUri != null) {
                    repository.uploadStudentAvatar(createdId, pendingAvatarUri)
                }
                _isUploadingStudentAvatar.value = false
                onResult(addResult.isSuccess)
            } else {
                val updateResult = repository.updateStudent(student)
                if (updateResult.isSuccess && pendingAvatarUri != null) {
                    repository.uploadStudentAvatar(student.id, pendingAvatarUri)
                }
                _isUploadingStudentAvatar.value = false
                onResult(updateResult.isSuccess)
            }
        }
    }

    fun updateStudentAvatar(studentId: String, newUrl: String) {
        viewModelScope.launch {
            _studentMessage.value = null
            val result = repository.updateStudentAvatar(studentId, newUrl)
            _studentMessage.value = if (result.isSuccess) {
                "Đã cập nhật ảnh sinh viên!"
            } else {
                "Lỗi cập nhật ảnh sinh viên: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun uploadStudentAvatar(studentId: String, imageUri: Uri) {
        viewModelScope.launch {
            _isUploadingStudentAvatar.value = true
            _studentMessage.value = null
            val result = repository.uploadStudentAvatar(studentId, imageUri)
            _isUploadingStudentAvatar.value = false
            result.onSuccess {
                _studentMessage.value = "Đã tải ảnh sinh viên lên Cloud Storage!"
            }.onFailure { err ->
                _studentMessage.value = "Lỗi tải ảnh sinh viên: ${err.message}"
            }
        }
    }

    fun clearStudentMessage() {
        _studentMessage.value = null
    }

    fun deleteStudent(studentId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteStudent(studentId)
            onResult(result.isSuccess)
        }
    }

    fun getCertificatesFlow(studentId: String): Flow<List<Certificate>> {
        return repository.getCertificatesForStudentFlow(studentId)
    }

    fun addCertificate(cert: Certificate, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.addCertificate(cert)
            onResult(result.isSuccess)
        }
    }

    fun updateCertificate(cert: Certificate, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateCertificate(cert)
            onResult(result.isSuccess)
        }
    }

    fun deleteCertificate(certId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteCertificate(certId)
            onResult(result.isSuccess)
        }
    }

    // Nhập hàng loạt sinh viên từ tệp CSV (TC-09)
    fun importStudentsFromCsv(context: Context, uri: Uri, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Không thể mở tệp đã chọn")
                val parsed = inputStream.use { CsvHelper.parseStudentsFromCsv(it) }
                if (parsed.isEmpty()) {
                    onResult(Result.failure(IllegalArgumentException("Không tìm thấy dữ liệu sinh viên hợp lệ trong tệp CSV")))
                    return@launch
                }
                val batchResult = repository.addStudentsBatch(parsed)
                onResult(batchResult)
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }

    // Nhập hàng loạt chứng chỉ từ tệp CSV (TC-12)
    fun importCertificatesFromCsv(context: Context, uri: Uri, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Không thể mở tệp đã chọn")
                val codeToIdMap = _rawStudents.value.associate { it.studentCode to it.id }
                val parsed = inputStream.use { CsvHelper.parseCertificatesFromCsv(it, codeToIdMap) }
                if (parsed.isEmpty()) {
                    onResult(Result.failure(IllegalArgumentException("Không tìm thấy dữ liệu chứng chỉ hợp lệ trong tệp CSV")))
                    return@launch
                }
                val batchResult = repository.addCertificatesBatch(parsed)
                onResult(batchResult)
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }
}