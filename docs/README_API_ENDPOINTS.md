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
| U4 | GET | `/api/thiet-bi/available` | Authenticated | Tra cứu số máy còn trống suốt khoảng `[tuNgay, denNgay)` |
| U4 | GET | `/api/thiet-bi/{id}` | Authenticated | Xem chi tiết mẫu / cá thể |
| U14 | POST | `/api/thiet-bi` | STAFF, ADMIN | Thêm cá thể mới (check trùng Serial/QR) |
| U14 | PUT | `/api/thiet-bi/{id}` | STAFF, ADMIN | Cập nhật hồ sơ cá thể |
| U14 | GET | `/api/thiet-bi/{id}/qr` | STAFF, ADMIN | Tạo / xuất tem QR |

## 3. Mượn / Trả & Gia hạn (`/api/phieu-muon` — `PhieuMuonController`)
| UC | Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| U5 | POST | `/api/phieu-muon` | BORROWER | Tạo phiếu mượn (`Xử lý 1`: Overbooking Check) |
| U9 | GET | `/api/phieu-muon` | STAFF, ADMIN | Lọc theo `tab` và `keyword`. Dùng `tab=CHO_THANH_TOAN` để xem phiếu đã trả đủ máy nhưng còn nợ phạt. |
| U6 | POST | `/api/phieu-muon/{id}/huy` | BORROWER | Hủy phiếu `ChoDuyet` / `DaDuyet` |
| U7 | POST | `/api/phieu-muon/{id}/gia-han` | BORROWER | Gửi yêu cầu gia hạn |
| U8 | GET | `/api/phieu-muon/me` | BORROWER | Lịch sử mượn/trả, vi phạm & thông báo |
| U9 | POST | `/api/phieu-muon/{id}/duyet` | STAFF, ADMIN | Phê duyệt giữ chỗ |
| U9 | POST | `/api/phieu-muon/{id}/tu-choi` | STAFF, ADMIN | Từ chối kèm lý do bắt buộc |
| U10 | POST | `/api/phieu-muon/gia-han/{ycId}/duyet` | STAFF, ADMIN | Duyệt / từ chối gia hạn |
| U11 | POST | `/api/phieu-muon/{id}/ban-giao` | STAFF, ADMIN | Bàn giao xuất kho QR (`Xử lý 2`: ACID `FOR UPDATE`) |
| U12 | POST | `/api/phieu-muon/{id}/nhan-tra` | STAFF, ADMIN | Nhận trả & cập nhật kho (`Xử lý 3`) |

Tra cứu, đăng ký và gia hạn đều lấy tổng số máy có thể cho mượn của từng mẫu trừ đi số máy bị giữ đồng thời nhiều nhất. Hai lượt 9–10h và 10–11h có thể dùng chung một máy. Khi gia hạn, hệ thống loại phiếu đang xét khỏi các lịch giữ chỗ khác.

Khi đã trả đủ máy nhưng còn nợ phạt, API giữ `trangThaiPhieu = DangMuon` và trả về `choThanhToan = true`, `quaHan = false`, `sapDenHan24h = false`. Sau khi thu đủ tiền, phiếu chuyển sang `DaHoanThanh`.

## 4. Vi phạm & Đôn đốc (`/api/vi-pham` — `ViPhamController`)
| UC | Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- | :--- |
| U13 | POST | `/api/vi-pham` | STAFF, ADMIN | Lập biên bản vi phạm (Snapshot phạt + Composite FK) |
| U13 | POST | `/api/vi-pham/{id}/thanh-toan` | STAFF, ADMIN | Xác nhận đóng phạt |
| U13 | POST | `/api/vi-pham/don-doc/{phieuId}` | STAFF, ADMIN | Chỉ gửi đôn đốc nếu phiếu còn thiết bị quá hạn chưa trả |

Mỗi thiết bị chỉ chịu phạt trễ một lần trên cùng phiếu, kể cả khi đã thanh toán hoặc tiền phạt trễ nằm trong biên bản đền bù. Biên bản có `chiTietPmId = null` áp dụng cho cả phiếu. Khi nhận trả, hệ thống giữ nguyên khoản phạt trễ đã lập và chỉ tự tính cho các máy chưa có khoản phạt này. API trả HTTP 400 nếu nhân viên lập trùng. Để thu riêng tiền đền bù, chọn loại hư hỏng hoặc mất thiết bị và đặt `soNgayTre = 0`.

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

## 7. Hạn nhận máy và thông báo

- Khi tạo phiếu, giờ nhận và trả phải nằm trong `GIO_MO_CUA_KHO`. Quy tắc này cũng áp dụng cho hạn trả mới khi gia hạn. Thời gian được hiểu theo giờ Việt Nam.
- `hanNhanMay` là mốc sớm hơn giữa hạn trả và giờ hẹn nhận cộng số giờ tự hủy theo chính sách. Nhân viên có thể giao từ giờ hẹn đến trước mốc này.
- Backend kiểm tra mỗi phút khi đang chạy. Phiếu chờ duyệt hoặc đã duyệt mà chưa nhận đúng hạn chuyển thành `DaHuy`. Yêu cầu gia hạn còn chờ khi đến hạn trả cũ chuyển thành `TuChoi`. Người mượn nhận thông báo trong hệ thống.
- Hệ thống nhắc hạn cho phiếu còn thiết bị chưa trả theo `GIO_NHAC_HAN_TRUOC`. Đặt `APP_LOANS_SCHEDULER=false` nếu cần tắt quét định kỳ trong môi trường kiểm thử.
- `GET /api/phieu-muon/me/tong-quan` trả thêm `soThietBiDangGiu` (gồm thiết bị đang giữ và đang đặt trước) và `soThietBiConDuocMuon`. Nếu còn nợ phạt hoặc có phiếu quá hạn, người dùng phải xử lý trước khi đăng ký thêm.

## 8. Trợ lý mượn thiết bị

`POST /api/ai/tu-van-muon` nhận câu hỏi và khung giờ trên phiếu. Câu hỏi tiếp nối có thể gửi thêm tối đa 10 mẫu từ gợi ý trước trong `mauTbTruoc`.

```json
{
  "cauHoi": "Đổi sang 13h đến 15h",
  "tuNgay": "2027-04-15T09:00:00",
  "denNgay": "2027-04-15T11:00:00",
  "mauTbTruoc": [{ "mauTbId": 2, "soLuong": 2 }]
}
```

Khung giờ dùng để tra kho được trả về qua `tuNgayDeXuat` và `denNgayDeXuat`. Phản hồi chỉ cung cấp thông tin có thể để trống hai trường này. `dungGemini` và `nguonPhanTich` cho biết nguồn trả lời. Xem trước và áp dụng gợi ý chỉ cập nhật bản nháp. Với mẫu trùng, giao diện giữ số lượng lớn hơn. Chỉ thao tác gửi yêu cầu mới tạo phiếu.

`GET /api/ai/phan-tich-kpi` dành cho quản trị viên. Trước khi gọi Gemini, hệ thống bỏ danh sách cảnh báo chi tiết có tên người mượn, mã phiếu và mô tả vi phạm.
