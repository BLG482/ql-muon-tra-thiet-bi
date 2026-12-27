package vn.ptit.qlthietbi.dto.muontra;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.ptit.qlthietbi.common.enums.TinhTrangKhiTra;

public record ReturnItemRequest(
        @NotNull(message = "Thiếu mã dòng chi tiết phiếu mượn")
        Long chiTietPmId,

        @NotNull(message = "Vui lòng chọn tình trạng thiết bị khi trả")
        TinhTrangKhiTra tinhTrangKhiTra,

        @Size(max = 255, message = "Ghi chú không được vượt quá 255 ký tự")
        String ghiChu
) {
}
