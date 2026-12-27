package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HandoverItemRequest(
        @NotNull(message = "Thiếu mã dòng chi tiết phiếu mượn")
        Long chiTietPmId,

        @NotBlank(message = "Vui lòng nhập hoặc quét mã QR / Serial thiết bị")
        String maQrOrSerial,

        @Size(max = 100, message = "Tình trạng khi giao không được vượt quá 100 ký tự")
        String tinhTrangKhiGiao
) {
}
