<div align="center">

# 🎓 Smart Education Platform (SEP)

**Nền tảng Quản trị Đào tạo Tín chỉ & Hệ thống Quản lý Học tập Trực tuyến (LMS) Tích hợp AI**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5.10-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19.2-61DAFB?style=for-the-badge&logo=react&logoColor=black)](https://react.dev/)
[![Vite](https://img.shields.io/badge/Vite-7.3-646CFF?style=for-the-badge&logo=vite&logoColor=white)](https://vite.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Flyway](https://img.shields.io/badge/Flyway-Migrations-CC0200?style=for-the-badge&logo=flyway&logoColor=white)](https://www.red-gate.com/products/flyway/)
[![JWT](https://img.shields.io/badge/Auth-JWT_%2B_RBAC-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)](https://jwt.io/)

[Tổng quan](#-tổng-quan-dự-án) •
[Tính năng](#-tính-năng-chính) •
[Kiến trúc](#-kiến-trúc-hệ-thống) •
[Công nghệ](#-ngăn-xếp-công-nghệ) •
[Cài đặt](#-hướng-dẫn-cài-đặt--khởi-chạy) •
[API](#-tài-liệu-api) •
[Kiểm thử](#-kiểm-thử--đảm-bảo-chất-lượng)

</div>

---

## 📌 Tổng quan dự án

**Smart Education Platform (SEP)** là hệ thống quản trị đào tạo đại học theo mô hình tín chỉ kết hợp nền tảng học tập trực tuyến (LMS), hợp nhất trọn vẹn vòng đời học vụ trên một kiến trúc **Decoupled SPA + RESTful API**:

- **Quản trị đào tạo tập trung:** Quản lý tài khoản (kèm Import Excel hàng loạt), học kỳ & cổng đăng ký tín chỉ, khoa/viện, chương trình khung với đồ thị điều kiện học phần (`a` học trước, `b` tiên quyết, `c` song hành), lớp học phần kèm lịch học và khảo sát chất lượng.
- **Đăng ký tín chỉ thông minh:** Tích hợp **AI Academic Advisor** phân tích lịch sử học tập & đồ thị tiên quyết để đề xuất lộ trình học tối ưu, đồng thời kiểm soát chặt chẽ trùng lịch, điều kiện môn học và sĩ số lớp.
- **Không gian giảng dạy & điểm danh hiện đại:** Giao/nộp bài tập (link an toàn hoặc tải tệp lên Cloudinary), chấm điểm & phản hồi, xuất/nhập bảng điểm Excel (Apache POI), chốt khóa bảng điểm đồng bộ tức thời sang Transcript & GPA, điểm danh thời gian thực bằng **QR Code động (ZXing)** và **Xác thực khuôn mặt AI (Cosine Similarity)**.
- **Phân tích học thuật trực quan:** Biểu đồ phổ điểm, chuyên cần, cảnh báo sinh viên nguy cơ rớt môn cho Giảng viên và biểu đồ mạng nhện năng lực (Radar Chart) cho Sinh viên.

---

## ✨ Tính năng chính

Hệ thống phân tách rõ ràng theo **3 cổng vai trò (RBAC Portals)**:

### 🛡️ Cổng Quản trị viên (Admin Portal)
- **Dashboard tổng quan:** Thống kê người dùng theo vai trò, học phần, lớp đang mở, học kỳ hiện tại và tỷ lệ đồ án/khảo sát.
- **Quản trị người dùng:** CRUD tài khoản, đặt lại mật khẩu, khóa/mở tài khoản (`ACTIVE`/`INACTIVE`), **Import hàng loạt từ Excel `.xlsx`** (hỗ trợ đánh giá công thức Excel qua `FormulaEvaluator`, tự lọc trùng lặp và trả báo cáo chi tiết).
- **Quản lý Học kỳ & Cổng đăng ký:** Tạo/sửa/xóa học kỳ, bật/tắt học kỳ hiện hành (đảm bảo duy nhất 1 học kỳ active tại một thời điểm) và đóng/mở cổng đăng ký học phần.
- **Danh mục Khoa, Học phần & Lớp học phần:** Thiết lập đầy đủ thuộc tính học phần (tín chỉ, tự chọn/bắt buộc, nhóm tự chọn, cờ tính GPA, 3 đồ thị điều kiện `a/b/c`), mở lớp kèm lịch học chi tiết (Thứ 2–CN, Ca 1–6, tiết, giờ, phòng, sĩ số tối đa), quản lý danh sách sinh viên và mở khóa bảng điểm.
- **Đồ án, Khảo sát & Hệ thống:** Quản lý đề tài đồ án gắn GVHD, tạo phiếu khảo sát nhiều dạng câu hỏi (`RATING`, `MULTIPLE_CHOICE`, `TEXT`) và xem tổng hợp kết quả, kiểm toán nhật ký **AI Recommendation Logs**, cấu hình cờ hệ thống lưu DB và tải bản sao lưu JSON.

### 👨‍🏫 Cổng Giảng viên (Lecturer Portal)
- **Dashboard & Lớp giảng dạy:** Tổng hợp lớp phụ trách, tổng sĩ số thực từ `enrollments`, bài nộp chờ chấm và đồ án đang hướng dẫn.
- **Quản lý Bảng điểm & Excel:** Nhập điểm Quá trình (40%) / Thi cuối kỳ (60%) hàng loạt, tự tính điểm tổng kết + cảnh báo đạt/rớt, **Export mẫu Excel chứa danh sách sinh viên thật** và **Import điểm từ Excel**.
- **Khóa bảng điểm & Đồng bộ tự động:** Khi chốt khóa bảng điểm (`isLocked = true`), hệ thống tự động tính điểm hệ 10 → quy đổi hệ 4/điểm chữ → ghi vào `student_subject_grades` → cập nhật `academic_summaries` ngay trong một transaction.
- **Điểm danh thông minh:** Sinh mã QR động nội bộ bằng **ZXing** (hiệu lực 60 giây + mã chống giả mạo `qrToken`), tạo phiên điểm danh yêu cầu xác thực khuôn mặt AI, xem lịch sử phiên và chỉnh sửa trạng thái điểm danh thủ công (`PRESENT` / `LATE` / `ABSENT`).
- **Bài tập & Đồ án:** Giao bài tập (kèm tệp đính kèm Cloudinary, hạn chót, quy định phạt nộp trễ), đối chiếu tình trạng nộp (`ON_TIME` / `LATE` / `MISSING`), chấm điểm kèm nhận xét; duyệt (`APPROVED`/`REJECTED`) và chấm điểm báo cáo đồ án.
- **Thống kê & Thông báo:** Biểu đồ phổ điểm 4 mức (BarChart), tỷ lệ chuyên cần (PieChart), danh sách sinh viên nguy cơ rớt môn và gửi thông báo trực tiếp tới lớp.

### 🎓 Cổng Sinh viên (Student Portal)
- **Dashboard năng lực:** Hiển thị GPA hệ 4, GPA hệ 10, tiến độ tín chỉ tích lũy, tỷ lệ chuyên cần và biểu đồ mạng nhện năng lực theo khối kiến thức (RadarChart).
- **Hồ sơ cá nhân & Sinh trắc học:** Cập nhật hồ sơ đồng bộ 2 bảng (`users` & `students`), tải ảnh đại diện lên Cloudinary, đổi mật khẩu và đăng ký vector khuôn mặt AI.
- **Đăng ký học phần & AI Advisor:** Nhận gợi ý Top 4 môn học phù hợp nhất kèm tỷ lệ tương thích (%) và lý do chi tiết; đăng ký hoặc hủy đăng ký môn với kiểm tra điều kiện tiên quyết/học trước/song hành, trùng lịch và sĩ số.
- **Thời khóa biểu dạng lưới & Chương trình khung:** Lưới lịch tuần tương tác (click vào lớp để mở thẳng không gian LMS), xem tiến độ toàn bộ chương trình khung và tiến độ nhóm môn tự chọn.
- **Không gian Lớp học (LMS):** Xem điểm thành phần, thông báo lớp, nộp bài tập (link HTTPS an toàn hoặc tải file trực tiếp lên Cloudinary, hỗ trợ phiên bản nộp lại `version`), điểm danh QR/Face AI và lịch sử chuyên cần.
- **Bảng điểm tổng hợp (Transcript), Đồ án & Khảo sát:** Tra cứu và in bảng điểm theo học kỳ, đăng ký đề tài và nộp báo cáo đồ án PDF/DOCX lên Cloudinary, thực hiện khảo sát chất lượng giảng dạy.

---

## 🏗️ Kiến trúc hệ thống

```mermaid
flowchart LR
    subgraph Client["Frontend SPA (React 19 + Vite • :5173)"]
        UI["Admin / Lecturer / Student Portals"]
        Ctx["AuthProvider + ToastProvider + ProtectedRoute"]
        Axios["Axios Client (Bearer JWT + Interceptors)"]
        UI --> Ctx --> Axios
    end

    subgraph Backend["Backend Core Service (Spring Boot 3.5 • :8081)"]
        Sec["Spring Security 6 + JwtAuthenticationFilter + RBAC"]
        Ctrl["REST Controllers (Admin, Lecturer, Student, Grade, Thesis, Survey)"]
        Svc["Domain Services (GradeService, IdentityProfile, QrCode, FileUpload)"]
        Repo["Spring Data JPA (28 Repositories • 27 Entities)"]
        Sec --> Ctrl --> Svc --> Repo
    end

    subgraph Infra["Data & External Services"]
        PG[("PostgreSQL 16 (:5433)\nFlyway Migrations (V1, V2)\nUUID PK + JSONB faceVector")]
        Cloud["Cloudinary CDN\n(Avatars, Assignments, Theses)"]
    end

    Axios -- "HTTPS / REST JSON" --> Sec
    Repo --> PG
    Svc --> Cloud
```

### Quyết định kiến trúc trọng yếu (Unified Domain Model)
1. **Hợp nhất `Classroom`:** Toàn bộ thông tin học vụ và lịch học (`semester`, `academicYear`, `status`, `maxCapacity`, `isLocked`, `dayOfWeek`, `session`, `tiet`, `time`, `room`) tập trung vào một thực thể duy nhất `Classroom`, loại bỏ hoàn toàn sự phân mảnh khóa ngoại.
2. **Một nguồn sự thật cho sĩ số (`Enrollment`):** Đăng ký học phần, danh sách lớp của sinh viên/giảng viên, bảng điểm, đối chiếu bài nộp, điểm danh và thống kê đều truy vấn nhất quán từ bảng `enrollments`.
3. **Quản lý Schema bằng Flyway:** Sử dụng `spring.jpa.hibernate.ddl-auto=validate` kết hợp Flyway migrations (`V1__init_schema.sql`, `V2__constraints_and_production_columns.sql`) để đảm bảo tính toàn vẹn cơ sở dữ liệu khi nâng cấp.

---

## 🛠️ Ngăn xếp công nghệ

| Thành phần | Công nghệ & Phiên bản |
|---|---|
| **Backend** | Java 21, Spring Boot 3.5.10, Spring Web, Spring Data JPA / Hibernate 6, Spring Security, Jakarta Validation, Lombok, Spring Boot Actuator |
| **Database & Migration** | PostgreSQL 16 (UUID primary keys, `JSONB` cho vector khuôn mặt), Flyway (`flyway-core`, `flyway-database-postgresql`) |
| **Security & Auth** | Stateless JWT (`jjwt 0.11.5`), BCrypt Password Encoding, Method-level RBAC (`@PreAuthorize`), Token Revocation (`tokenVersion`), In-memory Login Rate Limiter |
| **Document & Media** | Apache POI `5.2.3` (Import/Export Excel `.xlsx`), Google ZXing `3.5.3` (tạo mã QR cục bộ dạng Base64 Data URI), Cloudinary SDK `1.36.0` |
| **API Documentation** | Springdoc OpenAPI `2.8.5` (Swagger UI) |
| **Frontend** | React 19.2, Vite 7.3, React Router 7.13, Axios 1.13, Recharts 3.7, React Icons 5.5, ESLint 9 |
| **Testing** | JUnit 5, Spring Boot Test, MockMvc, Spring Security Test |

---

## 📐 Quy tắc nghiệp vụ & Thuật toán cốt lõi

### 1. Thang điểm & Công thức quy đổi GPA (SRS 5.1)
Điểm tổng kết hệ 10 được tính theo tổng trọng số các thành phần (mặc định **40% Quá trình + 60% Thi cuối kỳ**) và làm tròn 1 chữ số thập phân:

| Điểm hệ 10 ($S_{10}$) | Điểm hệ 4 | Điểm chữ | Kết quả |
| :---: | :---: | :---: | :---: |
| $S_{10} \ge 8.5$ | `4.0` | **A** | Đạt |
| $8.0 \le S_{10} < 8.5$ | `3.5` | **B+** | Đạt |
| $7.0 \le S_{10} < 8.0$ | `3.0` | **B** | Đạt |
| $6.5 \le S_{10} < 7.0$ | `2.5` | **C+** | Đạt |
| $5.5 \le S_{10} < 6.5$ | `2.0` | **C** | Đạt |
| $5.0 \le S_{10} < 5.5$ | `1.5` | **D+** | Đạt |
| $4.0 \le S_{10} < 5.0$ | `1.0` | **D** | Đạt |
| $S_{10} < 4.0$ | `0.0` | **F** | Học lại |

- **Khử trùng môn học lại:** Khi tính GPA & tín chỉ tích lũy, hệ thống giữ điểm cao nhất cho mỗi học phần.
- **Loại trừ môn không tính GPA:** Các học phần có `isCalculatedInGpa = false` (VD: Giáo dục thể chất, Quốc phòng – An ninh) được tính vào tín chỉ tích lũy nếu đạt nhưng không đưa vào tử/mẫu số GPA.

### 2. Cố vấn học tập AI (Rule-Based AI Advisor)
1. Xác định tập môn đã đạt ($P$, $S_{10} \ge 4.0$) và tập môn đang học ($E$).
2. Lọc toàn bộ danh mục học phần khả dụng ngoài $P \cup E$ thỏa mãn đầy đủ đồ thị tiên quyết (`prerequisite`) và học trước (`previous`).
3. Tính điểm phù hợp trên toàn bộ ứng viên: nền **95%** (bắt buộc) / **75%** (tự chọn), thưởng **+4%** (tối đa **99%**) cho môn nối tiếp ngay sau môn tiên quyết vừa hoàn thành.
4. Sắp xếp giảm dần, chọn **Top 4**, đồng thời ghi nhật ký vào `ai_recommendation_logs` để theo dõi tỷ lệ chấp nhận của sinh viên.

### 3. Điểm danh QR & Xác thực khuôn mặt AI
- **QR Attendance:** Chuỗi chuẩn `SEP_ATTENDANCE_{classId}_{sessionId}_{qrToken}`, kiểm tra hiệu lực thời gian (`expiresAt`), xác thực mã `qrToken`, xác minh sinh viên đang ghi danh lớp và chặn điểm danh trùng bằng ràng buộc duy nhất `(session_id, student_id)`.
- **Face AI Attendance:** Vector khuôn mặt (8–2048 chiều, lưu dạng `JSONB`) được so khớp bằng **Cosine Similarity** với ngưỡng chấp nhận $\ge 0.75$ (`75%`) trước khi ghi nhận trạng thái `PRESENT` (`faceVerified = true`).

---

## 📁 Cấu trúc thư mục dự án

```text
Smart_Education_Platform/
├── README.md
├── .gitignore
├── sep-backend-java/
│   └── core-service/
│       ├── pom.xml
│       ├── .env.example
│       └── src/
│           ├── main/
│           │   ├── java/com/sep/core_service/
│           │   │   ├── config/          # SecurityConfig, JwtAuthenticationFilter, CloudinaryConfig, DataSeeder
│           │   │   ├── controller/      # REST Controllers (Auth, Admin, Lecturer, Student, Grade, Thesis, Survey...)
│           │   │   ├── dto/             # Request/Response DTOs có Jakarta Validation
│           │   │   ├── entity/          # 27 JPA Entities chuẩn UUID
│           │   │   ├── exception/       # GlobalExceptionHandler & Custom Exceptions (JSON error responses)
│           │   │   ├── repository/      # 28 Spring Data JPA Repositories tối ưu truy vấn
│           │   │   ├── security/        # CustomUserPrincipal, SecurityUtils, LoginRateLimiter
│           │   │   ├── service/         # GradeService, UserService, IdentityProfileService, FileUploadService, QrCodeService...
│           │   │   └── utils/           # JwtUtils
│           │   └── resources/
│           │       ├── application.properties
│           │       ├── application-dev.properties
│           │       └── db/migration/    # Flyway V1__init_schema.sql, V2__constraints_and_production_columns.sql
│           └── test/java/com/sep/core_service/
│               ├── CoreServiceApplicationTests.java
│               ├── GradeServiceTest.java
│               ├── SecurityAndRbacIntegrationTest.java
│               └── AcademicFlowIntegrationTest.java
└── sep-frontend/
    ├── package.json
    ├── vite.config.js
    ├── .env.example
    └── src/
        ├── api/                 # axiosClient.js (Bearer Token, 401 redirect, error extractor)
        ├── components/
        │   ├── ProtectedRoute.jsx
        │   ├── AdminLayout.jsx / LecturerLayout.jsx / StudentLayout.jsx
        │   ├── lecturer/        # 7 module tab Giảng viên
        │   └── student/         # 8 module tab Sinh viên
        ├── context/             # AuthProvider, ToastProvider
        ├── pages/               # Login, Admin* (9 trang), LecturerPortal, StudentPortal
        └── services/            # 11 service gọi REST API tách biệt theo miền nghiệp vụ
```

---

## 🚀 Hướng dẫn cài đặt & khởi chạy

### Yêu cầu môi trường (Prerequisites)
- **JDK 21+**
- **Node.js 20+** & **npm 10+**
- **PostgreSQL 16** (hoặc **Docker**)

### Bước 1: Clone mã nguồn
```bash
git clone https://github.com/VuTriDung1123/Smart_Education_Platform.git
cd Smart_Education_Platform
```

### Bước 2: Khởi chạy cơ sở dữ liệu PostgreSQL 16
Bạn có thể chạy nhanh PostgreSQL 16 bằng Docker (cổng `5433` khớp với cấu hình mặc định):
```bash
docker run -d --name sep_postgres \
  -e POSTGRES_DB=sep_database \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=your_strong_password \
  -p 5433:5432 \
  postgres:16-alpine
```

### Bước 3: Cấu hình biến môi trường
Tạo tệp cấu hình cục bộ từ template (không commit `.env` lên Git):

**Backend** (`sep-backend-java/core-service/.env` hoặc biến môi trường hệ điều hành):
```bash
cp sep-backend-java/core-service/.env.example sep-backend-java/core-service/.env
```

| Biến môi trường | Mô tả | Mặc định (Dev) |
|---|---|---|
| `SERVER_PORT` | Cổng chạy Backend API | `8081` |
| `DB_URL` | JDBC URL kết nối PostgreSQL | `jdbc:postgresql://localhost:5433/sep_database` |
| `DB_USERNAME` | Tên người dùng DB | `admin` |
| `DB_PASSWORD` | Mật khẩu DB | *(bắt buộc thiết lập)* |
| `JWT_SECRET` | Khóa bí mật HMAC-SHA256 ($\ge 256$-bit) | *(bắt buộc đổi ở Production)* |
| `JWT_EXPIRATION_MS` | Thời hạn JWT (mili-giây) | `86400000` (24 giờ) |
| `CORS_ALLOWED_ORIGINS` | Danh sách origin được phép gọi API (phân cách bằng dấu phẩy) | `http://localhost:5173` |
| `SWAGGER_ENABLED` | Bật/tắt Swagger UI (`false` trên Production) | `true` |
| `CLOUDINARY_NAME` / `API_KEY` / `API_SECRET` | Thông tin tài khoản Cloudinary để tải ảnh/PDF/DOCX | *(tuỳ chọn khi dev cục bộ)* |

**Frontend** (`sep-frontend/.env.local`):
```bash
cp sep-frontend/.env.example sep-frontend/.env.local
```
Đảm bảo `VITE_API_BASE_URL=http://localhost:8081/api`.

### Bước 4: Khởi chạy Backend (Spring Boot)
```bash
cd sep-backend-java/core-service

# Linux / macOS
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```
Khi khởi động, **Flyway** tự động chạy migration `V1` → `V2` và **DataSeeder** tự khởi tạo vai trò, quyền, học kỳ mặc định, 69 học phần chuẩn CNTT và các tài khoản mẫu.

- API Base URL: `http://localhost:8081/api`
- Swagger UI: `http://localhost:8081/swagger-ui.html`
- Health Check: `http://localhost:8081/actuator/health`

### Bước 5: Khởi chạy Frontend (React + Vite)
```bash
cd sep-frontend
npm install
npm run dev
```
Truy cập ứng dụng tại: **http://localhost:5173**

---

## 🔑 Tài khoản mẫu (Development Seed Data)

Khi khởi chạy lần đầu trong môi trường phát triển, `DataSeeder` tạo sẵn các tài khoản sau (mật khẩu mặc định: `123456`):

| Vai trò | Tài khoản | Họ và tên | Ghi chú |
|---|---|---|---|
| **ADMIN** | `admin1` / `admin2` | Trần Quản Trị / Lê Hệ Thống | Toàn quyền quản trị hệ thống |
| **LECTURER** | `gv01` / `gv02` | Nguyễn Giảng Viên 1 / Phạm Giảng Viên 2 | Gắn sẵn Khoa CNTT (`GV01`, `GV02`) |
| **STUDENT** | `sv01` / `sv02` | Vũ Trí Dũng / Hoàng Sinh Viên 2 | Hồ sơ sinh viên & MSSV đồng bộ |

> [!WARNING]
> Thay đổi hoặc vô hiệu hóa các tài khoản mẫu và xoay vòng toàn bộ bí mật (`JWT_SECRET`, `DB_PASSWORD`, `CLOUDINARY_API_SECRET`) trước khi triển khai lên môi trường thực tế.

---

## 📖 Tài liệu API

Chi tiết đầy đủ schema Request/Response và thử nghiệm trực tiếp có tại **Swagger UI** (`/swagger-ui.html`). Dưới đây là các nhóm endpoint chính:

| Phân hệ | Base Path | Chức năng tiêu biểu |
|---|---|---|
| **Auth** | `/api/auth` | `POST /login`, `GET /me`, `PUT /change-password`, `POST /logout` |
| **Users (Admin)** | `/api/users` | `POST /register`, `GET /`, `POST /create-by-admin`, `PUT /{id}`, `PUT /{id}/reset-password`, `DELETE /{id}`, `POST /import` |
| **Admin Academic** | `/api/admin` | `/semesters`, `/dashboard/analytics`, `/academic/departments`, `/academic/theses`, `/system/surveys`, `/system/ai-logs`, `/system/configs`, `/system/backup` |
| **Subjects & Classrooms** | `/api/subjects`, `/api/classrooms` | CRUD học phần (đồ thị `a/b/c`), CRUD lớp học phần kèm lịch học, `PUT /{id}/unlock`, quản lý danh sách sinh viên |
| **Lecturer** | `/api/lecturer` | `/dashboard`, `/my-classes`, `/classes/{id}/students`, `/grades/bulk`, `/actions/classes/{id}/lock`, `/(export\|import)-grades`, `/assignments`, `/submissions/{id}/grade`, `/advanced/classes/{id}/qr-attendance`, `/analytics`, `/theses` |
| **Student** | `/api/students` | `/dashboard`, `/my-classes`, `/registration/(available-classes\|ai-recommendations\|enroll\|drop)`, `/info/(profile\|avatar\|timetable\|curriculum)`, `/actions/attendance/scan`, `/actions/assignments/{id}/(submit\|submit-file)` |
| **Grades / Attendance / Thesis / Survey** | `/api/grades`, `/api/attendance`, `/api/thesis`, `/api/surveys` | `/grades/transcript/me`, `/attendance/register-face`, `/attendance/check-in`, `/thesis/(topics\|my\|register\|submit)`, `/surveys/(my-available\|{id}/submit-full)` |

---

## 🔒 Bảo mật (Security Highlights)

- **Chống rò rỉ dữ liệu nhạy cảm:** `password` (`WRITE_ONLY`), `faceVector` và `tokenVersion` (`@JsonIgnore`) không bao giờ xuất hiện trong JSON phản hồi.
- **Phân quyền đa tầng:** Kết hợp URL rules trong `SecurityConfig` với `@PreAuthorize` trên từng Controller/Method và kiểm tra quyền sở hữu lớp (`ClassroomOwnershipService`) / quyền sở hữu hồ sơ (chống IDOR).
- **Thu hồi phiên đăng nhập (Stateful Token Versioning):** `POST /api/auth/logout` và `PUT /api/auth/change-password` tăng `tokenVersion`, vô hiệu hóa tức thì mọi JWT đã phát hành trước đó.
- **Chống tấn công Brute-force & XSS:** Rate-limit đăng nhập theo IP + username, chỉ chấp nhận URL `http://`/`https://` hợp lệ khi nộp bài tập và kiểm tra nghiêm ngặt MIME type / phần mở rộng / dung lượng tệp tải lên.
- **Xử lý lỗi chuẩn hóa:** `GlobalExceptionHandler` trả về cấu trúc JSON thống nhất (`status`, `error`, `message`, `path`, `timestamp`) và không để lộ stack trace.

---

## 🧪 Kiểm thử & Đảm bảo chất lượng

### Chạy bộ kiểm thử Backend (Unit + Security RBAC + E2E Integration)
```bash
cd sep-backend-java/core-service
.\mvnw.cmd clean test    # Windows PowerShell
# hoặc ./mvnw clean test  # Linux / macOS
```
Bộ kiểm thử tự động gồm **13 test cases** chạy trong transaction tự động rollback (không làm bẩn dữ liệu DB):
- `GradeServiceTest`: Xác minh toàn bộ mốc biên thang điểm SRS 5.1, làm tròn 1 chữ số thập phân, khử trùng môn học lại và loại trừ môn không tính GPA.
- `SecurityAndRbacIntegrationTest`: Xác minh phân quyền `401`/`403`/`200`, chống rò rỉ password/faceVector, chống leo thang đặc quyền khi tự đăng ký, chặn IDOR giữa sinh viên, lỗi token hỏng khi đăng nhập và thu hồi JWT sau khi đăng xuất.
- `AcademicFlowIntegrationTest`: Kiểm thử toàn trình End-to-End từ tạo môn học có tiên quyết → mở lớp → chặn đăng ký thiếu tiên quyết / trùng lịch → kiểm tra quyền giảng viên → điểm danh QR (hợp lệ / trùng / hết hạn) & Face AI (Cosine Similarity) → nộp bài tập chặn XSS → chấm bài → xuất Excel thật → khóa bảng điểm đồng bộ tức thời sang Transcript & mở khóa môn tiên quyết + ghi `AiRecommendationLog`.

### Kiểm tra Lint & Build Production Frontend
```bash
cd sep-frontend
npm run lint
npm run build
```

---

## 🚢 Checklist triển khai Production

- [ ] Thiết lập `JWT_SECRET` ngẫu nhiên tối thiểu 64 ký tự và bảo mật trong Secret Manager / biến môi trường server.
- [ ] Xoay vòng khóa `CLOUDINARY_API_SECRET` và mật khẩu PostgreSQL mạnh.
- [ ] Đặt `SWAGGER_ENABLED=false` và giới hạn `CORS_ALLOWED_ORIGINS` đúng tên miền triển khai thực tế.
- [ ] Cấu hình HTTPS (reverse proxy qua Nginx / Caddy / Cloud Load Balancer).
- [ ] Tắt hoặc đổi mật khẩu toàn bộ tài khoản mẫu trước khi mở cho người dùng thực.

---

## 👤 Tác giả & Giấy phép

- **Tác giả:** Vũ Trí Dũng ([@VuTriDung1123](https://github.com/VuTriDung1123))
- **Giấy phép:** Dự án được phát triển phục vụ mục đích học thuật và nghiên cứu công nghệ giáo dục. Mọi đóng góp và phản hồi đều được hoan nghênh qua Issues / Pull Requests.
