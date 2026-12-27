# GEMINI.md — Luật chung & Ngữ cảnh Dự án

**Dự án:** Hệ thống Quản lý Mượn / Trả Thiết bị — PTIT (`E23CQCE01-N`)  
**Thành viên:** Lưu Văn Gia Bảo (`N23DCAT007`) · Trần Linh Khôi (`N23DCCN100`) · Đào Hữu Sơn (`N23DCDT048`)  
**GVHD:** Cô Nguyễn Thị Bích Nguyên

> Tệp này là nguồn quy ước chung duy nhất cho mọi phiên chat và subagent/orchestra làm việc trong `D:\ql-muon-tra-thiet-bi`.

---

## 1. Bản đồ kiến trúc 3 tầng & ánh xạ BCE

| Tầng | Đường dẫn | Vai trò |
| :--- | :--- | :--- |
| **Database** | `database/` | `01_schema_18_bang.sql` (nguồn sự thật duy nhất), `02_seed_data.sql` |
| **Backend (`Control` + `Entity`)** | `backend/` | Spring Boot 3.4.5 REST API, package gốc `vn.ptit.qlthietbi` |
| **Frontend (`Boundary`)** | `frontend/` | ReactJS 19 + Vite 6 + TailwindCSS 4 SPA |
| **Hợp đồng API & Tiến độ** | `docs/` | `README_API_ENDPOINTS.md` (contract FE↔BE), `TASKS.md` (checklist) |
| **Báo cáo Word (Chương I–VI)** | `docs/bao-cao/` | `Bao_Cao_Do_An_PTTKHTTT.docx` (bản làm việc đồng bộ code) & `screenshots/` |

- Ánh xạ BCE từ Chương III:
  - `:W_*` (Boundary) → `frontend/src/pages/` (`auth`, `borrower`, `staff`, `admin`)
  - `*_Ctrl` (Control) → `backend/src/main/java/vn/ptit/qlthietbi/service/` & `controller/`
  - `Entity` → `backend/src/main/java/vn/ptit/qlthietbi/entity/` (18 lớp ánh xạ 1:1 với 18 bảng)

## 2. Quy ước kỹ thuật bắt buộc

### Database (MySQL 8.0)
- `database/01_schema_18_bang.sql` là **nguồn sự thật duy nhất** (18 bảng 3NF, 12 ENUM, `vw_thong_ke_kiem_ke`, 2 Generated Unique Index, Composite FK, 7 Trigger).
- Không tự ý đổi tên cột, kiểu dữ liệu hay giá trị ENUM nếu chưa cập nhật đồng bộ cả SQL, Entity/Enum Java và `frontend/src/utils/constants.js`.
- Giá trị xóa mềm kỹ thuật (`da_xoa`, `ngay_xoa`) tách biệt với `trang_thai = 'DaThanhLy'` và `trang_thai = 'DaMat'`.

### Backend (Java Spring Boot)
- **Bytecode Java 21** (chạy tương thích trên JDK 25), **KHÔNG dùng Lombok** (tránh lỗi annotation processor trên JDK 25). Viết tay constructor, getter/setter hoặc Java `record` cho DTO.
- Giữ `spring.jpa.hibernate.ddl-auto: validate` — không để Hibernate tự sinh/sửa schema (`update`/`create`).
- Mọi endpoint REST trả về bọc trong `ApiResponse<T>` (`common/dto/ApiResponse.java`).
- Lỗi nghiệp vụ ném `BusinessException` hoặc `ResourceNotFoundException` để `GlobalExceptionHandler` xử lý tập trung.
- Bảo mật: mật khẩu băm `BCryptPasswordEncoder(10)`, xác thực phi trạng thái bằng JWT Bearer, phân quyền RBAC khớp `docs/README_API_ENDPOINTS.md` (`Bảng 3.54`).
- Các cột sinh tự động (`thiet_bi_dang_giu_key`, `phong_dang_kiem_ke_key`, `tong_tien_phat`) và timestamp do DB quản lý phải giữ `insertable = false, updatable = false`.

### Frontend (ReactJS + Vite + TailwindCSS)
- Toàn bộ request API đi qua `src/api/axiosClient.js` (tự gắn `Authorization: Bearer <token>` và bóc `response.data`).
- Dùng nhãn và màu trạng thái tập trung từ `src/utils/constants.js` (`STATUS_LABELS`, `STATUS_STYLES`, `ROLES`).
- Bảo vệ route bằng `ProtectedRoute` theo 3 vai trò (`NguoiMuon`, `NhanVienQL`, `QuanTriVien`).
- Bám sát bố cục 4 nhóm wireframe Chương III (`Hình 3.19`–`3.22`: `65%/35%` ở trang tra cứu mượn, `Notebook Tabs` 6 trạng thái ở trang duyệt & giao/nhận QR, 4 KPI Cards ở trang kho/dashboard).

