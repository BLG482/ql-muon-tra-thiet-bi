package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.ptit.qlthietbi.entity.DanhMucThietBi;

public interface DanhMucThietBiRepository extends JpaRepository<DanhMucThietBi, Long> {
    boolean existsByMaDanhMucIgnoreCase(String maDanhMuc);
    boolean existsByTenDanhMucIgnoreCase(String tenDanhMuc);
    boolean existsByMaDanhMucIgnoreCaseAndIdNot(String maDanhMuc, Long id);
    boolean existsByTenDanhMucIgnoreCaseAndIdNot(String tenDanhMuc, Long id);
}
