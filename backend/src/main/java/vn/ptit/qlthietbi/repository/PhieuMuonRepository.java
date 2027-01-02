package vn.ptit.qlthietbi.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.entity.PhieuMuon;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface PhieuMuonRepository extends JpaRepository<PhieuMuon, Long> {
    @Query("SELECT pm.id FROM PhieuMuon pm WHERE " +
           "(pm.trangThaiPhieu IN (vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.ChoDuyet, " +
           "vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DaDuyet) AND pm.ngayMuonDuKien <= :now) OR " +
           "(" + HAS_OUTSTANDING_UNITS + " AND pm.hanTra <= :warning) ORDER BY pm.id")
    List<Long> findDeadlineCandidates(@Param("now") LocalDateTime now, @Param("warning") LocalDateTime warning);

    Optional<PhieuMuon> findByMaPhieu(String maPhieu);

    // Phiếu đã trả đủ nhưng còn nợ phạt vẫn mang trạng thái DangMuon đến khi thanh toán.
    String HAS_OUTSTANDING_UNITS =
            "pm.trangThaiPhieu = vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DangMuon " +
            "AND EXISTS (SELECT ct.id FROM ChiTietPhieuMuon ct WHERE ct.phieuMuon = pm AND ct.ngayTraThucTe IS NULL)";

    @Query("SELECT COUNT(pm) > 0 FROM PhieuMuon pm WHERE " + HAS_OUTSTANDING_UNITS +
           " AND pm.nguoiMuon.id = :nguoiMuonId AND pm.hanTra < :now")
    boolean existsOverdueByNguoiMuon(@Param("nguoiMuonId") Long nguoiMuonId, @Param("now") LocalDateTime now);

    @Query("SELECT pm FROM PhieuMuon pm WHERE " + HAS_OUTSTANDING_UNITS +
           " AND pm.nguoiMuon.id = :nguoiMuonId ORDER BY pm.ngayTao DESC, pm.id DESC")
    List<PhieuMuon> findOutstandingByNguoiMuonId(@Param("nguoiMuonId") Long nguoiMuonId);

    @Query("SELECT pm.id FROM PhieuMuon pm WHERE " + HAS_OUTSTANDING_UNITS)
    Set<Long> findOutstandingLoanIds();

    @Query("SELECT COUNT(pm) > 0 FROM PhieuMuon pm WHERE " + HAS_OUTSTANDING_UNITS + " AND pm.id = :id")
    boolean hasOutstandingUnits(@Param("id") Long id);

    @Query("SELECT COUNT(pm) > 0 FROM PhieuMuon pm " +
           "WHERE pm.nguoiMuon.id = :nguoiMuonId " +
           "AND pm.trangThaiPhieu IN (" +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.ChoDuyet, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DaDuyet, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DangMuon)")
    boolean existsActiveLoanByNguoiMuon(@Param("nguoiMuonId") Long nguoiMuonId);

    @Query("SELECT pm FROM PhieuMuon pm JOIN FETCH pm.nguoiMuon LEFT JOIN FETCH pm.nvDuyet LEFT JOIN FETCH pm.nvGiao " +
           "WHERE pm.nguoiMuon.id = :nguoiMuonId ORDER BY pm.ngayTao DESC, pm.id DESC")
    List<PhieuMuon> findByNguoiMuonIdOrderByNgayTaoDesc(@Param("nguoiMuonId") Long nguoiMuonId);

    @Query("SELECT pm FROM PhieuMuon pm JOIN FETCH pm.nguoiMuon WHERE pm.id = :id")
    Optional<PhieuMuon> findByIdWithNguoiMuon(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pm FROM PhieuMuon pm JOIN FETCH pm.nguoiMuon WHERE pm.id = :id")
    Optional<PhieuMuon> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT pm FROM PhieuMuon pm JOIN FETCH pm.nguoiMuon LEFT JOIN FETCH pm.nvDuyet LEFT JOIN FETCH pm.nvGiao " +
           "ORDER BY pm.ngayTao DESC, pm.id DESC")
    List<PhieuMuon> findAllWithUsersOrderByNgayTaoDesc();
}
