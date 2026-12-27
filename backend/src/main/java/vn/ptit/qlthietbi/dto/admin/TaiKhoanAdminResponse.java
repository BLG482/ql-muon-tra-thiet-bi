package vn.ptit.qlthietbi.dto.admin;

import java.time.LocalDateTime;

public record TaiKhoanAdminResponse(
        Long id,
        Long nguoiDungId,
        String maNguoiDung,
        String tenDangNhap,
        String hoTen,
        String email,
        String soDienThoai,
        String donViKhoa,
        String vaiTro,
        String loaiNguoiMuon,
        Boolean trangThai,
        Boolean daXoa,
        LocalDateTime ngayXoa,
        Integer soLanSaiMatKhau,
        LocalDateTime thoiGianKhoaDen,
        Boolean batBuocDoiMatKhau,
        LocalDateTime lanDangNhapCuoi
) {
}
