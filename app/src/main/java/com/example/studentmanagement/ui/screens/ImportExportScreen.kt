package com.example.studentmanagement.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.studentmanagement.utils.CsvHelper
import com.example.studentmanagement.viewmodel.AuthViewModel
import com.example.studentmanagement.viewmodel.StudentViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportExportScreen(
    navController: NavController,
    authViewModel: AuthViewModel,
    studentViewModel: StudentViewModel
) {
    val context = LocalContext.current
    val students by studentViewModel.displayedStudents.collectAsState()
    val allCertificates by studentViewModel.allCertificates.collectAsState()
    val canEdit = authViewModel.canEditStudents()

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    // 1. Xuất danh sách Sinh viên ra file CSV (TC-10)
    val exportStudentsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csvContent = CsvHelper.exportStudentsToCsv(students)
            CsvHelper.writeTextToUri(context, uri, csvContent)
                .onSuccess {
                    statusMessage = "Đã xuất thành công ${students.size} sinh viên ra tệp CSV!"
                }
                .onFailure { err ->
                    statusMessage = "Lỗi xuất tệp sinh viên: ${err.message}"
                }
        }
    }

    // 2. Nhập danh sách Sinh viên từ file CSV vào Firestore (TC-09)
    val importStudentsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isProcessing = true
            studentViewModel.importStudentsFromCsv(context, uri) { result ->
                isProcessing = false
                result.onSuccess { count ->
                    statusMessage = "Đã nhập thành công $count sinh viên từ CSV vào Firestore!"
                }.onFailure { err ->
                    statusMessage = "Lỗi nhập sinh viên: ${err.message}"
                }
            }
        }
    }

    // 3. Xuất danh sách Chứng chỉ ra file CSV (TC-11)
    val exportCertificatesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csvContent = CsvHelper.exportCertificatesToCsv(allCertificates)
            CsvHelper.writeTextToUri(context, uri, csvContent)
                .onSuccess {
                    statusMessage = "Đã xuất thành công ${allCertificates.size} chứng chỉ ra tệp CSV!"
                }
                .onFailure { err ->
                    statusMessage = "Lỗi xuất tệp chứng chỉ: ${err.message}"
                }
        }
    }

    // 4. Nhập danh sách Chứng chỉ từ file CSV vào collection certificates (TC-12)
    val importCertificatesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isProcessing = true
            studentViewModel.importCertificatesFromCsv(context, uri) { result ->
                isProcessing = false
                result.onSuccess { count ->
                    statusMessage = "Đã nhập thành công $count chứng chỉ từ CSV vào Firestore!"
                }.onFailure { err ->
                    statusMessage = "Lỗi nhập chứng chỉ: ${err.message}"
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Xuất / Nhập Dữ Liệu (CSV)", fontWeight = FontWeight.Bold) },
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Xuất và nhập danh sách Sinh viên & Chứng chỉ trực tiếp dưới dạng tệp CSV chuẩn UTF-8.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Card 1: Xuất Sinh viên (TC-10)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xuất Danh Sách Sinh Viên (${students.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Cột: MSSV, HoVaTen, NgaySinh, Email, SoDienThoai, NganhHoc, GPA, TrangThai, KhoaHoc", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { exportStudentsLauncher.launch("students_export.csv") },
                        shape = RoundedCornerShape(10.dp),
                        enabled = !isProcessing
                    ) {
                        Text("Tải Xuống Sinh Viên (.csv)")
                    }
                }
            }

            // Card 2: Nhập Sinh viên (TC-09)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nhập Danh Sách Sinh Viên Từ CSV", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Mở tệp .csv từ bộ nhớ thiết bị và ghi toàn bộ sinh viên vào Firestore.", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { importStudentsLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) },
                        shape = RoundedCornerShape(10.dp),
                        enabled = canEdit && !isProcessing
                    ) {
                        Text(if (canEdit) "Chọn Tệp Sinh Viên (.csv)" else "Chỉ Admin/Manager được nhập")
                    }
                }
            }

            // Card 3: Xuất Chứng chỉ (TC-11)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xuất Danh Sách Chứng Chỉ (${allCertificates.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Cột: MaSinhVien, TenChungChi, DonViCap, NgayCap, NgayHetHan, SoHieu, DiemSo", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { exportCertificatesLauncher.launch("certificates_export.csv") },
                        shape = RoundedCornerShape(10.dp),
                        enabled = !isProcessing
                    ) {
                        Text("Tải Xuống Chứng Chỉ (.csv)")
                    }
                }
            }

            // Card 4: Nhập Chứng chỉ (TC-12)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nhập Danh Sách Chứng Chỉ Từ CSV", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Đọc tệp CSV chứng chỉ và ghi vào collection certificates trên Firestore.", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { importCertificatesLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) },
                        shape = RoundedCornerShape(10.dp),
                        enabled = canEdit && !isProcessing
                    ) {
                        Text(if (canEdit) "Chọn Tệp Chứng Chỉ (.csv)" else "Chỉ Admin/Manager được nhập")
                    }
                }
            }

            if (isProcessing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}