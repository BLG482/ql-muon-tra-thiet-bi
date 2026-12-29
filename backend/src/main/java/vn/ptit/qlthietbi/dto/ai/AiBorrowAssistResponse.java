package vn.ptit.qlthietbi.dto.ai;

import java.time.LocalDateTime;
import java.util.List;

public record AiBorrowAssistResponse(
        String traLoi,
        List<AiSuggestedItem> goiYThietBi,
        String mucDichDeXuat,
        LocalDateTime tuNgayDeXuat,
        LocalDateTime denNgayDeXuat,
        List<String> ghiChuChinhSach,
        String nguonPhanTich,
        boolean dungGemini
) {
}
