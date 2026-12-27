package vn.ptit.qlthietbi.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTaiKhoanRequest(
        @NotBlank(message = "Mã người dùng không được để trống")
        @Size(min = 2, max = 20, message = "Mã người dùng từ 2 đến 20 ký tự")
        String maNguoiDung,

        @NotBlank(message = "Tên đăng nhập không được để trống")
        @Size(min = 3, max = 50, message = "Tên đăng nhập từ 3 đến 50 ký tự")
        String tenDangNhap,

        @NotBlank(message = "Họ và tên không được để trống")
        @Size(min = 2, max = 100, message = "Họ và tên từ 2 đến 100 ký tự")
        String hoTen,

        @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không đúng định dạng")
        @Size(max = 100, message = "Email tối đa 100 ký tự")
        String email,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm đúng 10 chữ số bắt đầu bằng 0")
        String soDienThoai,

        @Size(max = 100, message = "Đơn vị / Khoa tối đa 100 ký tự")
        String donViKhoa,

        @NotBlank(message = "Vai trò không được để trống")
        String vaiTro,

        String loaiNguoiMuon,

        String matKhau,

        Boolean batBuocDoiMatKhau
) {
}
