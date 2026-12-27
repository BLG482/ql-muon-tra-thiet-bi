package vn.ptit.qlthietbi.dto.muontra;

import java.time.LocalDateTime;

public record LoanDetailItemResponse(
        Long id,
        Long mauTbId,
        String maMauTb,
        String tenMauTb,
        Long thietBiId,
        String maThietBi,
        String soSerial,
        String maQr,
        String tinhTrangKhiGiao,
        LocalDateTime ngayTraThucTe,
        String tinhTrangKhiTra,
        String tenNvNhanTra,
        String ghiChu
) {
}
