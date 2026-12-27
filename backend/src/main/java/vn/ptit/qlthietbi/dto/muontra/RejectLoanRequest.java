package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectLoanRequest(
        @NotBlank(message = "Lý do từ chối không được để trống")
        @Size(min = 5, max = 255, message = "Lý do từ chối phải từ 5 đến 255 ký tự")
        String lyDoTuChoi
) {
}
