package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.ptit.qlthietbi.common.enums.LoaiNguoiMuon;
import vn.ptit.qlthietbi.entity.ChinhSachMuon;

import java.util.List;
import java.util.Optional;

public interface ChinhSachMuonRepository extends JpaRepository<ChinhSachMuon, Long> {
    Optional<ChinhSachMuon> findByLoaiNguoiMuon(LoaiNguoiMuon loaiNguoiMuon);

    @Query("SELECT cs FROM ChinhSachMuon cs LEFT JOIN FETCH cs.nvCapNhat ORDER BY cs.id ASC")
    List<ChinhSachMuon> findAllWithUpdater();
}
