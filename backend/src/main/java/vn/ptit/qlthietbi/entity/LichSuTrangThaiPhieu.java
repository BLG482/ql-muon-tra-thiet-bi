package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon;
import java.time.LocalDateTime;

@Entity
@Table(name = "LICH_SU_TRANG_THAI_PHIEU")
public class LichSuTrangThaiPhieu {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_muon_id", nullable = false)
    private PhieuMuon phieuMuon;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_cu")
    private TrangThaiPhieuMuon trangThaiCu;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_moi", nullable = false)
    private TrangThaiPhieuMuon trangThaiMoi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_thuc_hien_id")
    private NguoiDung nguoiThucHien;

    @Column(name = "ly_do")
    private String lyDo;

    @Column(name = "thoi_gian_thay_doi", nullable = false, insertable = false, updatable = false)
    private LocalDateTime thoiGianThayDoi;

    public Long getId() { return id; }
    public PhieuMuon getPhieuMuon() { return phieuMuon; }
    public TrangThaiPhieuMuon getTrangThaiCu() { return trangThaiCu; }
    public TrangThaiPhieuMuon getTrangThaiMoi() { return trangThaiMoi; }
    public NguoiDung getNguoiThucHien() { return nguoiThucHien; }
    public String getLyDo() { return lyDo; }
    public LocalDateTime getThoiGianThayDoi() { return thoiGianThayDoi; }
}
