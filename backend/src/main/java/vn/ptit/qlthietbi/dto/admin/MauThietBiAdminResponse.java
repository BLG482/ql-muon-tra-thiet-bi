package vn.ptit.qlthietbi.dto.admin;

import java.math.BigDecimal;

public record MauThietBiAdminResponse(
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
        long soCaThe
) {
}
