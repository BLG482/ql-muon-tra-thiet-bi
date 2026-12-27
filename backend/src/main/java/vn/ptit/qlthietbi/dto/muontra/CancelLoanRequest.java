package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.constraints.Size;

public record CancelLoanRequest(
        @Size(max = 255, message = "Lý do hủy không được vượt quá 255 ký tự")
        String lyDoHuy
) {
}
