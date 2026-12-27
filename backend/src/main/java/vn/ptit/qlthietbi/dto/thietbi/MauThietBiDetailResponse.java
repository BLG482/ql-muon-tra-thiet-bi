package vn.ptit.qlthietbi.dto.thietbi;

import java.math.BigDecimal;
import java.util.List;

public record MauThietBiDetailResponse(
        Long id,
        String maMauTb,
        Long danhMucId,
        String tenDanhMuc,
        String tenMauTb,
        String hangSanXuat,
        String model,
        String thongSoKyThuat,
        String phuKienKemTheo,
        BigDecimal nguyenGiaMacDinh,
        String hinhAnhUrl,
        List<UnitSummary> thietBis
) {
    public record UnitSummary(
            Long id,
            String maThietBi,
            String soSerial,
            String maQr,
            String tenPhongKho,
            String viTriPhongKho,
            String trangThai
    ) {
    }
}
