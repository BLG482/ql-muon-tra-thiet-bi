package vn.ptit.qlthietbi.entity;

import jakarta.persistence.*;
import vn.ptit.qlthietbi.common.enums.VaiTroEnum;
import java.time.LocalDateTime;

@Entity
@Table(name = "VAI_TRO")
public class VaiTro {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "ten_vai_tro", nullable = false, unique = true)
    private VaiTroEnum tenVaiTro;

    @Column(name = "mo_ta")
    private String moTa;

    @Column(name = "ngay_tao", nullable = false, insertable = false, updatable = false)
    private LocalDateTime ngayTao;

    public Long getId() { return id; }
    public VaiTroEnum getTenVaiTro() { return tenVaiTro; }
    public void setTenVaiTro(VaiTroEnum tenVaiTro) { this.tenVaiTro = tenVaiTro; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public LocalDateTime getNgayTao() { return ngayTao; }
}
