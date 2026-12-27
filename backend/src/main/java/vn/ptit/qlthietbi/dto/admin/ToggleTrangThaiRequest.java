package vn.ptit.qlthietbi.dto.admin;

import jakarta.validation.constraints.NotNull;

public record ToggleTrangThaiRequest(
        @NotNull(message = "Trạng thái tài khoản không được để trống")
        Boolean trangThai
) {
}
