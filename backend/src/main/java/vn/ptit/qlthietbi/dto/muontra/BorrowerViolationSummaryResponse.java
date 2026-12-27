package vn.ptit.qlthietbi.dto.muontra;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BorrowerViolationSummaryResponse(
        Long id,
        String maViPham,
        Long phieuMuonId,
        String maPhieu,
        String loaiViPham,
        String moTa,
        int soNgayTre,
        BigDecimal tienPhatTre,
        BigDecimal chiPhiDenBu,
        BigDecimal tongTienPhat,
        boolean daThanhToan,
        LocalDateTime ngayLap
) {
}
