package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "PHONG_KHO")
public class PhongKho {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_phong", nullable = false, unique = true, length = 20)
    private String maPhong;

    @Column(name = "ten_phong", nullable = false, unique = true, length = 100)
    private String tenPhong;

    @Column(name = "vi_tri", nullable = false, length = 150)
    private String viTri;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_phu_trach_id")
    private NguoiDung nvPhuTrach;

    @Column(name = "mo_ta")
    private String moTa;

    public Long getId() { return id; }
    public String getMaPhong() { return maPhong; }
    public void setMaPhong(String maPhong) { this.maPhong = maPhong; }
    public String getTenPhong() { return tenPhong; }
    public void setTenPhong(String tenPhong) { this.tenPhong = tenPhong; }
    public String getViTri() { return viTri; }
    public void setViTri(String viTri) { this.viTri = viTri; }
    public NguoiDung getNvPhuTrach() { return nvPhuTrach; }
    public void setNvPhuTrach(NguoiDung nvPhuTrach) { this.nvPhuTrach = nvPhuTrach; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
}
