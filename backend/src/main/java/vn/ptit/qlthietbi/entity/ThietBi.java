package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.TrangThaiThietBi;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "THIET_BI")
public class ThietBi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_thiet_bi", nullable = false, unique = true, length = 20)
    private String maThietBi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mau_tb_id", nullable = false)
    private MauThietBi mauThietBi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phong_kho_id", nullable = false)
    private PhongKho phongKho;

    @Column(name = "so_serial", nullable = false, unique = true, length = 50)
    private String soSerial;

    @Column(name = "ma_qr", nullable = false, unique = true, length = 100)
    private String maQr;

    @Column(name = "ngay_nhap", nullable = false)
    private LocalDate ngayNhap;

    @Column(name = "gia_tri", nullable = false, precision = 15, scale = 2)
    private BigDecimal giaTri;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false)
    private TrangThaiThietBi trangThai = TrangThaiThietBi.SanSang;

    @Column(name = "ghi_chu")
    private String ghiChu;

    @Column(name = "da_xoa", nullable = false)
    private Boolean daXoa = false;

    @Column(name = "ngay_xoa")
    private LocalDateTime ngayXoa;

    @Column(name = "ngay_cap_nhat", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayCapNhat;

    public Long getId() { return id; }
    public String getMaThietBi() { return maThietBi; }
    public void setMaThietBi(String maThietBi) { this.maThietBi = maThietBi; }
    public MauThietBi getMauThietBi() { return mauThietBi; }
    public void setMauThietBi(MauThietBi mauThietBi) { this.mauThietBi = mauThietBi; }
    public PhongKho getPhongKho() { return phongKho; }
    public void setPhongKho(PhongKho phongKho) { this.phongKho = phongKho; }
    public String getSoSerial() { return soSerial; }
    public void setSoSerial(String soSerial) { this.soSerial = soSerial; }
    public String getMaQr() { return maQr; }
    public void setMaQr(String maQr) { this.maQr = maQr; }
    public LocalDate getNgayNhap() { return ngayNhap; }
    public void setNgayNhap(LocalDate ngayNhap) { this.ngayNhap = ngayNhap; }
    public BigDecimal getGiaTri() { return giaTri; }
    public void setGiaTri(BigDecimal giaTri) { this.giaTri = giaTri; }
    public TrangThaiThietBi getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiThietBi trangThai) { this.trangThai = trangThai; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
    public Boolean getDaXoa() { return daXoa; }
    public void setDaXoa(Boolean daXoa) { this.daXoa = daXoa; }
    public LocalDateTime getNgayXoa() { return ngayXoa; }
    public void setNgayXoa(LocalDateTime ngayXoa) { this.ngayXoa = ngayXoa; }
    public LocalDateTime getNgayCapNhat() { return ngayCapNhat; }
}
