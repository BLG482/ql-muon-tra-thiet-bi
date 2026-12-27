package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.ptit.qlthietbi.entity.CauHinhHeThong;

import java.util.List;
import java.util.Optional;

public interface CauHinhHeThongRepository extends JpaRepository<CauHinhHeThong, Long> {
    Optional<CauHinhHeThong> findByMaThamSo(String maThamSo);

    @Query("SELECT c FROM CauHinhHeThong c LEFT JOIN FETCH c.nvCapNhat ORDER BY c.id ASC")
    List<CauHinhHeThong> findAllWithUpdater();
}
