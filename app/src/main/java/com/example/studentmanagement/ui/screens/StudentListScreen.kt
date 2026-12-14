package com.example.studentmanagement.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.studentmanagement.model.Student
import com.example.studentmanagement.ui.navigation.Screen
import com.example.studentmanagement.viewmodel.AuthViewModel
import com.example.studentmanagement.viewmodel.SortOption
import com.example.studentmanagement.viewmodel.StudentViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentListScreen(
    navController: NavController,
    authViewModel: AuthViewModel,
    studentViewModel: StudentViewModel
) {
    val students by studentViewModel.displayedStudents.collectAsState()
    val searchQuery by studentViewModel.searchQuery.collectAsState()
    val canEdit = authViewModel.canEditStudents()
    val currentUser by authViewModel.currentUser.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Quản Lý Sinh Viên", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text(
                            text = "${currentUser?.name ?: ""} (${currentUser?.role?.name ?: ""})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showFilterSheet = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Lọc & Sắp xếp")
                    }
                    if (authViewModel.canManageUsers()) {
                        IconButton(onClick = { navController.navigate(Screen.UserManagement.route) }) {
                            Icon(Icons.Default.ManageAccounts, contentDescription = "Quản lý Người dùng")
                        }
                    }
                    IconButton(onClick = { navController.navigate(Screen.ImportExport.route) }) {
                        Icon(Icons.Default.ImportExport, contentDescription = "Xuất/Nhập Dữ liệu")
                    }
                    IconButton(onClick = { navController.navigate(Screen.Profile.route) }) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Hồ sơ cá nhân")
                    }
                }
            )
        },
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = { navController.navigate(Screen.AddEditStudent.createRoute()) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm sinh viên")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Thanh Tìm kiếm (Tên, MSSV, Email)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { studentViewModel.searchQuery.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Tìm theo Tên, MSSV, Email...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { studentViewModel.searchQuery.value = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Hiển thị số lượng kết quả
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tổng cộng: ${students.size} sinh viên",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            // Danh sách Sinh viên
            if (students.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.Gray)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Không tìm thấy sinh viên nào", color = Color.Gray)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(students, key = { it.id }) { student ->
                        StudentCardItem(
                            student = student,
                            onClick = {
                                navController.navigate(Screen.StudentDetail.createRoute(student.id))
                            }
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            FilterSortBottomSheetContent(
                studentViewModel = studentViewModel,
                onClose = { showFilterSheet = false }
            )
        }
    }
}

@Composable
fun StudentCardItem(student: Student, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = student.avatarUrl.ifEmpty { "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100" },
                contentDescription = student.fullName,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.fullName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "MSSV: ${student.studentCode} • ${student.major}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "GPA: ${student.gpa} • ${student.status}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (student.gpa >= 3.6) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
fun FilterSortBottomSheetContent(
    studentViewModel: StudentViewModel,
    onClose: () -> Unit
) {
    val currentSort by studentViewModel.sortOption.collectAsState()
    val currentMajor by studentViewModel.filterMajor.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text("Lọc & Sắp xếp dữ liệu", fontWeight = FontWeight.Bold, fontSize = 20.sp)

        Spacer(modifier = Modifier.height(16.dp))

        Text("Sắp xếp theo:", fontWeight = FontWeight.SemiBold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = currentSort == SortOption.NAME_ASC,
                onClick = { studentViewModel.sortOption.value = SortOption.NAME_ASC },
                label = { Text("Tên A-Z") }
            )
            FilterChip(
                selected = currentSort == SortOption.GPA_DESC,
                onClick = { studentViewModel.sortOption.value = SortOption.GPA_DESC },
                label = { Text("GPA Cao nhất") }
            )
            FilterChip(
                selected = currentSort == SortOption.STUDENT_CODE_ASC,
                onClick = { studentViewModel.sortOption.value = SortOption.STUDENT_CODE_ASC },
                label = { Text("Mã SV") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Ngành học:", fontWeight = FontWeight.SemiBold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tất cả", "Công nghệ Thông tin", "Kỹ thuật Phần mềm", "Khoa học Máy tính").forEach { major ->
                FilterChip(
                    selected = currentMajor == major,
                    onClick = { studentViewModel.filterMajor.value = major },
                    label = { Text(if (major == "Tất cả") "Tất cả" else major.take(15) + "...") }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Áp Dụng Bộ Lọc")
        }
    }
}