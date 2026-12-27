# Hệ thống Quản lý Mượn / Trả Thiết bị (PTIT — Nhóm E23CQCE01-N)

Đồ án môn **Phân tích Thiết kế Hệ thống Thông tin** — triển khai theo kiến trúc phân tầng **3 lớp (Three-Tier / MVC / BCE)**:
- **Frontend:** ReactJS 19 + Vite 6 + TailwindCSS 4 (`frontend/`)
- **Backend:** Java Spring Boot 3.4.5 (cấu hình bytecode Java 21, chạy tốt trên JDK 21–25) + Spring Security (JWT + BCrypt) + Spring Data JPA (`backend/`)
- **Database:** MySQL 8.0 gồm **18 bảng chuẩn 3NF**, 1 VIEW (`vw_thong_ke_kiem_ke`), 2 Generated Unique Index, Composite FK và 7 Trigger (`database/`)

## Cấu trúc thư mục

```text
ql-muon-tra-thiet-bi/
├── .gitignore
├── .env.example
├── docker-compose.yml              # Dựng MySQL 8.0 & tự động nạp schema + seed
├── README.md
├── database/
│   ├── 01_schema_18_bang.sql       # DDL 18 bảng, View, Index, 7 Trigger
│   └── 02_seed_data.sql            # Dữ liệu mẫu 3 vai trò, 3 tài khoản, chính sách & TB
├── backend/                        # Spring Boot REST API (BCE: Controller / Service / Entity)
│   ├── pom.xml
│   └── src/main/
│       ├── resources/              # application.yml, application-dev.yml
│       └── java/vn/ptit/qlthietbi/
│           ├── config/             # SecurityConfig, CorsConfig
│           ├── security/           # JwtTokenProvider, JwtAuthenticationFilter, UserDetails
│           ├── common/             # dto/, exception/, enums/ (12 Enum khớp CSDL)
│           ├── entity/             # 18 JPA Entity ánh xạ 1:1 với 18 bảng
│           ├── repository/         # 16 Spring Data JPA Repository
│           ├── dto/                # auth/, thietbi/, muontra/, vipham/, kho/, quantri/
│           ├── service/            # 5 Service (ánh xạ các lớp *_Ctrl)
│           └── controller/         # 6 REST Controller + HealthController
├── frontend/                       # ReactJS SPA (ánh xạ 4 nhóm giao diện Hình 3.19–3.22)
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   └── src/
│       ├── api/                    # axiosClient + 5 API module
│       ├── context/                # AuthContext
│       ├── utils/                  # constants, formatters
│       ├── components/             # common/, layout/
│       └── pages/                  # auth/, borrower/, staff/, admin/ (8 màn hình)
└── docs/
    ├── README_API_ENDPOINTS.md     # Quy hoạch API cho U1–U20 khớp RBAC (Bảng 3.54)
    └── schema_18_bang.dbml         # Lược đồ DBML nguồn
```

## Ánh xạ kiến trúc BCE từ Báo cáo Chương III

| Tầng thiết kế UML | Thư mục tương ứng |
| :--- | :--- |
| **Boundary (`:W_*`)** | `frontend/src/pages/` (`auth`, `borrower`, `staff`, `admin`) |
| **Control (`*_Ctrl`)** | `backend/src/main/java/vn/ptit/qlthietbi/service/` & `controller/` |
| **Entity** | `backend/src/main/java/vn/ptit/qlthietbi/entity/` (18 bảng) |

## Tài khoản thử nghiệm (Chương V)

| Vai trò | Tên đăng nhập | Mật khẩu mẫu |
| :--- | :--- | :--- |
| Quản trị viên (`QuanTriVien`) | `admin` | `Password@123` |
| Nhân viên QL TB (`NhanVienQL`) | `staff01` | `Password@123` |
| Người mượn (`NguoiMuon`) | `sv001` | `Password@123` |

> **Lưu ý:** Trong `database/02_seed_data.sql`, cả 3 tài khoản mẫu đã được nạp sẵn chuỗi băm BCrypt cost=10 cho mật khẩu `Password@123` để đăng nhập ngay sau khi khởi chạy Docker.

## Hướng dẫn khởi động nhanh

### Cách 1: Chạy trọn bộ 1 lệnh bằng Docker (Khuyến nghị)
Chỉ cần cài **Docker Desktop** (không cần cài MySQL, JDK, Maven hay Node.js):

```bash
cp .env.example .env
docker compose up -d --build
```

Sau khi các container ở trạng thái `healthy`:
- **Frontend (Web App):** `http://localhost:5173`
- **Backend API (Health Check):** `http://localhost:8080/api/health`
- **phpMyAdmin (xem 18 bảng, View, Trigger):** `http://localhost:8081` (Server: `mysql`, User: `qlthietbi_user` / `qlthietbi_pass` hoặc `root` / `root123456`)
- **MySQL 8.0 (nếu kết nối bằng MySQL Workbench / DBeaver):** `127.0.0.1:3306`

Tắt hệ thống: `docker compose down` (dữ liệu CSDL và ảnh upload vẫn được giữ trong Docker volume).

### Cách 2: Chạy chế độ phát triển (Local Dev)
1. **Dựng MySQL 8.0:** `docker compose up -d mysql`
2. **Chạy Backend (Spring Boot):** mở `backend/` bằng IDE hoặc chạy `mvn spring-boot:run`.
3. **Chạy Frontend (ReactJS):**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

## Lộ trình cài đặt theo Đèn giao thông (Bảng 3.23)

- **Giai đoạn 1 (9 UC Xanh — Lõi):** `U1–U6`, `U9`, `U11–U12` (Đăng nhập, tra cứu, đăng ký mượn, duyệt, giao/nhận QR cơ bản)
- **Giai đoạn 2 (9 UC Vàng — Nâng cao):** `U7–U8`, `U10`, `U13–U18` (Gia hạn, lịch sử, phạt, tem QR, kiểm kê, bảo trì, danh mục, cấu hình)
- **Giai đoạn 3 (2 UC Đỏ — Mở rộng):** `U19–U20` (Import Excel tài khoản, Dashboard KPI & xuất Excel/PDF)
