package vn.ptit.qlthietbi.dto.vipham;

import java.math.BigDecimal;
import java.util.List;

public record ViolationPreviewResponse(
        Long phieuMuonId,
        String maPhieu,
        BigDecimal donGiaPhatTre,
        int soNgayTreHienTai,
        int tyLeDenBuHongNang,
        List<ViolationDetailOptionResponse> chiTiets
) {
}
