package vn.ptit.qlthietbi.dto.kho;

import java.time.LocalDateTime;

public record ChiTietKiemKeResponse(
        Long id,
        Long thietBiId,
        String maThietBi,
        String tenMauTb,
        String soSerial,
        String maQr,
        String tenPhongKhoHienTai,
        String trangThaiSoSach,
        String ketQuaDoiChieu,
        LocalDateTime thoiGianQuet,
        String ghiChu
) {
}
