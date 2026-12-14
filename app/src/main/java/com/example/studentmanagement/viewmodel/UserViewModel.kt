package com.example.studentmanagement.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentmanagement.model.LoginHistory
import com.example.studentmanagement.model.User
import com.example.studentmanagement.model.UserStatus
import com.example.studentmanagement.repository.FirebaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UserViewModel(
    private val repository: FirebaseRepository = FirebaseRepository()
) : ViewModel() {

    private val _users = MutableStateFlow<List<User>>(emptyList())
    val users: StateFlow<List<User>> = _users.asStateFlow()

    private val _loginHistory = MutableStateFlow<List<LoginHistory>>(emptyList())
    val loginHistory: StateFlow<List<LoginHistory>> = _loginHistory.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getUsersFlow().collect { list ->
                _users.value = list
            }
        }
        viewModelScope.launch {
            repository.getLoginHistoryFlow().collect { historyList ->
                _loginHistory.value = historyList
            }
        }
    }

    fun addUser(user: User, context: android.content.Context? = null, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.addUser(user, context)
            onResult(result.isSuccess)
        }
    }

    fun updateUser(user: User, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateUser(user)
            onResult(result.isSuccess)
        }
    }

    fun toggleUserStatus(user: User) {
        val newStatus = if (user.status == UserStatus.NORMAL) UserStatus.LOCKED else UserStatus.NORMAL
        viewModelScope.launch {
            repository.updateUser(user.copy(status = newStatus))
        }
    }

    fun deleteUser(userId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteUser(userId)
            onResult(result.isSuccess)
        }
    }
}