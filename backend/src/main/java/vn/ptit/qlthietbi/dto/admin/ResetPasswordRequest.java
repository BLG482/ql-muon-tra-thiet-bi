package vn.ptit.qlthietbi.dto.admin;

public record ResetPasswordRequest(
        String matKhauMoi,
        Boolean batBuocDoiMatKhau
) {
}
