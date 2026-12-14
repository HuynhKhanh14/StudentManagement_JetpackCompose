package com.example.studentmanagement.repository

import android.content.Context
import android.net.Uri
import com.example.studentmanagement.model.*
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private val usersRef = firestore.collection("users")
    private val studentsRef = firestore.collection("students")
    private val certificatesRef = firestore.collection("certificates")
    private val loginHistoryRef = firestore.collection("login_history")

    // ==================== QUẢN LÝ TÀI KHOẢN (USER) ====================

    fun getUsersFlow(): Flow<List<User>> = callbackFlow {
        val listener = usersRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val users = snapshot?.toObjects(User::class.java) ?: emptyList()
            trySend(users)
        }
        awaitClose { listener.remove() }
    }

    suspend fun getUserByEmail(email: String): User? = try {
        val normalized = email.trim()
        val snap = usersRef.whereEqualTo("email", normalized).get().await()
        if (!snap.isEmpty) {
            snap.documents.first().toObject(User::class.java)
        } else {
            val allSnap = usersRef.get().await()
            allSnap.toObjects(User::class.java)
                .firstOrNull { it.email.equals(normalized, ignoreCase = true) }
        }
    } catch (e: Exception) {
        null
    }

    suspend fun ensureUserExists(user: User) {
        try {
            val existing = getUserByEmail(user.email)
            if (existing == null) {
                usersRef.document(user.id).set(user, SetOptions.merge()).await()
            }
        } catch (_: Exception) {}
    }

    suspend fun addUser(user: User, context: Context? = null): Result<String> = try {
        val docRef = usersRef.document()
        val finalPassword = user.password.ifBlank { "123456" }
        val newUser = user.copy(
            id = docRef.id,
            email = user.email.trim(),
            password = finalPassword
        )
        docRef.set(newUser).await()

        // Tạo tài khoản trên Firebase Authentication bằng secondary FirebaseApp để không làm đăng xuất Admin
        if (context != null) {
            try {
                val defaultApp = FirebaseApp.getInstance()
                val secondaryApp = try {
                    FirebaseApp.getInstance("AdminCreateUserApp")
                } catch (_: IllegalStateException) {
                    FirebaseApp.initializeApp(context, defaultApp.options, "AdminCreateUserApp")
                }
                FirebaseAuth.getInstance(secondaryApp)
                    .createUserWithEmailAndPassword(newUser.email, finalPassword)
                    .await()
            } catch (_: Exception) {
                // Nếu email đã tồn tại trên Auth hoặc chưa bật Auth vẫn lưu thành công trên Firestore
            }
        }
        Result.success(docRef.id)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun signInFirebaseAuth(email: String, password: String): Boolean = try {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
        true
    } catch (_: Exception) {
        false
    }

    // Đảm bảo phiên FirebaseAuth luôn đồng bộ để Firestore/Storage Security Rules cho phép ghi dữ liệu
    suspend fun ensureFirebaseAuthSession(email: String, password: String) {
        val normalizedEmail = email.trim()
        try {
            val current = auth.currentUser
            if (current != null && current.email.equals(normalizedEmail, ignoreCase = true)) {
                return
            }
            if (current != null) {
                auth.signOut()
            }
            try {
                auth.signInWithEmailAndPassword(normalizedEmail, password).await()
                return
            } catch (_: Exception) {}

            try {
                auth.createUserWithEmailAndPassword(normalizedEmail, password).await()
                return
            } catch (_: Exception) {}

            try {
                auth.signInAnonymously().await()
            } catch (_: Exception) {}
        } catch (_: Exception) {}
    }

    fun signOutFirebaseAuth() {
        try {
            auth.signOut()
        } catch (_: Exception) {}
    }

    suspend fun updateUser(user: User): Result<Unit> = try {
        usersRef.document(user.id).set(user, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateUserProfile(
        userId: String,
        name: String,
        age: Int,
        phoneNumber: String,
        newPassword: String?
    ): Result<Unit> = try {
        val updates = mutableMapOf<String, Any>(
            "name" to name.trim(),
            "age" to age,
            "phoneNumber" to phoneNumber.trim()
        )
        if (!newPassword.isNullOrBlank()) {
            updates["password"] = newPassword.trim()
            try {
                auth.currentUser?.updatePassword(newPassword.trim())?.await()
            } catch (_: Exception) {}
        }
        usersRef.document(userId).set(updates, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteUser(userId: String): Result<Unit> = try {
        usersRef.document(userId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateUserAvatar(userId: String, newAvatarUrl: String): Result<Unit> = try {
        usersRef.document(userId)
            .set(mapOf("avatarUrl" to newAvatarUrl), SetOptions.merge())
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // Tải ảnh đại diện trực tiếp từ thiết bị lên Firebase Cloud Storage
    suspend fun uploadUserAvatar(userId: String, imageUri: Uri): Result<String> = try {
        val fileRef = storage.reference.child("avatars/$userId/${System.currentTimeMillis()}.jpg")
        fileRef.putFile(imageUri).await()
        val downloadUrl = fileRef.downloadUrl.await().toString()
        usersRef.document(userId)
            .set(mapOf("avatarUrl" to downloadUrl), SetOptions.merge())
            .await()
        Result.success(downloadUrl)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // Ghi lịch sử đăng nhập vào Firestore
    suspend fun recordLoginHistory(history: LoginHistory): Result<Unit> = try {
        loginHistoryRef.add(history).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun getLoginHistoryFlow(): Flow<List<LoginHistory>> = callbackFlow {
        val listener = loginHistoryRef.orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.toObjects(LoginHistory::class.java) ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    // ==================== QUẢN LÝ SINH VIÊN (STUDENT) ====================

    fun getStudentsFlow(): Flow<List<Student>> = callbackFlow {
        val listener = studentsRef.orderBy("studentCode", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val students = snapshot?.toObjects(Student::class.java) ?: emptyList()
                trySend(students)
            }
        awaitClose { listener.remove() }
    }

    suspend fun addStudent(student: Student): Result<String> = try {
        val docRef = studentsRef.document()
        val newStudent = student.copy(id = docRef.id)
        docRef.set(newStudent).await()
        Result.success(docRef.id)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addStudentsBatch(students: List<Student>): Result<Int> = try {
        val chunks = students.chunked(450)
        var total = 0
        for (chunk in chunks) {
            val batch = firestore.batch()
            for (student in chunk) {
                val docRef = studentsRef.document()
                batch.set(docRef, student.copy(id = docRef.id))
                total++
            }
            batch.commit().await()
        }
        Result.success(total)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateStudent(student: Student): Result<Unit> = try {
        studentsRef.document(student.id).set(student, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateStudentAvatar(studentId: String, newAvatarUrl: String): Result<Unit> = try {
        studentsRef.document(studentId)
            .set(mapOf("avatarUrl" to newAvatarUrl), SetOptions.merge())
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun uploadStudentAvatar(studentId: String, imageUri: Uri): Result<String> = try {
        val fileRef = storage.reference.child("students/$studentId/${System.currentTimeMillis()}.jpg")
        fileRef.putFile(imageUri).await()
        val downloadUrl = fileRef.downloadUrl.await().toString()
        studentsRef.document(studentId)
            .set(mapOf("avatarUrl" to downloadUrl), SetOptions.merge())
            .await()
        Result.success(downloadUrl)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> = try {
        studentsRef.document(studentId).delete().await()
        val certs = certificatesRef.whereEqualTo("studentId", studentId).get().await()
        for (doc in certs.documents) {
            doc.reference.delete()
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ==================== QUẢN LÝ CHỨNG CHỈ (CERTIFICATE) ====================

    fun getAllCertificatesFlow(): Flow<List<Certificate>> = callbackFlow {
        val listener = certificatesRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val certs = snapshot?.toObjects(Certificate::class.java) ?: emptyList()
            trySend(certs)
        }
        awaitClose { listener.remove() }
    }

    fun getCertificatesForStudentFlow(studentId: String): Flow<List<Certificate>> = callbackFlow {
        val listener = certificatesRef.whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val certs = snapshot?.toObjects(Certificate::class.java) ?: emptyList()
                trySend(certs)
            }
        awaitClose { listener.remove() }
    }

    suspend fun addCertificate(certificate: Certificate): Result<String> = try {
        val docRef = certificatesRef.document()
        val newCert = certificate.copy(id = docRef.id)
        docRef.set(newCert).await()
        Result.success(docRef.id)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addCertificatesBatch(certificates: List<Certificate>): Result<Int> = try {
        val chunks = certificates.chunked(450)
        var total = 0
        for (chunk in chunks) {
            val batch = firestore.batch()
            for (cert in chunk) {
                val docRef = certificatesRef.document()
                batch.set(docRef, cert.copy(id = docRef.id))
                total++
            }
            batch.commit().await()
        }
        Result.success(total)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateCertificate(certificate: Certificate): Result<Unit> = try {
        certificatesRef.document(certificate.id).set(certificate).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteCertificate(certId: String): Result<Unit> = try {
        certificatesRef.document(certId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}