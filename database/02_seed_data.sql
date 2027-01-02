-- ============================================================================
-- DỮ LIỆU KHỞI TẠO MẪU ĐẦY ĐỦ (SEED DATA) — HỆ THỐNG QUẢN LÝ MƯỢN / TRẢ THIẾT BỊ
-- Khớp ràng buộc FK, CHECK, ENUM, GENERATED STORED, Composite FK & 7 Trigger
-- của database/01_schema_18_bang.sql
--
-- Mật khẩu chung của toàn bộ 9 tài khoản mẫu: Password@123 (BCrypt cost=10)
-- Giữ nguyên ID nền tảng:
--   - VAI_TRO: 1..3
--   - NGUOI_DUNG / TAI_KHOAN: 1 (admin), 2 (staff01), 3 (sv001 — không giữ máy/nợ phạt)
--   - DANH_MUC_THIET_BI: 1..3 (thêm 4..6)
--   - MAU_THIET_BI: 1..3 (thêm 4..12)
--   - PHONG_KHO: 1..2 (thêm 3..4)
--   - THIET_BI: 1..6 luôn ở trạng thái 'SanSang' và chưa bị giữ (thêm 7..30)
-- ============================================================================
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;
USE ql_muon_tra_thiet_bi;

-- 1. Vai trò (3 vai trò chuẩn RBAC)
INSERT INTO VAI_TRO (id, ten_vai_tro, mo_ta) VALUES
  (1, 'QuanTriVien', 'Quản trị hệ thống, cấu hình chính sách, tài khoản & KPI'),
  (2, 'NhanVienQL',  'Nhân viên quản lý thiết bị: duyệt, giao/nhận QR, bảo trì, kiểm kê'),
  (3, 'NguoiMuon',   'Người mượn thiết bị (Sinh viên, Giảng viên, Cán bộ)');

-- 2. Người dùng mẫu (9 người dùng thuộc đủ 3 vai trò và 3 đối tượng mượn)
INSERT INTO NGUOI_DUNG (id, ma_nguoi_dung, ho_ten, email, so_dien_thoai, don_vi_khoa, loai_nguoi_muon, da_xoa, ngay_xoa) VALUES
  (1, 'AD001', 'Quản trị viên Hệ thống',    'admin@ptit.edu.vn',   '0901000001', 'Trung tâm CNTT',            NULL,        FALSE, NULL),
  (2, 'NV001', 'Trần Linh Khôi',            'staff01@ptit.edu.vn', '0901000002', 'Phòng Quản trị Thiết bị',   NULL,        FALSE, NULL),
  (3, 'SV001', 'Lưu Văn Gia Bảo',           'sv001@ptit.edu.vn',   '0901000003', 'Khoa CNTT',                 'SinhVien',  FALSE, NULL),
  (4, 'NV002', 'Đào Hữu Sơn',               'staff02@ptit.edu.vn', '0901000004', 'Phòng Quản trị Thiết bị',   NULL,        FALSE, NULL),
  (5, 'SV002', 'Nguyễn Minh Anh',           'sv002@ptit.edu.vn',   '0901000005', 'Khoa An toàn thông tin',    'SinhVien',  FALSE, NULL),
  (6, 'SV003', 'Phạm Quốc Huy',             'sv003@ptit.edu.vn',   '0901000006', 'Khoa Điện tử - Viễn thông', 'SinhVien',  FALSE, NULL),
  (7, 'GV001', 'TS. Nguyễn Thị Bích Nguyên','gv001@ptit.edu.vn',   '0901000007', 'Khoa CNTT',                 'GiangVien', FALSE, NULL),
  (8, 'GV002', 'ThS. Lê Hoàng Nam',         'gv002@ptit.edu.vn',   '0901000008', 'Khoa Viễn thông',           'GiangVien', FALSE, NULL),
  (9, 'CB001', 'Vũ Thị Thu Hà',             'cb001@ptit.edu.vn',   '0901000009', 'Phòng Đào tạo',             'CanBo',     FALSE, NULL);

-- 3. Tài khoản mẫu (tất cả dùng mật khẩu Password@123 — BCrypt cost=10)
INSERT INTO TAI_KHOAN (nguoi_dung_id, vai_tro_id, ten_dang_nhap, mat_khau, trang_thai, so_lan_sai_mat_khau, bat_buoc_doi_mat_khau) VALUES
  (1, 1, 'admin',   '$2a$10$qGalpumVXLtuNcI8wpu0v.FFJL6EowLw8i3fZFA5tZPbWogsombvW', TRUE, 0, FALSE),
  (2, 2, 'staff01', '$2a$10$Wza8WI8NZSG0YiYMHbxdIO4n6uRoi9X6UYbI2U2Fyq823t4Yz4jhu', TRUE, 0, FALSE),
  (3, 3, 'sv001',   '$2a$10$aGOA0cJwf04nGMskU/vfOu7FJFLgAx3qQuJVR4cOaqfdpsHgkVxQa', TRUE, 0, FALSE),
  (4, 2, 'staff02', '$2a$10$Wza8WI8NZSG0YiYMHbxdIO4n6uRoi9X6UYbI2U2Fyq823t4Yz4jhu', TRUE, 0, FALSE),
  (5, 3, 'sv002',   '$2a$10$aGOA0cJwf04nGMskU/vfOu7FJFLgAx3qQuJVR4cOaqfdpsHgkVxQa', TRUE, 0, FALSE),
  (6, 3, 'sv003',   '$2a$10$aGOA0cJwf04nGMskU/vfOu7FJFLgAx3qQuJVR4cOaqfdpsHgkVxQa', TRUE, 0, FALSE),
  (7, 3, 'gv001',   '$2a$10$aGOA0cJwf04nGMskU/vfOu7FJFLgAx3qQuJVR4cOaqfdpsHgkVxQa', TRUE, 0, FALSE),
  (8, 3, 'gv002',   '$2a$10$aGOA0cJwf04nGMskU/vfOu7FJFLgAx3qQuJVR4cOaqfdpsHgkVxQa', TRUE, 0, FALSE),
  (9, 3, 'cb001',   '$2a$10$aGOA0cJwf04nGMskU/vfOu7FJFLgAx3qQuJVR4cOaqfdpsHgkVxQa', TRUE, 0, FALSE);

-- 4. Chính sách mượn theo 3 đối tượng (CHINH_SACH_MUON - Single Source of Truth)
INSERT INTO CHINH_SACH_MUON (loai_nguoi_muon, so_tb_toi_da, so_ngay_muon_toi_da, so_lan_gia_han_toi_da, so_ngay_gia_han_toi_da, don_gia_phat_tre, gio_tu_dong_huy, nv_cap_nhat_id) VALUES
  ('SinhVien',  3,  7, 1, 3, 20000.00, 24, 1),
  ('GiangVien', 10, 14, 2, 7, 10000.00, 48, 1),
  ('CanBo',     5,  10, 1, 5, 15000.00, 24, 1);

