package com.example.studentmanagement.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import com.example.studentmanagement.model.Certificate
import com.example.studentmanagement.model.Student
import com.example.studentmanagement.ui.navigation.Screen
import com.example.studentmanagement.viewmodel.AuthViewModel
import com.example.studentmanagement.viewmodel.StudentViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    studentId: String,
    navController: NavController,
    authViewModel: AuthViewModel,
    studentViewModel: StudentViewModel
) {
    val students by studentViewModel.displayedStudents.collectAsState()
    val student = students.find { it.id == studentId }
    val certificates by studentViewModel.getCertificatesFlow(studentId).collectAsState(initial = emptyList())
    val isUploadingAvatar by studentViewModel.isUploadingStudentAvatar.collectAsState()
    val studentMessage by studentViewModel.studentMessage.collectAsState()
    val canEdit = authViewModel.canEditStudents()

    var showAddCertDialog by remember { mutableStateOf(false) }
    var certToEdit by remember { mutableStateOf<Certificate?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showAvatarUrlDialog by remember { mutableStateOf(false) }
    var newAvatarUrl by remember { mutableStateOf("") }

    val studentPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && student != null) {
            studentViewModel.uploadStudentAvatar(student.id, uri)
        }
    }

    if (student == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hồ Sơ Sinh Viên", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Trở về")
                    }
                },
                actions = {
                    if (canEdit) {
                        IconButton(onClick = { navController.navigate(Screen.AddEditStudent.createRoute(student.id)) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Sửa sinh viên")
                        }
                        IconButton(onClick = { showDeleteConfirmDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Xóa sinh viên", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Sinh viên
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AsyncImage(
                                model = student.avatarUrl.ifEmpty { "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150" },
                                contentDescription = null,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !isUploadingAvatar) {
                                        studentPhotoLauncher.launch("image/*")
                                    },
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clickable(enabled = !isUploadingAvatar) {
                                        studentPhotoLauncher.launch("image/*")
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.CameraAlt,
                                        contentDescription = "Đổi ảnh sinh viên",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { studentPhotoLauncher.launch("image/*") },
                                enabled = !isUploadingAvatar,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                if (isUploadingAvatar) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isUploadingAvatar) "Đang tải..." else "Đổi Ảnh SV", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    newAvatarUrl = student.avatarUrl
                                    showAvatarUrlDialog = true
                                },
                                enabled = !isUploadingAvatar,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("URL Ảnh", fontSize = 12.sp)
                            }
                        }

                        studentMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(student.fullName, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("MSSV: ${student.studentCode}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Điểm GPA: ${student.gpa} / 4.0",
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Thông tin cá nhân & đào tạo
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Thông Tin Đào Tạo", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                        DetailRow(icon = Icons.Default.School, label = "Chuyên ngành", value = student.major)
                        DetailRow(icon = Icons.Default.CalendarToday, label = "Ngày sinh", value = student.dateOfBirth)
                        DetailRow(icon = Icons.Default.Email, label = "Email", value = student.email)
                        DetailRow(icon = Icons.Default.Phone, label = "Điện thoại", value = student.phoneNumber)
                        DetailRow(icon = Icons.Default.Home, label = "Địa chỉ", value = student.address)
                        DetailRow(icon = Icons.Default.CheckCircle, label = "Trạng thái", value = student.status)
                    }
                }
            }

            // Danh sách chứng chỉ của sinh viên (Quản lý chứng chỉ theo đề bài)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Danh Sách Chứng Chỉ (${certificates.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    if (canEdit) {
                        Button(
                            onClick = { showAddCertDialog = true },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Thêm CC", fontSize = 13.sp)
                        }
                    }
                }
            }

            if (certificates.isEmpty()) {
                item {
                    Text("Sinh viên chưa có chứng chỉ nào.", color = Color.Gray, modifier = Modifier.padding(vertical = 12.dp))
                }
            } else {
                items(certificates, key = { it.id }) { cert ->
                    CertificateItemCard(
                        cert = cert,
                        canEdit = canEdit,
                        onEdit = { certToEdit = cert },
                        onDelete = { studentViewModel.deleteCertificate(cert.id) {} }
                    )
                }
            }
        }
    }

    if (showAvatarUrlDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarUrlDialog = false },
            title = { Text("Cập Nhật Ảnh Sinh Viên") },
            text = {
                OutlinedTextField(
                    value = newAvatarUrl,
                    onValueChange = { newAvatarUrl = it },
                    label = { Text("URL ảnh mới") },
                    placeholder = { Text("https://example.com/student.jpg") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newAvatarUrl.isNotBlank()) {
                            studentViewModel.updateStudentAvatar(student.id, newAvatarUrl.trim())
                            showAvatarUrlDialog = false
                        }
                    }
                ) { Text("Cập Nhật") }
            },
            dismissButton = {
                TextButton(onClick = { showAvatarUrlDialog = false }) { Text("Hủy") }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Xác nhận xóa") },
            text = { Text("Bạn có chắc chắn muốn xóa sinh viên ${student.fullName} không? Toàn bộ chứng chỉ liên quan cũng sẽ bị xóa.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        studentViewModel.deleteStudent(student.id) {
                            navController.popBackStack()
                        }
                    }
                ) {
                    Text("Xóa", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    if (showAddCertDialog) {
        CertificateDialog(
            studentId = student.id,
            onDismiss = { showAddCertDialog = false },
            onSave = { newCert ->
                studentViewModel.addCertificate(newCert) {}
                showAddCertDialog = false
            }
        )
    }

    certToEdit?.let { cert ->
        CertificateDialog(
            studentId = student.id,
            certificate = cert,
            onDismiss = { certToEdit = null },
            onSave = { updatedCert ->
                studentViewModel.updateCertificate(updatedCert) {}
                certToEdit = null
            }
        )
    }
}

@Composable
fun DetailRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "$label: ", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text(text = value, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun CertificateItemCard(
    cert: Certificate,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(cert.certName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (canEdit) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Sửa", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Xóa", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Text("Đơn vị cấp: ${cert.issuer}", style = MaterialTheme.typography.bodySmall)
            Text("Ngày cấp: ${cert.issueDate} • Hết hạn: ${cert.expiryDate.ifEmpty { "Vô thời hạn" }}", style = MaterialTheme.typography.bodySmall)
            if (cert.score.isNotEmpty()) {
                Text("Kết quả/Điểm: ${cert.score}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun CertificateDialog(
    studentId: String,
    certificate: Certificate? = null,
    onDismiss: () -> Unit,
    onSave: (Certificate) -> Unit
) {
    var name by remember { mutableStateOf(certificate?.certName ?: "") }
    var issuer by remember { mutableStateOf(certificate?.issuer ?: "") }
    var issueDate by remember { mutableStateOf(certificate?.issueDate ?: "") }
    var expiryDate by remember { mutableStateOf(certificate?.expiryDate ?: "") }
    var certCode by remember { mutableStateOf(certificate?.certCode ?: "") }
    var score by remember { mutableStateOf(certificate?.score ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (certificate == null) "Thêm Chứng Chỉ Mới" else "Chỉnh Sửa Chứng Chỉ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên chứng chỉ *") }, singleLine = true)
                OutlinedTextField(value = issuer, onValueChange = { issuer = it }, label = { Text("Tổ chức / Đơn vị cấp *") }, singleLine = true)
                OutlinedTextField(value = issueDate, onValueChange = { issueDate = it }, label = { Text("Ngày cấp (dd/MM/yyyy)") }, singleLine = true)
                OutlinedTextField(value = expiryDate, onValueChange = { expiryDate = it }, label = { Text("Ngày hết hạn") }, singleLine = true)
                OutlinedTextField(value = certCode, onValueChange = { certCode = it }, label = { Text("Mã số / Số hiệu") }, singleLine = true)
                OutlinedTextField(value = score, onValueChange = { score = it }, label = { Text("Điểm số / Kết quả") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && issuer.isNotBlank()) {
                        val result = certificate?.copy(
                            certName = name,
                            issuer = issuer,
                            issueDate = issueDate,
                            expiryDate = expiryDate,
                            certCode = certCode,
                            score = score
                        ) ?: Certificate(
                            studentId = studentId,
                            certName = name,
                            issuer = issuer,
                            issueDate = issueDate,
                            expiryDate = expiryDate,
                            certCode = certCode,
                            score = score
                        )
                        onSave(result)
                    }
                }
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}