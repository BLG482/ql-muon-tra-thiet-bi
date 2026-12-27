package vn.ptit.qlthietbi.dto.thietbi;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ThietBiUnitResponse(
        Long id,
        String maThietBi,
        Long mauTbId,
        String maMauTb,
        String tenMauTb,
        Long phongKhoId,
        String tenPhongKho,
        String viTri,
        String soSerial,
        String maQr,
        LocalDate ngayNhap,
        BigDecimal giaTri,
        String trangThai,
        String ghiChu,
        boolean daXoa,
        LocalDateTime ngayXoa
) {
}
