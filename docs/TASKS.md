# Bảng Theo dõi Tiến độ Cài đặt (`docs/TASKS.md`)

Phân kỳ theo **kỹ thuật Đèn giao thông (Bảng 3.23)** trong báo cáo đồ án Chương III.  
Tệp này dùng song song để điều phối các task code và cập nhật thẳng vào mục *Tình trạng cài đặt* ở **Chương V**.

**Quy ước trạng thái:** `[ ]` Chưa làm · `[/]` Đang làm · `[x]` Hoàn thành

---

## Giai đoạn 0 — Hạ tầng & Khởi động (Setup)

| Mã | Hạng mục | Backend | Frontend | Cập nhật Báo cáo Word (`Bao_Cao_Do_An_PTTKHTTT.docx`) | Trạng thái | Tiêu chí hoàn thành |
| :--- | :--- | :--- | :--- | :--- | :---: | :--- |
| `T00` | Dựng môi trường 3 tầng | MySQL 8.0 Docker (`01_schema_18_bang.sql` + `02_seed_data.sql` với BCrypt hash thật cho `Password@123`); kiểm tra `GET /api/health` | `npm install && npm run dev` vào được `/login` và gọi thông proxy `/api/health` | Điền 3 tài khoản test mẫu (`admin`, `staff01`, `sv001`) vào **Chương V · Thử nghiệm** | `[x]` | 18 bảng + 7 Trigger + 1 View nạp sạch; `admin`/`staff01`/`sv001` sẵn sàng; FE gọi BE không lỗi CORS |

---

## Giai đoạn 1 — 9 Use Case Xanh (Lõi bắt buộc)

| Mã | Use Case | Phần Backend | Phần Frontend | Cập nhật Báo cáo Word (`Bao_Cao_Do_An_PTTKHTTT.docx`) | Trạng thái | Tiêu chí hoàn thành |
| :--- | :--- | :--- | :--- | :--- | :---: | :--- |
| `T01` | `U1`, `U2`, `U3` (Xác thực & Hồ sơ) | `AuthService`, `AuthController`: đăng nhập JWT + kiểm tra khóa tạm `MAX_SAI_MAT_KHAU`, đăng xuất, `GET/PUT /api/auth/me`, đổi mật khẩu BCrypt | `LoginPage.jsx` (`Hình 3.19`), `ProfilePage.jsx` (2 Tab), nối `authApi.js` & `AuthContext.jsx` | Chụp `ch4_01_dang_nhap_ho_so.png`, ghi nhận `U1–U3` hoàn thành ở **Chương V · Cài đặt** | `[x]` | Đăng nhập đúng 3 vai trò chuyển trang đúng; sai MK bị khóa tạm; sửa email/SĐT & đổi MK thành công |
| `T02` | `U4`, `U5`, `U6` (Tra cứu & Đặt mượn) | `ThietBiService`/`Controller` (`GET /api/thiet-bi/available`, detail); `QlMuonTraService` (**`Xử lý 1` Overbooking Check**), `POST /api/phieu-muon`, `POST /{id}/huy` | `CatalogBorrowPage.jsx` (`Hình 3.20` — `65%` thẻ TB / `35%` giỏ phiếu), nút hủy phiếu trong `BorrowHistoryPage.jsx` | Chụp `ch4_02_tra_cuu_muon.png` điền **Chương IV · Mục 1** (Tra cứu & Đăng ký mượn) + cập nhật **Chương V** | `[x]` | Tính đúng SL khả dụng theo khung giờ; chặn nợ phạt/vượt hạn mức/trùng lịch; hủy phiếu giải phóng giữ chỗ |
| `T03` | `U9`, `U11`, `U12` (Duyệt, Giao & Nhận trả QR) | `QlMuonTraService` (duyệt/từ chối lý do bắt buộc, **`Xử lý 2` ACID `SELECT ... FOR UPDATE`** xuất kho QR, **`Xử lý 3`** nhận trả đồng bộ trạng thái TB) | `LoanManagementPage.jsx` (`Hình 3.21` — `Notebook Tabs` 6 trạng thái, ô quét QR/Serial, dropdown tình trạng trả) | Chụp `ch4_03_duyet_xuat_kho_qr.png` & `ch4_04_nhan_tra.png` điền **Chương IV · Mục 2 & 3** + cập nhật **Chương V** | `[x]` | 2 nhân viên quét cùng 1 máy không bị giao trùng; `LICH_SU_TRANG_THAI_PHIEU` tự ghi qua Trigger; trả `Tot` về `SanSang` |

---

## Giai đoạn 2 — 9 Use Case Vàng (Nghiệp vụ nâng cao)

