package vn.ptit.qlthietbi.dto.thietbi;

import java.math.BigDecimal;
import java.util.List;

public record AvailableMauThietBiResponse(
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
        List<String> phongKhos,
        long tongSoLuong,
        long soLuongSanSang,
        long soLuongKhaDung
) {
}
