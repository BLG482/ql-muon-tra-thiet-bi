package vn.ptit.qlthietbi.dto.muontra;

import java.time.LocalDateTime;
import java.util.List;

public record YeuCauGiaHanResponse(
        Long id,
        Long phieuMuonId,
        String maPhieu,
        Long nguoiMuonId,
        String maNguoiMuon,
        String tenNguoiMuon,
        LocalDateTime hanTraCu,
        LocalDateTime hanTraDeXuat,
        String lyDoGiaHan,
        String trangThai,
        String tenNvDuyet,
        String lyDoTuChoi,
        LocalDateTime ngayYeuCau,
        LocalDateTime ngayDuyet,
        List<String> tomTatThietBi
) {
}