-- 5. Tham số vận hành chung (CAU_HINH_HE_THONG)
INSERT INTO CAU_HINH_HE_THONG (ma_tham_so, ten_tham_so, gia_tri, don_vi_tinh, mo_ta, nv_cap_nhat_id) VALUES
  ('GIO_MO_CUA_KHO',         'Giờ mở cửa kho thiết bị',       '07:30-17:00', 'Giờ',  'Khung giờ hành chính hỗ trợ bàn giao và thu hồi', 1),
  ('MAX_SAI_MAT_KHAU',       'Số lần sai mật khẩu tối đa',    '5',           'Lần',  'Khóa tạm tài khoản khi nhập sai liên tiếp', 1),
  ('PHUT_KHOA_TAM',          'Thời gian khóa tạm tài khoản',  '15',          'Phút', 'Thời gian tự mở khóa sau khi sai mật khẩu quá số lần', 1),
  ('GIO_NHAC_HAN_TRUOC',     'Nhắc hạn trả trước',            '24',          'Giờ',  'Gửi thông báo nhắc hạn tự động trước han_tra', 1),
  ('GIO_GIAN_CACH_DON_DOC',  'Giãn cách đôn đốc quá hạn',     '12',          'Giờ',  'Khoảng cách tối thiểu giữa 2 lần gửi đôn đốc', 1),
  ('TY_LE_DEN_BU_HONG_NANG', 'Tỷ lệ đền bù hư hỏng nặng',     '50',          '%',    'Tỷ lệ phần trăm tính trên nguyên giá mẫu thiết bị', 1);

-- 6. Danh mục thiết bị (6 danh mục)
INSERT INTO DANH_MUC_THIET_BI (id, ma_danh_muc, ten_danh_muc, mo_ta) VALUES
  (1, 'DM_MC',  'Máy chiếu',                    'Máy chiếu dùng cho giảng đường, bảo vệ đồ án và hội thảo'),
  (2, 'DM_LT',  'Laptop thực hành',             'Laptop cấu hình lập trình, AI và mô phỏng kỹ thuật'),
  (3, 'DM_KIT', 'Bộ kit IoT / Vi điều khiển',   'Arduino, ESP32, Raspberry Pi, STM32 phục vụ thực hành'),
  (4, 'DM_AV',  'Thiết bị quay chụp & Âm thanh','Máy ảnh, micro không dây phục vụ truyền thông & sự kiện'),
  (5, 'DM_NET', 'Thiết bị mạng thực hành',      'Switch, router doanh nghiệp phục vụ bài lab mạng máy tính'),
  (6, 'DM_DO',  'Thiết bị đo kiểm điện tử',     'Máy hiện sóng, đồng hồ vạn năng phòng thí nghiệm điện tử');

-- 7. Mẫu thiết bị (12 mẫu đầy đủ hình ảnh studio)
INSERT INTO MAU_THIET_BI (id, ma_mau_tb, danh_muc_id, ten_mau_tb, hang_san_xuat, model, thong_so_ky_thuat, phu_kien_kem_theo, nguyen_gia_mac_dinh, hinh_anh_url) VALUES
  (1,  'MTB_EPSON_X51',   1, 'Máy chiếu Epson EB-X51',               'Epson',     'EB-X51',       '3800 ANSI Lumens, XGA, HDMI/VGA',                       'Dây nguồn, Cáp HDMI, Remote, Túi đựng',             12500000.00, '/images/epson-eb-x51.png'),
  (2,  'MTB_DELL_5540',   2, 'Laptop Dell Latitude 5540',            'Dell',      'Lat-5540',     'Core i7 Gen 13, 16GB RAM, 512GB SSD, FHD',              'Sạc 65W, Chuột không dây, Balo chống sốc',          24000000.00, '/images/dell-latitude-5540.png'),
  (3,  'MTB_ESP32_KIT',   3, 'Bộ kit IoT ESP32 DevKitC',             'Espressif', 'ESP32-WROOM',  'Wi-Fi/BLE, kèm 15 cảm biến cơ bản',                     'Cáp micro-USB, Breadboard, Dây jumper',              1200000.00, '/images/esp32-devkit-kit.png'),
  (4,  'MTB_SONY_PHZ51',  1, 'Máy chiếu Laser Sony VPL-PHZ51',       'Sony',      'VPL-PHZ51',    '5300 Lumens, WUXGA Laser, độ bền 20.000 giờ',           'Dây nguồn, Cáp HDMI 3m, Remote, Túi chống sốc',     28500000.00, '/images/sony-projector.png'),
  (5,  'MTB_THINKPAD_T14',2, 'Laptop Lenovo ThinkPad T14 Gen 4',     'Lenovo',    'T14-G4',       'Core i5-1345U, 16GB RAM, 512GB NVMe, Linux/Windows',    'Sạc Type-C 65W, Chuột USB, Balo Lenovo',            21500000.00, '/images/thinkpad-t14.png'),
  (6,  'MTB_RPI5_KIT',    3, 'Bộ kit Raspberry Pi 5 (8GB)',          'Raspberry', 'Pi5-8GB',      'ARM Cortex-A76 2.4GHz, 8GB LPDDR4X, dual micro-HDMI',   'Vỏ tản nhiệt, Nguồn 27W, Cáp micro-HDMI, Thẻ 64GB',  3200000.00, '/images/raspberry-pi5-kit.png'),
  (7,  'MTB_STM32_KIT',   3, 'Bộ kit STM32F4 Discovery',             'ST',        'STM32F407G',   'ARM Cortex-M4 168MHz, DSP/FPU, cảm biến MEMS tích hợp', 'Cáp mini-USB, Breadboard, Bộ dây cắm đực-cái',       1850000.00, '/images/stm32-kit.png'),
  (8,  'MTB_SONY_A6400',  4, 'Máy ảnh Sony Alpha A6400 + 16-50mm',   'Sony',      'ILCE-6400L',   'APS-C 24.2MP, quay 4K, Real-time Eye AF',               'Ống kính 16-50mm, 2 pin NP-FW50, Sạc, Túi máy',     22900000.00, '/images/sony-a6400.png'),
  (9,  'MTB_RODE_GO2',    4, 'Bộ Micro không dây Rode Wireless GO II','Rode',     'WirelessGO2',  '2 phát + 1 thu 2.4GHz, ghi âm nội bộ 40 giờ',           '2 kẹp áo, Bông lọc gió, 3 cáp USB-C, Hộp đựng',      6800000.00, '/images/rode-wireless-mic.png'),
  (10, 'MTB_CISCO_2960',  5, 'Switch Cisco Catalyst 2960-X 24P',     'Cisco',     'WS-C2960X-24', '24 cổng Gigabit RJ45, 4 cổng SFP uplink, Layer 2+',     'Dây nguồn AC, Cáp console RJ45-USB, Tai bắt rack',  16500000.00, '/images/cisco-switch-2960.png'),
  (11, 'MTB_RIGOL_1054Z', 6, 'Máy hiện sóng Rigol DS1054Z (4 kênh)', 'Rigol',     'DS1054Z',      '50MHz, 4 kênh analog, lấy mẫu 1GSa/s, màn LCD 7 inch',  '4 que đo PVP2150, Dây nguồn, Cáp USB',              11200000.00, '/images/rigol-oscilloscope.png'),
  (12, 'MTB_FLUKE_117',   6, 'Đồng hồ vạn năng Fluke 117 True-RMS',  'Fluke',     'Fluke-117',    'True-RMS, đo AC/DC 600V, dòng 10A, phát hiện VoltAlert','Bộ que đo TL75 đỏ-đen, Bao da mềm bảo vệ',           5400000.00, '/images/fluke-117.png');

