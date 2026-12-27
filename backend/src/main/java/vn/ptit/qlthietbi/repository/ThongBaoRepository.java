package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.common.enums.LoaiThongBao;
import vn.ptit.qlthietbi.entity.ThongBao;

import java.util.List;
import java.util.Optional;

public interface ThongBaoRepository extends JpaRepository<ThongBao, Long> {

    @Query("SELECT tb FROM ThongBao tb " +
           "LEFT JOIN FETCH tb.nguoiGui " +
           "LEFT JOIN FETCH tb.phieuMuon " +
           "WHERE tb.nguoiNhan.id = :nguoiNhanId " +
           "ORDER BY tb.thoiGianGui DESC, tb.id DESC")
    List<ThongBao> findByNguoiNhanIdWithDetails(@Param("nguoiNhanId") Long nguoiNhanId);

    long countByNguoiNhanIdAndDaDocFalse(Long nguoiNhanId);

    boolean existsByNguoiNhanIdAndPhieuMuonIdAndLoaiThongBao(Long nguoiNhanId, Long phieuMuonId, LoaiThongBao loaiThongBao);

    Optional<ThongBao> findByIdAndNguoiNhanId(Long id, Long nguoiNhanId);

    Optional<ThongBao> findTopByPhieuMuonIdAndLoaiThongBaoOrderByThoiGianGuiDescIdDesc(
            Long phieuMuonId, LoaiThongBao loaiThongBao);

    @Modifying
    @Query("UPDATE ThongBao tb SET tb.daDoc = true WHERE tb.nguoiNhan.id = :nguoiNhanId AND tb.daDoc = false")
    int markAllAsReadByNguoiNhanId(@Param("nguoiNhanId") Long nguoiNhanId);
}
