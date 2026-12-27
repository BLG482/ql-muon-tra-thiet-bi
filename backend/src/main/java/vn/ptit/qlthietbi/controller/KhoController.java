package vn.ptit.qlthietbi.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.ptit.qlthietbi.common.dto.ApiResponse;
import vn.ptit.qlthietbi.dto.kho.CompleteMaintenanceRequest;
import vn.ptit.qlthietbi.dto.kho.CreateMaintenanceRequest;
import vn.ptit.qlthietbi.dto.kho.OpenInventoryRequest;
import vn.ptit.qlthietbi.dto.kho.PhienKiemKeResponse;
import vn.ptit.qlthietbi.dto.kho.PhieuBaoTriResponse;
import vn.ptit.qlthietbi.dto.kho.ScanInventoryRequest;
import vn.ptit.qlthietbi.service.QlKhoService;

import java.util.List;

/**
 * U15–U16: Kiểm kê kho định kỳ & bảo trì/nghiệm thu thiết bị.
 * Xem quy hoạch endpoint chi tiết tại docs/README_API_ENDPOINTS.md.
 */
@RestController
@RequestMapping("/api/kho")
@PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
public class KhoController {

    private final QlKhoService qlKhoService;

    public KhoController(QlKhoService qlKhoService) {
        this.qlKhoService = qlKhoService;
    }

    @GetMapping("/kiem-ke")
    public ApiResponse<List<PhienKiemKeResponse>> listInventories() {
        return ApiResponse.ok(qlKhoService.listInventories());
    }

    @GetMapping("/kiem-ke/{id}")
    public ApiResponse<PhienKiemKeResponse> getInventory(@PathVariable Long id) {
        return ApiResponse.ok(qlKhoService.getInventory(id));
    }

    @PostMapping("/kiem-ke")
    public ApiResponse<PhienKiemKeResponse> openInventory(
            Authentication authentication,
            @Valid @RequestBody OpenInventoryRequest request) {
        return ApiResponse.ok(
                qlKhoService.openInventory(authentication.getName(), request),
                "Mở phiên kiểm kê thành công");
    }

    @PostMapping("/kiem-ke/{id}/quet")
    public ApiResponse<PhienKiemKeResponse> scanInventory(
            @PathVariable Long id,
            @Valid @RequestBody ScanInventoryRequest request) {
        return ApiResponse.ok(
                qlKhoService.scanInventory(id, request),
                "Ghi nhận quét đối chiếu kiểm kê thành công");
    }

    @PostMapping("/kiem-ke/{id}/chot")
    public ApiResponse<PhienKiemKeResponse> closeInventory(@PathVariable Long id) {
        return ApiResponse.ok(
                qlKhoService.closeInventory(id),
                "Đã chốt sổ phiên kiểm kê (READ-ONLY)");
    }

    @GetMapping("/bao-tri")
    public ApiResponse<List<PhieuBaoTriResponse>> listMaintenances(
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(qlKhoService.listMaintenances(trangThai, keyword));
    }

    @PostMapping("/bao-tri")
    public ApiResponse<PhieuBaoTriResponse> createMaintenance(
            Authentication authentication,
            @Valid @RequestBody CreateMaintenanceRequest request) {
        return ApiResponse.ok(
                qlKhoService.createMaintenance(authentication.getName(), request),
                "Lập phiếu bảo trì thành công");
    }

    @PutMapping("/bao-tri/{id}/nghiem-thu")
    public ApiResponse<PhieuBaoTriResponse> completeMaintenance(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody CompleteMaintenanceRequest request) {
        return ApiResponse.ok(
                qlKhoService.completeMaintenance(authentication.getName(), id, request),
                "Nghiệm thu bảo trì thành công");
    }
}
