package vn.ptit.qlthietbi.dto.vipham;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ViPhamResponse(
        Long id,
        String maViPham,
        Long phieuMuonId,
        String maPhieu,
        Long chiTietPmId,
        String tenMauTb,
        String maQr,
        Long nguoiMuonId,
        String maNguoiMuon,
        String tenNguoiMuon,
        String loaiViPham,
        String moTa,
        int soNgayTre,
        BigDecimal tienPhatTre,
        BigDecimal chiPhiDenBu,
        BigDecimal tongTienPhat,
        boolean daThanhToan,
        LocalDateTime ngayLap,
        String tenNvLap,
        String tenNvThu,
        LocalDateTime ngayThanhToan,
        boolean phieuDaHoanThanh
) {
}
