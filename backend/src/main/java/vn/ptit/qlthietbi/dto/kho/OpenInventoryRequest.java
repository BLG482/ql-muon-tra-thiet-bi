package vn.ptit.qlthietbi.dto.kho;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OpenInventoryRequest(
        @NotNull(message = "Vui lòng chọn phòng kho kiểm kê")
        Long phongKhoId,
        @Size(max = 500, message = "Ghi chú không được vượt quá 500 ký tự")
        String ghiChu
) {
}
