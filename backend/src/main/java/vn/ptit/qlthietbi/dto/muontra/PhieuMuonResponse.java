package vn.ptit.qlthietbi.dto.muontra;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PhieuMuonResponse(
        Long id,
        String maPhieu,
        Long nguoiMuonId,
        String maNguoiMuon,
        String tenNguoiMuon,
        String tenNvDuyet,
        LocalDateTime ngayDuyet,
        String tenNvGiao,
        LocalDateTime ngayTao,
        LocalDateTime ngayMuonDuKien,
        LocalDateTime hanTra,
        LocalDateTime hanNhanMay,
        LocalDateTime ngayGiaoThucTe,
        String mucDichSuDung,
        String trangThaiPhieu,
        String lyDoTuChoiHuy,
        boolean quaHan,
        boolean choThanhToan,
        int soViPhamChuaThanhToan,
        BigDecimal tongTienPhatChuaThanhToan,
        int tongSoThietBi,
        List<LoanDetailItemResponse> chiTiets,
        boolean sapDenHan24h,
        int soLanGiaHanDaDuyet,
        int soLanGiaHanToiDa,
        int soNgayGiaHanToiDa,
        boolean coYeuCauGiaHanChoDuyet,
        List<YeuCauGiaHanResponse> yeuCauGiaHans
) {
}
