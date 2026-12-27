package vn.ptit.qlthietbi.dto.auth;

import java.time.LocalDateTime;

public record ProfileResponse(
        Long nguoiDungId,
        String maNguoiDung,
        String tenDangNhap,
        String hoTen,
        String email,
        String soDienThoai,
        String donViKhoa,
        String loaiNguoiMuon,
        String vaiTro,
        boolean batBuocDoiMatKhau,
        LocalDateTime lanDangNhapCuoi,
        Integer soTbToiDa,
        Integer soNgayMuonToiDa
) {
}
