package vn.ptit.qlthietbi.dto.thietbi;

public record ThietBiQrResponse(
        Long id,
        String maThietBi,
        String tenMauTb,
        String soSerial,
        String maQr,
        String tenPhongKho,
        String trangThai,
        String qrPngBase64
) {
}
