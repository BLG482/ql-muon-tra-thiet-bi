package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "MAU_THIET_BI")
public class MauThietBi {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_mau_tb", nullable = false, unique = true, length = 20)
    private String maMauTb;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "danh_muc_id", nullable = false)
    private DanhMucThietBi danhMuc;

    @Column(name = "ten_mau_tb", nullable = false, length = 150)
    private String tenMauTb;

    @Column(name = "hang_san_xuat", nullable = false, length = 100)
    private String hangSanXuat;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(name = "thong_so_ky_thuat", length = 1000)
    private String thongSoKyThuat;

    @Column(name = "phu_kien_kem_theo", length = 500)
    private String phuKienKemTheo;

    @Column(name = "nguyen_gia_mac_dinh", nullable = false, precision = 15, scale = 2)
    private BigDecimal nguyenGiaMacDinh;

    @Column(name = "hinh_anh_url")
    private String hinhAnhUrl;

    @Column(name = "ngay_tao", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayTao;

    public Long getId() { return id; }
    public String getMaMauTb() { return maMauTb; }
    public void setMaMauTb(String maMauTb) { this.maMauTb = maMauTb; }
    public DanhMucThietBi getDanhMuc() { return danhMuc; }
    public void setDanhMuc(DanhMucThietBi danhMuc) { this.danhMuc = danhMuc; }
    public String getTenMauTb() { return tenMauTb; }
    public void setTenMauTb(String tenMauTb) { this.tenMauTb = tenMauTb; }
    public String getHangSanXuat() { return hangSanXuat; }
    public void setHangSanXuat(String hangSanXuat) { this.hangSanXuat = hangSanXuat; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getThongSoKyThuat() { return thongSoKyThuat; }
    public void setThongSoKyThuat(String thongSoKyThuat) { this.thongSoKyThuat = thongSoKyThuat; }
    public String getPhuKienKemTheo() { return phuKienKemTheo; }
    public void setPhuKienKemTheo(String phuKienKemTheo) { this.phuKienKemTheo = phuKienKemTheo; }
    public BigDecimal getNguyenGiaMacDinh() { return nguyenGiaMacDinh; }
    public void setNguyenGiaMacDinh(BigDecimal nguyenGiaMacDinh) { this.nguyenGiaMacDinh = nguyenGiaMacDinh; }
    public String getHinhAnhUrl() { return hinhAnhUrl; }
    public void setHinhAnhUrl(String hinhAnhUrl) { this.hinhAnhUrl = hinhAnhUrl; }
}
