package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.entity.LichSuTrangThaiPhieu;

import java.util.List;

public interface LichSuTrangThaiPhieuRepository extends JpaRepository<LichSuTrangThaiPhieu, Long> {
    List<LichSuTrangThaiPhieu> findByPhieuMuonIdOrderByThoiGianThayDoiAsc(Long phieuMuonId);

    @Query("SELECT ls FROM LichSuTrangThaiPhieu ls LEFT JOIN FETCH ls.nguoiThucHien " +
           "WHERE ls.phieuMuon.id = :phieuMuonId ORDER BY ls.thoiGianThayDoi ASC, ls.id ASC")
    List<LichSuTrangThaiPhieu> findByPhieuMuonIdWithActor(@Param("phieuMuonId") Long phieuMuonId);
}
