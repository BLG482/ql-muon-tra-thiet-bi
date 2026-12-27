package vn.ptit.qlthietbi.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.entity.MauThietBi;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MauThietBiRepository extends JpaRepository<MauThietBi, Long> {

    @Query("SELECT m FROM MauThietBi m JOIN FETCH m.danhMuc ORDER BY m.id ASC")
    List<MauThietBi> findAllWithDanhMuc();

    @Query("SELECT m FROM MauThietBi m JOIN FETCH m.danhMuc WHERE m.id = :id")
    Optional<MauThietBi> findByIdWithDanhMuc(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM MauThietBi m WHERE m.id IN :ids ORDER BY m.id ASC")
    List<MauThietBi> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);

    boolean existsByDanhMucId(Long danhMucId);
    boolean existsByMaMauTbIgnoreCase(String maMauTb);
    boolean existsByMaMauTbIgnoreCaseAndIdNot(String maMauTb, Long id);
    long countByDanhMucId(Long danhMucId);
}
