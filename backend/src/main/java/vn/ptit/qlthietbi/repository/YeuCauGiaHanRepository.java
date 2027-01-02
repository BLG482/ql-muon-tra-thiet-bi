package vn.ptit.qlthietbi.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.common.enums.TrangThaiGiaHan;
import vn.ptit.qlthietbi.entity.YeuCauGiaHan;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface YeuCauGiaHanRepository extends JpaRepository<YeuCauGiaHan, Long> {

    boolean existsByPhieuMuonIdAndTrangThai(Long phieuMuonId, TrangThaiGiaHan trangThai);

    List<YeuCauGiaHan> findByPhieuMuonIdAndTrangThai(Long phieuMuonId, TrangThaiGiaHan trangThai);

    long countByPhieuMuonIdAndTrangThai(Long phieuMuonId, TrangThaiGiaHan trangThai);

    @Query("SELECT yc FROM YeuCauGiaHan yc " +
           "JOIN FETCH yc.phieuMuon pm " +
           "JOIN FETCH pm.nguoiMuon " +
           "LEFT JOIN FETCH yc.nvDuyet " +
           "WHERE pm.id IN :phieuIds " +
           "ORDER BY yc.ngayYeuCau DESC, yc.id DESC")
    List<YeuCauGiaHan> findByPhieuMuonIdInWithDetails(@Param("phieuIds") Collection<Long> phieuIds);

    @Query("SELECT yc FROM YeuCauGiaHan yc " +
           "JOIN FETCH yc.phieuMuon pm " +
           "JOIN FETCH pm.nguoiMuon " +
           "LEFT JOIN FETCH yc.nvDuyet " +
           "WHERE (:trangThai IS NULL OR yc.trangThai = :trangThai) " +
           "ORDER BY yc.ngayYeuCau DESC, yc.id DESC")
    List<YeuCauGiaHan> findAllWithDetails(@Param("trangThai") TrangThaiGiaHan trangThai);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT yc FROM YeuCauGiaHan yc " +
           "JOIN FETCH yc.phieuMuon pm " +
           "JOIN FETCH pm.nguoiMuon " +
           "WHERE yc.id = :id")
    Optional<YeuCauGiaHan> findByIdForUpdate(@Param("id") Long id);
}
