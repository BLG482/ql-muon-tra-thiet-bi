package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.KetQuaDoiChieu;
import vn.ptit.qlthietbi.common.enums.TrangThaiThietBi;
import java.time.LocalDateTime;

@Entity
@Table(name = "CHI_TIET_KIEM_KE")
public class ChiTietKiemKe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phien_kiem_ke_id", nullable = false)
    private PhienKiemKe phienKiemKe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "thiet_bi_id", nullable = false)
    private ThietBi thietBi;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_so_sach", nullable = false)
    private TrangThaiThietBi trangThaiSoSach;

    @Enumerated(EnumType.STRING)
    @Column(name = "ket_qua_doi_chieu", nullable = false)
    private KetQuaDoiChieu ketQuaDoiChieu;

    @Column(name = "thoi_gian_quet")
    private LocalDateTime thoiGianQuet;

    @Column(name = "ghi_chu")
    private String ghiChu;

    public Long getId() { return id; }
    public PhienKiemKe getPhienKiemKe() { return phienKiemKe; }
    public void setPhienKiemKe(PhienKiemKe phienKiemKe) { this.phienKiemKe = phienKiemKe; }
    public ThietBi getThietBi() { return thietBi; }
    public void setThietBi(ThietBi thietBi) { this.thietBi = thietBi; }
    public TrangThaiThietBi getTrangThaiSoSach() { return trangThaiSoSach; }
    public void setTrangThaiSoSach(TrangThaiThietBi trangThaiSoSach) { this.trangThaiSoSach = trangThaiSoSach; }
    public KetQuaDoiChieu getKetQuaDoiChieu() { return ketQuaDoiChieu; }
    public void setKetQuaDoiChieu(KetQuaDoiChieu ketQuaDoiChieu) { this.ketQuaDoiChieu = ketQuaDoiChieu; }
    public LocalDateTime getThoiGianQuet() { return thoiGianQuet; }
    public void setThoiGianQuet(LocalDateTime thoiGianQuet) { this.thoiGianQuet = thoiGianQuet; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
