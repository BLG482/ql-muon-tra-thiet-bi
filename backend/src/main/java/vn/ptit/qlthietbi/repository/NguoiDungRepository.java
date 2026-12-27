package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.ptit.qlthietbi.entity.NguoiDung;

import java.util.Optional;

public interface NguoiDungRepository extends JpaRepository<NguoiDung, Long> {
    Optional<NguoiDung> findByMaNguoiDung(String maNguoiDung);
    boolean existsByMaNguoiDungIgnoreCase(String maNguoiDung);
    boolean existsByMaNguoiDungIgnoreCaseAndIdNot(String maNguoiDung, Long id);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
