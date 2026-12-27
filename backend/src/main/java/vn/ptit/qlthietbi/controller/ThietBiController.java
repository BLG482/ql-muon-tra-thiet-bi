package vn.ptit.qlthietbi.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.ptit.qlthietbi.common.dto.ApiResponse;
import vn.ptit.qlthietbi.dto.thietbi.AvailableMauThietBiResponse;
import vn.ptit.qlthietbi.dto.thietbi.CreateThietBiRequest;
import vn.ptit.qlthietbi.dto.thietbi.MauThietBiDetailResponse;
import vn.ptit.qlthietbi.dto.thietbi.ThietBiFiltersResponse;
import vn.ptit.qlthietbi.dto.thietbi.ThietBiQrResponse;
import vn.ptit.qlthietbi.dto.thietbi.ThietBiUnitResponse;
import vn.ptit.qlthietbi.dto.thietbi.UpdateThietBiRequest;
import vn.ptit.qlthietbi.service.ThietBiService;

import java.time.LocalDateTime;
import java.util.List;

/**
 * U4, U14: Tra cứu khả dụng theo khung giờ & quản lý cá thể/QR
 * Xem quy hoạch endpoint chi tiết tại docs/README_API_ENDPOINTS.md
 */
@RestController
@RequestMapping("/api/thiet-bi")
public class ThietBiController {

    private final ThietBiService thietBiService;

    public ThietBiController(ThietBiService thietBiService) {
        this.thietBiService = thietBiService;
    }

    @GetMapping("/filters")
    public ApiResponse<ThietBiFiltersResponse> getFilters() {
        return ApiResponse.ok(thietBiService.getFilters());
    }

    @GetMapping("/available")
    public ApiResponse<List<AvailableMauThietBiResponse>> searchAvailable(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long danhMucId,
            @RequestParam(required = false) Long phongKhoId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime tuNgay,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime denNgay) {
        return ApiResponse.ok(thietBiService.searchAvailable(keyword, danhMucId, phongKhoId, tuNgay, denNgay));
    }

    @GetMapping("/available-units")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<List<MauThietBiDetailResponse.UnitSummary>> getReadyUnits(
            @RequestParam Long mauTbId) {
        return ApiResponse.ok(thietBiService.getReadyUnits(mauTbId));
    }

    @GetMapping("/units")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<List<ThietBiUnitResponse>> listUnits(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long mauTbId,
            @RequestParam(required = false) Long phongKhoId,
            @RequestParam(required = false) String trangThai,
            @RequestParam(defaultValue = "false") boolean includeDeleted) {
        return ApiResponse.ok(thietBiService.listUnits(keyword, mauTbId, phongKhoId, trangThai, includeDeleted));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<ThietBiUnitResponse> createUnit(@Valid @RequestBody CreateThietBiRequest request) {
        return ApiResponse.ok(thietBiService.createUnit(request), "Thêm cá thể thiết bị thành công");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<ThietBiUnitResponse> updateUnit(
            @PathVariable Long id,
            @Valid @RequestBody UpdateThietBiRequest request) {
        return ApiResponse.ok(thietBiService.updateUnit(id, request), "Cập nhật cá thể thiết bị thành công");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<ThietBiUnitResponse> softDeleteUnit(@PathVariable Long id) {
        return ApiResponse.ok(thietBiService.softDeleteUnit(id), "Đã xóa mềm kỹ thuật cá thể thiết bị");
    }

    @GetMapping("/{id}/qr")
    @PreAuthorize("hasAnyRole('NhanVienQL', 'QuanTriVien')")
    public ApiResponse<ThietBiQrResponse> getQrSticker(@PathVariable Long id) {
        return ApiResponse.ok(thietBiService.generateQrSticker(id));
    }

    @GetMapping("/{id}")
    public ApiResponse<MauThietBiDetailResponse> getDetail(@PathVariable Long id) {
        return ApiResponse.ok(thietBiService.getDetail(id));
    }
}
