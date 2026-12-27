package vn.ptit.qlthietbi.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.ptit.qlthietbi.common.dto.ApiResponse;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.dto.admin.CauHinhHeThongResponse;
import vn.ptit.qlthietbi.dto.admin.ChinhSachMuonResponse;
import vn.ptit.qlthietbi.dto.admin.CreateTaiKhoanRequest;
import vn.ptit.qlthietbi.dto.admin.DanhMucRequest;
import vn.ptit.qlthietbi.dto.admin.DanhMucResponse;
import vn.ptit.qlthietbi.dto.admin.DashboardKpiResponse;
import vn.ptit.qlthietbi.dto.admin.ImportUsersResponse;
import vn.ptit.qlthietbi.dto.admin.MauThietBiAdminResponse;
import vn.ptit.qlthietbi.dto.admin.MauThietBiRequest;
import vn.ptit.qlthietbi.dto.admin.PhongKhoRequest;
import vn.ptit.qlthietbi.dto.admin.PhongKhoResponse;
import vn.ptit.qlthietbi.dto.admin.ResetPasswordRequest;
import vn.ptit.qlthietbi.dto.admin.StaffOptionResponse;
import vn.ptit.qlthietbi.dto.admin.TaiKhoanAdminResponse;
import vn.ptit.qlthietbi.dto.admin.ToggleTrangThaiRequest;
import vn.ptit.qlthietbi.dto.admin.UpdateCauHinhRequest;
import vn.ptit.qlthietbi.dto.admin.UpdateChinhSachRequest;
import vn.ptit.qlthietbi.dto.admin.UpdateTaiKhoanRequest;
import vn.ptit.qlthietbi.service.DashboardReportService;
import vn.ptit.qlthietbi.service.QuanTriService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * U17–U20: Danh mục, phòng kho, cấu hình, tài khoản & KPI.
 * Xem quy hoạch endpoint chi tiết tại docs/README_API_ENDPOINTS.md.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('QuanTriVien')")
public class QuanTriController {

    private final QuanTriService quanTriService;
    private final DashboardReportService dashboardReportService;

    public QuanTriController(QuanTriService quanTriService,
                             DashboardReportService dashboardReportService) {
        this.quanTriService = quanTriService;
        this.dashboardReportService = dashboardReportService;
    }

    // ==================== U17 — DANH MỤC ====================

    @GetMapping("/danh-muc")
    public ApiResponse<List<DanhMucResponse>> listCategories() {
        return ApiResponse.ok(quanTriService.listCategories());
    }

    @PostMapping("/danh-muc")
    public ApiResponse<DanhMucResponse> createCategory(@Valid @RequestBody DanhMucRequest request) {
        return ApiResponse.ok(quanTriService.createCategory(request), "Thêm danh mục thiết bị thành công");
    }

