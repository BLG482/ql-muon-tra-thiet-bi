package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateLoanItemRequest(
        @NotNull(message = "Mẫu thiết bị không được để trống")
        Long mauTbId,

        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 1, message = "Số lượng tối thiểu phải là 1")
        Integer soLuong
) {
}
