package vn.ptit.qlthietbi.dto.kho;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PhieuBaoTriResponse(
        Long id,
        String maBaoTri,
        Long thietBiId,
        String maThietBi,
        String tenMauTb,
        String maQr,
        String tenPhongKho,
        String trangThaiThietBi,
        String tenNvLap,
        String tenNvNghiemThu,
        String donViSuaChua,
        LocalDate ngayBatDau,
        LocalDate ngayHoanThanh,
        String noiDungSuaChua,
        BigDecimal chiPhi,
        String trangThaiBaoTri
) {
}
