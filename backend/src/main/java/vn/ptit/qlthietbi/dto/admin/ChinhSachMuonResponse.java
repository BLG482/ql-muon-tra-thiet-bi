package vn.ptit.qlthietbi.dto.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ChinhSachMuonResponse(
        Long id,
        String loaiNguoiMuon,
        int soTbToiDa,
        int soNgayMuonToiDa,
        int soLanGiaHanToiDa,
        int soNgayGiaHanToiDa,
        BigDecimal donGiaPhatTre,
        int gioTuDongHuy,
        LocalDateTime ngayCapNhat,
        String tenNvCapNhat
) {
}
