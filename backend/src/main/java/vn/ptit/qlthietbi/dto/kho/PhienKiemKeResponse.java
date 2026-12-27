package vn.ptit.qlthietbi.dto.kho;

import java.time.LocalDateTime;
import java.util.List;

public record PhienKiemKeResponse(
        Long id,
        String maKiemKe,
        Long phongKhoId,
        String tenPhongKho,
        String viTri,
        String tenNvThucHien,
        String trangThai,
        LocalDateTime ngayKiemKe,
        LocalDateTime ngayChot,
        String ghiChu,
        long soLuongSoSach,
        long soLuongThucTe,
        long chenhLech,
        List<ChiTietKiemKeResponse> chiTiets
) {
}
