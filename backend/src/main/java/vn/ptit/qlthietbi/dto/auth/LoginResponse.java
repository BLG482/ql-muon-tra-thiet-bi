package vn.ptit.qlthietbi.dto.auth;

public record LoginResponse(
        String accessToken,
        String tokenType,
        String tenDangNhap,
        String hoTen,
        String vaiTro,
        Long nguoiDungId,
        String maNguoiDung,
        String email,
        String loaiNguoiMuon,
        boolean batBuocDoiMatKhau
) {
}