-- 8. Phòng kho lưu trữ (4 phòng kho)
INSERT INTO PHONG_KHO (id, ma_phong, ten_phong, vi_tri, nv_phu_trach_id, mo_ta) VALUES
  (1, 'KHO_A1',    'Kho Thiết bị Trung tâm A1',  'Tầng 1 - Tòa A', 2, 'Kho lưu trữ máy chiếu và laptop thực hành'),
  (2, 'LAB_B2',    'Phòng Lab Thực hành IoT B2', 'Tầng 2 - Tòa B', 2, 'Kho bộ kit IoT, Raspberry Pi và vi điều khiển'),
  (3, 'KHO_C1',    'Kho Mạng & Đo kiểm C1',      'Tầng 1 - Tòa C', 4, 'Kho switch mạng, máy hiện sóng và đồng hồ đo kiểm'),
  (4, 'STUDIO_D3', 'Phòng Media & Studio D3',    'Tầng 3 - Tòa D', 4, 'Kho máy ảnh, micro không dây và phụ kiện ghi hình');

-- 9. Cá thể thiết bị vật lý (30 cá thể — đủ cả 6 trạng thái nghiệp vụ)
--    21 SanSang · 4 DangMuon (8,10,14,19) · 2 HongChoBaoTri (11,28) · 1 DangBaoTri (22) · 1 DaThanhLy (25) · 1 DaMat (17)
INSERT INTO THIET_BI (id, ma_thiet_bi, mau_tb_id, phong_kho_id, so_serial, ma_qr, ngay_nhap, gia_tri, trang_thai, ghi_chu, da_xoa, ngay_xoa) VALUES
  -- KHO_A1 (9 thiết bị: ID 1,2,3,4,7,8,9,10,11)
  (1,  'TB_MC_001',  1,  1, 'SN-EPS-2026-0001', 'QR-TB-MC-001',  '2026-01-10', 12500000.00, 'SanSang',       'Mới nhập kho',                            FALSE, NULL),
  (2,  'TB_MC_002',  1,  1, 'SN-EPS-2026-0002', 'QR-TB-MC-002',  '2026-01-10', 12500000.00, 'SanSang',       'Sẵn sàng cho mượn',                       FALSE, NULL),
  (3,  'TB_LT_001',  2,  1, 'SN-DEL-2026-0001', 'QR-TB-LT-001',  '2026-02-05', 24000000.00, 'SanSang',       'Đã cài JDK & VS Code',                    FALSE, NULL),
  (4,  'TB_LT_002',  2,  1, 'SN-DEL-2026-0002', 'QR-TB-LT-002',  '2026-02-05', 24000000.00, 'SanSang',       'Sẵn sàng cho mượn',                       FALSE, NULL),
  (7,  'TB_MC_003',  4,  1, 'SN-SNY-2026-0001', 'QR-TB-MC-003',  '2026-01-15', 28500000.00, 'SanSang',       'Đã vệ sinh hệ thống tản nhiệt',           FALSE, NULL),
  (8,  'TB_MC_004',  4,  1, 'SN-SNY-2026-0002', 'QR-TB-MC-004',  '2026-01-15', 28500000.00, 'DangMuon',      'Đang cho mượn theo phiếu PM-2026-0007',   FALSE, NULL),
  (9,  'TB_LT_003',  5,  1, 'SN-T14-2026-0001', 'QR-TB-LT-003',  '2026-02-12', 21500000.00, 'SanSang',       'Cài sẵn Ubuntu 24.04 & Docker',           FALSE, NULL),
  (10, 'TB_LT_004',  5,  1, 'SN-T14-2026-0002', 'QR-TB-LT-004',  '2026-02-12', 21500000.00, 'DangMuon',      'Đang cho giảng viên mượn giảng dạy',      FALSE, NULL),
  (11, 'TB_LT_005',  5,  1, 'SN-T14-2026-0003', 'QR-TB-LT-005',  '2026-02-12', 21500000.00, 'HongChoBaoTri', 'Liệt 2 phím hàng số, chờ thay bàn phím',  FALSE, NULL),

  -- LAB_B2 (9 thiết bị: ID 5,6,12,13,14,15,16,17,18)
  (5,  'TB_KIT_001', 3,  2, 'SN-ESP-2026-0001', 'QR-TB-KIT-001', '2026-03-01',  1200000.00, 'SanSang',       'Đủ phụ kiện',                             FALSE, NULL),
  (6,  'TB_KIT_002', 3,  2, 'SN-ESP-2026-0002', 'QR-TB-KIT-002', '2026-03-01',  1200000.00, 'SanSang',       'Đủ phụ kiện',                             FALSE, NULL),
  (12, 'TB_RPI_001', 6,  2, 'SN-RPI-2026-0001', 'QR-TB-RPI-001', '2026-03-05',  3200000.00, 'SanSang',       'Đã nạp Raspberry Pi OS Bookworm',         FALSE, NULL),
  (13, 'TB_RPI_002', 6,  2, 'SN-RPI-2026-0002', 'QR-TB-RPI-002', '2026-03-05',  3200000.00, 'SanSang',       'Đủ nguồn 27W & thẻ nhớ 64GB',             FALSE, NULL),
  (14, 'TB_RPI_003', 6,  2, 'SN-RPI-2026-0003', 'QR-TB-RPI-003', '2026-03-05',  3200000.00, 'DangMuon',      'Đang cho mượn theo phiếu PM-2026-0009',   FALSE, NULL),
  (15, 'TB_STM_001', 7,  2, 'SN-STM-2026-0001', 'QR-TB-STM-001', '2026-03-08',  1850000.00, 'SanSang',       'Hoạt động ổn định',                       FALSE, NULL),
  (16, 'TB_STM_002', 7,  2, 'SN-STM-2026-0002', 'QR-TB-STM-002', '2026-03-08',  1850000.00, 'SanSang',       'Đủ breadboard và dây jumper',             FALSE, NULL),
  (17, 'TB_STM_003', 7,  2, 'SN-STM-2026-0003', 'QR-TB-STM-003', '2026-03-08',  1850000.00, 'DaMat',         'Báo mất theo biên bản VP-2026-0002',      FALSE, NULL),
  (18, 'TB_RPI_004', 6,  2, 'SN-RPI-2026-0004', 'QR-TB-RPI-004', '2026-03-10',  3200000.00, 'SanSang',       'Dự phòng cho nhóm đồ án IoT',             FALSE, NULL),

  -- STUDIO_D3 (4 thiết bị: ID 19,20,21,22)
  (19, 'TB_CAM_001', 8,  4, 'SN-A64-2026-0001', 'QR-TB-CAM-001', '2026-02-20', 22900000.00, 'DangMuon',      'Đang mượn chụp ảnh sự kiện hội thảo',     FALSE, NULL),
  (20, 'TB_CAM_002', 8,  4, 'SN-A64-2026-0002', 'QR-TB-CAM-002', '2026-02-20', 22900000.00, 'SanSang',       'Kèm 2 pin & thẻ nhớ SD 128GB',            FALSE, NULL),
  (21, 'TB_MIC_001', 9,  4, 'SN-ROD-2026-0001', 'QR-TB-MIC-001', '2026-02-22',  6800000.00, 'SanSang',       'Đủ bộ 2 phát + 1 thu',                    FALSE, NULL),
  (22, 'TB_MIC_002', 9,  4, 'SN-ROD-2026-0002', 'QR-TB-MIC-002', '2026-02-22',  6800000.00, 'DangBaoTri',    'Đang gửi sửa cổng USB-C (BT-2026-0002)',  FALSE, NULL),

  -- KHO_C1 (8 thiết bị: ID 23,24,25,26,27,28,29,30)
  (23, 'TB_SW_001',  10, 3, 'SN-CSC-2026-0001', 'QR-TB-SW-001',  '2026-01-20', 16500000.00, 'SanSang',       'Đã reset cấu hình mặc định IOS',          FALSE, NULL),
  (24, 'TB_SW_002',  10, 3, 'SN-CSC-2026-0002', 'QR-TB-SW-002',  '2026-01-20', 16500000.00, 'SanSang',       'Sẵn sàng lab chuyển mạch CCNA',           FALSE, NULL),
  (25, 'TB_SW_003',  10, 3, 'SN-CSC-2025-0099', 'QR-TB-SW-003',  '2024-06-15', 16500000.00, 'DaThanhLy',     'Cháy nguồn chính không sửa được (BT-03)', FALSE, NULL),
  (26, 'TB_OSC_001', 11, 3, 'SN-RGL-2026-0001', 'QR-TB-OSC-001', '2026-01-25', 11200000.00, 'SanSang',       'Đã hiệu chuẩn 4 kênh đầu năm',            FALSE, NULL),
  (27, 'TB_OSC_002', 11, 3, 'SN-RGL-2026-0002', 'QR-TB-OSC-002', '2026-01-25', 11200000.00, 'SanSang',       'Kèm đủ 4 que đo PVP2150',                 FALSE, NULL),
  (28, 'TB_OSC_003', 11, 3, 'SN-RGL-2026-0003', 'QR-TB-OSC-003', '2026-01-25', 11200000.00, 'HongChoBaoTri', 'Nhiễu tín hiệu kênh CH3, chờ kiểm tra',   FALSE, NULL),
  (29, 'TB_FLK_001', 12, 3, 'SN-FLK-2026-0001', 'QR-TB-FLK-001', '2026-02-01',  5400000.00, 'SanSang',       'Đã thay pin 9V mới',                      FALSE, NULL),
  (30, 'TB_FLK_002', 12, 3, 'SN-FLK-2026-0002', 'QR-TB-FLK-002', '2026-02-01',  5400000.00, 'SanSang',       'Đủ bộ que đo TL75',                       FALSE, NULL);

