package vn.ptit.qlthietbi.dto.admin;

import java.math.BigDecimal;
import java.util.List;

public record DashboardKpiResponse(
        long tongThietBi,
        long thietBiSanSang,
        long thietBiDangMuon,
        long thietBiCanXuLy,
        long phieuChoDuyet,
        long phieuDangMuon,
        long phieuQuaHan,
        long viPhamChuaThanhToan,
        BigDecimal tongTienPhatChuaThu,
        BigDecimal tongTienPhatDaThu,
        BigDecimal tongGiaTriKho,
        long tongNguoiDungHoatDong,
        List<MonthlyLoanStat> luotMuonTheoThang,
        List<StatusCountItem> tinhTrangThietBi,
        List<CategoryStockItem> tonKhoTheoDanhMuc,
        List<TopModelBorrowItem> topMauMuonNhieu,
        List<RecentAlertItem> canhBaoGanDay
) {
}
