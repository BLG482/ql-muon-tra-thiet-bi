package vn.ptit.qlthietbi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ptit.qlthietbi.entity.TaiKhoan;

import java.util.List;
import java.util.Optional;

public interface TaiKhoanRepository extends JpaRepository<TaiKhoan, Long> {
    Optional<TaiKhoan> findByTenDangNhap(String tenDangNhap);
    boolean existsByTenDangNhapIgnoreCase(String tenDangNhap);

    @Query("SELECT tk FROM TaiKhoan tk JOIN FETCH tk.nguoiDung nd JOIN FETCH tk.vaiTro vt WHERE tk.tenDangNhap = :tenDangNhap")
    Optional<TaiKhoan> findByTenDangNhapWithDetails(@Param("tenDangNhap") String tenDangNhap);

    @Query("SELECT tk FROM TaiKhoan tk JOIN FETCH tk.nguoiDung nd JOIN FETCH tk.vaiTro vt " +
           "WHERE LOWER(tk.tenDangNhap) = LOWER(:identifier) OR LOWER(nd.email) = LOWER(:identifier)")
    Optional<TaiKhoan> findByIdentifierWithDetails(@Param("identifier") String identifier);

    @Query("SELECT tk FROM TaiKhoan tk JOIN FETCH tk.nguoiDung nd JOIN FETCH tk.vaiTro vt " +
           "WHERE vt.tenVaiTro IN (" +
           "  vn.ptit.qlthietbi.common.enums.VaiTroEnum.NhanVienQL, " +
           "  vn.ptit.qlthietbi.common.enums.VaiTroEnum.QuanTriVien) " +
           "AND tk.trangThai = true AND nd.daXoa = false " +
           "ORDER BY nd.hoTen ASC")
    List<TaiKhoan> findActiveStaffAccounts();

    @Query("SELECT tk FROM TaiKhoan tk JOIN FETCH tk.nguoiDung nd JOIN FETCH tk.vaiTro vt ORDER BY tk.id ASC")
    List<TaiKhoan> findAllWithDetails();

    @Query("SELECT tk FROM TaiKhoan tk JOIN FETCH tk.nguoiDung nd JOIN FETCH tk.vaiTro vt WHERE tk.id = :id")
    Optional<TaiKhoan> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT COUNT(tk) FROM TaiKhoan tk JOIN tk.nguoiDung nd JOIN tk.vaiTro vt " +
           "WHERE vt.tenVaiTro = vn.ptit.qlthietbi.common.enums.VaiTroEnum.QuanTriVien " +
           "AND tk.trangThai = true AND nd.daXoa = false")
    long countActiveAdmins();
}
