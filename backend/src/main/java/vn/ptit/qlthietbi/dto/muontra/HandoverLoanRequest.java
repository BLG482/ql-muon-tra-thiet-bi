package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record HandoverLoanRequest(
        @NotEmpty(message = "Danh sách thiết bị bàn giao không được để trống")
        @Valid
        List<HandoverItemRequest> items
) {
}
