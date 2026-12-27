package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.TrangThaiBaoTri;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "PHIEU_BAO_TRI")
public class PhieuBaoTri {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_bao_tri", nullable = false, unique = true, length = 20)
    private String maBaoTri;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "thiet_bi_id", nullable = false)
    private ThietBi thietBi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chi_tiet_pm_id")
    private ChiTietPhieuMuon chiTietPm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chi_tiet_kk_id")
    private ChiTietKiemKe chiTietKk;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_lap_id", nullable = false)
    private NguoiDung nvLap;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_nghiem_thu_id")
    private NguoiDung nvNghiemThu;

    @Column(name = "don_vi_sua_chua", length = 150)
    private String donViSuaChua;

    @Column(name = "ngay_bat_dau", nullable = false)
    private LocalDate ngayBatDau;

    @Column(name = "ngay_hoan_thanh")
    private LocalDate ngayHoanThanh;

    @Column(name = "noi_dung_sua_chua", nullable = false, length = 500)
    private String noiDungSuaChua;

    @Column(name = "chi_phi", nullable = false, precision = 15, scale = 2)
    private BigDecimal chiPhi = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_bao_tri", nullable = false)
    private TrangThaiBaoTri trangThaiBaoTri = TrangThaiBaoTri.DangSua;

    public Long getId() { return id; }
    public String getMaBaoTri() { return maBaoTri; }
    public void setMaBaoTri(String maBaoTri) { this.maBaoTri = maBaoTri; }
    public ThietBi getThietBi() { return thietBi; }
    public void setThietBi(ThietBi thietBi) { this.thietBi = thietBi; }
    public ChiTietPhieuMuon getChiTietPm() { return chiTietPm; }
    public void setChiTietPm(ChiTietPhieuMuon chiTietPm) { this.chiTietPm = chiTietPm; }
    public ChiTietKiemKe getChiTietKk() { return chiTietKk; }
    public void setChiTietKk(ChiTietKiemKe chiTietKk) { this.chiTietKk = chiTietKk; }
    public NguoiDung getNvLap() { return nvLap; }
    public void setNvLap(NguoiDung nvLap) { this.nvLap = nvLap; }
    public NguoiDung getNvNghiemThu() { return nvNghiemThu; }
    public void setNvNghiemThu(NguoiDung nvNghiemThu) { this.nvNghiemThu = nvNghiemThu; }
    public String getDonViSuaChua() { return donViSuaChua; }
    public void setDonViSuaChua(String donViSuaChua) { this.donViSuaChua = donViSuaChua; }
    public LocalDate getNgayBatDau() { return ngayBatDau; }
    public void setNgayBatDau(LocalDate ngayBatDau) { this.ngayBatDau = ngayBatDau; }
    public LocalDate getNgayHoanThanh() { return ngayHoanThanh; }
    public void setNgayHoanThanh(LocalDate ngayHoanThanh) { this.ngayHoanThanh = ngayHoanThanh; }
    public String getNoiDungSuaChua() { return noiDungSuaChua; }
    public void setNoiDungSuaChua(String noiDungSuaChua) { this.noiDungSuaChua = noiDungSuaChua; }
    public BigDecimal getChiPhi() { return chiPhi; }
    public void setChiPhi(BigDecimal chiPhi) { this.chiPhi = chiPhi; }
    public TrangThaiBaoTri getTrangThaiBaoTri() { return trangThaiBaoTri; }
    public void setTrangThaiBaoTri(TrangThaiBaoTri trangThaiBaoTri) { this.trangThaiBaoTri = trangThaiBaoTri; }
}
