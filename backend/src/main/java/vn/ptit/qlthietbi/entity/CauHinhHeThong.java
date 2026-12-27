package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "CAU_HINH_HE_THONG")
public class CauHinhHeThong {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_tham_so", nullable = false, unique = true, length = 50)
    private String maThamSo;

    @Column(name = "ten_tham_so", nullable = false, length = 100)
    private String tenThamSo;

    @Column(name = "gia_tri", nullable = false, length = 100)
    private String giaTri;

    @Column(name = "don_vi_tinh", length = 50)
    private String donViTinh;

    @Column(name = "mo_ta")
    private String moTa;

    @Column(name = "ngay_cap_nhat", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayCapNhat;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_cap_nhat_id", nullable = false)
    private NguoiDung nvCapNhat;

    public Long getId() { return id; }
    public String getMaThamSo() { return maThamSo; }
    public String getTenThamSo() { return tenThamSo; }
    public String getGiaTri() { return giaTri; }
    public void setGiaTri(String giaTri) { this.giaTri = giaTri; }
    public String getDonViTinh() { return donViTinh; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public LocalDateTime getNgayCapNhat() { return ngayCapNhat; }
    public NguoiDung getNvCapNhat() { return nvCapNhat; }
    public void setNvCapNhat(NguoiDung nvCapNhat) { this.nvCapNhat = nvCapNhat; }
}
