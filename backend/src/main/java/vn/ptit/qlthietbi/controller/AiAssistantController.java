package vn.ptit.qlthietbi.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.ptit.qlthietbi.common.dto.ApiResponse;
import vn.ptit.qlthietbi.dto.ai.AiBorrowAssistRequest;
import vn.ptit.qlthietbi.dto.ai.AiBorrowAssistResponse;
import vn.ptit.qlthietbi.dto.ai.AiKpiInsightResponse;
import vn.ptit.qlthietbi.service.AiAssistantService;

import java.time.LocalDate;

/**
 * Tích hợp AI:
 *  - POST /api/ai/tu-van-muon: Trợ lý đặt mượn & hỏi đáp chính sách (mọi vai trò đăng nhập)
 *  - GET  /api/ai/phan-tich-kpi: Phân tích KPI & nhận xét điều hành (chỉ QuanTriVien)
 */
@RestController
@RequestMapping("/api/ai")
public class AiAssistantController {

    private final AiAssistantService aiAssistantService;

    public AiAssistantController(AiAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    @PostMapping("/tu-van-muon")
    public ApiResponse<AiBorrowAssistResponse> assistBorrow(
            Authentication authentication,
            @Valid @RequestBody AiBorrowAssistRequest request) {
        return ApiResponse.ok(aiAssistantService.assistBorrow(authentication.getName(), request));
    }

    @GetMapping("/phan-tich-kpi")
    @PreAuthorize("hasRole('QuanTriVien')")
    public ApiResponse<AiKpiInsightResponse> analyzeKpi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return ApiResponse.ok(aiAssistantService.analyzeDashboardKpi(tuNgay, denNgay));
    }
}
