package com.example.studentmanagement.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentmanagement.model.LoginHistory
import com.example.studentmanagement.model.User
import com.example.studentmanagement.model.UserRole
import com.example.studentmanagement.model.UserStatus
import com.example.studentmanagement.repository.FirebaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class LoginResult {
    object Idle : LoginResult()
    object Loading : LoginResult()
    data class Success(val user: User) : LoginResult()
    data class Error(val message: String) : LoginResult()
    object LockedAccount : LoginResult()
}

class AuthViewModel(
    private val repository: FirebaseRepository = FirebaseRepository()
) : ViewModel() {

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _loginState = MutableStateFlow<LoginResult>(LoginResult.Idle)
    val loginState: StateFlow<LoginResult> = _loginState.asStateFlow()

    private val _isUploadingAvatar = MutableStateFlow(false)
    val isUploadingAvatar: StateFlow<Boolean> = _isUploadingAvatar.asStateFlow()

    private val _avatarMessage = MutableStateFlow<String?>(null)
    val avatarMessage: StateFlow<String?> = _avatarMessage.asStateFlow()

    private val _profileMessage = MutableStateFlow<String?>(null)
    val profileMessage: StateFlow<String?> = _profileMessage.asStateFlow()

    // Tài khoản Admin mặc định tích hợp sẵn trong hệ thống
    val defaultAdmin = User(
        id = "admin_root",
        name = "Quản Trị Viên (Admin)",
        email = "admin@studentapp.com",
        password = "admin123",
        age = 30,
        phoneNumber = "0900000001",
        role = UserRole.ADMIN,
        status = UserStatus.NORMAL,
        avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200"
    )

    private val builtInUsers = listOf(
        defaultAdmin,
        User(
            id = "mgr_001",
            name = "Trần Quản Lý",
            email = "manager@studentapp.com",
            password = "manager123",
            age = 28,
            phoneNumber = "0911223344",
            role = UserRole.MANAGER,
            status = UserStatus.NORMAL,
            avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=200"
        ),
        User(
            id = "emp_001",
            name = "Nguyễn Nhân Viên",
            email = "employee@studentapp.com",
            password = "employee123",
            age = 23,
            phoneNumber = "0922334455",
            role = UserRole.EMPLOYEE,
            status = UserStatus.NORMAL,
            avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=200"
        ),
        User(
            id = "locked_001",
            name = "Lê Hoàng Khóa",
            email = "locked@studentapp.com",
            password = "password123",
            age = 27,
            phoneNumber = "0934567890",
            role = UserRole.EMPLOYEE,
            status = UserStatus.LOCKED,
            avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=200"
        )
    )

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = LoginResult.Loading
            val trimmedEmail = email.trim()

            // 1. Ưu tiên kiểm tra tài khoản trong collection "users" trên Firestore (bao gồm user mới do Admin tạo)
            val firestoreUser = repository.getUserByEmail(trimmedEmail)
            if (firestoreUser != null) {
                if (firestoreUser.status == UserStatus.LOCKED) {
                    recordLogin(firestoreUser, "Tài khoản bị khóa")
                    _loginState.value = LoginResult.Error("Tài khoản này đang bị KHÓA! Vui lòng liên hệ Admin.")
                    return@launch
                }

                val passwordValid = firestoreUser.password == password ||
                    repository.signInFirebaseAuth(trimmedEmail, password)

                if (passwordValid) {
                    repository.ensureFirebaseAuthSession(trimmedEmail, password)
                    _currentUser.value = firestoreUser
                    _loginState.value = LoginResult.Success(firestoreUser)
                    recordLogin(firestoreUser, "Thành công")
                } else {
                    _loginState.value = LoginResult.Error("Email hoặc mật khẩu không chính xác!")
                }
                return@launch
            }

            // 2. Fallback cho các tài khoản mẫu mặc định nếu Firestore chưa có bản ghi user
            val matchedBuiltIn = builtInUsers.firstOrNull { it.email.equals(trimmedEmail, ignoreCase = true) }
            if (matchedBuiltIn != null) {
                if (matchedBuiltIn.status == UserStatus.LOCKED) {
                    recordLogin(matchedBuiltIn, "Tài khoản bị khóa")
                    _loginState.value = LoginResult.Error("Tài khoản này đang bị KHÓA! Vui lòng liên hệ Admin.")
                    return@launch
                }

                if (matchedBuiltIn.password == password) {
                    repository.ensureFirebaseAuthSession(trimmedEmail, password)
                    repository.ensureUserExists(matchedBuiltIn)
                    _currentUser.value = matchedBuiltIn
                    _loginState.value = LoginResult.Success(matchedBuiltIn)
                    recordLogin(matchedBuiltIn, "Thành công")
                } else {
                    _loginState.value = LoginResult.Error("Email hoặc mật khẩu không chính xác!")
                }
                return@launch
            }

            _loginState.value = LoginResult.Error("Email hoặc mật khẩu không chính xác!")
        }
    }

    private fun recordLogin(user: User, status: String) {
        viewModelScope.launch {
            repository.recordLoginHistory(
                LoginHistory(
                    userId = user.id,
                    userName = user.name,
                    userEmail = user.email,
                    userRole = user.role.name,
                    status = status,
                    deviceInfo = android.os.Build.MODEL + " (Android " + android.os.Build.VERSION.RELEASE + ")"
                )
            )
        }
    }

    fun updateAvatar(newUrl: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.ensureUserExists(user)
            val result = repository.updateUserAvatar(user.id, newUrl)
            if (result.isSuccess) {
                _currentUser.value = user.copy(avatarUrl = newUrl)
                _avatarMessage.value = "Đã cập nhật ảnh đại diện!"
            } else {
                _avatarMessage.value = "Lỗi cập nhật ảnh: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun uploadAvatarFromUri(imageUri: Uri) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isUploadingAvatar.value = true
            _avatarMessage.value = null
            repository.ensureUserExists(user)
            val result = repository.uploadUserAvatar(user.id, imageUri)
            _isUploadingAvatar.value = false
            result.onSuccess { downloadUrl ->
                _currentUser.value = user.copy(avatarUrl = downloadUrl)
                _avatarMessage.value = "Đã tải ảnh lên Cloud Storage thành công!"
            }.onFailure { err ->
                _avatarMessage.value = "Lỗi tải ảnh lên Cloud Storage: ${err.message}"
            }
        }
    }

    fun updateProfile(
        name: String,
        age: Int,
        phoneNumber: String,
        newPassword: String?,
        onResult: (Boolean) -> Unit = {}
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _profileMessage.value = null
            repository.ensureUserExists(user)
            val result = repository.updateUserProfile(user.id, name, age, phoneNumber, newPassword)
            if (result.isSuccess) {
                _currentUser.value = user.copy(
                    name = name.trim(),
                    age = age,
                    phoneNumber = phoneNumber.trim(),
                    password = if (!newPassword.isNullOrBlank()) newPassword.trim() else user.password
                )
                _profileMessage.value = "Đã cập nhật thông tin cá nhân!"
                onResult(true)
            } else {
                _profileMessage.value = "Lỗi cập nhật thông tin: ${result.exceptionOrNull()?.message}"
                onResult(false)
            }
        }
    }

    fun syncCurrentUser(updated: User) {
        val current = _currentUser.value ?: return
        if (current.id == updated.id || current.email.equals(updated.email, ignoreCase = true)) {
            _currentUser.value = updated
        }
    }

    fun clearAvatarMessage() {
        _avatarMessage.value = null
    }

    fun clearProfileMessage() {
        _profileMessage.value = null
    }

    fun logout() {
        repository.signOutFirebaseAuth()
        _currentUser.value = null
        _loginState.value = LoginResult.Idle
        _avatarMessage.value = null
        _profileMessage.value = null
    }

    fun canManageUsers(): Boolean = _currentUser.value?.role == UserRole.ADMIN
    fun canEditStudents(): Boolean = _currentUser.value?.let { it.role == UserRole.ADMIN || it.role == UserRole.MANAGER } ?: false
    fun isEmployee(): Boolean = _currentUser.value?.role == UserRole.EMPLOYEE
}