-- 10. 15 phiếu cơ sở, thêm 3 phiếu PM-DEMO ở cuối tập lệnh.
-- Phiếu 0010 còn trong hạn nhận 48 giờ của giảng viên ngay khi khởi tạo.
-- Phiếu 0011 đặt micro sau cả thời gian xin gia hạn của PM-DEMO-02.
SET @demo_date = CURDATE();
SET @pickup = TIMESTAMP(@demo_date - INTERVAL 1 DAY, '16:00:00');
--     Trigger trg_pm_log_insert sẽ tự động ghi 1 dòng lịch sử khởi tạo cho mỗi phiếu.
INSERT INTO PHIEU_MUON (id, ma_phieu, nguoi_muon_id, nv_duyet_id, ngay_duyet, nv_giao_id, ngay_tao, ngay_muon_du_kien, han_tra, ngay_giao_thuc_te, muc_dich_su_dung, trang_thai_phieu, ly_do_tu_choi_huy) VALUES
  (1,  'PM-2026-0001', 3, 2, DATE_SUB(NOW(), INTERVAL 149 DAY), 2, DATE_SUB(NOW(), INTERVAL 150 DAY), DATE_SUB(NOW(), INTERVAL 148 DAY), DATE_SUB(NOW(), INTERVAL 145 DAY), DATE_SUB(NOW(), INTERVAL 148 DAY), 'Báo cáo bài tập lớn môn Phân tích thiết kế HTTT',    'DaHoanThanh', NULL),
  (2,  'PM-2026-0002', 7, 2, DATE_SUB(NOW(), INTERVAL 119 DAY), 2, DATE_SUB(NOW(), INTERVAL 120 DAY), DATE_SUB(NOW(), INTERVAL 118 DAY), DATE_SUB(NOW(), INTERVAL 114 DAY), DATE_SUB(NOW(), INTERVAL 118 DAY), 'Tổ chức workshop lập trình AI cho sinh viên năm 3',   'DaHoanThanh', NULL),
  (3,  'PM-2026-0003', 5, 4, DATE_SUB(NOW(), INTERVAL 91 DAY),  4, DATE_SUB(NOW(), INTERVAL 92 DAY),  DATE_SUB(NOW(), INTERVAL 90 DAY),  DATE_SUB(NOW(), INTERVAL 86 DAY),  DATE_SUB(NOW(), INTERVAL 90 DAY),  'Thực hành cấu hình VLAN trên switch Cisco phòng lab', 'DaHoanThanh', NULL),
  (4,  'PM-2026-0004', 9, 4, DATE_SUB(NOW(), INTERVAL 59 DAY),  4, DATE_SUB(NOW(), INTERVAL 60 DAY),  DATE_SUB(NOW(), INTERVAL 58 DAY),  DATE_SUB(NOW(), INTERVAL 54 DAY),  DATE_SUB(NOW(), INTERVAL 58 DAY),  'Đo kiểm nguồn điện tử phục vụ bảo trì thiết bị khoa',  'DaHoanThanh', NULL),
  (5,  'PM-2026-0005', 8, 2, DATE_SUB(NOW(), INTERVAL 34 DAY),  2, DATE_SUB(NOW(), INTERVAL 35 DAY),  DATE_SUB(NOW(), INTERVAL 33 DAY),  DATE_SUB(NOW(), INTERVAL 27 DAY),  DATE_SUB(NOW(), INTERVAL 33 DAY),  'Hội thảo học thuật Khoa Viễn thông (đã gia hạn 3 ngày)','DaHoanThanh', NULL),
  (6,  'PM-2026-0006', 6, 2, DATE_SUB(NOW(), INTERVAL 19 DAY),  2, DATE_SUB(NOW(), INTERVAL 20 DAY),  DATE_SUB(NOW(), INTERVAL 18 DAY),  DATE_SUB(NOW(), INTERVAL 14 DAY),  DATE_SUB(NOW(), INTERVAL 18 DAY),  'Thực hành điều khiển nhúng ARM STM32F4',              'DaHoanThanh', NULL),
  (7,  'PM-2026-0007', 5, 2, DATE_SUB(NOW(), INTERVAL 8 DAY),   2, DATE_SUB(NOW(), INTERVAL 9 DAY),   DATE_SUB(NOW(), INTERVAL 8 DAY),   DATE_SUB(NOW(), INTERVAL 3 DAY),   DATE_SUB(NOW(), INTERVAL 8 DAY),   'Bảo vệ đồ án chuyên ngành tại hội trường A',          'DangMuon',    NULL),
  (8,  'PM-2026-0008', 7, 2, DATE_SUB(NOW(), INTERVAL 5 DAY),   2, DATE_SUB(NOW(), INTERVAL 6 DAY),   DATE_SUB(NOW(), INTERVAL 5 DAY),   DATE_ADD(NOW(), INTERVAL 10 HOUR), DATE_SUB(NOW(), INTERVAL 5 DAY),   'Giảng dạy thực hành môn Lập trình nâng cao',          'DangMuon',    NULL),
  (9,  'PM-2026-0009', 9, 4, DATE_SUB(NOW(), INTERVAL 2 DAY),   4, DATE_SUB(NOW(), INTERVAL 3 DAY),   DATE_SUB(NOW(), INTERVAL 2 DAY),   DATE_ADD(NOW(), INTERVAL 4 DAY),   DATE_SUB(NOW(), INTERVAL 2 DAY),   'Ghi hình truyền thông ngày hội tuyển sinh PTIT',      'DangMuon',    NULL),
  (10, 'PM-2026-0010', 8, 4, @pickup - INTERVAL 2 HOUR, NULL, @pickup - INTERVAL 3 HOUR, @pickup, @pickup + INTERVAL 5 DAY, NULL, 'Bài thực hành định tuyến & đo sóng tín hiệu', 'DaDuyet', NULL),
  (11, 'PM-2026-0011', 6, 4, DATE_SUB(NOW(), INTERVAL 4 HOUR), NULL, DATE_SUB(NOW(), INTERVAL 8 HOUR), TIMESTAMP(@demo_date + INTERVAL 6 DAY, '09:00:00'), TIMESTAMP(@demo_date + INTERVAL 8 DAY, '09:00:00'), NULL, 'Thu âm podcast câu lạc bộ truyền thông sinh viên', 'DaDuyet', NULL),
  (12, 'PM-2026-0012', 7, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY), NULL, 'Hướng dẫn đề tài nghiên cứu khoa học IoT',            'ChoDuyet',    NULL),
  (13, 'PM-2026-0013', 9, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 4 DAY), NULL, 'Kiểm tra hệ thống âm thanh hội nghị tổng kết',        'ChoDuyet',    NULL),
  (14, 'PM-2026-0014', 3, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 8 DAY), NULL, 'Chuẩn bị thuyết trình nhóm môn CSDL',                'DaHuy',       'Nhóm đổi lịch họp sang tuần sau'),
  (15, 'PM-2026-0015', 6, 2, DATE_SUB(NOW(), INTERVAL 10 DAY),  NULL, DATE_SUB(NOW(), INTERVAL 11 DAY), DATE_SUB(NOW(), INTERVAL 9 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY), NULL, 'Mượn laptop cá nhân mang về quê cuối tuần',           'TuChoi',      'Mục đích cá nhân không thuộc hoạt động học tập');

