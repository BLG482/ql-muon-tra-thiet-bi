package vn.ptit.qlthietbi.dto.muontra;

import java.time.LocalDateTime;

public record ThongBaoResponse(
        Long id,
        Long phieuMuonId,
        String maPhieu,
        String loaiThongBao,
        String kenhGui,
        String tieuDe,
        String noiDung,
        boolean daDoc,
        String tenNguoiGui,
        LocalDateTime thoiGianGui
) {
}
