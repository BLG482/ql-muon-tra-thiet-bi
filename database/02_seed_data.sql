-- ============================================================================
-- DỮ LIỆU KHỞI TẠO MẪU (SEED DATA) — HỆ THỐNG QUẢN LÝ MƯỢN / TRẢ THIẾT BỊ
-- Khớp ràng buộc FK, CHECK, ENUM, Trigger của 01_schema_18_bang.sql
-- ============================================================================
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;
USE ql_muon_tra_thiet_bi;

-- 1. Vai trò (3 vai trò chuẩn RBAC)
INSERT INTO VAI_TRO (id, ten_vai_tro, mo_ta) VALUES
  (1, 'QuanTriVien', 'Quản trị hệ thống, cấu hình chính sách, tài khoản & KPI'),
  (2, 'NhanVienQL',  'Nhân viên quản lý thiết bị: duyệt, giao/nhận QR, bảo trì, kiểm kê'),
  (3, 'NguoiMuon',   'Người mượn thiết bị (Sinh viên, Giảng viên, Cán bộ)');

-- 2. Người dùng mẫu (id=1 là Admin để hợp lệ Trigger trg_validate_staff_role)
INSERT INTO NGUOI_DUNG (id, ma_nguoi_dung, ho_ten, email, so_dien_thoai, don_vi_khoa, loai_nguoi_muon, da_xoa, ngay_xoa) VALUES
  (1, 'AD001',   'Quản trị viên Hệ thống', 'admin@ptit.edu.vn',   '0901000001', 'Trung tâm CNTT',         NULL,        FALSE, NULL),
  (2, 'NV001',   'Trần Linh Khôi',         'staff01@ptit.edu.vn', '0901000002', 'Phòng Quản trị Thiết bị', NULL,       FALSE, NULL),
  (3, 'SV001',   'Lưu Văn Gia Bảo',        'sv001@ptit.edu.vn',   '0901000003', 'Khoa CNTT',              'SinhVien',  FALSE, NULL);

-- 3. Tài khoản mẫu phục vụ thử nghiệm Chương V
-- Mật khẩu mẫu cho cả 3 tài khoản là Password@123 (đã nạp sẵn chuỗi BCrypt cost=10).
INSERT INTO TAI_KHOAN (nguoi_dung_id, vai_tro_id, ten_dang_nhap, mat_khau, trang_thai, so_lan_sai_mat_khau, bat_buoc_doi_mat_khau) VALUES
  (1, 1, 'admin',   '$2a$10$qGalpumVXLtuNcI8wpu0v.FFJL6EowLw8i3fZFA5tZPbWogsombvW', TRUE, 0, FALSE),
  (2, 2, 'staff01', '$2a$10$Wza8WI8NZSG0YiYMHbxdIO4n6uRoi9X6UYbI2U2Fyq823t4Yz4jhu', TRUE, 0, FALSE),
  (3, 3, 'sv001',   '$2a$10$aGOA0cJwf04nGMskU/vfOu7FJFLgAx3qQuJVR4cOaqfdpsHgkVxQa', TRUE, 0, FALSE);

-- 4. Chính sách mượn theo 3 đối tượng (CHINH_SACH_MUON - Single Source of Truth)
INSERT INTO CHINH_SACH_MUON (loai_nguoi_muon, so_tb_toi_da, so_ngay_muon_toi_da, so_lan_gia_han_toi_da, so_ngay_gia_han_toi_da, don_gia_phat_tre, gio_tu_dong_huy, nv_cap_nhat_id) VALUES
  ('SinhVien',  3,  7, 1, 3, 20000.00, 24, 1),
  ('GiangVien', 10, 14, 2, 7, 10000.00, 48, 1),
  ('CanBo',     5,  10, 1, 5, 15000.00, 24, 1);

-- 5. Tham số vận hành chung (CAU_HINH_HE_THONG)
INSERT INTO CAU_HINH_HE_THONG (ma_tham_so, ten_tham_so, gia_tri, don_vi_tinh, mo_ta, nv_cap_nhat_id) VALUES
  ('GIO_MO_CUA_KHO',           'Giờ mở cửa kho thiết bị',       '07:30-17:00', 'Giờ',  'Khung giờ hành chính hỗ trợ bàn giao và thu hồi', 1),
  ('MAX_SAI_MAT_KHAU',         'Số lần sai mật khẩu tối đa',    '5',           'Lần',  'Khóa tạm tài khoản khi nhập sai liên tiếp', 1),
  ('PHUT_KHOA_TAM',            'Thời gian khóa tạm tài khoản',  '15',          'Phút', 'Thời gian tự mở khóa sau khi sai mật khẩu quá số lần', 1),
  ('GIO_NHAC_HAN_TRUOC',       'Nhắc hạn trả trước',            '24',          'Giờ',  'Gửi thông báo nhắc hạn tự động trước han_tra', 1),
  ('GIO_GIAN_CACH_DON_DOC',    'Giãn cách đôn đốc quá hạn',     '12',          'Giờ',  'Khoảng cách tối thiểu giữa 2 lần gửi đôn đốc', 1),
  ('TY_LE_DEN_BU_HONG_NANG',   'Tỷ lệ đền bù hư hỏng nặng',     '50',          '%',    'Tỷ lệ phần trăm tính trên nguyên giá mẫu thiết bị', 1);

