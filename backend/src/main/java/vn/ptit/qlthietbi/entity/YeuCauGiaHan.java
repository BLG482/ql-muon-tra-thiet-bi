package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.TrangThaiGiaHan;
import java.time.LocalDateTime;

@Entity
@Table(name = "YEU_CAU_GIA_HAN")
public class YeuCauGiaHan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_muon_id", nullable = false)
    private PhieuMuon phieuMuon;

    @Column(name = "han_tra_cu", nullable = false)
    private LocalDateTime hanTraCu;

    @Column(name = "han_tra_de_xuat", nullable = false)
    private LocalDateTime hanTraDeXuat;

    @Column(name = "ly_do_gia_han", nullable = false)
    private String lyDoGiaHan;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false)
    private TrangThaiGiaHan trangThai = TrangThaiGiaHan.ChoDuyet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_duyet_id")
    private NguoiDung nvDuyet;

    @Column(name = "ly_do_tu_choi")
    private String lyDoTuChoi;

    @Column(name = "ngay_yeu_cau", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayYeuCau;

    @Column(name = "ngay_duyet")
    private LocalDateTime ngayDuyet;

    public Long getId() { return id; }
    public PhieuMuon getPhieuMuon() { return phieuMuon; }
    public void setPhieuMuon(PhieuMuon phieuMuon) { this.phieuMuon = phieuMuon; }
    public LocalDateTime getHanTraCu() { return hanTraCu; }
    public void setHanTraCu(LocalDateTime hanTraCu) { this.hanTraCu = hanTraCu; }
    public LocalDateTime getHanTraDeXuat() { return hanTraDeXuat; }
    public void setHanTraDeXuat(LocalDateTime hanTraDeXuat) { this.hanTraDeXuat = hanTraDeXuat; }
    public String getLyDoGiaHan() { return lyDoGiaHan; }
    public void setLyDoGiaHan(String lyDoGiaHan) { this.lyDoGiaHan = lyDoGiaHan; }
    public TrangThaiGiaHan getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiGiaHan trangThai) { this.trangThai = trangThai; }
    public NguoiDung getNvDuyet() { return nvDuyet; }
    public void setNvDuyet(NguoiDung nvDuyet) { this.nvDuyet = nvDuyet; }
    public String getLyDoTuChoi() { return lyDoTuChoi; }
    public void setLyDoTuChoi(String lyDoTuChoi) { this.lyDoTuChoi = lyDoTuChoi; }
    public LocalDateTime getNgayYeuCau() { return ngayYeuCau; }
    public LocalDateTime getNgayDuyet() { return ngayDuyet; }
    public void setNgayDuyet(LocalDateTime ngayDuyet) { this.ngayDuyet = ngayDuyet; }
}
