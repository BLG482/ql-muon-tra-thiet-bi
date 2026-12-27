package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.LoaiNguoiMuon;
import java.time.LocalDateTime;

@Entity
@Table(name = "NGUOI_DUNG")
public class NguoiDung {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_nguoi_dung", nullable = false, unique = true, length = 20)
    private String maNguoiDung;

    @Column(name = "ho_ten", nullable = false, length = 100)
    private String hoTen;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "so_dien_thoai", nullable = false, length = 15)
    private String soDienThoai;

    @Column(name = "don_vi_khoa", length = 100)
    private String donViKhoa;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_nguoi_muon")
    private LoaiNguoiMuon loaiNguoiMuon;

    @Column(name = "da_xoa", nullable = false)
    private Boolean daXoa = false;

    @Column(name = "ngay_xoa")
    private LocalDateTime ngayXoa;

    @Column(name = "ngay_tao", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_cap_nhat", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayCapNhat;

    public Long getId() { return id; }
    public String getMaNguoiDung() { return maNguoiDung; }
    public void setMaNguoiDung(String maNguoiDung) { this.maNguoiDung = maNguoiDung; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }
    public String getDonViKhoa() { return donViKhoa; }
    public void setDonViKhoa(String donViKhoa) { this.donViKhoa = donViKhoa; }
    public LoaiNguoiMuon getLoaiNguoiMuon() { return loaiNguoiMuon; }
    public void setLoaiNguoiMuon(LoaiNguoiMuon loaiNguoiMuon) { this.loaiNguoiMuon = loaiNguoiMuon; }
    public Boolean getDaXoa() { return daXoa; }
    public void setDaXoa(Boolean daXoa) { this.daXoa = daXoa; }
    public LocalDateTime getNgayXoa() { return ngayXoa; }
    public void setNgayXoa(LocalDateTime ngayXoa) { this.ngayXoa = ngayXoa; }
}
