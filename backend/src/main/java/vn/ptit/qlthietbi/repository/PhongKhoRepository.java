package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.ptit.qlthietbi.entity.PhongKho;

import java.util.List;

public interface PhongKhoRepository extends JpaRepository<PhongKho, Long> {
    boolean existsByMaPhongIgnoreCase(String maPhong);
    boolean existsByTenPhongIgnoreCase(String tenPhong);
    boolean existsByMaPhongIgnoreCaseAndIdNot(String maPhong, Long id);
    boolean existsByTenPhongIgnoreCaseAndIdNot(String tenPhong, Long id);

    @Query("SELECT pk FROM PhongKho pk LEFT JOIN FETCH pk.nvPhuTrach ORDER BY pk.id ASC")
    List<PhongKho> findAllWithManager();
}
