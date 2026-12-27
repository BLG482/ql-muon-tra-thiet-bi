package vn.ptit.qlthietbi.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.ptit.qlthietbi.common.dto.ApiResponse;
import vn.ptit.qlthietbi.dto.muontra.BorrowerOverviewResponse;
import vn.ptit.qlthietbi.dto.muontra.CancelLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.CreateExtensionRequest;
import vn.ptit.qlthietbi.dto.muontra.CreateLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.HandoverLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.LoanHistoryLogResponse;
import vn.ptit.qlthietbi.dto.muontra.PhieuMuonResponse;
import vn.ptit.qlthietbi.dto.muontra.RejectLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.ReturnLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.ReviewExtensionRequest;
import vn.ptit.qlthietbi.dto.muontra.YeuCauGiaHanResponse;
import vn.ptit.qlthietbi.service.QlMuonTraService;

import java.util.List;

/**
 * U5–U12: Tạo, hủy, gia hạn, duyệt, bàn giao & nhận trả
 * Xem quy hoạch endpoint chi tiết tại docs/README_API_ENDPOINTS.md
 */
@RestController
@RequestMapping("/api/phieu-muon")
public class PhieuMuonController {

    private final QlMuonTraService qlMuonTraService;

    public PhieuMuonController(QlMuonTraService qlMuonTraService) {
        this.qlMuonTraService = qlMuonTraService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<List<PhieuMuonResponse>> listLoans(
            @RequestParam(required = false) String tab,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(qlMuonTraService.listLoansForStaff(tab, keyword));
    }

    @PostMapping
    @PreAuthorize("hasRole('NguoiMuon')")
    public ApiResponse<PhieuMuonResponse> createLoan(
            Authentication authentication,
            @Valid @RequestBody CreateLoanRequest request) {
        return ApiResponse.ok(
                qlMuonTraService.createLoan(authentication.getName(), request),
                "Gửi yêu cầu mượn thiết bị thành công");
    }

    @PostMapping("/{id}/huy")
    @PreAuthorize("hasRole('NguoiMuon')")
    public ApiResponse<PhieuMuonResponse> cancelLoan(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelLoanRequest request) {
        return ApiResponse.ok(
                qlMuonTraService.cancelLoan(authentication.getName(), id, request),
                "Hủy phiếu mượn thành công");
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('NguoiMuon')")
    public ApiResponse<List<PhieuMuonResponse>> getMyLoans(Authentication authentication) {
        return ApiResponse.ok(qlMuonTraService.getMyLoans(authentication.getName()));
    }

    @GetMapping("/me/tong-quan")
    @PreAuthorize("hasRole('NguoiMuon')")
    public ApiResponse<BorrowerOverviewResponse> getMyOverview(Authentication authentication) {
        return ApiResponse.ok(qlMuonTraService.getBorrowerOverview(authentication.getName()));
    }

    @PostMapping("/{id}/gia-han")
    @PreAuthorize("hasRole('NguoiMuon')")
    public ApiResponse<YeuCauGiaHanResponse> requestExtension(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody CreateExtensionRequest request) {
        return ApiResponse.ok(
                qlMuonTraService.requestExtension(authentication.getName(), id, request),
                "Gửi yêu cầu gia hạn thành công");
    }

    @GetMapping("/gia-han")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<List<YeuCauGiaHanResponse>> listExtensions(
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(qlMuonTraService.listExtensionRequests(trangThai, keyword));
    }

    @PostMapping("/gia-han/{ycId}/duyet")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<YeuCauGiaHanResponse> reviewExtension(
            Authentication authentication,
            @PathVariable Long ycId,
            @Valid @RequestBody ReviewExtensionRequest request) {
        String msg = request.chapNhan()
                ? "Phê duyệt yêu cầu gia hạn thành công"
                : "Từ chối yêu cầu gia hạn thành công";
        return ApiResponse.ok(
                qlMuonTraService.reviewExtension(authentication.getName(), ycId, request),
                msg);
    }

    @GetMapping("/{id}/lich-su")
    public ApiResponse<List<LoanHistoryLogResponse>> getLoanAuditLogs(
            Authentication authentication,
            @PathVariable Long id) {
        return ApiResponse.ok(qlMuonTraService.getLoanAuditLogs(authentication.getName(), id));
    }

    @PostMapping("/{id}/duyet")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<PhieuMuonResponse> approveLoan(
            Authentication authentication,
            @PathVariable Long id) {
        return ApiResponse.ok(
                qlMuonTraService.approveLoan(authentication.getName(), id),
                "Phê duyệt phiếu mượn thành công");
    }

    @PostMapping("/{id}/tu-choi")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<PhieuMuonResponse> rejectLoan(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody RejectLoanRequest request) {
        return ApiResponse.ok(
                qlMuonTraService.rejectLoan(authentication.getName(), id, request),
                "Từ chối phiếu mượn thành công");
    }

    @PostMapping("/{id}/ban-giao")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<PhieuMuonResponse> handoverLoan(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody HandoverLoanRequest request) {
        return ApiResponse.ok(
                qlMuonTraService.handoverLoan(authentication.getName(), id, request),
                "Xuất kho bàn giao thiết bị thành công");
    }

    @PostMapping("/{id}/nhan-tra")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<PhieuMuonResponse> returnLoan(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ReturnLoanRequest request) {
        return ApiResponse.ok(
                qlMuonTraService.returnLoan(authentication.getName(), id, request),
                "Nhận trả thiết bị thành công");
    }
}
