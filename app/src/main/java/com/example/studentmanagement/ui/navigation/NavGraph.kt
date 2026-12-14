package com.example.studentmanagement.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.studentmanagement.model.Student
import com.example.studentmanagement.ui.screens.*
import com.example.studentmanagement.viewmodel.AuthViewModel
import com.example.studentmanagement.viewmodel.StudentViewModel
import com.example.studentmanagement.viewmodel.UserViewModel

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object StudentList : Screen("student_list")
    object StudentDetail : Screen("student_detail/{studentId}") {
        fun createRoute(studentId: String) = "student_detail/$studentId"
    }
    object AddEditStudent : Screen("add_edit_student?studentId={studentId}") {
        fun createRoute(studentId: String? = null) = if (studentId != null) "add_edit_student?studentId=$studentId" else "add_edit_student"
    }
    object UserManagement : Screen("user_management")
    object LoginHistory : Screen("login_history")
    object ImportExport : Screen("import_export")
    object Profile : Screen("profile")
}

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = viewModel(),
    studentViewModel: StudentViewModel = viewModel(),
    userViewModel: UserViewModel = viewModel()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Login.route
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                authViewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.StudentList.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.StudentList.route) {
            StudentListScreen(
                navController = navController,
                authViewModel = authViewModel,
                studentViewModel = studentViewModel
            )
        }

        composable(Screen.StudentDetail.route) { backStackEntry ->
            val studentId = backStackEntry.arguments?.getString("studentId") ?: ""
            StudentDetailScreen(
                studentId = studentId,
                navController = navController,
                authViewModel = authViewModel,
                studentViewModel = studentViewModel
            )
        }

        composable(Screen.AddEditStudent.route) { backStackEntry ->
            val studentId = backStackEntry.arguments?.getString("studentId")
            AddEditStudentScreen(
                studentId = studentId,
                navController = navController,
                studentViewModel = studentViewModel
            )
        }

        composable(Screen.UserManagement.route) {
            UserManagementScreen(
                navController = navController,
                authViewModel = authViewModel,
                userViewModel = userViewModel
            )
        }

        composable(Screen.LoginHistory.route) {
            LoginHistoryScreen(
                navController = navController,
                userViewModel = userViewModel
            )
        }

        composable(Screen.ImportExport.route) {
            ImportExportScreen(
                navController = navController,
                authViewModel = authViewModel,
                studentViewModel = studentViewModel
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                navController = navController,
                authViewModel = authViewModel
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditStudentScreen(
    studentId: String?,
    navController: NavHostController,
    studentViewModel: StudentViewModel
) {
    val students by studentViewModel.displayedStudents.collectAsState()
    val isUploadingAvatar by studentViewModel.isUploadingStudentAvatar.collectAsState()
    val student = students.find { it.id == studentId }
    var studentCode by remember(student) { mutableStateOf(student?.studentCode ?: "") }
    var fullName by remember(student) { mutableStateOf(student?.fullName ?: "") }
    var email by remember(student) { mutableStateOf(student?.email ?: "") }
    var phone by remember(student) { mutableStateOf(student?.phoneNumber ?: "") }
    var major by remember(student) { mutableStateOf(student?.major ?: "Công nghệ Thông tin") }
    var gpaText by remember(student) { mutableStateOf(student?.gpa?.toString() ?: "3.5") }
    var address by remember(student) { mutableStateOf(student?.address ?: "") }
    var avatarUrl by remember(student) { mutableStateOf(student?.avatarUrl ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=200") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val studentPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (student == null) "Thêm Sinh Viên Mới" else "Chỉnh Sửa Sinh Viên") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Trở về")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    model = selectedImageUri ?: avatarUrl.ifEmpty { "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=200" },
                    contentDescription = null,
                    modifier = Modifier.size(64.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                OutlinedButton(
                    onClick = { studentPhotoLauncher.launch("image/*") },
                    enabled = !isUploadingAvatar
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (selectedImageUri != null) "Đã chọn ảnh mới" else "Chọn Ảnh Sinh Viên")
                }
            }

            OutlinedTextField(value = avatarUrl, onValueChange = { avatarUrl = it }, label = { Text("URL Ảnh đại diện") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = studentCode, onValueChange = { studentCode = it }, label = { Text("MSSV *") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Họ và Tên *") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email *") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Số điện thoại") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = major, onValueChange = { major = it }, label = { Text("Chuyên ngành") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = gpaText, onValueChange = { gpaText = it }, label = { Text("Điểm GPA") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Địa chỉ") }, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    if (fullName.isNotBlank() && studentCode.isNotBlank()) {
                        val gpa = gpaText.toDoubleOrNull() ?: 3.0
                        val targetStudent = if (student == null) {
                            Student(
                                studentCode = studentCode.trim(),
                                fullName = fullName.trim(),
                                email = email.trim(),
                                phoneNumber = phone.trim(),
                                major = major.trim(),
                                gpa = gpa,
                                address = address.trim(),
                                avatarUrl = avatarUrl.trim()
                            )
                        } else {
                            student.copy(
                                studentCode = studentCode.trim(),
                                fullName = fullName.trim(),
                                email = email.trim(),
                                phoneNumber = phone.trim(),
                                major = major.trim(),
                                gpa = gpa,
                                address = address.trim(),
                                avatarUrl = avatarUrl.trim()
                            )
                        }
                        studentViewModel.saveStudentWithOptionalPhoto(
                            student = targetStudent,
                            isNew = student == null,
                            pendingAvatarUri = selectedImageUri
                        ) {
                            navController.popBackStack()
                        }
                    }
                },
                enabled = !isUploadingAvatar,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (isUploadingAvatar) "Đang tải ảnh & lưu..." else "Lưu Dữ Liệu")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginHistoryScreen(
    navController: NavHostController,
    userViewModel: UserViewModel
) {
    val history by userViewModel.loginHistory.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lịch Sử Đăng Nhập") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Trở về")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(history.size) { idx ->
                val log = history[idx]
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(log.userName, fontWeight = FontWeight.Bold)
                        Text("${log.userEmail} (${log.userRole})", style = MaterialTheme.typography.bodySmall)
                        Text("Trạng thái: ${log.status} • Thiết bị: ${log.deviceInfo}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}