package vn.ptit.qlthietbi.dto.admin;

public record ImportUserRowResult(
        int dong,
        String maNguoiDung,
        String tenDangNhap,
        String email,
        boolean thanhCong,
        String lyDo
) {
}
