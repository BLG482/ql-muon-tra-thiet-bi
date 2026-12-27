package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.entity.ChiTietKiemKe;

import java.util.List;
import java.util.Optional;

public interface ChiTietKiemKeRepository extends JpaRepository<ChiTietKiemKe, Long> {

    @Query("SELECT ct FROM ChiTietKiemKe ct " +
           "JOIN FETCH ct.thietBi tb " +
           "JOIN FETCH tb.mauThietBi " +
           "JOIN FETCH tb.phongKho " +
           "WHERE ct.phienKiemKe.id = :phienId ORDER BY ct.id ASC")
    List<ChiTietKiemKe> findByPhienIdWithDetails(@Param("phienId") Long phienId);

    Optional<ChiTietKiemKe> findByPhienKiemKeIdAndThietBiId(Long phienKiemKeId, Long thietBiId);
}