-- 11. Chi tiết phiếu mượn (23 dòng; chỉ 4 dòng đang giữ máy IDs 8, 10, 14, 19)
INSERT INTO CHI_TIET_PHIEU_MUON (id, phieu_muon_id, mau_tb_id, thiet_bi_id, tinh_trang_khi_giao, ngay_tra_thuc_te, tinh_trang_khi_tra, nv_nhan_tra_id, ghi_chu) VALUES
  (1,  1,  1,  1,    'Đủ phụ kiện, hoạt động tốt',      DATE_SUB(NOW(), INTERVAL 146 DAY), 'Tot', 2, 'Trả đúng hạn'),
  (2,  1,  3,  5,    'Đủ cáp và 15 cảm biến',           DATE_SUB(NOW(), INTERVAL 146 DAY), 'Tot', 2, 'Đủ linh kiện'),
  (3,  2,  2,  3,    'Pin 100%, kèm sạc & chuột',       DATE_SUB(NOW(), INTERVAL 115 DAY), 'Tot', 2, 'Máy sạch đẹp'),
  (4,  2,  8,  20,   'Đủ 2 pin, thẻ nhớ 128GB',         DATE_SUB(NOW(), INTERVAL 115 DAY), 'Tot', 4, 'Không trầy xước'),
  (5,  3,  10, 23,   'Kèm dây nguồn và cáp console',    DATE_SUB(NOW(), INTERVAL 84 DAY),  'Tot', 4, 'Trả trễ 2 ngày'),
  (6,  4,  11, 26,   'Đủ 4 que đo PVP2150',             DATE_SUB(NOW(), INTERVAL 55 DAY),  'Tot', 4, 'Hoạt động ổn định'),
  (7,  4,  12, 29,   'Đủ que đo đỏ-đen',                DATE_SUB(NOW(), INTERVAL 55 DAY),  'Tot', 4, 'Pin còn tốt'),
  (8,  5,  4,  7,    'Remote & cáp HDMI 3m đầy đủ',     DATE_SUB(NOW(), INTERVAL 28 DAY),  'Tot', 2, 'Trả đúng hạn sau gia hạn'),
  (9,  5,  9,  21,   'Hộp sạc & 2 mic đầy đủ',          DATE_SUB(NOW(), INTERVAL 28 DAY),  'Tot', 4, 'Hoạt động tốt'),
  (10, 6,  7,  17,   'Board + breadboard + jumper',     DATE_SUB(NOW(), INTERVAL 14 DAY),  'Mat', 2, 'Sinh viên làm thất lạc khi di chuyển'),
  (11, 7,  4,  8,    'Đủ nguồn, HDMI, remote',          NULL,                              NULL,  NULL, 'Chưa hoàn trả — quá hạn'),
  (12, 7,  12, 30,   'Đủ que đo TL75',                  DATE_SUB(NOW(), INTERVAL 4 DAY),   'Tot', 4, 'Đã trả trước máy đo'),
  (13, 8,  5,  10,   'Kèm sạc Type-C 65W & chuột',      NULL,                              NULL,  NULL, 'Sắp đến hạn trả'),
  (14, 9,  6,  14,   'Đủ nguồn 27W & thẻ nhớ 64GB',     NULL,                              NULL,  NULL, 'Đang sử dụng cho sự kiện'),
  (15, 9,  8,  19,   'Kèm ống kính 16-50mm, 2 pin',     NULL,                              NULL,  NULL, 'Trầy nhẹ vòng lấy nét ống kính'),
  (16, 10, 10, NULL, NULL, NULL, NULL, NULL, 'Giữ chỗ mẫu Switch Cisco 2960-X'),
  (17, 10, 11, NULL, NULL, NULL, NULL, NULL, 'Giữ chỗ mẫu Rigol DS1054Z'),
  (18, 11, 9,  NULL, NULL, NULL, NULL, NULL, 'Giữ chỗ mẫu Rode Wireless GO II'),
  (19, 12, 6,  NULL, NULL, NULL, NULL, NULL, 'Chờ duyệt Raspberry Pi 5'),
  (20, 12, 7,  NULL, NULL, NULL, NULL, NULL, 'Chờ duyệt STM32F4 Discovery'),
  (21, 13, 12, NULL, NULL, NULL, NULL, NULL, 'Chờ duyệt Fluke 117'),
  (22, 14, 1,  NULL, NULL, NULL, NULL, NULL, 'Phiếu đã hủy'),
  (23, 15, 5,  NULL, NULL, NULL, NULL, NULL, 'Phiếu bị từ chối');

