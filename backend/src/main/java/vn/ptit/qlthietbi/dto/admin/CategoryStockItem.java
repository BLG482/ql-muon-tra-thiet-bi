package vn.ptit.qlthietbi.dto.admin;

import java.math.BigDecimal;

public record CategoryStockItem(
        String maDanhMuc,
        String tenDanhMuc,
        long tongSoLuong,
        long sanSang,
        long dangMuon,
        long hongBaoTri,
        BigDecimal tongGiaTri
) {
}
