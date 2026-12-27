package vn.ptit.qlthietbi.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "Mật khẩu hiện tại không được để trống")
        String matKhauHienTai,

        @NotBlank(message = "Mật khẩu mới không được để trống")
        @Size(min = 8, max = 100, message = "Mật khẩu mới phải có ít nhất 8 ký tự")
        String matKhauMoi,

        @NotBlank(message = "Xác nhận mật khẩu mới không được để trống")
        String xacNhanMatKhauMoi
) {
}
