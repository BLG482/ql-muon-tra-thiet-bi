package vn.ptit.qlthietbi.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.ptit.qlthietbi.common.dto.ApiResponse;
import vn.ptit.qlthietbi.dto.muontra.ThongBaoResponse;
import vn.ptit.qlthietbi.service.QlMuonTraService;

import java.util.List;
import java.util.Map;

/**
 * Thông báo cá nhân (THONG_BAO) — U8, U10, U13.
 */
@RestController
@RequestMapping("/api/thong-bao")
public class ThongBaoController {

    private final QlMuonTraService qlMuonTraService;

    public ThongBaoController(QlMuonTraService qlMuonTraService) {
        this.qlMuonTraService = qlMuonTraService;
    }

    @GetMapping("/me")
    public ApiResponse<List<ThongBaoResponse>> getMyNotifications(Authentication authentication) {
        return ApiResponse.ok(qlMuonTraService.getMyNotifications(authentication.getName()));
    }

    @PutMapping("/{id}/doc")
    public ApiResponse<ThongBaoResponse> markAsRead(
            Authentication authentication,
            @PathVariable Long id) {
        return ApiResponse.ok(
                qlMuonTraService.markNotificationRead(authentication.getName(), id),
                "Đã đánh dấu thông báo đã đọc");
    }

    @PutMapping("/doc-tat-ca")
    public ApiResponse<Map<String, Integer>> markAllAsRead(Authentication authentication) {
        int updated = qlMuonTraService.markAllNotificationsRead(authentication.getName());
        return ApiResponse.ok(Map.of("daCapNhat", updated), "Đã đánh dấu tất cả thông báo đã đọc");
    }
}