| Mã | Use Case | Phần Backend | Phần Frontend | Cập nhật Báo cáo Word (`Bao_Cao_Do_An_PTTKHTTT.docx`) | Trạng thái | Tiêu chí hoàn thành |
| :--- | :--- | :--- | :--- | :--- | :---: | :--- |
| `T04` | `U7`, `U8`, `U10` (Gia hạn & Lịch sử) | API gửi yêu cầu gia hạn (`POST /{id}/gia-han`), duyệt/từ chối gia hạn (`POST /gia-han/{ycId}/duyet`), `GET /api/phieu-muon/me` kèm công nợ & `THONG_BAO` | Hoàn thiện `BorrowHistoryPage.jsx` (lịch sử, badge cảnh báo 24h, form xin gia hạn); tab `Chờ duyệt gia hạn` trong `LoanManagementPage.jsx` | Bổ sung ảnh lịch sử/gia hạn vào **Chương IV · Mục 1** + cập nhật `U7`, `U8`, `U10` ở **Chương V** | `[x]` | Chặn gia hạn quá `so_lan_gia_han_toi_da` hoặc trùng lịch đặt trước; hiển thị cảnh báo quá hạn & thông báo |
| `T05` | `U13` (Vi phạm, Thu phạt & Đôn đốc) | `ViPhamController` (`POST /api/vi-pham` Snapshot + Composite FK, `POST /{id}/thanh-toan`, `POST /don-doc/{phieuId}` giãn cách `GIO_GIAN_CACH_DON_DOC`) | Modal lập biên bản vi phạm, xác nhận thu phạt & nút đôn đốc quá hạn trong `LoanManagementPage.jsx` | Chụp `ch4_05_vi_pham_thu_phat.png` bổ sung **Chương IV · Mục 3** + cập nhật `U13` ở **Chương V** | `[x]` | `tong_tien_phat` tự sinh từ MySQL; không ghi nhầm thiết bị ngoài phiếu; đóng phạt xong mới cho chốt `DaHoanThanh` |
| `T06` | `U14`, `U15`, `U16` (QR, Kiểm kê & Bảo trì) | CRUD cá thể `THIET_BI` + sinh mã QR (`ThietBiController`); `QlKhoService`/`KhoController` (mở/quét/chốt `DaChot` READ-ONLY kiểm kê, lập & nghiệm thu bảo trì) | `MaintenanceInventoryPage.jsx`: quản lý cá thể/in tem QR, giao diện phiên kiểm kê (`vw_thong_ke_kiem_ke`) & phiếu bảo trì | Chụp `ch4_06_kiem_ke_bao_tri.png` bổ sung **Chương IV · Mục 4** + cập nhật `U14–U16` ở **Chương V** | `[x]` | Chặn trùng Serial/QR; chặn sửa kiểm kê sau khi `DaChot`; phân biệt đúng `DaThanhLy`, `DaMat`, `da_xoa` |
| `T07` | `U17`, `U18` (Danh mục, Kho & Cấu hình) | `QuanTriService`/`Controller`: CRUD `DANH_MUC_THIET_BI`, `MAU_THIET_BI`, `PHONG_KHO` (kiểm tra ràng buộc xóa); `GET/PUT` `CHINH_SACH_MUON` & `CAU_HINH_HE_THONG` | Tab Danh mục/Mẫu/Phòng kho và tab Chính sách/Tham số hệ thống trong `SystemAdminPage.jsx` | Chụp ảnh cấu hình/danh mục bổ sung **Chương IV · Mục 4** + cập nhật `U17–U18` ở **Chương V** | `[x]` | Trigger `trg_validate_staff_role` chặn non-Admin sửa chính sách; sửa đơn giá phạt mới không hồi tố biên bản cũ |

---

## Giai đoạn 3 — 2 Use Case Đỏ (Mở rộng & Hoàn thiện báo cáo)

| Mã | Use Case | Phần Backend | Phần Frontend | Cập nhật Báo cáo Word (`Bao_Cao_Do_An_PTTKHTTT.docx`) | Trạng thái | Tiêu chí hoàn thành |
| :--- | :--- | :--- | :--- | :--- | :---: | :--- |
| `T08` | `U19` (Tài khoản, RBAC & Import Excel) | CRUD `TAI_KHOAN`/`NGUOI_DUNG`, khóa/mở khóa, reset MK, chống tự khóa Admin cuối cùng, `POST /api/admin/tai-khoan/import` (Excel) | Tab Quản lý tài khoản & modal Import Excel trong `SystemAdminPage.jsx` | Bổ sung mô tả phân quyền/import vào **Chương IV · Mục 4** + cập nhật `U19` ở **Chương V** | `[x]` | Import hàng loạt đúng kiểm tra trùng email/mã; không thể xóa/khóa Admin cuối cùng |
| `T09` | `U20` (Dashboard KPI & Xuất báo cáo) | `GET /api/admin/dashboard/kpi` (KPI thẻ + biểu đồ lượt mượn/tình trạng) và `GET /api/admin/bao-cao/export` (Excel/PDF) | `InventoryDashboardPage.jsx` (`Hình 3.22` — 4 KPI Cards, biểu đồ cột/tròn, nút xuất Excel/PDF) | Chụp `ch4_07_dashboard_kpi.png` hoàn thiện **Chương IV · Mục 4** + chốt bảng tổng kết **Chương V** & **Chương VI** | `[x]` | Số liệu KPI khớp CSDL; xuất mở tốt file Excel/PDF; báo cáo Word chuẩn Times New Roman, không nền tối/chữ trắng |
