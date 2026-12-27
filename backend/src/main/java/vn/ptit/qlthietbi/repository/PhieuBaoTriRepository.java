package vn.ptit.qlthietbi.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.common.enums.TrangThaiBaoTri;
import vn.ptit.qlthietbi.entity.PhieuBaoTri;

import java.util.List;
import java.util.Optional;

public interface PhieuBaoTriRepository extends JpaRepository<PhieuBaoTri, Long> {

    boolean existsByThietBiIdAndTrangThaiBaoTri(Long thietBiId, TrangThaiBaoTri trangThai);

    @Query("SELECT bt FROM PhieuBaoTri bt " +
           "JOIN FETCH bt.thietBi tb " +
           "JOIN FETCH tb.mauThietBi " +
           "JOIN FETCH tb.phongKho " +
           "JOIN FETCH bt.nvLap " +
           "LEFT JOIN FETCH bt.nvNghiemThu " +
           "WHERE (:trangThai IS NULL OR bt.trangThaiBaoTri = :trangThai) " +
           "ORDER BY bt.id DESC")
    List<PhieuBaoTri> findAllWithDetails(@Param("trangThai") TrangThaiBaoTri trangThai);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT bt FROM PhieuBaoTri bt " +
           "JOIN FETCH bt.thietBi tb " +
           "JOIN FETCH tb.mauThietBi " +
           "JOIN FETCH tb.phongKho " +
           "JOIN FETCH bt.nvLap " +
           "LEFT JOIN FETCH bt.nvNghiemThu " +
           "WHERE bt.id = :id")
    Optional<PhieuBaoTri> findByIdForUpdate(@Param("id") Long id);
}
