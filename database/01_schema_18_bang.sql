-- ============================================================================
-- HỆ THỐNG QUẢN LÝ MƯỢN / TRẢ THIẾT BỊ — MYSQL 8.0 DDL (18 BẢNG CHUẨN 3NF)
-- Bao gồm: Enum, CHECK, GENERATED STORED, Composite FK, Filtered/Generated Unique,
-- VIEW thống kê kiểm kê và 07 TRIGGER đồng bộ + chống mượn trùng + kiểm tra vai trò
-- ============================================================================

CREATE DATABASE IF NOT EXISTS ql_muon_tra_thiet_bi
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE ql_muon_tra_thiet_bi;

-- 1. VAI_TRO
CREATE TABLE VAI_TRO (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ten_vai_tro ENUM('NguoiMuon', 'NhanVienQL', 'QuanTriVien') NOT NULL UNIQUE,
  mo_ta NVARCHAR(255) NULL,
  ngay_tao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. NGUOI_DUNG (hồ sơ cá nhân thuần túy + xóa mềm da_xoa)
CREATE TABLE NGUOI_DUNG (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_nguoi_dung VARCHAR(20) NOT NULL UNIQUE,
  ho_ten NVARCHAR(100) NOT NULL,
  email VARCHAR(100) NOT NULL UNIQUE,
  so_dien_thoai VARCHAR(15) NOT NULL,
  don_vi_khoa NVARCHAR(100) NULL,
  loai_nguoi_muon ENUM('SinhVien', 'GiangVien', 'CanBo') NULL,
  da_xoa BOOLEAN NOT NULL DEFAULT FALSE,
  ngay_xoa DATETIME NULL,
  ngay_tao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ngay_cap_nhat DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT chk_nd_xoa CHECK ((da_xoa = FALSE AND ngay_xoa IS NULL) OR (da_xoa = TRUE AND ngay_xoa IS NOT NULL))
);

-- 3. TAI_KHOAN (tách 1-1 với NGUOI_DUNG)
CREATE TABLE TAI_KHOAN (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nguoi_dung_id BIGINT NOT NULL UNIQUE,
  vai_tro_id BIGINT NOT NULL,
  ten_dang_nhap VARCHAR(50) NOT NULL UNIQUE,
  mat_khau VARCHAR(255) NOT NULL,
  trang_thai BOOLEAN NOT NULL DEFAULT TRUE,
  so_lan_sai_mat_khau INT NOT NULL DEFAULT 0,
  thoi_gian_khoa_den DATETIME NULL,
  bat_buoc_doi_mat_khau BOOLEAN NOT NULL DEFAULT FALSE,
  lan_dang_nhap_cuoi DATETIME NULL,
  ngay_cap_nhat DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_tk_nguoi_dung FOREIGN KEY (nguoi_dung_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT fk_tk_vai_tro FOREIGN KEY (vai_tro_id) REFERENCES VAI_TRO(id),
  CONSTRAINT chk_tk_sai_mk CHECK (so_lan_sai_mat_khau BETWEEN 0 AND 5)
);

-- 4. CHINH_SACH_MUON (Single Source of Truth cho hạn mức & phạt theo đối tượng)
CREATE TABLE CHINH_SACH_MUON (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  loai_nguoi_muon ENUM('SinhVien', 'GiangVien', 'CanBo') NOT NULL UNIQUE,
  so_tb_toi_da INT NOT NULL DEFAULT 5,
  so_ngay_muon_toi_da INT NOT NULL DEFAULT 7,
  so_lan_gia_han_toi_da INT NOT NULL DEFAULT 1,
  so_ngay_gia_han_toi_da INT NOT NULL DEFAULT 3,
  don_gia_phat_tre DECIMAL(15,2) NOT NULL DEFAULT 20000.00,
  gio_tu_dong_huy INT NOT NULL DEFAULT 24,
  ngay_cap_nhat DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  nv_cap_nhat_id BIGINT NOT NULL,
  CONSTRAINT fk_cs_nv FOREIGN KEY (nv_cap_nhat_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT chk_cs_tb CHECK (so_tb_toi_da BETWEEN 1 AND 50),
  CONSTRAINT chk_cs_ngay CHECK (so_ngay_muon_toi_da BETWEEN 1 AND 90),
  CONSTRAINT chk_cs_gh_lan CHECK (so_lan_gia_han_toi_da BETWEEN 0 AND 5),
  CONSTRAINT chk_cs_gh_ngay CHECK (so_ngay_gia_han_toi_da BETWEEN 1 AND 14),
  CONSTRAINT chk_cs_phat CHECK (don_gia_phat_tre >= 0),
  CONSTRAINT chk_cs_huy CHECK (gio_tu_dong_huy BETWEEN 1 AND 168)
);

-- 5. DANH_MUC_THIET_BI
CREATE TABLE DANH_MUC_THIET_BI (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_danh_muc VARCHAR(20) NOT NULL UNIQUE,
  ten_danh_muc NVARCHAR(100) NOT NULL UNIQUE,
  mo_ta NVARCHAR(500) NULL,
  ngay_tao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. MAU_THIET_BI
CREATE TABLE MAU_THIET_BI (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_mau_tb VARCHAR(20) NOT NULL UNIQUE,
  danh_muc_id BIGINT NOT NULL,
  ten_mau_tb NVARCHAR(150) NOT NULL,
  hang_san_xuat NVARCHAR(100) NOT NULL,
  model VARCHAR(100) NOT NULL,
  thong_so_ky_thuat NVARCHAR(1000) NULL,
  phu_kien_kem_theo NVARCHAR(500) NULL,
  nguyen_gia_mac_dinh DECIMAL(15,2) NOT NULL,
  hinh_anh_url VARCHAR(255) NULL,
  ngay_tao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_mau_dm FOREIGN KEY (danh_muc_id) REFERENCES DANH_MUC_THIET_BI(id),
  CONSTRAINT chk_mau_gia CHECK (nguyen_gia_mac_dinh >= 0)
);

-- 7. PHONG_KHO
CREATE TABLE PHONG_KHO (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_phong VARCHAR(20) NOT NULL UNIQUE,
  ten_phong NVARCHAR(100) NOT NULL UNIQUE,
  vi_tri NVARCHAR(150) NOT NULL,
  nv_phu_trach_id BIGINT NULL,
  mo_ta NVARCHAR(255) NULL,
  CONSTRAINT fk_pk_nv FOREIGN KEY (nv_phu_trach_id) REFERENCES NGUOI_DUNG(id)
);

-- 8. THIET_BI (phân biệt rõ trang_thai='DaThanhLy' nghiệp vụ vs da_xoa=TRUE kỹ thuật)
CREATE TABLE THIET_BI (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_thiet_bi VARCHAR(20) NOT NULL UNIQUE,
  mau_tb_id BIGINT NOT NULL,
  phong_kho_id BIGINT NOT NULL,
  so_serial VARCHAR(50) NOT NULL UNIQUE,
  ma_qr VARCHAR(100) NOT NULL UNIQUE,
  ngay_nhap DATE NOT NULL,
  gia_tri DECIMAL(15,2) NOT NULL,
  trang_thai ENUM('SanSang', 'DangMuon', 'HongChoBaoTri', 'DangBaoTri', 'DaThanhLy', 'DaMat') NOT NULL DEFAULT 'SanSang',
  ghi_chu NVARCHAR(255) NULL,
  da_xoa BOOLEAN NOT NULL DEFAULT FALSE,
  ngay_xoa DATETIME NULL,
  ngay_cap_nhat DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_tb_mau FOREIGN KEY (mau_tb_id) REFERENCES MAU_THIET_BI(id),
  CONSTRAINT fk_tb_pk FOREIGN KEY (phong_kho_id) REFERENCES PHONG_KHO(id),
  CONSTRAINT chk_tb_gia CHECK (gia_tri >= 0),
  CONSTRAINT chk_tb_xoa CHECK ((da_xoa = FALSE AND ngay_xoa IS NULL) OR (da_xoa = TRUE AND ngay_xoa IS NOT NULL))
);

-- 9. PHIEU_MUON
CREATE TABLE PHIEU_MUON (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_phieu VARCHAR(20) NOT NULL UNIQUE,
  nguoi_muon_id BIGINT NOT NULL,
  nv_duyet_id BIGINT NULL,
  ngay_duyet DATETIME NULL,
  nv_giao_id BIGINT NULL,
  ngay_tao DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ngay_muon_du_kien DATETIME NOT NULL,
  han_tra DATETIME NOT NULL,
  ngay_giao_thuc_te DATETIME NULL,
  muc_dich_su_dung NVARCHAR(255) NOT NULL,
  trang_thai_phieu ENUM('ChoDuyet', 'DaDuyet', 'DangMuon', 'DaHoanThanh', 'TuChoi', 'DaHuy') NOT NULL DEFAULT 'ChoDuyet',
  ly_do_tu_choi_huy NVARCHAR(255) NULL,
  CONSTRAINT fk_pm_nm FOREIGN KEY (nguoi_muon_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT fk_pm_nv_duyet FOREIGN KEY (nv_duyet_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT fk_pm_nv_giao FOREIGN KEY (nv_giao_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT chk_pm_han_tra CHECK (han_tra > ngay_muon_du_kien),
  CONSTRAINT chk_pm_ngay_duyet CHECK (ngay_duyet IS NULL OR ngay_duyet >= ngay_tao),
  CONSTRAINT chk_pm_ngay_giao CHECK (ngay_giao_thuc_te IS NULL OR ngay_giao_thuc_te >= ngay_tao)
);

-- 10. LICH_SU_TRANG_THAI_PHIEU
CREATE TABLE LICH_SU_TRANG_THAI_PHIEU (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  phieu_muon_id BIGINT NOT NULL,
  trang_thai_cu ENUM('ChoDuyet', 'DaDuyet', 'DangMuon', 'DaHoanThanh', 'TuChoi', 'DaHuy') NULL,
  trang_thai_moi ENUM('ChoDuyet', 'DaDuyet', 'DangMuon', 'DaHoanThanh', 'TuChoi', 'DaHuy') NOT NULL,
  nguoi_thuc_hien_id BIGINT NULL,
  ly_do NVARCHAR(255) NULL,
  thoi_gian_thay_doi DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_lstt_pm FOREIGN KEY (phieu_muon_id) REFERENCES PHIEU_MUON(id),
  CONSTRAINT fk_lstt_nd FOREIGN KEY (nguoi_thuc_hien_id) REFERENCES NGUOI_DUNG(id)
);

-- 11. CHI_TIET_PHIEU_MUON (chống mượn trùng tầng DB qua thiet_bi_dang_giu_key UNIQUE + Composite UK cho PHIEU_VI_PHAM)
CREATE TABLE CHI_TIET_PHIEU_MUON (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  phieu_muon_id BIGINT NOT NULL,
  mau_tb_id BIGINT NOT NULL,
  thiet_bi_id BIGINT NULL,
  thiet_bi_dang_giu_key BIGINT GENERATED ALWAYS AS (
    IF(thiet_bi_id IS NOT NULL AND ngay_tra_thuc_te IS NULL, thiet_bi_id, NULL)
  ) STORED,
  tinh_trang_khi_giao NVARCHAR(100) NULL,
  ngay_tra_thuc_te DATETIME NULL,
  tinh_trang_khi_tra ENUM('Tot', 'HuHongNhe', 'HuHongNang', 'Mat') NULL,
  nv_nhan_tra_id BIGINT NULL,
  ghi_chu NVARCHAR(255) NULL,
  CONSTRAINT fk_ctpm_pm FOREIGN KEY (phieu_muon_id) REFERENCES PHIEU_MUON(id),
  CONSTRAINT fk_ctpm_mau FOREIGN KEY (mau_tb_id) REFERENCES MAU_THIET_BI(id),
  CONSTRAINT fk_ctpm_tb FOREIGN KEY (thiet_bi_id) REFERENCES THIET_BI(id),
  CONSTRAINT fk_ctpm_nv_nhan FOREIGN KEY (nv_nhan_tra_id) REFERENCES NGUOI_DUNG(id),
  UNIQUE KEY uq_ctpm_thietbi_dang_giu (thiet_bi_dang_giu_key),
  UNIQUE KEY uq_ctpm_phieu_id (phieu_muon_id, id),
  UNIQUE KEY uq_ctpm_phieu_tb (phieu_muon_id, thiet_bi_id)
);

-- 12. YEU_CAU_GIA_HAN
CREATE TABLE YEU_CAU_GIA_HAN (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  phieu_muon_id BIGINT NOT NULL,
  han_tra_cu DATETIME NOT NULL,
  han_tra_de_xuat DATETIME NOT NULL,
  ly_do_gia_han NVARCHAR(255) NOT NULL,
  trang_thai ENUM('ChoDuyet', 'DaDuyet', 'TuChoi') NOT NULL DEFAULT 'ChoDuyet',
  nv_duyet_id BIGINT NULL,
  ly_do_tu_choi NVARCHAR(255) NULL,
  ngay_yeu_cau DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ngay_duyet DATETIME NULL,
  CONSTRAINT fk_gh_pm FOREIGN KEY (phieu_muon_id) REFERENCES PHIEU_MUON(id),
  CONSTRAINT fk_gh_nv FOREIGN KEY (nv_duyet_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT chk_gh_han CHECK (han_tra_de_xuat > han_tra_cu),
  CONSTRAINT chk_gh_duyet CHECK (ngay_duyet IS NULL OR ngay_duyet >= ngay_yeu_cau)
);

-- 13. PHIEU_VI_PHAM (Composite FK chống lệch phiếu + Snapshot tài chính có chủ đích)
CREATE TABLE PHIEU_VI_PHAM (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_vi_pham VARCHAR(20) NOT NULL UNIQUE,
  phieu_muon_id BIGINT NOT NULL,
  chi_tiet_pm_id BIGINT NULL,
  nv_lap_id BIGINT NOT NULL,
  loai_vi_pham ENUM('TreHan', 'HuHong', 'MatThietBi') NOT NULL,
  mo_ta NVARCHAR(500) NOT NULL,
  so_ngay_tre INT NOT NULL DEFAULT 0,
  tien_phat_tre DECIMAL(15,2) NOT NULL DEFAULT 0.00,
  chi_phi_den_bu DECIMAL(15,2) NOT NULL DEFAULT 0.00,
  tong_tien_phat DECIMAL(15,2) GENERATED ALWAYS AS (tien_phat_tre + chi_phi_den_bu) STORED,
  da_thanh_toan BOOLEAN NOT NULL DEFAULT FALSE,
  ngay_lap DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  nv_thu_id BIGINT NULL,
  ngay_thanh_toan DATETIME NULL,
  CONSTRAINT fk_vp_pm FOREIGN KEY (phieu_muon_id) REFERENCES PHIEU_MUON(id),
  CONSTRAINT fk_vp_ctpm_same_phieu FOREIGN KEY (phieu_muon_id, chi_tiet_pm_id)
    REFERENCES CHI_TIET_PHIEU_MUON(phieu_muon_id, id),
  CONSTRAINT fk_vp_nv_lap FOREIGN KEY (nv_lap_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT fk_vp_nv_thu FOREIGN KEY (nv_thu_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT chk_vp_tre CHECK (so_ngay_tre >= 0),
  CONSTRAINT chk_vp_tien_tre CHECK (tien_phat_tre >= 0),
  CONSTRAINT chk_vp_den_bu CHECK (chi_phi_den_bu >= 0),
  CONSTRAINT chk_vp_tt CHECK (ngay_thanh_toan IS NULL OR ngay_thanh_toan >= ngay_lap)
);

-- 14. PHIEN_KIEM_KE (loại bỏ cột dẫn xuất tổng thừa + chống mở 2 phiên cùng phòng kho)
CREATE TABLE PHIEN_KIEM_KE (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_kiem_ke VARCHAR(20) NOT NULL UNIQUE,
  phong_kho_id BIGINT NOT NULL,
  nv_thuc_hien_id BIGINT NOT NULL,
  trang_thai ENUM('DangKiemKe', 'DaChot') NOT NULL DEFAULT 'DangKiemKe',
  phong_dang_kiem_ke_key BIGINT GENERATED ALWAYS AS (
    IF(trang_thai = 'DangKiemKe', phong_kho_id, NULL)
  ) STORED,
  ngay_kiem_ke DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ngay_chot DATETIME NULL,
  ghi_chu NVARCHAR(500) NULL,
  CONSTRAINT fk_kk_pk FOREIGN KEY (phong_kho_id) REFERENCES PHONG_KHO(id),
  CONSTRAINT fk_kk_nv FOREIGN KEY (nv_thuc_hien_id) REFERENCES NGUOI_DUNG(id),
  UNIQUE KEY uq_kk_phong_dang_mo (phong_dang_kiem_ke_key),
  CONSTRAINT chk_kk_chot CHECK (ngay_chot IS NULL OR ngay_chot >= ngay_kiem_ke)
);

-- 15. CHI_TIET_KIEM_KE
CREATE TABLE CHI_TIET_KIEM_KE (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  phien_kiem_ke_id BIGINT NOT NULL,
  thiet_bi_id BIGINT NOT NULL,
  trang_thai_so_sach ENUM('SanSang', 'DangMuon', 'HongChoBaoTri', 'DangBaoTri') NOT NULL,
  ket_qua_doi_chieu ENUM('Khop', 'Thieu', 'HongPhatHien', 'SaiPhongKho') NOT NULL,
  thoi_gian_quet DATETIME NULL,
  ghi_chu NVARCHAR(255) NULL,
  CONSTRAINT fk_ctkk_kk FOREIGN KEY (phien_kiem_ke_id) REFERENCES PHIEN_KIEM_KE(id),
  CONSTRAINT fk_ctkk_tb FOREIGN KEY (thiet_bi_id) REFERENCES THIET_BI(id),
  UNIQUE KEY uq_ctkk_phien_tb (phien_kiem_ke_id, thiet_bi_id)
);

-- 16. PHIEU_BAO_TRI (nối nguồn gốc từ chi_tiet_pm_id hoặc chi_tiet_kk_id)
CREATE TABLE PHIEU_BAO_TRI (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_bao_tri VARCHAR(20) NOT NULL UNIQUE,
  thiet_bi_id BIGINT NOT NULL,
  chi_tiet_pm_id BIGINT NULL,
  chi_tiet_kk_id BIGINT NULL,
  nv_lap_id BIGINT NOT NULL,
  nv_nghiem_thu_id BIGINT NULL,
  don_vi_sua_chua NVARCHAR(150) NULL,
  ngay_bat_dau DATE NOT NULL,
  ngay_hoan_thanh DATE NULL,
  noi_dung_sua_chua NVARCHAR(500) NOT NULL,
  chi_phi DECIMAL(15,2) NOT NULL DEFAULT 0.00,
  trang_thai_bao_tri ENUM('DangSua', 'HoanThanh', 'KhongSuaDuoc') NOT NULL DEFAULT 'DangSua',
  CONSTRAINT fk_bt_tb FOREIGN KEY (thiet_bi_id) REFERENCES THIET_BI(id),
  CONSTRAINT fk_bt_ctpm FOREIGN KEY (chi_tiet_pm_id) REFERENCES CHI_TIET_PHIEU_MUON(id),
  CONSTRAINT fk_bt_ctkk FOREIGN KEY (chi_tiet_kk_id) REFERENCES CHI_TIET_KIEM_KE(id),
  CONSTRAINT fk_bt_nv_lap FOREIGN KEY (nv_lap_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT fk_bt_nv_nt FOREIGN KEY (nv_nghiem_thu_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT chk_bt_chiphi CHECK (chi_phi >= 0),
  CONSTRAINT chk_bt_ngay CHECK (ngay_hoan_thanh IS NULL OR ngay_hoan_thanh >= ngay_bat_dau)
);

-- 17. THONG_BAO
CREATE TABLE THONG_BAO (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nguoi_nhan_id BIGINT NOT NULL,
  nguoi_gui_id BIGINT NULL,
  phieu_muon_id BIGINT NULL,
  loai_thong_bao ENUM('NhacHan24h', 'DonDocQuaHan', 'KetQuaDuyet', 'ViPham', 'HeThong') NOT NULL,
  kenh_gui ENUM('InApp', 'Email', 'CaHai') NOT NULL DEFAULT 'CaHai',
  tieu_de NVARCHAR(150) NOT NULL,
  noi_dung NVARCHAR(500) NOT NULL,
  da_doc BOOLEAN NOT NULL DEFAULT FALSE,
  thoi_gian_gui DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_tb_nhan FOREIGN KEY (nguoi_nhan_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT fk_tb_gui FOREIGN KEY (nguoi_gui_id) REFERENCES NGUOI_DUNG(id),
  CONSTRAINT fk_tb_pm FOREIGN KEY (phieu_muon_id) REFERENCES PHIEU_MUON(id)
);

-- 18. CAU_HINH_HE_THONG (CHỈ chứa tham số vận hành chung, không trùng CHINH_SACH_MUON)
CREATE TABLE CAU_HINH_HE_THONG (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_tham_so VARCHAR(50) NOT NULL UNIQUE,
  ten_tham_so NVARCHAR(100) NOT NULL,
  gia_tri VARCHAR(100) NOT NULL,
  don_vi_tinh NVARCHAR(50) NULL,
  mo_ta NVARCHAR(255) NULL,
  ngay_cap_nhat DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  nv_cap_nhat_id BIGINT NOT NULL,
  CONSTRAINT fk_cfg_nv FOREIGN KEY (nv_cap_nhat_id) REFERENCES NGUOI_DUNG(id)
);

-- ============================================================================
-- INDEX BỔ SUNG & VIEW THỐNG KÊ KIỂM KÊ
-- ============================================================================
CREATE INDEX idx_thietbi_mau_phong_tt ON THIET_BI (mau_tb_id, phong_kho_id, trang_thai, da_xoa);
CREATE INDEX idx_pm_tt_thoigian ON PHIEU_MUON (trang_thai_phieu, ngay_muon_du_kien, han_tra);
CREATE INDEX idx_vp_phieu_thanhtoan ON PHIEU_VI_PHAM (phieu_muon_id, da_thanh_toan);
CREATE INDEX idx_gh_phieu_tt ON YEU_CAU_GIA_HAN (phieu_muon_id, trang_thai);
CREATE INDEX idx_lstt_phieu_tg ON LICH_SU_TRANG_THAI_PHIEU (phieu_muon_id, thoi_gian_thay_doi);
CREATE INDEX idx_thongbao_nhan_tg ON THONG_BAO (nguoi_nhan_id, loai_thong_bao, thoi_gian_gui);

CREATE OR REPLACE VIEW vw_thong_ke_kiem_ke AS
SELECT
  kk.id AS phien_kiem_ke_id,
  kk.ma_kiem_ke,
  kk.phong_kho_id,
  kk.trang_thai,
  COUNT(ct.id) AS so_luong_so_sach,
  SUM(CASE WHEN ct.thoi_gian_quet IS NOT NULL THEN 1 ELSE 0 END) AS so_luong_thuc_te,
  SUM(CASE WHEN ct.thoi_gian_quet IS NOT NULL THEN 1 ELSE 0 END) - COUNT(ct.id) AS chenh_lech
FROM PHIEN_KIEM_KE kk
LEFT JOIN CHI_TIET_KIEM_KE ct ON ct.phien_kiem_ke_id = kk.id
GROUP BY kk.id, kk.ma_kiem_ke, kk.phong_kho_id, kk.trang_thai;

-- ============================================================================
-- 07 TRIGGER KIỂM SOÁT TOÀN VẸN & ĐỒNG BỘ TỰ ĐỘNG
-- ============================================================================
DELIMITER $$

-- Trigger 1: Chặn mượn trùng thời gian, kiểm tra da_xoa và ngay_tra >= ngay_giao khi gán/cập nhật CHI_TIET_PHIEU_MUON
CREATE TRIGGER trg_check_overbooking_ctpm
BEFORE INSERT ON CHI_TIET_PHIEU_MUON
FOR EACH ROW
BEGIN
  DECLARE v_start DATETIME;
  DECLARE v_end DATETIME;
  DECLARE v_giao DATETIME;
  DECLARE v_da_xoa BOOLEAN;
  DECLARE v_cnt INT DEFAULT 0;

  SELECT ngay_muon_du_kien, han_tra, ngay_giao_thuc_te
    INTO v_start, v_end, v_giao
  FROM PHIEU_MUON WHERE id = NEW.phieu_muon_id;

  IF NEW.ngay_tra_thuc_te IS NOT NULL AND v_giao IS NOT NULL AND NEW.ngay_tra_thuc_te < v_giao THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ngay tra thuc te khong duoc nho hon ngay giao thuc te';
  END IF;

  IF NEW.thiet_bi_id IS NOT NULL THEN
    SELECT da_xoa INTO v_da_xoa FROM THIET_BI WHERE id = NEW.thiet_bi_id;
    IF v_da_xoa = TRUE THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Khong the gan thiet bi da xoa mem vao phieu muon';
    END IF;

    SELECT COUNT(*) INTO v_cnt
    FROM CHI_TIET_PHIEU_MUON ct
    JOIN PHIEU_MUON pm ON pm.id = ct.phieu_muon_id
    WHERE ct.thiet_bi_id = NEW.thiet_bi_id
      AND ct.ngay_tra_thuc_te IS NULL
      AND pm.trang_thai_phieu IN ('ChoDuyet', 'DaDuyet', 'DangMuon')
      AND pm.ngay_muon_du_kien < v_end
      AND pm.han_tra > v_start;
    IF v_cnt > 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Thiet bi da bi trung lich dat trong khung gio nay';
    END IF;
  END IF;
END$$

-- Trigger 1b: Kiểm tra chống mượn trùng & ngày trả >= ngày giao khi UPDATE gán thiet_bi_id lúc xuất kho hoặc thu hồi
CREATE TRIGGER trg_check_overbooking_ctpm_upd
BEFORE UPDATE ON CHI_TIET_PHIEU_MUON
FOR EACH ROW
BEGIN
  DECLARE v_start DATETIME;
  DECLARE v_end DATETIME;
  DECLARE v_giao DATETIME;
  DECLARE v_da_xoa BOOLEAN;
  DECLARE v_cnt INT DEFAULT 0;

  SELECT ngay_muon_du_kien, han_tra, ngay_giao_thuc_te
    INTO v_start, v_end, v_giao
  FROM PHIEU_MUON WHERE id = NEW.phieu_muon_id;

  IF NEW.ngay_tra_thuc_te IS NOT NULL AND v_giao IS NOT NULL AND NEW.ngay_tra_thuc_te < v_giao THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ngay tra thuc te khong duoc nho hon ngay giao thuc te';
  END IF;

  IF NEW.thiet_bi_id IS NOT NULL AND (OLD.thiet_bi_id IS NULL OR NEW.thiet_bi_id <> OLD.thiet_bi_id) THEN
    SELECT da_xoa INTO v_da_xoa FROM THIET_BI WHERE id = NEW.thiet_bi_id;
    IF v_da_xoa = TRUE THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Khong the gan thiet bi da xoa mem vao phieu muon';
    END IF;

    SELECT COUNT(*) INTO v_cnt
    FROM CHI_TIET_PHIEU_MUON ct
    JOIN PHIEU_MUON pm ON pm.id = ct.phieu_muon_id
    WHERE ct.id <> NEW.id
      AND ct.thiet_bi_id = NEW.thiet_bi_id
      AND ct.ngay_tra_thuc_te IS NULL
      AND pm.trang_thai_phieu IN ('ChoDuyet', 'DaDuyet', 'DangMuon')
      AND pm.ngay_muon_du_kien < v_end
      AND pm.han_tra > v_start;
    IF v_cnt > 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Thiet bi da bi trung lich dat trong khung gio nay';
    END IF;
  END IF;
END$$

-- Trigger 2: Tự động ghi lịch sử trạng thái khi tạo PHIEU_MUON
CREATE TRIGGER trg_pm_log_insert
AFTER INSERT ON PHIEU_MUON
FOR EACH ROW
BEGIN
  INSERT INTO LICH_SU_TRANG_THAI_PHIEU (phieu_muon_id, trang_thai_cu, trang_thai_moi, nguoi_thuc_hien_id, ly_do)
  VALUES (NEW.id, NULL, NEW.trang_thai_phieu, NEW.nguoi_muon_id, NEW.muc_dich_su_dung);
END$$

-- Trigger 3: Tự động ghi lịch sử trạng thái khi cập nhật PHIEU_MUON.trang_thai_phieu
CREATE TRIGGER trg_pm_log_update
AFTER UPDATE ON PHIEU_MUON
FOR EACH ROW
BEGIN
  IF OLD.trang_thai_phieu <> NEW.trang_thai_phieu THEN
    INSERT INTO LICH_SU_TRANG_THAI_PHIEU (phieu_muon_id, trang_thai_cu, trang_thai_moi, nguoi_thuc_hien_id, ly_do)
    VALUES (
      NEW.id,
      OLD.trang_thai_phieu,
      NEW.trang_thai_phieu,
      COALESCE(NEW.nv_giao_id, NEW.nv_duyet_id, NEW.nguoi_muon_id),
      NEW.ly_do_tu_choi_huy
    );
  END IF;
END$$

-- Trigger 4: Đồng bộ tự động THIET_BI.trang_thai khi gán xuất kho hoặc thu hồi trên CHI_TIET_PHIEU_MUON
CREATE TRIGGER trg_ctpm_sync_thietbi
AFTER UPDATE ON CHI_TIET_PHIEU_MUON
FOR EACH ROW
BEGIN
  IF NEW.thiet_bi_id IS NOT NULL AND OLD.thiet_bi_id IS NULL AND NEW.ngay_tra_thuc_te IS NULL THEN
    UPDATE THIET_BI SET trang_thai = 'DangMuon' WHERE id = NEW.thiet_bi_id;
  ELSEIF NEW.thiet_bi_id IS NOT NULL AND OLD.ngay_tra_thuc_te IS NULL AND NEW.ngay_tra_thuc_te IS NOT NULL THEN
    UPDATE THIET_BI
    SET trang_thai = CASE NEW.tinh_trang_khi_tra
      WHEN 'Tot' THEN 'SanSang'
      WHEN 'Mat' THEN 'DaMat'
      ELSE 'HongChoBaoTri'
    END
    WHERE id = NEW.thiet_bi_id;
  END IF;
END$$

-- Trigger 5: Chặn sửa/xóa CHI_TIET_KIEM_KE sau khi PHIEN_KIEM_KE đã chuyển DaChot (READ-ONLY)
CREATE TRIGGER trg_kk_lock_immutable
BEFORE UPDATE ON CHI_TIET_KIEM_KE
FOR EACH ROW
BEGIN
  DECLARE v_tt VARCHAR(30);
  SELECT trang_thai INTO v_tt FROM PHIEN_KIEM_KE WHERE id = OLD.phien_kiem_ke_id;
  IF v_tt = 'DaChot' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Phien kiem ke da chot so READ-ONLY, khong the chinh sua';
  END IF;
END$$

-- Trigger 6: Đảm bảo nv_cap_nhat_id trên CHINH_SACH_MUON có vai trò QuanTriVien
CREATE TRIGGER trg_validate_staff_role
BEFORE UPDATE ON CHINH_SACH_MUON
FOR EACH ROW
BEGIN
  DECLARE v_role VARCHAR(50);
  SELECT vt.ten_vai_tro INTO v_role
  FROM TAI_KHOAN tk JOIN VAI_TRO vt ON vt.id = tk.vai_tro_id
  WHERE tk.nguoi_dung_id = NEW.nv_cap_nhat_id AND tk.trang_thai = TRUE
  LIMIT 1;
  IF v_role IS NULL OR v_role <> 'QuanTriVien' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Chi QuanTriVien moi co quyen cap nhat CHINH_SACH_MUON';
  END IF;
END$$

DELIMITER ;
