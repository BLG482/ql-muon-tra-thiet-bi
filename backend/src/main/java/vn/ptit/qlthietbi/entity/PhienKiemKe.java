package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.TrangThaiKiemKe;
import java.time.LocalDateTime;

@Entity
@Table(name = "PHIEN_KIEM_KE")
public class PhienKiemKe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_kiem_ke", nullable = false, unique = true, length = 20)
    private String maKiemKe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phong_kho_id", nullable = false)
    private PhongKho phongKho;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_thuc_hien_id", nullable = false)
    private NguoiDung nvThucHien;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false)
    private TrangThaiKiemKe trangThai = TrangThaiKiemKe.DangKiemKe;

    @Column(name = "phong_dang_kiem_ke_key", insertable = false, updatable = false)
    private Long phongDangKiemKeKey;

    @Column(name = "ngay_kiem_ke", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayKiemKe;

    @Column(name = "ngay_chot")
    private LocalDateTime ngayChot;

    @Column(name = "ghi_chu", length = 500)
    private String ghiChu;

    public Long getId() { return id; }
    public String getMaKiemKe() { return maKiemKe; }
    public void setMaKiemKe(String maKiemKe) { this.maKiemKe = maKiemKe; }
    public PhongKho getPhongKho() { return phongKho; }
    public void setPhongKho(PhongKho phongKho) { this.phongKho = phongKho; }
    public NguoiDung getNvThucHien() { return nvThucHien; }
    public void setNvThucHien(NguoiDung nvThucHien) { this.nvThucHien = nvThucHien; }
    public TrangThaiKiemKe getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiKiemKe trangThai) { this.trangThai = trangThai; }
    public Long getPhongDangKiemKeKey() { return phongDangKiemKeKey; }
    public LocalDateTime getNgayKiemKe() { return ngayKiemKe; }
    public LocalDateTime getNgayChot() { return ngayChot; }
    public void setNgayChot(LocalDateTime ngayChot) { this.ngayChot = ngayChot; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