## 3. Ba thuật toán nghiệp vụ lõi (không được làm sai)

1. **`Xử lý 1` — Overbooking Check (`U5`, `QlMuonTraService`):** Chặn người mượn có phiếu quá hạn hoặc `PHIEU_VI_PHAM.da_thanh_toan = FALSE`; đọc hạn mức từ `CHINH_SACH_MUON`; đếm cá thể khả dụng của `MAU_THIET_BI` trừ các dòng đang giữ giao thoa khung giờ `[T_batDau, T_ketThuc]`. Khi tạo phiếu chỉ đặt theo `mau_tb_id` (`thiet_bi_id = NULL`).
2. **`Xử lý 2` — ACID Transaction xuất kho (`U11`, `QlMuonTraService`):** Thực hiện trong `@Transactional`, khóa bản ghi bằng `SELECT ... FOR UPDATE` trên `PHIEU_MUON` và từng cá thể `THIET_BI`; kiểm tra đúng `mau_tb_id`, `da_xoa = FALSE`, `trang_thai = 'SanSang'`; gán `thiet_bi_id` qua mã QR/Serial và đồng bộ sang `DangMuon` (lỗi ở bất kỳ thiết bị nào phải rollback toàn bộ).
3. **`Xử lý 3` — Nhận trả & Tính phạt Snapshot (`U12–U13`, `QlMuonTraService`):** Cập nhật `tinh_trang_khi_tra` → đồng bộ `THIET_BI.trang_thai` (`SanSang` / `HongChoBaoTri` / `DaMat`); nếu quá hạn thì tính `tien_phat_tre` lưu Snapshot từ `CHINH_SACH_MUON` tại thời điểm trả (không hồi tố biên bản cũ); chỉ đóng phiếu sang `DaHoanThanh` khi thu hồi đủ máy và không còn vi phạm `da_thanh_toan = FALSE`.

## 4. Quy tắc đồng bộ Báo cáo Word (Chương IV – V)

- **Tệp làm việc duy nhất:** `docs/bao-cao/Bao_Cao_Do_An_PTTKHTTT.docx` (giữ nguyên bản gốc `v17.docx` trên ổ C làm backup an toàn; trước mỗi đợt ghi đè lớn phải tạo bản `.bak` tạm hoặc backup riêng).
- **Ảnh chụp màn hình chạy thật:** lưu vào `docs/bao-cao/screenshots/` theo tên rõ nghĩa (vd `ch4_01_dang_nhap.png`, `ch4_02_tra_cuu_muon.png`...) rồi chèn vào đúng vị trí trong Chương IV.
- **Các vị trí cần điền khi code xong từng task:**
  - **Chương IV (4 mục màn hình):** (1) Tra cứu & Đăng ký mượn thiết bị (Người mượn); (2) Xét duyệt yêu cầu & Xuất kho bàn giao (Nhân viên QL TB); (3) Nhận trả thiết bị & Lập biên bản vi phạm (Nhân viên QL TB); (4) Quản lý danh mục thiết bị, Kiểm kê & Thống kê báo cáo (Quản trị viên).
  - **Chương V (Triển khai):** (1) Danh sách tình trạng cài đặt các chức năng đồng bộ từ `docs/TASKS.md`; (2) Thông tin 3 tài khoản test mẫu (`admin`, `staff01`, `sv001`).
- **Ràng buộc định dạng khi sửa bằng `python-docx`:** 100% font **Times New Roman**, không tô nền ô tối (`shaded=0`), không chữ trắng (`white_text=0`), không thêm các chú thích ngoặc máy móc (`(Trắng đen)`, `(Chuẩn 3NF)`, `tr. ...`).

## 5. Quy trình làm việc cho Orchestra / Subagent

1. **Trước khi code:** Đọc `docs/TASKS.md` (chọn task cần làm) và `docs/README_API_ENDPOINTS.md` (giữ đúng URL, method, quyền RBAC).
2. **Khi code:** Chỉ sửa tệp liên quan đến task hiện tại; không tự ý refactor chéo module khác hoặc sửa `01_schema_18_bang.sql`.
3. **Sau khi code:** Kiểm tra biên dịch/build tương ứng (`mvn test`/`mvn compile` khi có Maven, `npm run build` trong `frontend/`), đối chiếu tiêu chí hoàn thành của task.
4. **Cập nhật tiến độ & báo cáo:** Tick trạng thái trong `docs/TASKS.md` (`[ ]` Chưa làm · `[/]` Đang làm · `[x]` Hoàn thành) và cập nhật tương ứng ảnh chụp / mô tả / tình trạng cài đặt vào `docs/bao-cao/Bao_Cao_Do_An_PTTKHTTT.docx` theo Mục 4. Không đưa `.env` hay secret thật vào git.
