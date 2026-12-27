package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.KenhGui;
import vn.ptit.qlthietbi.common.enums.LoaiThongBao;
import java.time.LocalDateTime;

@Entity
@Table(name = "THONG_BAO")
public class ThongBao {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_nhan_id", nullable = false)
    private NguoiDung nguoiNhan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_gui_id")
    private NguoiDung nguoiGui;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_muon_id")
    private PhieuMuon phieuMuon;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_thong_bao", nullable = false)
    private LoaiThongBao loaiThongBao;

    @Enumerated(EnumType.STRING)
    @Column(name = "kenh_gui", nullable = false)
    private KenhGui kenhGui = KenhGui.CaHai;

    @Column(name = "tieu_de", nullable = false, length = 150)
    private String tieuDe;

    @Column(name = "noi_dung", nullable = false, length = 500)
    private String noiDung;

    @Column(name = "da_doc", nullable = false)
    private Boolean daDoc = false;

    @Column(name = "thoi_gian_gui", nullable = false, insertable = false, updatable = false)
    private LocalDateTime thoiGianGui;

    public Long getId() { return id; }
    public NguoiDung getNguoiNhan() { return nguoiNhan; }
    public void setNguoiNhan(NguoiDung nguoiNhan) { this.nguoiNhan = nguoiNhan; }
    public NguoiDung getNguoiGui() { return nguoiGui; }
    public void setNguoiGui(NguoiDung nguoiGui) { this.nguoiGui = nguoiGui; }
    public PhieuMuon getPhieuMuon() { return phieuMuon; }
    public void setPhieuMuon(PhieuMuon phieuMuon) { this.phieuMuon = phieuMuon; }
    public LoaiThongBao getLoaiThongBao() { return loaiThongBao; }
    public void setLoaiThongBao(LoaiThongBao loaiThongBao) { this.loaiThongBao = loaiThongBao; }
    public KenhGui getKenhGui() { return kenhGui; }
    public void setKenhGui(KenhGui kenhGui) { this.kenhGui = kenhGui; }
    public String getTieuDe() { return tieuDe; }
    public void setTieuDe(String tieuDe) { this.tieuDe = tieuDe; }
    public String getNoiDung() { return noiDung; }
    public void setNoiDung(String noiDung) { this.noiDung = noiDung; }
    public Boolean getDaDoc() { return daDoc; }
    public void setDaDoc(Boolean daDoc) { this.daDoc = daDoc; }
    public LocalDateTime getThoiGianGui() { return thoiGianGui; }
}
