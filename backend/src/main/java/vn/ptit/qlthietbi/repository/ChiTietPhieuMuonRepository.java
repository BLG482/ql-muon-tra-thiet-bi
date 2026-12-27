package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.entity.ChiTietPhieuMuon;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface ChiTietPhieuMuonRepository extends JpaRepository<ChiTietPhieuMuon, Long> {

    @Query("SELECT COUNT(ct) FROM ChiTietPhieuMuon ct JOIN ct.phieuMuon pm " +
           "WHERE ct.mauThietBi.id = :mauTbId " +
           "AND ct.ngayTraThucTe IS NULL " +
           "AND pm.trangThaiPhieu IN (" +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.ChoDuyet, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DaDuyet, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DangMuon) " +
           "AND pm.ngayMuonDuKien < :denNgay " +
           "AND (pm.hanTra > :tuNgay " +
           "     OR (pm.trangThaiPhieu = vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DangMuon " +
           "         AND pm.hanTra <= :now AND :tuNgay <= :now))")
    long countOverlappingByMauTbId(@Param("mauTbId") Long mauTbId,
                                   @Param("tuNgay") LocalDateTime tuNgay,
                                   @Param("denNgay") LocalDateTime denNgay,
                                   @Param("now") LocalDateTime now);

    @Query("SELECT COUNT(ct) FROM ChiTietPhieuMuon ct JOIN ct.phieuMuon pm " +
           "WHERE ct.mauThietBi.id = :mauTbId " +
           "AND pm.id <> :excludePhieuId " +
           "AND ct.ngayTraThucTe IS NULL " +
           "AND pm.trangThaiPhieu IN (" +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.ChoDuyet, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DaDuyet, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DangMuon) " +
           "AND pm.ngayMuonDuKien < :denNgay " +
           "AND (pm.hanTra > :tuNgay " +
           "     OR (pm.trangThaiPhieu = vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DangMuon " +
           "         AND pm.hanTra <= :now AND :tuNgay <= :now))")
    long countOverlappingExcludingPhieu(@Param("mauTbId") Long mauTbId,
                                        @Param("excludePhieuId") Long excludePhieuId,
                                        @Param("tuNgay") LocalDateTime tuNgay,
                                        @Param("denNgay") LocalDateTime denNgay,
                                        @Param("now") LocalDateTime now);

    @Query("SELECT COUNT(ct) FROM ChiTietPhieuMuon ct JOIN ct.phieuMuon pm " +
           "WHERE pm.nguoiMuon.id = :nguoiMuonId " +
           "AND ct.ngayTraThucTe IS NULL " +
           "AND pm.trangThaiPhieu IN (" +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.ChoDuyet, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DaDuyet, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DangMuon)")
    long countActiveHeldByNguoiMuon(@Param("nguoiMuonId") Long nguoiMuonId);

    @Query("SELECT ct FROM ChiTietPhieuMuon ct " +
           "JOIN FETCH ct.mauThietBi " +
           "LEFT JOIN FETCH ct.thietBi " +
           "LEFT JOIN FETCH ct.nvNhanTra " +
           "WHERE ct.phieuMuon.id IN :phieuIds ORDER BY ct.id ASC")
    List<ChiTietPhieuMuon> findByPhieuMuonIdInWithDetails(@Param("phieuIds") Collection<Long> phieuIds);

    boolean existsByMauThietBiId(Long mauTbId);
}