-- 6. Danh mục thiết bị mẫu
INSERT INTO DANH_MUC_THIET_BI (id, ma_danh_muc, ten_danh_muc, mo_ta) VALUES
  (1, 'DM_MC',  'Máy chiếu',           'Máy chiếu dùng cho giảng đường và hội thảo'),
  (2, 'DM_LT',  'Laptop thực hành',    'Laptop cấu hình lập trình và mô phỏng'),
  (3, 'DM_KIT', 'Bộ kit IoT / Vi điều khiển', 'Arduino, ESP32, cảm biến phục vụ thực hành');

-- 7. Mẫu thiết bị (MAU_THIET_BI)
INSERT INTO MAU_THIET_BI (id, ma_mau_tb, danh_muc_id, ten_mau_tb, hang_san_xuat, model, thong_so_ky_thuat, phu_kien_kem_theo, nguyen_gia_mac_dinh, hinh_anh_url) VALUES
  (1, 'MTB_EPSON_X51',  1, 'Máy chiếu Epson EB-X51',          'Epson',    'EB-X51',     '3800 ANSI Lumens, XGA, HDMI/VGA',        'Dây nguồn, Cáp HDMI, Remote, Túi đựng', 12500000.00, '/images/epson-eb-x51.png'),
  (2, 'MTB_DELL_5540',  2, 'Laptop Dell Latitude 5540',       'Dell',     'Lat-5540',   'Core i7 Gen 13, 16GB RAM, 512GB SSD',    'Sạc 65W, Chuột không dây, Balo',        24000000.00, '/images/dell-latitude-5540.png'),
  (3, 'MTB_ESP32_KIT',  3, 'Bộ kit IoT ESP32 DevKitC',        'Espressif','ESP32-WROOM','Wi-Fi/BLE, kèm 15 cảm biến cơ bản',      'Cáp micro-USB, Breadboard, Dây jumper', 1200000.00,  '/images/esp32-devkit-kit.png');

-- 8. Phòng kho lưu trữ
INSERT INTO PHONG_KHO (id, ma_phong, ten_phong, vi_tri, nv_phu_trach_id, mo_ta) VALUES
  (1, 'KHO_A1', 'Kho Thiết bị Trung tâm A1', 'Tầng 1 - Tòa A', 2, 'Kho lưu trữ máy chiếu và laptop'),
  (2, 'LAB_B2', 'Phòng Lab Thực hành IoT B2', 'Tầng 2 - Tòa B', 2, 'Kho bộ kit IoT và linh kiện thực hành');

-- 9. Cá thể thiết bị vật lý (da_xoa = FALSE, ngay_xoa = NULL)
INSERT INTO THIET_BI (ma_thiet_bi, mau_tb_id, phong_kho_id, so_serial, ma_qr, ngay_nhap, gia_tri, trang_thai, ghi_chu, da_xoa, ngay_xoa) VALUES
  ('TB_MC_001',  1, 1, 'SN-EPS-2026-0001', 'QR-TB-MC-001',  '2026-01-10', 12500000.00, 'SanSang', 'Mới nhập kho', FALSE, NULL),
  ('TB_MC_002',  1, 1, 'SN-EPS-2026-0002', 'QR-TB-MC-002',  '2026-01-10', 12500000.00, 'SanSang', 'Sẵn sàng cho mượn', FALSE, NULL),
  ('TB_LT_001',  2, 1, 'SN-DEL-2026-0001', 'QR-TB-LT-001',  '2026-02-05', 24000000.00, 'SanSang', 'Đã cài JDK & VS Code', FALSE, NULL),
  ('TB_LT_002',  2, 1, 'SN-DEL-2026-0002', 'QR-TB-LT-002',  '2026-02-05', 24000000.00, 'SanSang', 'Sẵn sàng cho mượn', FALSE, NULL),
  ('TB_KIT_001', 3, 2, 'SN-ESP-2026-0001', 'QR-TB-KIT-001', '2026-03-01', 1200000.00,  'SanSang', 'Đủ phụ kiện', FALSE, NULL),
  ('TB_KIT_002', 3, 2, 'SN-ESP-2026-0002', 'QR-TB-KIT-002', '2026-03-01', 1200000.00,  'SanSang', 'Đủ phụ kiện', FALSE, NULL);
