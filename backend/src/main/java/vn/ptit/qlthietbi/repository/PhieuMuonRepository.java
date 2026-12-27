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

public interface PhieuMuonRepository extends JpaRepository<PhieuMuon, Long> {
    Optional<PhieuMuon> findByMaPhieu(String maPhieu);

    @Query("SELECT COUNT(pm) > 0 FROM PhieuMuon pm " +
           "WHERE pm.nguoiMuon.id = :nguoiMuonId " +
           "AND pm.trangThaiPhieu = vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon.DangMuon " +
           "AND pm.hanTra < :now")
    boolean existsOverdueByNguoiMuon(@Param("nguoiMuonId") Long nguoiMuonId, @Param("now") LocalDateTime now);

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
