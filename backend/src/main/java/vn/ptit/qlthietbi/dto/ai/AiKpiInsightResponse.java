package vn.ptit.qlthietbi.dto.ai;

import java.time.LocalDateTime;
import java.util.List;

public record AiKpiInsightResponse(
        String tomTatDieuHanh,
        List<String> diemNoiBat,
        List<String> canhBaoRuiRo,
        List<String> deXuatHanhDong,
        String nguonPhanTich,
        boolean dungGemini,
        LocalDateTime thoiGianPhanTich
) {
}
