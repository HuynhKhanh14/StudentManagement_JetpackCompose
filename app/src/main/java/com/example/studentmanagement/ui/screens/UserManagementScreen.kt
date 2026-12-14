package com.example.studentmanagement.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.studentmanagement.model.User
import com.example.studentmanagement.model.UserRole
import com.example.studentmanagement.model.UserStatus
import com.example.studentmanagement.ui.navigation.Screen
import com.example.studentmanagement.viewmodel.AuthViewModel
import com.example.studentmanagement.viewmodel.UserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagementScreen(
    navController: NavController,
    authViewModel: AuthViewModel,
    userViewModel: UserViewModel
) {
    val users by userViewModel.users.collectAsState()
    var showAddUserDialog by remember { mutableStateOf(false) }
    var userToEdit by remember { mutableStateOf<User?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quản Lý Người Dùng", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Trở về")
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.LoginHistory.route) }) {
                        Icon(Icons.Default.History, contentDescription = "Xem Lịch sử Đăng nhập")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddUserDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Thêm người dùng mới")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Danh sách tài khoản hệ thống (Admin có quyền thêm, sửa, xóa, khóa)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(users, key = { it.id }) { user ->
                    UserCardItem(
                        user = user,
                        onEdit = { userToEdit = user },
                        onToggleLock = { userViewModel.toggleUserStatus(user) },
                        onDelete = { userViewModel.deleteUser(user.id) {} }
                    )
                }
            }
        }
    }

    if (showAddUserDialog || userToEdit != null) {
        val context = androidx.compose.ui.platform.LocalContext.current
        AddUserDialog(
            initialUser = userToEdit,
            onDismiss = {
                showAddUserDialog = false
                userToEdit = null
            },
            onSave = { savedUser ->
                if (userToEdit != null) {
                    userViewModel.updateUser(savedUser) { ok ->
                        if (ok) authViewModel.syncCurrentUser(savedUser)
                    }
                } else {
                    userViewModel.addUser(savedUser, context) {}
                }
                showAddUserDialog = false
                userToEdit = null
            }
        )
    }
}

@Composable
fun UserCardItem(
    user: User,
    onEdit: () -> Unit,
    onToggleLock: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (user.status == UserStatus.LOCKED) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = user.avatarUrl.ifEmpty { "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100" },
                contentDescription = null,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(user.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when (user.role) {
                            UserRole.ADMIN -> MaterialTheme.colorScheme.primary
                            UserRole.MANAGER -> MaterialTheme.colorScheme.secondary
                            UserRole.EMPLOYEE -> MaterialTheme.colorScheme.tertiary
                        }
                    ) {
                        Text(
                            text = user.role.name,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (user.status == UserStatus.NORMAL) Color(0xFF2E7D32) else Color(0xFFC62828)
                    ) {
                        Text(
                            text = if (user.status == UserStatus.NORMAL) "Hoạt động" else "Đã khóa",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Sửa thông tin",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onToggleLock) {
                    Icon(
                        imageVector = if (user.status == UserStatus.NORMAL) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = "Khóa/Mở",
                        tint = if (user.status == UserStatus.NORMAL) Color.Gray else Color.Red
                    )
                }
                if (user.role != UserRole.ADMIN) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun AddUserDialog(
    initialUser: User? = null,
    onDismiss: () -> Unit,
    onSave: (User) -> Unit
) {
    var name by remember(initialUser) { mutableStateOf(initialUser?.name ?: "") }
    var email by remember(initialUser) { mutableStateOf(initialUser?.email ?: "") }
    var password by remember(initialUser) { mutableStateOf(initialUser?.password ?: "123456") }
    var ageText by remember(initialUser) { mutableStateOf(initialUser?.age?.toString() ?: "25") }
    var phone by remember(initialUser) { mutableStateOf(initialUser?.phoneNumber ?: "") }
    var selectedRole by remember(initialUser) { mutableStateOf(initialUser?.role ?: UserRole.EMPLOYEE) }
    var selectedStatus by remember(initialUser) { mutableStateOf(initialUser?.status ?: UserStatus.NORMAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialUser == null) "Thêm Người Dùng Mới" else "Chỉnh Sửa Người Dùng") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Họ và Tên *") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email *") }, singleLine = true)
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Mật khẩu đăng nhập *") }, singleLine = true)
                OutlinedTextField(value = ageText, onValueChange = { ageText = it }, label = { Text("Tuổi") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Số điện thoại") }, singleLine = true)

                Text("Vai trò (Role):", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedRole == UserRole.ADMIN,
                        onClick = { selectedRole = UserRole.ADMIN },
                        label = { Text("Admin") }
                    )
                    FilterChip(
                        selected = selectedRole == UserRole.MANAGER,
                        onClick = { selectedRole = UserRole.MANAGER },
                        label = { Text("Manager") }
                    )
                    FilterChip(
                        selected = selectedRole == UserRole.EMPLOYEE,
                        onClick = { selectedRole = UserRole.EMPLOYEE },
                        label = { Text("Employee") }
                    )
                }

                Text("Trạng thái (Status):", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedStatus == UserStatus.NORMAL,
                        onClick = { selectedStatus = UserStatus.NORMAL },
                        label = { Text("Normal") }
                    )
                    FilterChip(
                        selected = selectedStatus == UserStatus.LOCKED,
                        onClick = { selectedStatus = UserStatus.LOCKED },
                        label = { Text("Locked (Khóa)") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && email.isNotBlank() && password.isNotBlank()) {
                        val saved = initialUser?.copy(
                            name = name.trim(),
                            email = email.trim(),
                            password = password.trim(),
                            age = ageText.toIntOrNull() ?: 25,
                            phoneNumber = phone.trim(),
                            role = selectedRole,
                            status = selectedStatus
                        ) ?: User(
                            name = name.trim(),
                            email = email.trim(),
                            password = password.trim(),
                            age = ageText.toIntOrNull() ?: 25,
                            phoneNumber = phone.trim(),
                            role = selectedRole,
                            status = selectedStatus,
                            avatarUrl = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100"
                        )
                        onSave(saved)
                    }
                }
            ) {
                Text(if (initialUser == null) "Thêm Người Dùng" else "Lưu Thay Đổi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}