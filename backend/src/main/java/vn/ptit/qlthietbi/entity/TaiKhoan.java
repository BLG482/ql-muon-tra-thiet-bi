package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "TAI_KHOAN")
public class TaiKhoan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_dung_id", nullable = false, unique = true)
    private NguoiDung nguoiDung;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "vai_tro_id", nullable = false)
    private VaiTro vaiTro;

    @Column(name = "ten_dang_nhap", nullable = false, unique = true, length = 50)
    private String tenDangNhap;

    @Column(name = "mat_khau", nullable = false)
    private String matKhau;

    @Column(name = "trang_thai", nullable = false)
    private Boolean trangThai = true;

    @Column(name = "so_lan_sai_mat_khau", nullable = false)
    private Integer soLanSaiMatKhau = 0;

    @Column(name = "thoi_gian_khoa_den")
    private LocalDateTime thoiGianKhoaDen;

    @Column(name = "bat_buoc_doi_mat_khau", nullable = false)
    private Boolean batBuocDoiMatKhau = false;

    @Column(name = "lan_dang_nhap_cuoi")
    private LocalDateTime lanDangNhapCuoi;

    public Long getId() { return id; }
    public NguoiDung getNguoiDung() { return nguoiDung; }
    public void setNguoiDung(NguoiDung nguoiDung) { this.nguoiDung = nguoiDung; }
    public VaiTro getVaiTro() { return vaiTro; }
    public void setVaiTro(VaiTro vaiTro) { this.vaiTro = vaiTro; }
    public String getTenDangNhap() { return tenDangNhap; }
    public void setTenDangNhap(String tenDangNhap) { this.tenDangNhap = tenDangNhap; }
    public String getMatKhau() { return matKhau; }
    public void setMatKhau(String matKhau) { this.matKhau = matKhau; }
    public Boolean getTrangThai() { return trangThai; }
    public void setTrangThai(Boolean trangThai) { this.trangThai = trangThai; }
    public Integer getSoLanSaiMatKhau() { return soLanSaiMatKhau; }
    public void setSoLanSaiMatKhau(Integer soLanSaiMatKhau) { this.soLanSaiMatKhau = soLanSaiMatKhau; }
    public LocalDateTime getThoiGianKhoaDen() { return thoiGianKhoaDen; }
    public void setThoiGianKhoaDen(LocalDateTime thoiGianKhoaDen) { this.thoiGianKhoaDen = thoiGianKhoaDen; }
    public Boolean getBatBuocDoiMatKhau() { return batBuocDoiMatKhau; }
    public void setBatBuocDoiMatKhau(Boolean batBuocDoiMatKhau) { this.batBuocDoiMatKhau = batBuocDoiMatKhau; }
    public LocalDateTime getLanDangNhapCuoi() { return lanDangNhapCuoi; }
    public void setLanDangNhapCuoi(LocalDateTime lanDangNhapCuoi) { this.lanDangNhapCuoi = lanDangNhapCuoi; }
}
