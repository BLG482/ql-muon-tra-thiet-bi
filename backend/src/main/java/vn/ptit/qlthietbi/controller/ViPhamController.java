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
import vn.ptit.qlthietbi.dto.muontra.ThongBaoResponse;
import vn.ptit.qlthietbi.dto.vipham.CreateViolationRequest;
import vn.ptit.qlthietbi.dto.vipham.SendReminderRequest;
import vn.ptit.qlthietbi.dto.vipham.ViPhamResponse;
import vn.ptit.qlthietbi.dto.vipham.ViolationPreviewResponse;
import vn.ptit.qlthietbi.service.ViPhamService;

import java.util.List;

/**
 * U13: Biên bản vi phạm, thu phạt & đôn đốc quá hạn.
 * Xem quy hoạch endpoint chi tiết tại docs/README_API_ENDPOINTS.md.
 */
@RestController
@RequestMapping("/api/vi-pham")
@PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
public class ViPhamController {

    private final ViPhamService viPhamService;

    public ViPhamController(ViPhamService viPhamService) {
        this.viPhamService = viPhamService;
    }

    @GetMapping
    public ApiResponse<List<ViPhamResponse>> listViolations(
            @RequestParam(required = false) Long phieuMuonId,
            @RequestParam(required = false) Boolean daThanhToan,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(viPhamService.listViolations(phieuMuonId, daThanhToan, keyword));
    }

    @GetMapping("/goi-y/{phieuId}")
    public ApiResponse<ViolationPreviewResponse> getViolationPreview(@PathVariable Long phieuId) {
        return ApiResponse.ok(viPhamService.getViolationPreview(phieuId));
    }

    @PostMapping
    public ApiResponse<ViPhamResponse> createViolation(
            Authentication authentication,
            @Valid @RequestBody CreateViolationRequest request) {
        return ApiResponse.ok(
                viPhamService.createViolation(authentication.getName(), request),
                "Lập biên bản vi phạm thành công");
    }

    @PostMapping("/{id}/thanh-toan")
    public ApiResponse<ViPhamResponse> confirmPayment(
            Authentication authentication,
            @PathVariable Long id) {
        ViPhamResponse res = viPhamService.confirmPayment(authentication.getName(), id);
        String msg = res.phieuDaHoanThanh()
                ? "Xác nhận thu phạt thành công. Phiếu mượn đã tự động chuyển sang Đã hoàn thành."
                : "Xác nhận thu phạt thành công";
        return ApiResponse.ok(res, msg);
    }

    @PostMapping("/don-doc/{phieuId}")
    public ApiResponse<ThongBaoResponse> sendOverdueReminder(
            Authentication authentication,
            @PathVariable Long phieuId,
            @Valid @RequestBody(required = false) SendReminderRequest request) {
        return ApiResponse.ok(
                viPhamService.sendOverdueReminder(authentication.getName(), phieuId, request),
                "Đã gửi thông báo đôn đốc quá hạn tới người mượn");
    }
}
