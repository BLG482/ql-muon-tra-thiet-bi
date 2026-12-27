package vn.ptit.qlthietbi.dto.muontra;

import java.time.LocalDateTime;

public record LoanHistoryLogResponse(
        Long id,
        String trangThaiCu,
        String trangThaiMoi,
        String maNguoiThucHien,
        String tenNguoiThucHien,
        String lyDo,
        LocalDateTime thoiGianThayDoi
) {
}