    @PutMapping("/danh-muc/{id}")
    public ApiResponse<DanhMucResponse> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody DanhMucRequest request) {
        return ApiResponse.ok(quanTriService.updateCategory(id, request), "Cập nhật danh mục thành công");
    }

    @DeleteMapping("/danh-muc/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        quanTriService.deleteCategory(id);
        return ApiResponse.ok(null, "Xóa danh mục thành công");
    }

    // ==================== U17 — MẪU THIẾT BỊ & ẢNH ====================

    @GetMapping("/mau-thiet-bi")
    public ApiResponse<List<MauThietBiAdminResponse>> listModels() {
        return ApiResponse.ok(quanTriService.listModels());
    }

    @PostMapping("/mau-thiet-bi")
    public ApiResponse<MauThietBiAdminResponse> createModel(@Valid @RequestBody MauThietBiRequest request) {
        return ApiResponse.ok(quanTriService.createModel(request), "Thêm mẫu thiết bị thành công");
    }

    @PutMapping("/mau-thiet-bi/{id}")
    public ApiResponse<MauThietBiAdminResponse> updateModel(
            @PathVariable Long id,
            @Valid @RequestBody MauThietBiRequest request) {
        return ApiResponse.ok(quanTriService.updateModel(id, request), "Cập nhật mẫu thiết bị thành công");
    }

    @DeleteMapping("/mau-thiet-bi/{id}")
    public ApiResponse<Void> deleteModel(@PathVariable Long id) {
        quanTriService.deleteModel(id);
        return ApiResponse.ok(null, "Xóa mẫu thiết bị thành công");
    }

    @PostMapping(value = "/mau-thiet-bi/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, String>> uploadModelImage(@RequestParam("file") MultipartFile file) {
        String url = quanTriService.uploadModelImage(file);
        return ApiResponse.ok(Map.of("url", url), "Tải ảnh mẫu thiết bị thành công");
    }

    // ==================== U17 — PHÒNG KHO ====================

    @GetMapping("/phong-kho")
    public ApiResponse<List<PhongKhoResponse>> listRooms() {
        return ApiResponse.ok(quanTriService.listRooms());
    }

    @GetMapping("/nhan-vien-phu-trach")
    public ApiResponse<List<StaffOptionResponse>> listStaffOptions() {
        return ApiResponse.ok(quanTriService.listStaffOptions());
    }

    @PostMapping("/phong-kho")
    public ApiResponse<PhongKhoResponse> createRoom(@Valid @RequestBody PhongKhoRequest request) {
        return ApiResponse.ok(quanTriService.createRoom(request), "Thêm phòng kho thành công");
    }

    @PutMapping("/phong-kho/{id}")
    public ApiResponse<PhongKhoResponse> updateRoom(
            @PathVariable Long id,
            @Valid @RequestBody PhongKhoRequest request) {
        return ApiResponse.ok(quanTriService.updateRoom(id, request), "Cập nhật phòng kho thành công");
    }

    @DeleteMapping("/phong-kho/{id}")
    public ApiResponse<Void> deleteRoom(@PathVariable Long id) {
        quanTriService.deleteRoom(id);
        return ApiResponse.ok(null, "Xóa phòng kho thành công");
    }

    // ==================== U18 — CHÍNH SÁCH & CẤU HÌNH ====================

    @GetMapping("/chinh-sach")
    public ApiResponse<List<ChinhSachMuonResponse>> listPolicies() {
        return ApiResponse.ok(quanTriService.listPolicies());
    }

    @PutMapping("/chinh-sach/{id}")
    public ApiResponse<ChinhSachMuonResponse> updatePolicy(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateChinhSachRequest request) {
        return ApiResponse.ok(
                quanTriService.updatePolicy(authentication.getName(), id, request),
                "Cập nhật chính sách mượn thành công (không hồi tố biên bản cũ)");
    }

    @GetMapping("/cau-hinh")
    public ApiResponse<List<CauHinhHeThongResponse>> listConfigs() {
        return ApiResponse.ok(quanTriService.listConfigs());
    }

    @PutMapping("/cau-hinh/{id}")
    public ApiResponse<CauHinhHeThongResponse> updateConfig(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCauHinhRequest request) {
        return ApiResponse.ok(
                quanTriService.updateConfig(authentication.getName(), id, request),
                "Cập nhật tham số hệ thống thành công");
    }

    // ==================== U19 — TÀI KHOẢN, RBAC & IMPORT EXCEL ====================

    @GetMapping("/tai-khoan")
    public ApiResponse<List<TaiKhoanAdminResponse>> listAccounts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String vaiTro,
            @RequestParam(required = false) Boolean trangThai,
            @RequestParam(defaultValue = "false") boolean includeDeleted) {
        return ApiResponse.ok(quanTriService.listAccounts(keyword, vaiTro, trangThai, includeDeleted));
    }

    @PostMapping("/tai-khoan")
    public ApiResponse<TaiKhoanAdminResponse> createAccount(@Valid @RequestBody CreateTaiKhoanRequest request) {
        return ApiResponse.ok(quanTriService.createAccount(request), "Tạo tài khoản mới thành công");
    }

    @PutMapping("/tai-khoan/{id}")
    public ApiResponse<TaiKhoanAdminResponse> updateAccount(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaiKhoanRequest request) {
        return ApiResponse.ok(
                quanTriService.updateAccount(authentication.getName(), id, request),
                "Cập nhật thông tin tài khoản thành công");
    }

    @PostMapping("/tai-khoan/{id}/trang-thai")
    public ApiResponse<TaiKhoanAdminResponse> toggleAccountStatus(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody ToggleTrangThaiRequest request) {
        TaiKhoanAdminResponse res = quanTriService.toggleAccountStatus(
                authentication.getName(), id, Boolean.TRUE.equals(request.trangThai()));
        String msg = Boolean.TRUE.equals(res.trangThai())
                ? "Mở khóa tài khoản thành công"
                : "Khóa tài khoản thành công";
        return ApiResponse.ok(res, msg);
    }

    @PostMapping("/tai-khoan/{id}/reset-password")
    public ApiResponse<TaiKhoanAdminResponse> resetPassword(
            @PathVariable Long id,
            @RequestBody(required = false) ResetPasswordRequest request) {
        return ApiResponse.ok(
                quanTriService.resetPassword(id, request),
                "Đặt lại mật khẩu thành công");
    }

    @DeleteMapping("/tai-khoan/{id}")
    public ApiResponse<TaiKhoanAdminResponse> softDeleteAccount(
            Authentication authentication,
            @PathVariable Long id) {
        return ApiResponse.ok(
                quanTriService.softDeleteAccount(authentication.getName(), id),
                "Xóa mềm tài khoản thành công");
    }

    @PostMapping("/tai-khoan/{id}/khoi-phuc")
    public ApiResponse<TaiKhoanAdminResponse> restoreAccount(@PathVariable Long id) {
        return ApiResponse.ok(
                quanTriService.restoreAccount(id),
                "Khôi phục tài khoản thành công");
    }

    @GetMapping("/tai-khoan/import-template")
    public ResponseEntity<byte[]> downloadImportTemplate() {
        byte[] bytes = quanTriService.generateImportTemplateExcel();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mau_import_nguoi_muon_ptit.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @PostMapping(value = "/tai-khoan/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ImportUsersResponse> importBorrowers(@RequestParam("file") MultipartFile file) {
        ImportUsersResponse res = quanTriService.importBorrowersFromExcel(file);
        return ApiResponse.ok(
                res,
                "Import hoàn tất: thành công " + res.thanhCong() + "/" + res.tongSoDong() + " dòng");
    }

    // ==================== U20 — DASHBOARD KPI & XUẤT BÁO CÁO ====================

    @GetMapping("/dashboard/kpi")
    public ApiResponse<DashboardKpiResponse> getDashboardKpi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return ApiResponse.ok(dashboardReportService.getDashboardKpi(tuNgay, denNgay));
    }

    @GetMapping("/bao-cao/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam(defaultValue = "excel") String format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        String normalized = format == null ? "excel" : format.trim().toLowerCase();
        if ("excel".equals(normalized) || "xlsx".equals(normalized)) {
            byte[] bytes = dashboardReportService.exportReportExcel(tuNgay, denNgay);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bao_cao_kho_ptit.xlsx\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(bytes);
        }
        if ("pdf".equals(normalized)) {
            byte[] bytes = dashboardReportService.exportReportPdf(tuNgay, denNgay);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bao_cao_kho_ptit.pdf\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(bytes);
        }
        throw new BusinessException("Định dạng xuất không hợp lệ. Chỉ hỗ trợ 'excel' hoặc 'pdf'.");
    }
}
