package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.LoaiViPham;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "PHIEU_VI_PHAM")
public class PhieuViPham {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_vi_pham", nullable = false, unique = true, length = 20)
    private String maViPham;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_muon_id", nullable = false)
    private PhieuMuon phieuMuon;

    // Composite FK (phieu_muon_id, chi_tiet_pm_id) được bảo vệ ở tầng MySQL
    @Column(name = "chi_tiet_pm_id")
    private Long chiTietPmId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_lap_id", nullable = false)
    private NguoiDung nvLap;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_vi_pham", nullable = false)
    private LoaiViPham loaiViPham;

    @Column(name = "mo_ta", nullable = false, length = 500)
    private String moTa;

    @Column(name = "so_ngay_tre", nullable = false)
    private Integer soNgayTre = 0;

    @Column(name = "tien_phat_tre", nullable = false, precision = 15, scale = 2)
    private BigDecimal tienPhatTre = BigDecimal.ZERO;

    @Column(name = "chi_phi_den_bu", nullable = false, precision = 15, scale = 2)
    private BigDecimal chiPhiDenBu = BigDecimal.ZERO;

    @Column(name = "tong_tien_phat", precision = 15, scale = 2, insertable = false, updatable = false)
    private BigDecimal tongTienPhat;

    @Column(name = "da_thanh_toan", nullable = false)
    private Boolean daThanhToan = false;

    @Column(name = "ngay_lap", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayLap;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_thu_id")
    private NguoiDung nvThu;

    @Column(name = "ngay_thanh_toan")
    private LocalDateTime ngayThanhToan;

    public Long getId() { return id; }

    // Dòng null áp dụng cho cả phiếu. Biên bản đã thu tiền vẫn giữ nguyên hiệu lực.
    public boolean overlapsLateFee(Long detailId) {
        boolean includesLateFee = loaiViPham == LoaiViPham.TreHan || tienPhatTre.signum() > 0;
        return includesLateFee && (chiTietPmId == null || detailId == null || chiTietPmId.equals(detailId));
    }

    public String getMaViPham() { return maViPham; }
    public void setMaViPham(String maViPham) { this.maViPham = maViPham; }
    public PhieuMuon getPhieuMuon() { return phieuMuon; }
    public void setPhieuMuon(PhieuMuon phieuMuon) { this.phieuMuon = phieuMuon; }
    public Long getChiTietPmId() { return chiTietPmId; }
    public void setChiTietPmId(Long chiTietPmId) { this.chiTietPmId = chiTietPmId; }
    public NguoiDung getNvLap() { return nvLap; }
    public void setNvLap(NguoiDung nvLap) { this.nvLap = nvLap; }
    public LoaiViPham getLoaiViPham() { return loaiViPham; }
    public void setLoaiViPham(LoaiViPham loaiViPham) { this.loaiViPham = loaiViPham; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public Integer getSoNgayTre() { return soNgayTre; }
    public void setSoNgayTre(Integer soNgayTre) { this.soNgayTre = soNgayTre; }
    public BigDecimal getTienPhatTre() { return tienPhatTre; }
    public void setTienPhatTre(BigDecimal tienPhatTre) { this.tienPhatTre = tienPhatTre; }
    public BigDecimal getChiPhiDenBu() { return chiPhiDenBu; }
    public void setChiPhiDenBu(BigDecimal chiPhiDenBu) { this.chiPhiDenBu = chiPhiDenBu; }
    public BigDecimal getTongTienPhat() { return tongTienPhat; }
    public Boolean getDaThanhToan() { return daThanhToan; }
    public void setDaThanhToan(Boolean daThanhToan) { this.daThanhToan = daThanhToan; }
    public LocalDateTime getNgayLap() { return ngayLap; }
    public NguoiDung getNvThu() { return nvThu; }
    public void setNvThu(NguoiDung nvThu) { this.nvThu = nvThu; }
    public LocalDateTime getNgayThanhToan() { return ngayThanhToan; }
    public void setNgayThanhToan(LocalDateTime ngayThanhToan) { this.ngayThanhToan = ngayThanhToan; }
}
