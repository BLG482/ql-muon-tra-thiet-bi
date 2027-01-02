package vn.ptit.qlthietbi.dto.muontra;

import java.math.BigDecimal;
import java.util.List;

public record BorrowerOverviewResponse(
        long soThongBaoChuaDoc,
        int soViPhamChuaThanhToan,
        BigDecimal tongNoPhat,
        int soPhieuSapDenHan24h,
        int soPhieuQuaHan,
        long soThietBiDangGiu,
        long soThietBiConDuocMuon,
        List<ThongBaoResponse> thongBaos,
        List<BorrowerViolationSummaryResponse> viPhams
) {
}
