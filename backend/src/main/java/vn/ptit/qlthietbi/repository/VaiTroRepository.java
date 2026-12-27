package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.ptit.qlthietbi.common.enums.VaiTroEnum;
import vn.ptit.qlthietbi.entity.VaiTro;

import java.util.Optional;

public interface VaiTroRepository extends JpaRepository<VaiTro, Long> {
    Optional<VaiTro> findByTenVaiTro(VaiTroEnum tenVaiTro);
}
