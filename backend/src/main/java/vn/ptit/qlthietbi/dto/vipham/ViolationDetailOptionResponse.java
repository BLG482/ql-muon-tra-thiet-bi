package vn.ptit.qlthietbi.dto.vipham;

import java.math.BigDecimal;

public record ViolationDetailOptionResponse(
        Long chiTietPmId,
        String tenMauTb,
        String maThietBi,
        String maQr,
        BigDecimal giaTriThietBi
) {
}
