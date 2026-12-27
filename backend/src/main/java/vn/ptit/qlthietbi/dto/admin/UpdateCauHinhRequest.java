package vn.ptit.qlthietbi.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCauHinhRequest(
        @NotBlank(message = "Vui lòng nhập giá trị tham số")
        @Size(max = 100, message = "Giá trị tham số không được vượt quá 100 ký tự")
        String giaTri,
        @Size(max = 255, message = "Mô tả không được vượt quá 255 ký tự")
        String moTa
) {
}
