package vn.ptit.qlthietbi.dto.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecentAlertItem(
        String loai,
        String maThamChieu,
        String nguoiLienQuan,
        String moTa,
        BigDecimal soTien,
        LocalDateTime thoiGian
) {
}
