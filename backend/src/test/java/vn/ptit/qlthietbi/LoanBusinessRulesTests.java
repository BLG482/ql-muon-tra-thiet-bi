package vn.ptit.qlthietbi;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import vn.ptit.qlthietbi.common.enums.LoaiViPham;
import vn.ptit.qlthietbi.common.enums.TinhTrangKhiTra;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.dto.muontra.*;
import vn.ptit.qlthietbi.dto.vipham.CreateViolationRequest;
import vn.ptit.qlthietbi.dto.vipham.SendReminderRequest;
import vn.ptit.qlthietbi.service.DashboardReportService;
import vn.ptit.qlthietbi.service.QlMuonTraService;
import vn.ptit.qlthietbi.service.ThietBiService;
import vn.ptit.qlthietbi.service.ViPhamService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoanBusinessRulesTests {
    @Autowired private QlMuonTraService loans;
    @Autowired private ThietBiService catalog;
    @Autowired private ViPhamService violations;
    @Autowired private DashboardReportService dashboard;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager em;

    private final LocalDateTime start = LocalDateTime.now().plusDays(10).toLocalDate().atTime(9, 0);

    @Test
    void returningLastDeviceClosesPendingExtension() {
        var loan = issue(start, start.plusHours(2), 2);
        var request = loans.requestExtension("sv001", loan.id(),
                new CreateExtensionRequest(start.plusHours(4), "Cần thêm thời gian"));
        em.clear();
        assertTrue(receive(loan.id(), loan.chiTiets().getFirst().id()).coYeuCauGiaHanChoDuyet());
        var returned = receive(loan.id(), loan.chiTiets().getLast().id());
        assertFalse(returned.coYeuCauGiaHanChoDuyet());
        assertEquals("TuChoi", returned.yeuCauGiaHans().getFirst().trangThai());
        assertTrue(returned.yeuCauGiaHans().getFirst().lyDoTuChoi().contains("đã được trả"));
        assertTrue(loans.listExtensionRequests("ChoDuyet", null).stream()
                .noneMatch(yc -> yc.id().equals(request.id())));
    }

    @Test
    void expiredBookingCannotBeApprovedAndReleasesQuota() {
        var loan = book(start, start.plusHours(1), 2);
        expireBooking(loan.id());
        assertEquals(2, book(start, start.plusHours(1), 2).tongSoThietBi());
        assertThrows(BusinessException.class, () -> loans.approveLoan("staff01", loan.id()));
    }

    @Test
    void expiredApprovedBookingCannotBeIssued() {
        var loan = book(start, start.plusHours(1));
        em.clear();
        loans.approveLoan("staff01", loan.id());
        expireBooking(loan.id());
        var item = new HandoverItemRequest(loan.chiTiets().getFirst().id(), "QR-TB-MC-001", null);
        assertThrows(BusinessException.class, () -> loans.handoverLoan(
                "staff01", loan.id(), new HandoverLoanRequest(List.of(item))));
        assertEquals("SanSang", jdbc.queryForObject("SELECT trang_thai FROM THIET_BI WHERE id=1", String.class));
    }

    private void expireBooking(Long id) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        jdbc.update("UPDATE PHIEU_MUON SET ngay_tao=?, ngay_muon_du_kien=?, han_tra=? WHERE id=?",
                now.minusDays(3), now.minusDays(2), now.minusDays(1), id);
        em.clear();
    }

    @Test
    void adjacentReservationsLeaveOneProjectorForTheWholeWindow() {
        book(start, start.plusHours(1));
        book(start.plusHours(1), start.plusHours(2));
        assertEquals(1, available(start, start.plusHours(2)));
        book(start, start.plusHours(2));
        assertEquals(0, available(start.plusMinutes(30), start.plusMinutes(90)));
        assertEquals(2, available(start.plusHours(2), start.plusHours(3)));
    }

    @Test
    void peakInsideWindowStillBlocksOverbooking() {
        book(start, start.plusMinutes(70));
        book(start.plusHours(1), start.plusHours(2));
        assertEquals(0, available(start.minusHours(1), start.plusHours(3)));
        assertThrows(BusinessException.class, () -> book(start, start.plusHours(2)));
    }

    @Test
    void extensionUsesPeakAtRequestAndApproval() {
        var loan = issue(start.minusHours(1), start);
        book(start, start.plusHours(1));
        book(start.plusHours(1), start.plusHours(2));
        var request = loans.requestExtension("sv001", loan.id(),
                new CreateExtensionRequest(start.plusHours(2), "Gia hạn thuyết trình"));
        em.clear();
        var result = loans.reviewExtension("staff01", request.id(), new ReviewExtensionRequest(true, null));
        assertEquals("DaDuyet", result.trangThai());
        assertEquals(0, available(start, start.plusHours(2)));
    }

    @Test
    void existingLoanWideFineIsPreservedOnReturnAndBlocksManualDuplicate() {
        // PM-2026-0007 đã có biên bản chung 60.000đ và còn một máy chiếu ở dòng 11.
        var result = receive(7L, 11L);
        assertEquals(1, result.soViPhamChuaThanhToan());
        assertEquals(0, new BigDecimal("60000").compareTo(result.tongTienPhatChuaThanhToan()));
        assertThrows(BusinessException.class, () -> violations.createViolation("staff01", charge(7L, 11L)));
    }

    @Test
    void paidDetailFineOnlyCoversThatDeviceOnPartialReturn() {
        var loan = issue(start, start.plusHours(2), 2);
        makeOverdue(loan.id());
        Long first = loan.chiTiets().get(0).id();
        Long second = loan.chiTiets().get(1).id();
        var fine = violations.createViolation("staff01", charge(loan.id(), first));
        violations.confirmPayment("staff01", fine.id());
        var partial = receive(loan.id(), first);
        assertTrue(partial.quaHan());
        assertFalse(partial.choThanhToan());
        assertEquals(0, partial.soViPhamChuaThanhToan());
        var last = receive(loan.id(), second);
        assertEquals(1, last.soViPhamChuaThanhToan());
        assertFalse(last.quaHan());
        assertThrows(BusinessException.class, () -> violations.createViolation("staff01", charge(loan.id(), null)));
    }

    @Test
    void compensationWithLateFeeAlreadyCoversTheSameDevice() {
        var loan = issue(start, start.plusHours(2));
        makeOverdue(loan.id());
        Long detail = loan.chiTiets().getFirst().id();
        violations.createViolation("staff01", new CreateViolationRequest(
                loan.id(), detail, LoaiViPham.HuHong, "Vỡ vỏ máy và trả trễ", 2, BigDecimal.valueOf(100000)));
        var result = receive(loan.id(), detail);
        assertEquals(1, result.soViPhamChuaThanhToan());
        assertEquals(0, BigDecimal.valueOf(140000).compareTo(result.tongTienPhatChuaThanhToan()));
        assertThrows(BusinessException.class, () -> violations.createViolation("staff01", charge(loan.id(), detail)));
    }

    @Test
    void outstandingDebtDoesNotTriggerReturnRemindersOrOverdueCounts() {
        var loan = issue(start, start.plusHours(2));
        makeOverdue(loan.id());
        long before = dashboard.getDashboardKpi(null, null).phieuQuaHan();
        var result = receive(loan.id(), loan.chiTiets().get(0).id());
        assertEquals("DangMuon", result.trangThaiPhieu());
        assertFalse(result.quaHan());
        assertTrue(result.choThanhToan());
        assertEquals(1, loans.listLoansForStaff("CHO_THANH_TOAN", result.maPhieu()).size());
        assertTrue(loans.listLoansForStaff("DANG_MUON", result.maPhieu()).isEmpty());
        assertTrue(loans.listLoansForStaff("QUA_HAN", result.maPhieu()).isEmpty());
        assertEquals(0, violations.getViolationPreview(loan.id()).soNgayTreHienTai());
        var overview = loans.getBorrowerOverview("sv001");
        assertEquals(0, overview.soPhieuQuaHan());
        assertEquals(1, overview.soViPhamChuaThanhToan());
        assertEquals(before - 1, dashboard.getDashboardKpi(null, null).phieuQuaHan());
        assertThrows(BusinessException.class, () -> violations.sendOverdueReminder(
                "staff01", loan.id(), new SendReminderRequest(null)));
    }

    @Test
    void noDueSoonNotificationAfterReturnWithDamageDebt() {
        var now = LocalDateTime.now().withNano(0);
        var loan = issue(start, start.plusHours(2));
        jdbc.update("UPDATE PHIEU_MUON SET han_tra = ? WHERE id = ?", now.plusHours(4), loan.id());
        em.clear();
        Long detail = loan.chiTiets().get(0).id();
        violations.createViolation("staff01", new CreateViolationRequest(
                loan.id(), detail, LoaiViPham.HuHong, "Vỡ vỏ máy", 0, BigDecimal.valueOf(100000)));
        assertFalse(receive(loan.id(), detail).sapDenHan24h());
        assertEquals(0, loans.getBorrowerOverview("sv001").soPhieuSapDenHan24h());
        assertTrue(loans.getMyNotifications("sv001").stream().noneMatch(
                n -> loan.id().equals(n.phieuMuonId()) && "NhacHan24h".equals(n.loaiThongBao())));
    }

    @Test
    void assistantUsesRemainingQuotaAndStopsAtDebt() {
        book(start, start.plusHours(1), 2);
        var request = new vn.ptit.qlthietbi.dto.ai.AiBorrowAssistRequest(
                "Mượn 2 laptop Dell", start, start.plusHours(2));
        var answer = assistant.assistBorrow("sv001", request);
        assertEquals(1, answer.goiYThietBi().getFirst().soLuongDeXuat());
        var blocked = assistant.assistBorrow("sv002", request);
        assertTrue(blocked.goiYThietBi().isEmpty());
        assertTrue(blocked.traLoi().contains("quá hạn") || blocked.traLoi().contains("tiền phạt"));
    }

    @Autowired private vn.ptit.qlthietbi.service.AiAssistantService assistant;

    @Test
    void pickupWindowAndAutoCancellationRespectPolicy() {
        assertThrows(BusinessException.class, () -> book(start.withHour(7), start));
        assertThrows(BusinessException.class, () -> book(start, start.withHour(18)));
        var loan = book(start, start.plusDays(2));
        em.clear();
        loans.approveLoan("staff01", loan.id());
        var item = new HandoverItemRequest(loan.chiTiets().getFirst().id(), "QR-TB-MC-001", null);
        assertThrows(BusinessException.class, () -> loans.handoverLoan("staff01", loan.id(),
                new HandoverLoanRequest(List.of(item))));
        assertEquals(2, loans.getBorrowerOverview("sv001").soThietBiConDuocMuon());
        loans.processDeadline(loan.id(), start.plusHours(24), 24);
        em.flush();
        assertEquals(3, loans.getBorrowerOverview("sv001").soThietBiConDuocMuon());
        assertEquals("DaHuy", jdbc.queryForObject("SELECT trang_thai_phieu FROM PHIEU_MUON WHERE id=?", String.class, loan.id()));
    }

    @Test
    void deadlineSweepRemindsOnceAndClosesPendingExtensionAtOldDueTime() {
        var loan = issue(start, start.plusHours(2));
        loans.requestExtension("sv001", loan.id(), new CreateExtensionRequest(start.plusHours(3), "Thêm một giờ"));
        em.flush();
        em.clear();
        loans.processDeadline(loan.id(), start, 24);
        loans.processDeadline(loan.id(), start.plusMinutes(1), 24);
        loans.processDeadline(loan.id(), start.plusHours(2), 24);
        em.flush();
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM THONG_BAO WHERE phieu_muon_id=? AND loai_thong_bao='NhacHan24h'", Integer.class, loan.id()));
        assertEquals("TuChoi", jdbc.queryForObject("SELECT trang_thai FROM YEU_CAU_GIA_HAN WHERE phieu_muon_id=?", String.class, loan.id()));
    }

    private long available(LocalDateTime from, LocalDateTime to) {
        return catalog.searchAvailable("MTB_EPSON_X51", null, null, from, to).getFirst().soLuongKhaDung();
    }

    private PhieuMuonResponse book(LocalDateTime from, LocalDateTime to) {
        return book(from, to, 1);
    }

    private PhieuMuonResponse book(LocalDateTime from, LocalDateTime to, int count) {
        return loans.createLoan("sv001", new CreateLoanRequest(from, to, "Thuyết trình",
                List.of(new CreateLoanItemRequest(1L, count))));
    }

    private PhieuMuonResponse issue(LocalDateTime from, LocalDateTime to) {
        return issue(from, to, 1);
    }

    private PhieuMuonResponse issue(LocalDateTime from, LocalDateTime to, int count) {
        var loan = book(from, to, count);
        em.clear();
        loans.approveLoan("staff01", loan.id());
        var items = new ArrayList<HandoverItemRequest>();
        for (int i = 0; i < count; i++) {
            items.add(new HandoverItemRequest(loan.chiTiets().get(i).id(), "QR-TB-MC-00" + (i + 1), null));
        }
        jdbc.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id = ?", loan.id());
        em.clear();
        return loans.handoverLoan("staff01", loan.id(), new HandoverLoanRequest(items));
    }

    private void makeOverdue(Long id) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        jdbc.update("UPDATE PHIEU_MUON SET ngay_tao=?, ngay_muon_du_kien=?, ngay_giao_thuc_te=?, han_tra=? WHERE id=?",
                now.minusDays(4), now.minusDays(3), now.minusDays(3), now.minusHours(30), id);
        em.clear();
    }

    private CreateViolationRequest charge(Long loanId, Long detailId) {
        return new CreateViolationRequest(loanId, detailId, LoaiViPham.TreHan, "Trễ hạn hai ngày", 2, BigDecimal.ZERO);
    }

    private PhieuMuonResponse receive(Long loanId, Long detailId) {
        return loans.returnLoan("staff01", loanId, new ReturnLoanRequest(
                List.of(new ReturnItemRequest(detailId, TinhTrangKhiTra.Tot, null))));
    }
}
