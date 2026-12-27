package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateExtensionRequest(
        @NotNull(message = "Vui lòng chọn hạn trả đề xuất mới")
        LocalDateTime hanTraDeXuat,
        @NotBlank(message = "Vui lòng nhập lý do gia hạn")
        @Size(min = 5, max = 255, message = "Lý do gia hạn phải từ 5 đến 255 ký tự")
        String lyDoGiaHan
) {
}
