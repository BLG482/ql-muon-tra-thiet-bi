package vn.ptit.qlthietbi.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.common.enums.TrangThaiKiemKe;
import vn.ptit.qlthietbi.entity.PhienKiemKe;

import java.util.List;
import java.util.Optional;

public interface PhienKiemKeRepository extends JpaRepository<PhienKiemKe, Long> {

    boolean existsByPhongKhoIdAndTrangThai(Long phongKhoId, TrangThaiKiemKe trangThai);

    @Query("SELECT kk FROM PhienKiemKe kk JOIN FETCH kk.phongKho JOIN FETCH kk.nvThucHien " +
           "ORDER BY kk.ngayKiemKe DESC, kk.id DESC")
    List<PhienKiemKe> findAllWithDetails();

    @Query("SELECT kk FROM PhienKiemKe kk JOIN FETCH kk.phongKho JOIN FETCH kk.nvThucHien WHERE kk.id = :id")
    Optional<PhienKiemKe> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT kk FROM PhienKiemKe kk JOIN FETCH kk.phongKho JOIN FETCH kk.nvThucHien WHERE kk.id = :id")
    Optional<PhienKiemKe> findByIdForUpdate(@Param("id") Long id);

    boolean existsByPhongKhoId(Long phongKhoId);
}
