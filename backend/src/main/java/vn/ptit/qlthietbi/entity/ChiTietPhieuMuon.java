package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.TinhTrangKhiTra;
import java.time.LocalDateTime;

@Entity
@Table(name = "CHI_TIET_PHIEU_MUON")
public class ChiTietPhieuMuon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_muon_id", nullable = false)
    private PhieuMuon phieuMuon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mau_tb_id", nullable = false)
    private MauThietBi mauThietBi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "thiet_bi_id")
    private ThietBi thietBi;

    // Cột sinh STORED dùng cho Filtered Unique Index chống giữ trùng thiết bị
    @Column(name = "thiet_bi_dang_giu_key", insertable = false, updatable = false)
    private Long thietBiDangGiuKey;

    @Column(name = "tinh_trang_khi_giao", length = 100)
    private String tinhTrangKhiGiao;

    @Column(name = "ngay_tra_thuc_te")
    private LocalDateTime ngayTraThucTe;

    @Enumerated(EnumType.STRING)
    @Column(name = "tinh_trang_khi_tra")
    private TinhTrangKhiTra tinhTrangKhiTra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_nhan_tra_id")
    private NguoiDung nvNhanTra;

    @Column(name = "ghi_chu")
    private String ghiChu;

    public Long getId() { return id; }
    public PhieuMuon getPhieuMuon() { return phieuMuon; }
    public void setPhieuMuon(PhieuMuon phieuMuon) { this.phieuMuon = phieuMuon; }
    public MauThietBi getMauThietBi() { return mauThietBi; }
    public void setMauThietBi(MauThietBi mauThietBi) { this.mauThietBi = mauThietBi; }
    public ThietBi getThietBi() { return thietBi; }
    public void setThietBi(ThietBi thietBi) { this.thietBi = thietBi; }
    public Long getThietBiDangGiuKey() { return thietBiDangGiuKey; }
    public String getTinhTrangKhiGiao() { return tinhTrangKhiGiao; }
    public void setTinhTrangKhiGiao(String tinhTrangKhiGiao) { this.tinhTrangKhiGiao = tinhTrangKhiGiao; }
    public LocalDateTime getNgayTraThucTe() { return ngayTraThucTe; }
    public void setNgayTraThucTe(LocalDateTime ngayTraThucTe) { this.ngayTraThucTe = ngayTraThucTe; }
    public TinhTrangKhiTra getTinhTrangKhiTra() { return tinhTrangKhiTra; }
    public void setTinhTrangKhiTra(TinhTrangKhiTra tinhTrangKhiTra) { this.tinhTrangKhiTra = tinhTrangKhiTra; }
    public NguoiDung getNvNhanTra() { return nvNhanTra; }
    public void setNvNhanTra(NguoiDung nvNhanTra) { this.nvNhanTra = nvNhanTra; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
