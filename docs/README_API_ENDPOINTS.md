# Quy hoạch REST API Endpoints (`U1–U20`) — Khớp Ma trận RBAC (Bảng 3.54)

Tiền tố chung: `/api` · Xác thực: `Authorization: Bearer <JWT>`

> **Phân cấp RBAC:** `ADMIN` (`QuanTriVien`) kế thừa toàn quyền vận hành của `STAFF` (`NhanVienQL`) — có thể duyệt, từ chối, xuất kho QR, nhận trả, xử lý gia hạn, vi phạm, kiểm kê & bảo trì; mọi thao tác đều ghi vết người thực hiện. `STAFF` không có quyền truy cập `/api/admin/**`, và chức năng tạo/hủy/xin gia hạn phiếu mượn giữ riêng cho `BORROWER` (`NguoiMuon`).

## 1. Xác thực & Hồ sơ (`/api/auth` — `AuthController`)
| UC | Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| U1 | POST | `/api/auth/login` | Public | Đăng nhập, kiểm tra khóa tạm & cấp JWT |
| U2 | POST | `/api/auth/logout` | Authenticated | Đăng xuất |
| U3 | GET | `/api/auth/me` | Authenticated | Xem hồ sơ cá nhân |
| U3 | PUT | `/api/auth/me` | Authenticated | Cập nhật email, số điện thoại |
| U3 | PUT | `/api/auth/password` | Authenticated | Đổi mật khẩu (BCrypt) |

## 2. Thiết bị & Tra cứu (`/api/thiet-bi` — `ThietBiController`)
| UC | Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| U4 | GET | `/api/thiet-bi/available` | Authenticated | Tra cứu & tính SL khả dụng theo `[tuNgay, denNgay]` |
| U4 | GET | `/api/thiet-bi/{id}` | Authenticated | Xem chi tiết mẫu / cá thể |
| U14 | POST | `/api/thiet-bi` | STAFF, ADMIN | Thêm cá thể mới (check trùng Serial/QR) |
| U14 | PUT | `/api/thiet-bi/{id}` | STAFF, ADMIN | Cập nhật hồ sơ cá thể |
| U14 | GET | `/api/thiet-bi/{id}/qr` | STAFF, ADMIN | Tạo / xuất tem QR |

## 3. Mượn / Trả & Gia hạn (`/api/phieu-muon` — `PhieuMuonController`)
| UC | Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| U5 | POST | `/api/phieu-muon` | BORROWER | Tạo phiếu mượn (`Xử lý 1`: Overbooking Check) |
| U6 | POST | `/api/phieu-muon/{id}/huy` | BORROWER | Hủy phiếu `ChoDuyet` / `DaDuyet` |
| U7 | POST | `/api/phieu-muon/{id}/gia-han` | BORROWER | Gửi yêu cầu gia hạn |
| U8 | GET | `/api/phieu-muon/me` | BORROWER | Lịch sử mượn/trả, vi phạm & thông báo |
| U9 | POST | `/api/phieu-muon/{id}/duyet` | STAFF, ADMIN | Phê duyệt giữ chỗ |
| U9 | POST | `/api/phieu-muon/{id}/tu-choi` | STAFF, ADMIN | Từ chối kèm lý do bắt buộc |
| U10 | POST | `/api/phieu-muon/gia-han/{ycId}/duyet` | STAFF, ADMIN | Duyệt / từ chối gia hạn |
| U11 | POST | `/api/phieu-muon/{id}/ban-giao` | STAFF, ADMIN | Bàn giao xuất kho QR (`Xử lý 2`: ACID `FOR UPDATE`) |
| U12 | POST | `/api/phieu-muon/{id}/nhan-tra` | STAFF, ADMIN | Nhận trả & cập nhật kho (`Xử lý 3`) |

## 4. Vi phạm & Đôn đốc (`/api/vi-pham` — `ViPhamController`)
| UC | Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| U13 | POST | `/api/vi-pham` | STAFF, ADMIN | Lập biên bản vi phạm (Snapshot phạt + Composite FK) |
| U13 | POST | `/api/vi-pham/{id}/thanh-toan` | STAFF, ADMIN | Xác nhận đóng phạt |
| U13 | POST | `/api/vi-pham/don-doc/{phieuId}` | STAFF, ADMIN | Gửi thông báo / Email đôn đốc quá hạn |

## 5. Kho, Kiểm kê & Bảo trì (`/api/kho` — `KhoController`)
| UC | Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| U15 | POST | `/api/kho/kiem-ke` | STAFF, ADMIN | Mở phiên kiểm kê theo phòng kho |
| U15 | POST | `/api/kho/kiem-ke/{id}/quet` | STAFF, ADMIN | Quét QR đối chiếu thực tế |
| U15 | POST | `/api/kho/kiem-ke/{id}/chot` | STAFF, ADMIN | Chốt sổ `DaChot` (khóa bất biến) |
| U16 | POST | `/api/kho/bao-tri` | STAFF, ADMIN | Lập phiếu bảo trì (khóa `DangBaoTri`) |
| U16 | PUT | `/api/kho/bao-tri/{id}/nghiem-thu` | STAFF, ADMIN | Nghiệm thu `SanSang` hoặc thanh lý `DaThanhLy` |

## 6. Quản trị hệ thống (`/api/admin` — `QuanTriController`)
| UC | Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| U17 | CRUD | `/api/admin/danh-muc` | ADMIN | Quản lý danh mục thiết bị |
| U17 | CRUD | `/api/admin/mau-thiet-bi` | ADMIN | Quản lý mẫu thiết bị |
| U17 | CRUD | `/api/admin/phong-kho` | ADMIN | Quản lý phòng kho lưu trữ |
| U18 | GET/PUT | `/api/admin/chinh-sach` | ADMIN | Cập nhật `CHINH_SACH_MUON` |
| U18 | GET/PUT | `/api/admin/cau-hinh` | ADMIN | Cập nhật `CAU_HINH_HE_THONG` |
| U19 | CRUD | `/api/admin/tai-khoan` | ADMIN | Quản lý tài khoản, khóa/mở khóa, reset MK |
| U19 | POST | `/api/admin/tai-khoan/import` | ADMIN | Import người mượn từ Excel |
| U20 | GET | `/api/admin/dashboard/kpi` | ADMIN | Số liệu tổng hợp Dashboard KPI |
| U20 | GET | `/api/admin/bao-cao/export` | ADMIN | Xuất báo cáo Excel / PDF |