-- 12. Lịch sử chuyển trạng thái bổ sung (để timeline audit phong phú hơn ngoài dòng init từ trigger)
UPDATE LICH_SU_TRANG_THAI_PHIEU h JOIN PHIEU_MUON p ON p.id = h.phieu_muon_id
SET h.trang_thai_moi = 'ChoDuyet', h.thoi_gian_thay_doi = p.ngay_tao
WHERE p.id IN (10, 11) AND h.trang_thai_cu IS NULL;

INSERT INTO LICH_SU_TRANG_THAI_PHIEU (phieu_muon_id, trang_thai_cu, trang_thai_moi, nguoi_thuc_hien_id, ly_do, thoi_gian_thay_doi) VALUES
  (1,  'ChoDuyet', 'DaDuyet',     2, 'Đủ số lượng khả dụng trong kho',      DATE_SUB(NOW(), INTERVAL 149 DAY)),
  (1,  'DaDuyet',  'DangMuon',    2, 'Bàn giao QR tại quầy KHO_A1',         DATE_SUB(NOW(), INTERVAL 148 DAY)),
  (1,  'DangMuon', 'DaHoanThanh', 2, 'Thu hồi đủ 2 thiết bị tình trạng Tốt',DATE_SUB(NOW(), INTERVAL 146 DAY)),
  (5,  'ChoDuyet', 'DaDuyet',     2, 'Phê duyệt phục vụ hội thảo khoa',     DATE_SUB(NOW(), INTERVAL 34 DAY)),
  (5,  'DaDuyet',  'DangMuon',    2, 'Bàn giao máy chiếu & micro',          DATE_SUB(NOW(), INTERVAL 33 DAY)),
  (5,  'DangMuon', 'DaHoanThanh', 2, 'Hoàn tất sau khi gia hạn 3 ngày',     DATE_SUB(NOW(), INTERVAL 28 DAY)),
  (7,  'ChoDuyet', 'DaDuyet',     2, 'Phê duyệt mượn bảo vệ đồ án',         DATE_SUB(NOW(), INTERVAL 8 DAY)),
  (7,  'DaDuyet',  'DangMuon',    2, 'Xuất kho QR-TB-MC-004 & QR-TB-FLK-002',DATE_SUB(NOW(), INTERVAL 8 DAY)),
  (8,  'ChoDuyet', 'DaDuyet',     2, 'Phê duyệt giảng dạy học phần',        DATE_SUB(NOW(), INTERVAL 5 DAY)),
  (8,  'DaDuyet',  'DangMuon',    2, 'Bàn giao QR-TB-LT-004',               DATE_SUB(NOW(), INTERVAL 5 DAY)),
  (9,  'ChoDuyet', 'DaDuyet',     4, 'Phê duyệt ghi hình truyền thông',     DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (9,  'DaDuyet',  'DangMuon',    4, 'Xuất kho QR-TB-RPI-003 & QR-TB-CAM-001',DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (10, 'ChoDuyet', 'DaDuyet',     4, 'Đã kiểm tra lịch phòng lab C1',       @pickup - INTERVAL 2 HOUR),
  (11, 'ChoDuyet', 'DaDuyet',     4, 'Sẵn sàng nhận tại STUDIO_D3',         DATE_SUB(NOW(), INTERVAL 4 HOUR)),
  (14, 'ChoDuyet', 'DaHuy',       3, 'Nhóm đổi lịch họp sang tuần sau',     DATE_SUB(NOW(), INTERVAL 11 DAY)),
  (15, 'ChoDuyet', 'TuChoi',      2, 'Mục đích cá nhân không thuộc hoạt động học tập', DATE_SUB(NOW(), INTERVAL 10 DAY));

-- 13. Yêu cầu gia hạn (3 yêu cầu: 1 ChoDuyet, 1 DaDuyet, 1 TuChoi)
INSERT INTO YEU_CAU_GIA_HAN (id, phieu_muon_id, han_tra_cu, han_tra_de_xuat, ly_do_gia_han, trang_thai, nv_duyet_id, ly_do_tu_choi, ngay_yeu_cau, ngay_duyet) VALUES
  (1, 8, DATE_ADD(NOW(), INTERVAL 10 HOUR), DATE_ADD(NOW(), INTERVAL 82 HOUR),  'Cần thêm 3 ngày hoàn tất buổi thực hành bù cho lớp', 'ChoDuyet', NULL, NULL, DATE_SUB(NOW(), INTERVAL 6 HOUR), NULL),
  (2, 5, DATE_SUB(NOW(), INTERVAL 30 DAY),  DATE_SUB(NOW(), INTERVAL 27 DAY),   'Hội thảo kéo dài thêm phiên chuyên đề cuối tuần',    'DaDuyet',  2,    NULL, DATE_SUB(NOW(), INTERVAL 31 DAY), DATE_SUB(NOW(), INTERVAL 30 DAY)),
  (3, 3, DATE_SUB(NOW(), INTERVAL 86 DAY),  DATE_SUB(NOW(), INTERVAL 83 DAY),   'Xin giữ thêm switch để tự ôn tập tại nhà',           'TuChoi',   2,    'Thiết bị đã có lịch đặt trước cho lớp CCNA', DATE_SUB(NOW(), INTERVAL 87 DAY), DATE_SUB(NOW(), INTERVAL 86 DAY));

-- 14. Phiếu vi phạm (4 biên bản: 2 đã thu phạt, 2 chưa thanh toán; khớp Composite FK)
INSERT INTO PHIEU_VI_PHAM (id, ma_vi_pham, phieu_muon_id, chi_tiet_pm_id, nv_lap_id, loai_vi_pham, mo_ta, so_ngay_tre, tien_phat_tre, chi_phi_den_bu, da_thanh_toan, ngay_lap, nv_thu_id, ngay_thanh_toan) VALUES
  (1, 'VP-2026-0001', 3, NULL, 4, 'TreHan',     'Trả switch Cisco muộn 2 ngày so với hạn quy định',          2, 40000.00,       0.00, TRUE,  DATE_SUB(NOW(), INTERVAL 84 DAY), 2,    DATE_SUB(NOW(), INTERVAL 83 DAY)),
  (2, 'VP-2026-0002', 6, 10,   2, 'MatThietBi', 'Làm mất bộ kit STM32F4 Discovery (QR-TB-STM-003)',          0,     0.00, 1850000.00, TRUE,  DATE_SUB(NOW(), INTERVAL 14 DAY), 1,    DATE_SUB(NOW(), INTERVAL 12 DAY)),
  (3, 'VP-2026-0003', 7, NULL, 2, 'TreHan',     'Quá hạn trả máy chiếu Sony VPL-PHZ51 3 ngày (chưa đóng)',   3, 60000.00,       0.00, FALSE, DATE_SUB(NOW(), INTERVAL 1 DAY),  NULL, NULL),
  (4, 'VP-2026-0004', 9, 15,   4, 'HuHong',     'Trầy xước vòng lấy nét ống kính 16-50mm trên Sony A6400',   0,     0.00,  500000.00, FALSE, DATE_SUB(NOW(), INTERVAL 1 DAY),  NULL, NULL);

-- 15. Phiên kiểm kê (1 phiên đã chốt READ-ONLY tại KHO_A1, 1 phiên đang kiểm kê tại KHO_C1)
INSERT INTO PHIEN_KIEM_KE (id, ma_kiem_ke, phong_kho_id, nv_thuc_hien_id, trang_thai, ngay_kiem_ke, ngay_chot, ghi_chu) VALUES
  (1, 'KK-2026-0001', 1, 2, 'DaChot',     DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 9 DAY), 'Kiểm kê định kỳ quý II phòng KHO_A1'),
  (2, 'KK-2026-0002', 3, 4, 'DangKiemKe', DATE_SUB(NOW(), INTERVAL 2 HOUR), NULL,                            'Đang rà soát thiết bị mạng & đo kiểm phòng KHO_C1');

-- 16. Chi tiết kiểm kê (16 dòng khớp vw_thong_ke_kiem_ke)
INSERT INTO CHI_TIET_KIEM_KE (phien_kiem_ke_id, thiet_bi_id, trang_thai_so_sach, ket_qua_doi_chieu, thoi_gian_quet, ghi_chu) VALUES
  -- Phiên 1: KHO_A1 (9 máy, đã chốt)
  (1, 1,  'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 10 DAY), 'Đúng vị trí kệ A1-01'),
  (1, 2,  'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 10 DAY), 'Đúng vị trí kệ A1-02'),
  (1, 3,  'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 10 DAY), 'Đã dán tem QR rõ nét'),
  (1, 4,  'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 10 DAY), 'Đủ phụ kiện'),
  (1, 7,  'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 10 DAY), 'Mới nghiệm thu bảo trì'),
  (1, 8,  'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 10 DAY), 'Nguyên trạng'),
  (1, 9,  'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 10 DAY), 'Nguyên trạng'),
  (1, 10, 'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 10 DAY), 'Nguyên trạng'),
  (1, 11, 'HongChoBaoTri', 'HongPhatHien', DATE_SUB(NOW(), INTERVAL 10 DAY), 'Ghi nhận liệt 2 phím hàng số'),
  -- Phiên 2: KHO_C1 (7 máy còn hoạt động, đang kiểm kê: 4 đã quét + 3 chưa quét)
  (2, 23, 'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 90 MINUTE), 'Đã kiểm tra nguồn'),
  (2, 24, 'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 80 MINUTE), 'Đủ cáp console'),
  (2, 26, 'SanSang',       'Khop',         DATE_SUB(NOW(), INTERVAL 70 MINUTE), 'Đủ 4 que đo'),
  (2, 27, 'SanSang',       'Thieu',        NULL,                                NULL),
  (2, 28, 'HongChoBaoTri', 'Thieu',        NULL,                                NULL),
  (2, 29, 'DangMuon',      'Khop',         DATE_SUB(NOW(), INTERVAL 60 MINUTE), 'Đang cho mượn theo PM-DEMO-01'),
  (2, 30, 'SanSang',       'Thieu',        NULL,                                NULL);

-- 17. Phiếu bảo trì (3 phiếu: 1 HoanThanh, 1 DangSua, 1 KhongSuaDuoc)
INSERT INTO PHIEU_BAO_TRI (id, ma_bao_tri, thiet_bi_id, chi_tiet_pm_id, chi_tiet_kk_id, nv_lap_id, nv_nghiem_thu_id, don_vi_sua_chua, ngay_bat_dau, ngay_hoan_thanh, noi_dung_sua_chua, chi_phi, trang_thai_bao_tri) VALUES
  (1, 'BT-2026-0001', 7,  NULL, NULL, 2, 2,    'Trung tâm bảo hành Sony VN',     DATE_SUB(CURDATE(), INTERVAL 25 DAY), DATE_SUB(CURDATE(), INTERVAL 20 DAY), 'Vệ sinh thấu kính & hệ thống quạt làm mát laser', 650000.00, 'HoanThanh'),
  (2, 'BT-2026-0002', 22, NULL, NULL, 4, NULL, 'Cửa hàng âm thanh chuyên dụng',  DATE_SUB(CURDATE(), INTERVAL 3 DAY),  NULL,                                 'Thay cổng sạc USB-C bộ phát micro số 1',          350000.00, 'DangSua'),
  (3, 'BT-2026-0003', 25, NULL, NULL, 4, 1,    'Phòng Kỹ thuật mạng nội bộ',     DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_SUB(CURDATE(), INTERVAL 32 DAY), 'Kiểm tra bo nguồn cháy chập, không có linh kiện thay thế -> Thanh lý', 0.00, 'KhongSuaDuoc');

-- 18. Thông báo hệ thống & nhắc hạn (8 thông báo; sv001 có 2 chưa đọc + 1 đã đọc)
INSERT INTO THONG_BAO (id, nguoi_nhan_id, nguoi_gui_id, phieu_muon_id, loai_thong_bao, kenh_gui, tieu_de, noi_dung, da_doc, thoi_gian_gui) VALUES
  (1, 3, 2,    1,    'KetQuaDuyet',  'InApp', 'Phiếu PM-2026-0001 đã hoàn thành',      'Cảm ơn bạn đã hoàn trả đầy đủ thiết bị đúng hạn.',                                      TRUE,  DATE_SUB(NOW(), INTERVAL 146 DAY)),
  (2, 3, 1,    NULL, 'HeThong',      'InApp', 'Cập nhật giờ mở cửa kho thiết bị',      'Kho thiết bị mở cửa từ 07:30-17:00 các ngày thứ 2 đến thứ 6.',                          FALSE, DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (3, 3, 2,    14,   'KetQuaDuyet',  'InApp', 'Xác nhận hủy phiếu PM-2026-0014',       'Phiếu mượn máy chiếu Epson đã được hủy thành công và giải phóng số lượng giữ chỗ.',     FALSE, DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (4, 5, 2,    7,    'DonDocQuaHan', 'CaHai', 'Đôn đốc trả thiết bị quá hạn PM-0007',  'Phiếu PM-2026-0007 đã quá hạn 3 ngày. Vui lòng hoàn trả máy chiếu tại KHO_A1 sớm.',     FALSE, DATE_SUB(NOW(), INTERVAL 18 HOUR)),
  (5, 7, 2,    8,    'NhacHan24h',   'CaHai', 'Sắp đến hạn trả thiết bị PM-2026-0008', 'Laptop Lenovo ThinkPad T14 đến hạn trả trong vòng 24 giờ tới.',                         FALSE, DATE_SUB(NOW(), INTERVAL 4 HOUR)),
  (6, 9, 4,    9,    'ViPham',       'CaHai', 'Thông báo biên bản vi phạm VP-0004',    'Ghi nhận trầy xước ống kính máy ảnh Sony A6400. Chi phí khắc phục: 500.000 ₫.',         FALSE, DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (7, 8, 4,    10,   'KetQuaDuyet',  'InApp', 'Phiếu PM-2026-0010 đã được phê duyệt',  'Vui lòng mang thẻ giảng viên tới Kho C1 để quét QR nhận switch và máy hiện sóng.',      FALSE, @pickup - INTERVAL 2 HOUR),
  (8, 6, 4,    11,   'KetQuaDuyet',  'InApp', 'Phiếu PM-2026-0011 đã được phê duyệt',  'Vui lòng nhận micro Rode Wireless GO II tại STUDIO_D3 theo giờ hẹn.',            FALSE, DATE_SUB(NOW(), INTERVAL 4 HOUR));

-- 19. Ba tình huống demo theo ngày khởi tạo. Giữ sv001 trống hạn mức để mượn mới.
-- sv003 có thể xin gia hạn hoặc trả từng máy, gv002 chờ duyệt gia hạn,
-- sv002 đã trả hết thiết bị của PM-DEMO-03 và còn một khoản phạt trên phiếu này.
START TRANSACTION;
INSERT INTO PHIEU_MUON (id, ma_phieu, nguoi_muon_id, ngay_tao, ngay_muon_du_kien, han_tra, muc_dich_su_dung) VALUES
  (16, 'PM-DEMO-01', 6, TIMESTAMP(@demo_date - INTERVAL 2 DAY, '09:00:00'),
   TIMESTAMP(@demo_date - INTERVAL 1 DAY, '14:00:00'), TIMESTAMP(@demo_date + INTERVAL 5 DAY, '14:00:00'),
   'Thực hành đo điện áp và kiểm thử bộ điều khiển Raspberry Pi'),
  (17, 'PM-DEMO-02', 8, TIMESTAMP(@demo_date - INTERVAL 2 DAY, '10:00:00'),
   TIMESTAMP(@demo_date - INTERVAL 1 DAY, '09:00:00'), TIMESTAMP(@demo_date + INTERVAL 3 DAY, '15:00:00'),
   'Ghi âm bài giảng thực hành cho lớp Viễn thông'),
  (18, 'PM-DEMO-03', 5, TIMESTAMP(@demo_date - INTERVAL 14 DAY, '13:00:00'),
   TIMESTAMP(@demo_date - INTERVAL 13 DAY, '08:30:00'), TIMESTAMP(@demo_date - INTERVAL 11 DAY, '15:00:00'),
   'Cấu hình VLAN cho buổi thực hành mạng máy tính');

-- Chuyển trạng thái qua trigger để có đủ lịch sử và đồng bộ kho khi giao, trả.
INSERT INTO CHI_TIET_PHIEU_MUON (phieu_muon_id, mau_tb_id) VALUES
  (16, 6), (16, 12), (17, 9), (18, 10);
UPDATE PHIEU_MUON
SET nv_duyet_id = 2, ngay_duyet = ngay_tao + INTERVAL 30 MINUTE, trang_thai_phieu = 'DaDuyet'
WHERE id IN (16, 17, 18);
UPDATE PHIEU_MUON
SET nv_giao_id = 2, ngay_giao_thuc_te = ngay_muon_du_kien + INTERVAL 5 MINUTE, trang_thai_phieu = 'DangMuon'
WHERE id IN (16, 17, 18);

UPDATE LICH_SU_TRANG_THAI_PHIEU h JOIN PHIEU_MUON p ON p.id = h.phieu_muon_id
SET h.thoi_gian_thay_doi = CASE h.trang_thai_moi
  WHEN 'ChoDuyet' THEN p.ngay_tao
  WHEN 'DaDuyet' THEN p.ngay_duyet
  WHEN 'DangMuon' THEN p.ngay_giao_thuc_te
END
WHERE p.id IN (16, 17, 18);

UPDATE CHI_TIET_PHIEU_MUON
SET thiet_bi_id = CASE mau_tb_id WHEN 6 THEN 18 WHEN 12 THEN 29 WHEN 9 THEN 21 WHEN 10 THEN 24 END,
    tinh_trang_khi_giao = 'Hoạt động tốt, đầy đủ phụ kiện'
WHERE phieu_muon_id IN (16, 17, 18);
UPDATE CHI_TIET_PHIEU_MUON
SET ngay_tra_thuc_te = TIMESTAMP(@demo_date - INTERVAL 10 DAY, '09:30:00'),
    tinh_trang_khi_tra = 'Tot', nv_nhan_tra_id = 2, ghi_chu = 'Đã nhận đủ switch, dây nguồn và cáp console'
WHERE phieu_muon_id = 18;

INSERT INTO YEU_CAU_GIA_HAN (phieu_muon_id, han_tra_cu, han_tra_de_xuat, ly_do_gia_han, ngay_yeu_cau)
SELECT id, han_tra, han_tra + INTERVAL 2 DAY, 'Xin thêm hai ngày để ghi âm bài giảng bổ sung cho lớp học bù.',
       TIMESTAMP(@demo_date - INTERVAL 1 DAY, '15:30:00')
FROM PHIEU_MUON WHERE id = 17;

INSERT INTO PHIEU_VI_PHAM (ma_vi_pham, phieu_muon_id, chi_tiet_pm_id, nv_lap_id, loai_vi_pham,
                          mo_ta, so_ngay_tre, tien_phat_tre, ngay_lap)
SELECT 'VP-DEMO-03', ct.phieu_muon_id, ct.id, 2, 'TreHan', 'Trả switch QR-TB-SW-002 trễ 1 ngày',
       1, cs.don_gia_phat_tre, ct.ngay_tra_thuc_te
FROM CHI_TIET_PHIEU_MUON ct
JOIN CHINH_SACH_MUON cs ON cs.loai_nguoi_muon = 'SinhVien'
WHERE ct.phieu_muon_id = 18;

INSERT INTO THONG_BAO (nguoi_nhan_id, nguoi_gui_id, phieu_muon_id, loai_thong_bao, kenh_gui, tieu_de, noi_dung, thoi_gian_gui)
SELECT nguoi_muon_id, nv_duyet_id, id, 'KetQuaDuyet', 'InApp', 'Phiếu mượn đã được phê duyệt',
       CONCAT('Phiếu mượn ', ma_phieu, ' đã được duyệt giữ chỗ. Vui lòng đến kho đúng hẹn để nhận thiết bị.'), ngay_duyet
FROM PHIEU_MUON WHERE id IN (16, 17, 18);
INSERT INTO THONG_BAO (nguoi_nhan_id, nguoi_gui_id, phieu_muon_id, loai_thong_bao, kenh_gui, tieu_de, noi_dung, thoi_gian_gui)
SELECT p.nguoi_muon_id, vp.nv_lap_id, p.id, 'ViPham', 'InApp', 'Phát sinh biên bản vi phạm trả trễ hạn',
       CONCAT('Phiếu ', p.ma_phieu, ' phát sinh khoản phạt trễ hạn ', FORMAT(vp.tong_tien_phat, 0, 'vi_VN'),
              'đ. Vui lòng hoàn tất thanh toán để chốt phiếu.'), vp.ngay_lap
FROM PHIEU_VI_PHAM vp JOIN PHIEU_MUON p ON p.id = vp.phieu_muon_id
WHERE vp.ma_vi_pham = 'VP-DEMO-03';
COMMIT;
