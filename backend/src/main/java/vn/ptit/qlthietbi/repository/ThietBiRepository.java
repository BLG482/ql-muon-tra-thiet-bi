package vn.ptit.qlthietbi.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.entity.ThietBi;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ThietBiRepository extends JpaRepository<ThietBi, Long> {
    Optional<ThietBi> findByMaQr(String maQr);

    @Query("SELECT tb FROM ThietBi tb JOIN FETCH tb.phongKho " +
           "WHERE tb.mauThietBi.id IN :mauIds AND tb.daXoa = false ORDER BY tb.id ASC")
    List<ThietBi> findActiveByMauIds(@Param("mauIds") Collection<Long> mauIds);

    @Query("SELECT COUNT(tb) FROM ThietBi tb " +
           "WHERE tb.mauThietBi.id = :mauTbId AND tb.daXoa = false " +
           "AND tb.trangThai IN (vn.ptit.qlthietbi.common.enums.TrangThaiThietBi.SanSang, " +
           "vn.ptit.qlthietbi.common.enums.TrangThaiThietBi.DangMuon)")
    long countUsableByMauTbId(@Param("mauTbId") Long mauTbId);

    @Query("SELECT tb FROM ThietBi tb JOIN FETCH tb.mauThietBi " +
           "WHERE LOWER(tb.maQr) = LOWER(:code) OR LOWER(tb.soSerial) = LOWER(:code) OR LOWER(tb.maThietBi) = LOWER(:code)")
    Optional<ThietBi> findByCode(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT tb FROM ThietBi tb JOIN FETCH tb.mauThietBi WHERE tb.id IN :ids ORDER BY tb.id ASC")
    List<ThietBi> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);

    @Query("SELECT tb FROM ThietBi tb JOIN FETCH tb.phongKho " +
           "WHERE tb.mauThietBi.id = :mauTbId AND tb.daXoa = false " +
           "AND tb.trangThai = vn.ptit.qlthietbi.common.enums.TrangThaiThietBi.SanSang " +
           "ORDER BY tb.id ASC")
    List<ThietBi> findReadyUnitsByMauTbId(@Param("mauTbId") Long mauTbId);

    boolean existsByMaThietBiIgnoreCase(String maThietBi);
    boolean existsBySoSerialIgnoreCase(String soSerial);
    boolean existsByMaQrIgnoreCase(String maQr);
    boolean existsBySoSerialIgnoreCaseAndIdNot(String soSerial, Long id);
    boolean existsByMaQrIgnoreCaseAndIdNot(String maQr, Long id);

    @Query("SELECT tb FROM ThietBi tb JOIN FETCH tb.mauThietBi JOIN FETCH tb.phongKho " +
           "WHERE (:includeDeleted = true OR tb.daXoa = false) ORDER BY tb.id DESC")
    List<ThietBi> findAllWithDetails(@Param("includeDeleted") boolean includeDeleted);

    @Query("SELECT tb FROM ThietBi tb JOIN FETCH tb.mauThietBi JOIN FETCH tb.phongKho WHERE tb.id = :id")
    Optional<ThietBi> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT tb FROM ThietBi tb JOIN FETCH tb.mauThietBi JOIN FETCH tb.phongKho " +
           "WHERE tb.phongKho.id = :phongKhoId AND tb.daXoa = false " +
           "AND tb.trangThai IN (" +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiThietBi.SanSang, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiThietBi.DangMuon, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiThietBi.HongChoBaoTri, " +
           "  vn.ptit.qlthietbi.common.enums.TrangThaiThietBi.DangBaoTri) " +
           "ORDER BY tb.id ASC")
    List<ThietBi> findBookUnitsByPhongKho(@Param("phongKhoId") Long phongKhoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT tb FROM ThietBi tb JOIN FETCH tb.mauThietBi JOIN FETCH tb.phongKho WHERE tb.id = :id")
    Optional<ThietBi> findByIdForUpdate(@Param("id") Long id);

    boolean existsByMauThietBiId(Long mauTbId);
    boolean existsByPhongKhoId(Long phongKhoId);
    long countByMauThietBiIdAndDaXoaFalse(Long mauTbId);
    long countByPhongKhoIdAndDaXoaFalse(Long phongKhoId);
}
