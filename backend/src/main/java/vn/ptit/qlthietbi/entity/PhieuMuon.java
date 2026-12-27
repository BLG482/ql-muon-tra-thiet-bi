package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon;
import java.time.LocalDateTime;

@Entity
@Table(name = "PHIEU_MUON")
public class PhieuMuon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_phieu", nullable = false, unique = true, length = 20)
    private String maPhieu;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_muon_id", nullable = false)
    private NguoiDung nguoiMuon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_duyet_id")
    private NguoiDung nvDuyet;

    @Column(name = "ngay_duyet")
    private LocalDateTime ngayDuyet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nv_giao_id")
    private NguoiDung nvGiao;

    @Column(name = "ngay_tao", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_muon_du_kien", nullable = false)
    private LocalDateTime ngayMuonDuKien;

    @Column(name = "han_tra", nullable = false)
    private LocalDateTime hanTra;

    @Column(name = "ngay_giao_thuc_te")
    private LocalDateTime ngayGiaoThucTe;

    @Column(name = "muc_dich_su_dung", nullable = false)
    private String mucDichSuDung;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_phieu", nullable = false)
    private TrangThaiPhieuMuon trangThaiPhieu = TrangThaiPhieuMuon.ChoDuyet;

    @Column(name = "ly_do_tu_choi_huy")
    private String lyDoTuChoiHuy;

    public Long getId() { return id; }
    public String getMaPhieu() { return maPhieu; }
    public void setMaPhieu(String maPhieu) { this.maPhieu = maPhieu; }
    public NguoiDung getNguoiMuon() { return nguoiMuon; }
    public void setNguoiMuon(NguoiDung nguoiMuon) { this.nguoiMuon = nguoiMuon; }
    public NguoiDung getNvDuyet() { return nvDuyet; }
    public void setNvDuyet(NguoiDung nvDuyet) { this.nvDuyet = nvDuyet; }
    public LocalDateTime getNgayDuyet() { return ngayDuyet; }
    public void setNgayDuyet(LocalDateTime ngayDuyet) { this.ngayDuyet = ngayDuyet; }
    public NguoiDung getNvGiao() { return nvGiao; }
    public void setNvGiao(NguoiDung nvGiao) { this.nvGiao = nvGiao; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public LocalDateTime getNgayMuonDuKien() { return ngayMuonDuKien; }
    public void setNgayMuonDuKien(LocalDateTime ngayMuonDuKien) { this.ngayMuonDuKien = ngayMuonDuKien; }
    public LocalDateTime getHanTra() { return hanTra; }
    public void setHanTra(LocalDateTime hanTra) { this.hanTra = hanTra; }
    public LocalDateTime getNgayGiaoThucTe() { return ngayGiaoThucTe; }
    public void setNgayGiaoThucTe(LocalDateTime ngayGiaoThucTe) { this.ngayGiaoThucTe = ngayGiaoThucTe; }
    public String getMucDichSuDung() { return mucDichSuDung; }
    public void setMucDichSuDung(String mucDichSuDung) { this.mucDichSuDung = mucDichSuDung; }
    public TrangThaiPhieuMuon getTrangThaiPhieu() { return trangThaiPhieu; }
    public void setTrangThaiPhieu(TrangThaiPhieuMuon trangThaiPhieu) { this.trangThaiPhieu = trangThaiPhieu; }
    public String getLyDoTuChoiHuy() { return lyDoTuChoiHuy; }
    public void setLyDoTuChoiHuy(String lyDoTuChoiHuy) { this.lyDoTuChoiHuy = lyDoTuChoiHuy; }
}
