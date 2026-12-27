package vn.ptit.qlthietbi.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.entity.PhieuViPham;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PhieuViPhamRepository extends JpaRepository<PhieuViPham, Long> {
    boolean existsByPhieuMuonNguoiMuonIdAndDaThanhToanFalse(Long nguoiMuonId);
    boolean existsByPhieuMuonIdAndDaThanhToanFalse(Long phieuMuonId);
    List<PhieuViPham> findByPhieuMuonIdIn(Collection<Long> phieuMuonIds);

    @Query("SELECT vp FROM PhieuViPham vp " +
           "JOIN FETCH vp.phieuMuon pm " +
           "LEFT JOIN FETCH vp.nvLap " +
           "WHERE pm.nguoiMuon.id = :nguoiMuonId " +
           "ORDER BY vp.daThanhToan ASC, vp.ngayLap DESC, vp.id DESC")
    List<PhieuViPham> findByNguoiMuonIdWithDetails(@Param("nguoiMuonId") Long nguoiMuonId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT vp FROM PhieuViPham vp " +
           "JOIN FETCH vp.phieuMuon pm " +
           "JOIN FETCH pm.nguoiMuon " +
           "LEFT JOIN FETCH vp.nvLap " +
           "LEFT JOIN FETCH vp.nvThu " +
           "WHERE vp.id = :id")
    Optional<PhieuViPham> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT vp FROM PhieuViPham vp " +
           "JOIN FETCH vp.phieuMuon pm " +
           "JOIN FETCH pm.nguoiMuon " +
           "LEFT JOIN FETCH vp.nvLap " +
           "LEFT JOIN FETCH vp.nvThu " +
           "WHERE (:phieuMuonId IS NULL OR pm.id = :phieuMuonId) " +
           "AND (:daThanhToan IS NULL OR vp.daThanhToan = :daThanhToan) " +
           "ORDER BY vp.daThanhToan ASC, vp.ngayLap DESC, vp.id DESC")
    List<PhieuViPham> findAllWithDetails(@Param("phieuMuonId") Long phieuMuonId,
                                         @Param("daThanhToan") Boolean daThanhToan);
}
