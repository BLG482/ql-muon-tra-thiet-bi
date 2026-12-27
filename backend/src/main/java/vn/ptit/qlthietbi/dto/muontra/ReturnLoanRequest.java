package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ReturnLoanRequest(
        @NotEmpty(message = "Vui lòng chọn ít nhất 1 thiết bị để nhận trả")
        @Valid
        List<ReturnItemRequest> items
) {
}
