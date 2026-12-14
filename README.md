# HỆ THỐNG QUẢN LÝ THÔNG TIN SINH VIÊN (ANDROID & FIREBASE)

Ứng dụng di động Android xây dựng bằng **Kotlin**, **Jetpack Compose (Material 3)** theo kiến trúc **UI – ViewModel – Repository**, tích hợp **Cloud Firestore**, **Firebase Authentication** và **Cloud Storage for Firebase**.

---

## 1. YÊU CẦU MÔI TRƯỜNG
- **Android Studio:** Phiên bản **Iguana (2023.2.1)** trở lên.
- **JDK:** Java 17 hoặc Java 21 (`File → Settings → Build Tools → Gradle → Gradle JDK`).
- **Thông số build:** AGP `8.5.2` • Gradle `8.7` • Kotlin `1.9.22` • Google Services `4.4.2` • `minSdk = 26`, `targetSdk = 34`.
- **Thiết bị:** Emulator (API 34/35) hoặc điện thoại Android 8.0+ có kết nối Internet.

---

## 2. CÁC BƯỚC CHẠY MÃ NGUỒN TRÊN ANDROID STUDIO
1. Giải nén file `.zip` ra thư mục `StudentManagement_JetpackCompose`.
2. Mở **Android Studio → File → Open...** và chọn thư mục `StudentManagement_JetpackCompose`.
3. Chờ Android Studio hoàn tất **Gradle Sync**.
4. Truy cập [Firebase Console](https://console.firebase.google.com/), tạo dự án mới và thêm ứng dụng Android với Package Name:
   `com.example.studentmanagement`
5. Tải tệp `google-services.json` và chép đè vào `app/google-services.json`.
6. Trên Firebase Console, bật đủ **3 dịch vụ**:
   - **Cloud Firestore:** Tạo database, chọn chế độ **Test Mode** hoặc dán nội dung tệp `firestore.rules` rồi nhấn **Publish**.
   - **Firebase Authentication:** Vào **Sign-in method** → bật **Email/Password** (khuyến nghị bật thêm **Anonymous** để hỗ trợ fallback khi kiểm thử).
   - **Cloud Storage for Firebase:** Bật **Storage** ở chế độ **Test Mode** để hỗ trợ tải ảnh đại diện lên thư mục `avatars/` và `students/`.
7. Chọn Emulator hoặc thiết bị thật và nhấn **Run (Shift + F10)**.

---

## 3. TÀI KHOẢN MẪU & PHÂN QUYỀN (RBAC)

| Vai trò | Email | Mật khẩu | Quyền hạn |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin@studentapp.com` | `admin123` | Toàn quyền: quản lý tài khoản (thêm, sửa, xóa, khóa), xem lịch sử đăng nhập, quản lý sinh viên & chứng chỉ, nhập/xuất CSV, sửa hồ sơ & đổi ảnh. |
| **Manager** | `manager@studentapp.com` | `manager123` | Thêm/sửa/xóa sinh viên & chứng chỉ, nhập/xuất CSV, sửa hồ sơ cá nhân & đổi ảnh. |
| **Employee** | `employee@studentapp.com` | `employee123` | Chỉ xem sinh viên & chứng chỉ, xuất CSV, tự đổi ảnh đại diện và sửa thông tin cá nhân. |
| **Locked (mẫu)** | `locked@studentapp.com` | `password123` | Tài khoản mẫu bị khóa để kiểm thử chặn đăng nhập. |

---

## 4. ĐỊNH DẠNG TỆP CSV NHẬP / XUẤT (UTF-8)
- **Sinh viên:** `MSSV,HoVaTen,NgaySinh,Email,SoDienThoai,NganhHoc,GPA,TrangThai,KhoaHoc`
- **Chứng chỉ:** `MaSinhVien,TenChungChi,DonViCap,NgayCap,NgayHetHan,SoHieu,DiemSo` *(cột `MaSinhVien` tự ánh xạ sang `studentId` tương ứng)*

---

## 5. CÁC TÍNH NĂNG ĐÃ TRIỂN KHAI
- **Quản lý Tài khoản:** Đăng nhập (Firestore + Firebase Auth), chặn tài khoản `LOCKED`, Admin thêm/sửa/xóa/khóa user, xem lịch sử đăng nhập, mọi vai trò tự sửa hồ sơ cá nhân và đổi ảnh đại diện qua Cloud Storage hoặc URL.
- **Quản lý Sinh viên & Chứng chỉ:** CRUD thời gian thực, đổi ảnh sinh viên qua Cloud Storage hoặc URL, tìm kiếm theo Tên/MSSV/Email, lọc & sắp xếp phía client, quản lý danh sách chứng chỉ theo sinh viên.
- **Nhập / Xuất CSV thực tế (Android SAF + WriteBatch):** Xuất và nhập cả Sinh viên lẫn Chứng chỉ ra/vào tệp `.csv` chuẩn UTF-8 BOM, ghi lô an toàn theo batch 450 bản ghi.