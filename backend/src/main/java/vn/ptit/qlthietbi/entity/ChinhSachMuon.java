package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.LoaiNguoiMuon;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "CHINH_SACH_MUON")
public class ChinhSachMuon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_nguoi_muon", nullable = false, unique = true)
    private LoaiNguoiMuon loaiNguoiMuon;

    @Column(name = "so_tb_toi_da", nullable = false)
    private Integer soTbToiDa;

    @Column(name = "so_ngay_muon_toi_da", nullable = false)
    private Integer soNgayMuonToiDa;

    @Column(name = "so_lan_gia_han_toi_da", nullable = false)
    private Integer soLanGiaHanToiDa;

    @Column(name = "so_ngay_gia_han_toi_da", nullable = false)
    private Integer soNgayGiaHanToiDa;

    @Column(name = "don_gia_phat_tre", nullable = false, precision = 15, scale = 2)
    private BigDecimal donGiaPhatTre;

    @Column(name = "gio_tu_dong_huy", nullable = false)
    private Integer gioTuDongHuy;

    @Column(name = "ngay_cap_nhat", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayCapNhat;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_cap_nhat_id", nullable = false)
    private NguoiDung nvCapNhat;

    // TODO: Bổ sung đầy đủ getter/setter khi cài đặt U18
    public Long getId() { return id; }
    public LoaiNguoiMuon getLoaiNguoiMuon() { return loaiNguoiMuon; }
    public Integer getSoTbToiDa() { return soTbToiDa; }
    public void setSoTbToiDa(Integer soTbToiDa) { this.soTbToiDa = soTbToiDa; }
    public Integer getSoNgayMuonToiDa() { return soNgayMuonToiDa; }
    public void setSoNgayMuonToiDa(Integer soNgayMuonToiDa) { this.soNgayMuonToiDa = soNgayMuonToiDa; }
    public Integer getSoLanGiaHanToiDa() { return soLanGiaHanToiDa; }
    public void setSoLanGiaHanToiDa(Integer soLanGiaHanToiDa) { this.soLanGiaHanToiDa = soLanGiaHanToiDa; }
    public Integer getSoNgayGiaHanToiDa() { return soNgayGiaHanToiDa; }
    public void setSoNgayGiaHanToiDa(Integer soNgayGiaHanToiDa) { this.soNgayGiaHanToiDa = soNgayGiaHanToiDa; }
    public BigDecimal getDonGiaPhatTre() { return donGiaPhatTre; }
    public void setDonGiaPhatTre(BigDecimal donGiaPhatTre) { this.donGiaPhatTre = donGiaPhatTre; }
    public Integer getGioTuDongHuy() { return gioTuDongHuy; }
    public void setGioTuDongHuy(Integer gioTuDongHuy) { this.gioTuDongHuy = gioTuDongHuy; }
    public LocalDateTime getNgayCapNhat() { return ngayCapNhat; }
    public NguoiDung getNvCapNhat() { return nvCapNhat; }
    public void setNvCapNhat(NguoiDung nvCapNhat) { this.nvCapNhat = nvCapNhat; }
}
