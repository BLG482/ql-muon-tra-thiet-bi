package vn.ptit.qlthietbi.dto.kho;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import vn.ptit.qlthietbi.common.enums.KetQuaDoiChieu;

public record ScanInventoryRequest(
        @NotBlank(message = "Vui lòng quét hoặc nhập mã QR / Serial")
        @Size(max = 100, message = "Mã QR / Serial không được vượt quá 100 ký tự")
        String maQrOrSerial,
        KetQuaDoiChieu ketQuaDoiChieu,
        @Size(max = 255, message = "Ghi chú không được vượt quá 255 ký tự")
        String ghiChu
) {
}
