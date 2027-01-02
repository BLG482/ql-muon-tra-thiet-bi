package vn.ptit.qlthietbi.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import vn.ptit.qlthietbi.common.enums.LoaiNguoiMuon;
import vn.ptit.qlthietbi.common.enums.VaiTroEnum;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.common.exception.ResourceNotFoundException;
import vn.ptit.qlthietbi.dto.admin.CauHinhHeThongResponse;
import vn.ptit.qlthietbi.dto.admin.ChinhSachMuonResponse;
import vn.ptit.qlthietbi.dto.admin.CreateTaiKhoanRequest;
import vn.ptit.qlthietbi.dto.admin.DanhMucRequest;
import vn.ptit.qlthietbi.dto.admin.DanhMucResponse;
import vn.ptit.qlthietbi.dto.admin.ImportUserRowResult;
import vn.ptit.qlthietbi.dto.admin.ImportUsersResponse;
import vn.ptit.qlthietbi.dto.admin.MauThietBiAdminResponse;
import vn.ptit.qlthietbi.dto.admin.MauThietBiRequest;
import vn.ptit.qlthietbi.dto.admin.PhongKhoRequest;
import vn.ptit.qlthietbi.dto.admin.PhongKhoResponse;
import vn.ptit.qlthietbi.dto.admin.ResetPasswordRequest;
import vn.ptit.qlthietbi.dto.admin.StaffOptionResponse;
import vn.ptit.qlthietbi.dto.admin.TaiKhoanAdminResponse;
import vn.ptit.qlthietbi.dto.admin.UpdateCauHinhRequest;
import vn.ptit.qlthietbi.dto.admin.UpdateChinhSachRequest;
import vn.ptit.qlthietbi.dto.admin.UpdateTaiKhoanRequest;
import vn.ptit.qlthietbi.entity.CauHinhHeThong;
import vn.ptit.qlthietbi.entity.ChinhSachMuon;
import vn.ptit.qlthietbi.entity.DanhMucThietBi;
import vn.ptit.qlthietbi.entity.MauThietBi;
import vn.ptit.qlthietbi.entity.NguoiDung;
import vn.ptit.qlthietbi.entity.PhongKho;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.entity.VaiTro;
import vn.ptit.qlthietbi.repository.CauHinhHeThongRepository;
import vn.ptit.qlthietbi.repository.ChiTietPhieuMuonRepository;
import vn.ptit.qlthietbi.repository.ChinhSachMuonRepository;
import vn.ptit.qlthietbi.repository.DanhMucThietBiRepository;
import vn.ptit.qlthietbi.repository.MauThietBiRepository;
import vn.ptit.qlthietbi.repository.NguoiDungRepository;
import vn.ptit.qlthietbi.repository.PhienKiemKeRepository;
import vn.ptit.qlthietbi.repository.PhieuMuonRepository;
import vn.ptit.qlthietbi.repository.PhieuViPhamRepository;
import vn.ptit.qlthietbi.repository.PhongKhoRepository;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;
import vn.ptit.qlthietbi.repository.ThietBiRepository;
import vn.ptit.qlthietbi.repository.VaiTroRepository;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Ánh xạ lớp điều khiển :QuanTri_Ctrl (Hình 3.13) — U17..U20.
 */
@Service
public class QuanTriService {

    private static final long MAX_IMAGE_BYTES = 5L * 1024L * 1024L;
    private static final long MAX_EXCEL_BYTES = 5L * 1024L * 1024L;
    private static final String DEFAULT_INITIAL_PASSWORD = "Password@123";
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");
    private static final Set<String> POSITIVE_INT_PARAMS = Set.of(
            "MAX_SAI_MAT_KHAU", "PHUT_KHOA_TAM", "GIO_NHAC_HAN_TRUOC", "GIO_GIAN_CACH_DON_DOC");
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{2,20}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^0\\d{9}$");

    private final Path uploadRoot;
    private final DanhMucThietBiRepository danhMucRepository;
    private final MauThietBiRepository mauThietBiRepository;
    private final PhongKhoRepository phongKhoRepository;
    private final ThietBiRepository thietBiRepository;
    private final ChiTietPhieuMuonRepository chiTietPhieuMuonRepository;
    private final PhienKiemKeRepository phienKiemKeRepository;
    private final ChinhSachMuonRepository chinhSachMuonRepository;
    private final CauHinhHeThongRepository cauHinhHeThongRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final VaiTroRepository vaiTroRepository;
    private final PhieuMuonRepository phieuMuonRepository;
    private final PhieuViPhamRepository phieuViPhamRepository;
    private final PasswordEncoder passwordEncoder;

    public QuanTriService(@Value("${app.upload-dir:uploads/images}") String uploadDir,
                          DanhMucThietBiRepository danhMucRepository,
                          MauThietBiRepository mauThietBiRepository,
                          PhongKhoRepository phongKhoRepository,
                          ThietBiRepository thietBiRepository,
                          ChiTietPhieuMuonRepository chiTietPhieuMuonRepository,
                          PhienKiemKeRepository phienKiemKeRepository,
                          ChinhSachMuonRepository chinhSachMuonRepository,
                          CauHinhHeThongRepository cauHinhHeThongRepository,
                          TaiKhoanRepository taiKhoanRepository,
                          NguoiDungRepository nguoiDungRepository,
                          VaiTroRepository vaiTroRepository,
                          PhieuMuonRepository phieuMuonRepository,
                          PhieuViPhamRepository phieuViPhamRepository,
                          PasswordEncoder passwordEncoder) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.danhMucRepository = danhMucRepository;
        this.mauThietBiRepository = mauThietBiRepository;
        this.phongKhoRepository = phongKhoRepository;
        this.thietBiRepository = thietBiRepository;
        this.chiTietPhieuMuonRepository = chiTietPhieuMuonRepository;
        this.phienKiemKeRepository = phienKiemKeRepository;
        this.chinhSachMuonRepository = chinhSachMuonRepository;
        this.cauHinhHeThongRepository = cauHinhHeThongRepository;
        this.taiKhoanRepository = taiKhoanRepository;
        this.nguoiDungRepository = nguoiDungRepository;
        this.vaiTroRepository = vaiTroRepository;
        this.phieuMuonRepository = phieuMuonRepository;
        this.phieuViPhamRepository = phieuViPhamRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ==================== U17 — DANH MỤC THIẾT BỊ ====================

    @Transactional(readOnly = true)
    public List<DanhMucResponse> listCategories() {
        return danhMucRepository.findAll().stream()
                .map(dm -> new DanhMucResponse(
                        dm.getId(),
                        dm.getMaDanhMuc(),
                        dm.getTenDanhMuc(),
                        dm.getMoTa(),
                        mauThietBiRepository.countByDanhMucId(dm.getId())
                ))
                .toList();
    }

    @Transactional
    public DanhMucResponse createCategory(DanhMucRequest request) {
        String code = request.maDanhMuc().trim().toUpperCase(Locale.ROOT);
        String name = request.tenDanhMuc().trim();
        if (danhMucRepository.existsByMaDanhMucIgnoreCase(code)) {
            throw new BusinessException("Mã danh mục '" + code + "' đã tồn tại");
        }
        if (danhMucRepository.existsByTenDanhMucIgnoreCase(name)) {
            throw new BusinessException("Tên danh mục '" + name + "' đã tồn tại");
        }

        DanhMucThietBi dm = new DanhMucThietBi();
        dm.setMaDanhMuc(code);
        dm.setTenDanhMuc(name);
        dm.setMoTa(trimToNull(request.moTa()));
        DanhMucThietBi saved = danhMucRepository.saveAndFlush(dm);
        return new DanhMucResponse(saved.getId(), saved.getMaDanhMuc(), saved.getTenDanhMuc(), saved.getMoTa(), 0L);
    }

    @Transactional
    public DanhMucResponse updateCategory(Long id, DanhMucRequest request) {
        DanhMucThietBi dm = danhMucRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục id=" + id));
        String code = request.maDanhMuc().trim().toUpperCase(Locale.ROOT);
        String name = request.tenDanhMuc().trim();
        if (danhMucRepository.existsByMaDanhMucIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException("Mã danh mục '" + code + "' đã thuộc danh mục khác");
        }
        if (danhMucRepository.existsByTenDanhMucIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessException("Tên danh mục '" + name + "' đã thuộc danh mục khác");
        }

        dm.setMaDanhMuc(code);
        dm.setTenDanhMuc(name);
        dm.setMoTa(trimToNull(request.moTa()));
        DanhMucThietBi saved = danhMucRepository.saveAndFlush(dm);
        return new DanhMucResponse(
                saved.getId(), saved.getMaDanhMuc(), saved.getTenDanhMuc(), saved.getMoTa(),
                mauThietBiRepository.countByDanhMucId(id));
    }

    @Transactional
    public void deleteCategory(Long id) {
        DanhMucThietBi dm = danhMucRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục id=" + id));
        if (mauThietBiRepository.existsByDanhMucId(id)) {
            throw new BusinessException(
                    "Không thể xóa danh mục '" + dm.getTenDanhMuc() + "' vì đang có mẫu thiết bị trực thuộc.");
        }
        danhMucRepository.delete(dm);
    }

    // ==================== U17 — MẪU THIẾT BỊ & UPLOAD ẢNH ====================

    @Transactional(readOnly = true)
    public List<MauThietBiAdminResponse> listModels() {
        return mauThietBiRepository.findAllWithDanhMuc().stream()
                .map(this::toModelAdminResponse)
                .toList();
    }

    @Transactional
    public MauThietBiAdminResponse createModel(MauThietBiRequest request) {
        String code = request.maMauTb().trim().toUpperCase(Locale.ROOT);
        if (mauThietBiRepository.existsByMaMauTbIgnoreCase(code)) {
            throw new BusinessException("Mã mẫu thiết bị '" + code + "' đã tồn tại");
        }
        DanhMucThietBi dm = danhMucRepository.findById(request.danhMucId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục id=" + request.danhMucId()));

        MauThietBi m = new MauThietBi();
        m.setMaMauTb(code);
        m.setDanhMuc(dm);
        m.setTenMauTb(request.tenMauTb().trim());
        m.setHangSanXuat(request.hangSanXuat().trim());
        m.setModel(request.model().trim());
        m.setThongSoKyThuat(trimToNull(request.thongSoKyThuat()));
        m.setPhuKienKemTheo(trimToNull(request.phuKienKemTheo()));
        m.setNguyenGiaMacDinh(request.nguyenGiaMacDinh());
        m.setHinhAnhUrl(trimToNull(request.hinhAnhUrl()));

        MauThietBi saved = mauThietBiRepository.saveAndFlush(m);
        return toModelAdminResponse(saved);
    }

    @Transactional
    public MauThietBiAdminResponse updateModel(Long id, MauThietBiRequest request) {
        MauThietBi m = mauThietBiRepository.findByIdWithDanhMuc(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mẫu thiết bị id=" + id));
        String code = request.maMauTb().trim().toUpperCase(Locale.ROOT);
        if (mauThietBiRepository.existsByMaMauTbIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException("Mã mẫu thiết bị '" + code + "' đã thuộc mẫu khác");
        }
        DanhMucThietBi dm = danhMucRepository.findById(request.danhMucId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục id=" + request.danhMucId()));

        m.setMaMauTb(code);
        m.setDanhMuc(dm);
        m.setTenMauTb(request.tenMauTb().trim());
        m.setHangSanXuat(request.hangSanXuat().trim());
        m.setModel(request.model().trim());
        m.setThongSoKyThuat(trimToNull(request.thongSoKyThuat()));
        m.setPhuKienKemTheo(trimToNull(request.phuKienKemTheo()));
        m.setNguyenGiaMacDinh(request.nguyenGiaMacDinh());
        m.setHinhAnhUrl(trimToNull(request.hinhAnhUrl()));

        MauThietBi saved = mauThietBiRepository.saveAndFlush(m);
        return toModelAdminResponse(saved);
    }

    @Transactional
    public void deleteModel(Long id) {
        MauThietBi m = mauThietBiRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mẫu thiết bị id=" + id));
        if (thietBiRepository.existsByMauThietBiId(id)) {
            throw new BusinessException(
                    "Không thể xóa mẫu thiết bị '" + m.getTenMauTb() + "' vì đang có cá thể thiết bị liên kết.");
        }
        if (chiTietPhieuMuonRepository.existsByMauThietBiId(id)) {
            throw new BusinessException(
                    "Không thể xóa mẫu thiết bị '" + m.getTenMauTb() + "' vì đã phát sinh lịch sử phiếu mượn.");
        }
        mauThietBiRepository.delete(m);
    }

    public String uploadModelImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn tệp hình ảnh cần tải lên");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessException("Kích thước ảnh không được vượt quá 5MB");
        }
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0 && dot < original.length() - 1) {
            ext = original.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("Chỉ chấp nhận tệp ảnh định dạng PNG, JPG, JPEG hoặc WEBP");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.startsWith("image/")) {
            throw new BusinessException("Nội dung tệp tải lên không phải hình ảnh hợp lệ");
        }

        try {
            Files.createDirectories(uploadRoot);
            String filename = "model-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "." + ext;
            Path target = uploadRoot.resolve(filename).normalize();
            if (!target.startsWith(uploadRoot)) {
                throw new BusinessException("Đường dẫn tệp không hợp lệ");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return "/api/uploads/images/" + filename;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Không thể lưu tệp hình ảnh: " + ex.getMessage());
        }
    }

    // ==================== U17 — PHÒNG KHO ====================

    @Transactional(readOnly = true)
    public List<PhongKhoResponse> listRooms() {
        return phongKhoRepository.findAllWithManager().stream()
                .map(this::toRoomResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StaffOptionResponse> listStaffOptions() {
        return taiKhoanRepository.findActiveStaffAccounts().stream()
                .map(tk -> new StaffOptionResponse(
                        tk.getNguoiDung().getId(),
                        tk.getNguoiDung().getMaNguoiDung(),
                        tk.getNguoiDung().getHoTen(),
                        tk.getVaiTro().getTenVaiTro().name()
                ))
                .toList();
    }

    @Transactional
    public PhongKhoResponse createRoom(PhongKhoRequest request) {
        String code = request.maPhong().trim().toUpperCase(Locale.ROOT);
        String name = request.tenPhong().trim();
        if (phongKhoRepository.existsByMaPhongIgnoreCase(code)) {
            throw new BusinessException("Mã phòng kho '" + code + "' đã tồn tại");
        }
        if (phongKhoRepository.existsByTenPhongIgnoreCase(name)) {
            throw new BusinessException("Tên phòng kho '" + name + "' đã tồn tại");
        }
        NguoiDung manager = resolveManager(request.nvPhuTrachId());

        PhongKho pk = new PhongKho();
        pk.setMaPhong(code);
        pk.setTenPhong(name);
        pk.setViTri(request.viTri().trim());
        pk.setNvPhuTrach(manager);
        pk.setMoTa(trimToNull(request.moTa()));
        PhongKho saved = phongKhoRepository.saveAndFlush(pk);
        return toRoomResponse(saved);
    }

    @Transactional
    public PhongKhoResponse updateRoom(Long id, PhongKhoRequest request) {
        PhongKho pk = phongKhoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng kho id=" + id));
        String code = request.maPhong().trim().toUpperCase(Locale.ROOT);
        String name = request.tenPhong().trim();
        if (phongKhoRepository.existsByMaPhongIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException("Mã phòng kho '" + code + "' đã thuộc phòng kho khác");
        }
        if (phongKhoRepository.existsByTenPhongIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessException("Tên phòng kho '" + name + "' đã thuộc phòng kho khác");
        }

        pk.setMaPhong(code);
        pk.setTenPhong(name);
        pk.setViTri(request.viTri().trim());
        pk.setNvPhuTrach(resolveManager(request.nvPhuTrachId()));
        pk.setMoTa(trimToNull(request.moTa()));
        PhongKho saved = phongKhoRepository.saveAndFlush(pk);
        return toRoomResponse(saved);
    }

    @Transactional
    public void deleteRoom(Long id) {
        PhongKho pk = phongKhoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng kho id=" + id));
        if (thietBiRepository.existsByPhongKhoId(id)) {
            throw new BusinessException(
                    "Không thể xóa phòng kho '" + pk.getTenPhong() + "' vì đang có thiết bị lưu trữ.");
        }
        if (phienKiemKeRepository.existsByPhongKhoId(id)) {
            throw new BusinessException(
                    "Không thể xóa phòng kho '" + pk.getTenPhong() + "' vì đã phát sinh phiên kiểm kê.");
        }
        phongKhoRepository.delete(pk);
    }

    // ==================== U18 — CHÍNH SÁCH MƯỢN & THAM SỐ HỆ THỐNG ====================

    @Transactional(readOnly = true)
    public List<ChinhSachMuonResponse> listPolicies() {
        return chinhSachMuonRepository.findAllWithUpdater().stream()
                .map(this::toPolicyResponse)
                .toList();
    }

    @Transactional
    public ChinhSachMuonResponse updatePolicy(String adminUsername, Long id, UpdateChinhSachRequest request) {
        NguoiDung admin = getNguoiDungByUsername(adminUsername);
        ChinhSachMuon cs = chinhSachMuonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chính sách mượn id=" + id));

        cs.setSoTbToiDa(request.soTbToiDa());
        cs.setSoNgayMuonToiDa(request.soNgayMuonToiDa());
        cs.setSoLanGiaHanToiDa(request.soLanGiaHanToiDa());
        cs.setSoNgayGiaHanToiDa(request.soNgayGiaHanToiDa());
        cs.setDonGiaPhatTre(request.donGiaPhatTre());
        cs.setGioTuDongHuy(request.gioTuDongHuy());
        cs.setNvCapNhat(admin);

        ChinhSachMuon saved = chinhSachMuonRepository.saveAndFlush(cs);
        return toPolicyResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CauHinhHeThongResponse> listConfigs() {
        return cauHinhHeThongRepository.findAllWithUpdater().stream()
                .map(this::toConfigResponse)
                .toList();
    }

    @Transactional
    public CauHinhHeThongResponse updateConfig(String adminUsername, Long id, UpdateCauHinhRequest request) {
        NguoiDung admin = getNguoiDungByUsername(adminUsername);
        CauHinhHeThong cfg = cauHinhHeThongRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tham số cấu hình id=" + id));

        String value = request.giaTri().trim();
        validateConfigValue(cfg.getMaThamSo(), value);

        cfg.setGiaTri(value);
        if (request.moTa() != null) {
            cfg.setMoTa(trimToNull(request.moTa()));
        }
        cfg.setNvCapNhat(admin);

        CauHinhHeThong saved = cauHinhHeThongRepository.saveAndFlush(cfg);
        return toConfigResponse(saved);
    }

    private void validateConfigValue(String code, String value) {
        if ("GIO_MO_CUA_KHO".equals(code)) {
            WarehouseHours.parse(value);
        } else if (POSITIVE_INT_PARAMS.contains(code)) {
            try {
                int v = Integer.parseInt(value);
                if (v <= 0) {
                    throw new BusinessException("Tham số '" + code + "' phải là số nguyên lớn hơn 0");
                }
            } catch (NumberFormatException ex) {
                throw new BusinessException("Tham số '" + code + "' phải là số nguyên hợp lệ");
            }
        } else if ("TY_LE_DEN_BU_HONG_NANG".equals(code)) {
            try {
                int v = Integer.parseInt(value);
                if (v < 0 || v > 100) {
                    throw new BusinessException("Tỷ lệ đền bù hư hỏng nặng phải nằm trong khoảng 0 đến 100 (%)");
                }
            } catch (NumberFormatException ex) {
                throw new BusinessException("Tỷ lệ đền bù hư hỏng nặng phải là số nguyên từ 0 đến 100");
            }
        } else if (!StringUtils.hasText(value)) {
            throw new BusinessException("Giá trị tham số không được để trống");
        }
    }

    private NguoiDung resolveManager(Long nvPhuTrachId) {
        if (nvPhuTrachId == null) return null;
        return nguoiDungRepository.findById(nvPhuTrachId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên phụ trách id=" + nvPhuTrachId));
    }

    private NguoiDung getNguoiDungByUsername(String username) {
        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + username));
        return tk.getNguoiDung();
    }

    private String trimToNull(String val) {
        return StringUtils.hasText(val) ? val.trim() : null;
    }

    private MauThietBiAdminResponse toModelAdminResponse(MauThietBi m) {
        return new MauThietBiAdminResponse(
                m.getId(),
                m.getMaMauTb(),
                m.getDanhMuc().getId(),
                m.getDanhMuc().getTenDanhMuc(),
                m.getTenMauTb(),
                m.getHangSanXuat(),
                m.getModel(),
                m.getThongSoKyThuat(),
                m.getPhuKienKemTheo(),
                m.getNguyenGiaMacDinh(),
                m.getHinhAnhUrl(),
                thietBiRepository.countByMauThietBiIdAndDaXoaFalse(m.getId())
        );
    }

    private PhongKhoResponse toRoomResponse(PhongKho pk) {
        return new PhongKhoResponse(
                pk.getId(),
                pk.getMaPhong(),
                pk.getTenPhong(),
                pk.getViTri(),
                pk.getNvPhuTrach() != null ? pk.getNvPhuTrach().getId() : null,
                pk.getNvPhuTrach() != null ? pk.getNvPhuTrach().getHoTen() : null,
                pk.getMoTa(),
                thietBiRepository.countByPhongKhoIdAndDaXoaFalse(pk.getId())
        );
    }

    private ChinhSachMuonResponse toPolicyResponse(ChinhSachMuon cs) {
        return new ChinhSachMuonResponse(
                cs.getId(),
                cs.getLoaiNguoiMuon().name(),
                cs.getSoTbToiDa(),
                cs.getSoNgayMuonToiDa(),
                cs.getSoLanGiaHanToiDa(),
                cs.getSoNgayGiaHanToiDa(),
                cs.getDonGiaPhatTre(),
                cs.getGioTuDongHuy(),
                cs.getNgayCapNhat(),
                cs.getNvCapNhat() != null ? cs.getNvCapNhat().getHoTen() : null
        );
    }

    private CauHinhHeThongResponse toConfigResponse(CauHinhHeThong c) {
        return new CauHinhHeThongResponse(
                c.getId(),
                c.getMaThamSo(),
                c.getTenThamSo(),
                c.getGiaTri(),
                c.getDonViTinh(),
                c.getMoTa(),
                c.getNgayCapNhat(),
                c.getNvCapNhat() != null ? c.getNvCapNhat().getHoTen() : null
        );
    }

    // ==================== U19 — TÀI KHOẢN, RBAC & IMPORT EXCEL ====================

    @Transactional(readOnly = true)
    public List<TaiKhoanAdminResponse> listAccounts(String keyword, String vaiTro, Boolean trangThai, boolean includeDeleted) {
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        String roleFilter = StringUtils.hasText(vaiTro) ? vaiTro.trim() : null;

        return taiKhoanRepository.findAllWithDetails().stream()
                .filter(tk -> includeDeleted || !Boolean.TRUE.equals(tk.getNguoiDung().getDaXoa()))
                .filter(tk -> roleFilter == null || tk.getVaiTro().getTenVaiTro().name().equals(roleFilter))
                .filter(tk -> trangThai == null || trangThai.equals(tk.getTrangThai()))
                .filter(tk -> {
                    if (kw == null) return true;
                    NguoiDung nd = tk.getNguoiDung();
                    return containsIgnoreCase(nd.getMaNguoiDung(), kw)
                            || containsIgnoreCase(tk.getTenDangNhap(), kw)
                            || containsIgnoreCase(nd.getHoTen(), kw)
                            || containsIgnoreCase(nd.getEmail(), kw)
                            || containsIgnoreCase(nd.getSoDienThoai(), kw)
                            || containsIgnoreCase(nd.getDonViKhoa(), kw);
                })
                .map(this::toAccountResponse)
                .toList();
    }

    @Transactional
    public TaiKhoanAdminResponse createAccount(CreateTaiKhoanRequest req) {
        String code = req.maNguoiDung().trim();
        String username = req.tenDangNhap().trim();
        String fullName = req.hoTen().trim();
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        String phone = req.soDienThoai().trim();
        String unit = trimToNull(req.donViKhoa());

        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException("Mã người dùng chỉ gồm chữ, số, dấu _ hoặc - (2–20 ký tự).");
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException("Tên đăng nhập chỉ gồm chữ, số, dấu ., _ hoặc - (3–50 ký tự).");
        }
        if (nguoiDungRepository.existsByMaNguoiDungIgnoreCase(code)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Mã người dùng '" + code + "' đã tồn tại.");
        }
        if (taiKhoanRepository.existsByTenDangNhapIgnoreCase(username)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Tên đăng nhập '" + username + "' đã tồn tại.");
        }
        if (nguoiDungRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Email '" + email + "' đã được sử dụng.");
        }

        VaiTroEnum roleEnum = parseVaiTro(req.vaiTro());
        VaiTro vaiTro = vaiTroRepository.findByTenVaiTro(roleEnum)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò: " + roleEnum));
        LoaiNguoiMuon loai = resolveLoaiNguoiMuon(roleEnum, req.loaiNguoiMuon());

        String rawPassword = StringUtils.hasText(req.matKhau()) ? req.matKhau().trim() : DEFAULT_INITIAL_PASSWORD;
        validatePasswordComplexity(rawPassword);

        NguoiDung nd = new NguoiDung();
        nd.setMaNguoiDung(code);
        nd.setHoTen(fullName);
        nd.setEmail(email);
        nd.setSoDienThoai(phone);
        nd.setDonViKhoa(unit);
        nd.setLoaiNguoiMuon(loai);
        nd.setDaXoa(false);
        nd.setNgayXoa(null);
        nd = nguoiDungRepository.save(nd);

        TaiKhoan tk = new TaiKhoan();
        tk.setNguoiDung(nd);
        tk.setVaiTro(vaiTro);
        tk.setTenDangNhap(username);
        tk.setMatKhau(passwordEncoder.encode(rawPassword));
        tk.setTrangThai(true);
        tk.setSoLanSaiMatKhau(0);
        tk.setThoiGianKhoaDen(null);
        tk.setBatBuocDoiMatKhau(req.batBuocDoiMatKhau() != null ? req.batBuocDoiMatKhau() : true);
        tk = taiKhoanRepository.save(tk);

        return toAccountResponse(tk);
    }

    @Transactional
    public TaiKhoanAdminResponse updateAccount(String actorUsername, Long id, UpdateTaiKhoanRequest req) {
        TaiKhoan tk = taiKhoanRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản id=" + id));
        NguoiDung nd = tk.getNguoiDung();
        if (Boolean.TRUE.equals(nd.getDaXoa())) {
            throw new BusinessException("Tài khoản đã bị xóa mềm. Vui lòng khôi phục trước khi chỉnh sửa.");
        }

        String code = req.maNguoiDung().trim();
        String fullName = req.hoTen().trim();
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        String phone = req.soDienThoai().trim();
        String unit = trimToNull(req.donViKhoa());

        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException("Mã người dùng chỉ gồm chữ, số, dấu _ hoặc - (2–20 ký tự).");
        }
        if (nguoiDungRepository.existsByMaNguoiDungIgnoreCaseAndIdNot(code, nd.getId())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Mã người dùng '" + code + "' đã tồn tại.");
        }
        if (nguoiDungRepository.existsByEmailIgnoreCaseAndIdNot(email, nd.getId())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Email '" + email + "' đã được sử dụng.");
        }

        VaiTroEnum oldRole = tk.getVaiTro().getTenVaiTro();
        VaiTroEnum newRole = parseVaiTro(req.vaiTro());
        if (oldRole == VaiTroEnum.QuanTriVien && newRole != VaiTroEnum.QuanTriVien) {
            if (tk.getTenDangNhap().equalsIgnoreCase(actorUsername)) {
                throw new BusinessException("Không thể tự hạ quyền tài khoản Quản trị viên đang đăng nhập.");
            }
            if (Boolean.TRUE.equals(tk.getTrangThai()) && taiKhoanRepository.countActiveAdmins() <= 1) {
                throw new BusinessException("Không thể hạ quyền Quản trị viên đang hoạt động cuối cùng của hệ thống.");
            }
        }

        VaiTro vaiTro = vaiTroRepository.findByTenVaiTro(newRole)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò: " + newRole));
        LoaiNguoiMuon loai = resolveLoaiNguoiMuon(newRole, req.loaiNguoiMuon());

        nd.setMaNguoiDung(code);
        nd.setHoTen(fullName);
        nd.setEmail(email);
        nd.setSoDienThoai(phone);
        nd.setDonViKhoa(unit);
        nd.setLoaiNguoiMuon(loai);
        nguoiDungRepository.save(nd);

        tk.setVaiTro(vaiTro);
        tk = taiKhoanRepository.save(tk);
        return toAccountResponse(tk);
    }

    @Transactional
    public TaiKhoanAdminResponse toggleAccountStatus(String actorUsername, Long id, boolean trangThai) {
        TaiKhoan tk = taiKhoanRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản id=" + id));
        NguoiDung nd = tk.getNguoiDung();
        if (Boolean.TRUE.equals(nd.getDaXoa())) {
            throw new BusinessException("Không thể khóa/mở tài khoản đã bị xóa mềm. Vui lòng khôi phục trước.");
        }

        if (!trangThai) {
            if (tk.getTenDangNhap().equalsIgnoreCase(actorUsername)) {
                throw new BusinessException("Không thể tự khóa tài khoản đang đăng nhập.");
            }
            if (tk.getVaiTro().getTenVaiTro() == VaiTroEnum.QuanTriVien
                    && Boolean.TRUE.equals(tk.getTrangThai())
                    && taiKhoanRepository.countActiveAdmins() <= 1) {
                throw new BusinessException("Không thể khóa Quản trị viên đang hoạt động cuối cùng của hệ thống.");
            }
            tk.setTrangThai(false);
        } else {
            tk.setTrangThai(true);
            tk.setSoLanSaiMatKhau(0);
            tk.setThoiGianKhoaDen(null);
        }

        return toAccountResponse(taiKhoanRepository.save(tk));
    }

    @Transactional
    public TaiKhoanAdminResponse resetPassword(Long id, ResetPasswordRequest req) {
        TaiKhoan tk = taiKhoanRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản id=" + id));
        if (Boolean.TRUE.equals(tk.getNguoiDung().getDaXoa())) {
            throw new BusinessException("Không thể đặt lại mật khẩu cho tài khoản đã bị xóa mềm.");
        }

        String rawPassword = (req != null && StringUtils.hasText(req.matKhauMoi()))
                ? req.matKhauMoi().trim()
                : DEFAULT_INITIAL_PASSWORD;
        validatePasswordComplexity(rawPassword);

        boolean forceChange = (req != null && req.batBuocDoiMatKhau() != null) ? req.batBuocDoiMatKhau() : true;
        tk.setMatKhau(passwordEncoder.encode(rawPassword));
        tk.setSoLanSaiMatKhau(0);
        tk.setThoiGianKhoaDen(null);
        tk.setBatBuocDoiMatKhau(forceChange);

        return toAccountResponse(taiKhoanRepository.save(tk));
    }

    @Transactional
    public TaiKhoanAdminResponse softDeleteAccount(String actorUsername, Long id) {
        TaiKhoan tk = taiKhoanRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản id=" + id));
        NguoiDung nd = tk.getNguoiDung();
        if (Boolean.TRUE.equals(nd.getDaXoa())) {
            throw new BusinessException("Tài khoản này đã được xóa mềm trước đó.");
        }
        if (tk.getTenDangNhap().equalsIgnoreCase(actorUsername)) {
            throw new BusinessException("Không thể tự xóa tài khoản đang đăng nhập.");
        }
        if (tk.getVaiTro().getTenVaiTro() == VaiTroEnum.QuanTriVien
                && Boolean.TRUE.equals(tk.getTrangThai())
                && taiKhoanRepository.countActiveAdmins() <= 1) {
            throw new BusinessException("Không thể xóa Quản trị viên đang hoạt động cuối cùng của hệ thống.");
        }
        if (phieuMuonRepository.existsActiveLoanByNguoiMuon(nd.getId())) {
            throw new BusinessException("Không thể xóa mềm tài khoản đang có phiếu mượn hoạt động (Chờ duyệt / Đã duyệt / Đang mượn).");
        }
        if (phieuViPhamRepository.existsByPhieuMuonNguoiMuonIdAndDaThanhToanFalse(nd.getId())) {
            throw new BusinessException("Không thể xóa mềm tài khoản đang còn biên bản vi phạm chưa thanh toán.");
        }

        nd.setDaXoa(true);
        nd.setNgayXoa(LocalDateTime.now());
        nguoiDungRepository.save(nd);

        tk.setTrangThai(false);
        return toAccountResponse(taiKhoanRepository.save(tk));
    }

    @Transactional
    public TaiKhoanAdminResponse restoreAccount(Long id) {
        TaiKhoan tk = taiKhoanRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản id=" + id));
        NguoiDung nd = tk.getNguoiDung();
        if (!Boolean.TRUE.equals(nd.getDaXoa())) {
            throw new BusinessException("Tài khoản này chưa bị xóa mềm.");
        }

        nd.setDaXoa(false);
        nd.setNgayXoa(null);
        nguoiDungRepository.save(nd);

        tk.setTrangThai(true);
        tk.setSoLanSaiMatKhau(0);
        tk.setThoiGianKhoaDen(null);
        return toAccountResponse(taiKhoanRepository.save(tk));
    }

    public byte[] generateImportTemplateExcel() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("NguoiMuon");

            DataFormat fmt = workbook.createDataFormat();
            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setDataFormat(fmt.getFormat("@"));

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            String[] headers = {
                    "Mã người dùng (*)",
                    "Họ và tên (*)",
                    "Email (*)",
                    "Số điện thoại (*)",
                    "Đơn vị / Khoa",
                    "Đối tượng (*) [SinhVien|GiangVien|CanBo]",
                    "Tên đăng nhập (tùy chọn)"
            };
            int[] widths = {20, 26, 28, 18, 24, 34, 24};

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, widths[i] * 256);
                sheet.setDefaultColumnStyle(i, textStyle);
            }

            String[][] samples = {
                    {"SV101", "Nguyễn Minh Anh", "sv101@ptit.edu.vn", "0912345601", "Khoa CNTT", "SinhVien", "sv101"},
                    {"GV101", "TS. Phạm Hoàng Nam", "gv101@ptit.edu.vn", "0912345602", "Khoa Điện tử", "GiangVien", "gv101"}
            };
            for (int r = 0; r < samples.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < samples[r].length; c++) {
                    Cell cell = row.createCell(c);
                    cell.setCellStyle(textStyle);
                    cell.setCellValue(samples[r][c]);
                }
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Không thể tạo file mẫu Excel: " + ex.getMessage());
        }
    }

    @Transactional
    public ImportUsersResponse importBorrowersFromExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn file Excel (.xlsx) để import.");
        }
        if (file.getSize() > MAX_EXCEL_BYTES) {
            throw new BusinessException("Dung lượng file Excel tối đa 5MB.");
        }
        String origName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!origName.endsWith(".xlsx")) {
            throw new BusinessException("Chỉ hỗ trợ định dạng file Excel .xlsx.");
        }

        VaiTro borrowerRole = vaiTroRepository.findByTenVaiTro(VaiTroEnum.NguoiMuon)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò NguoiMuon."));
        String encodedDefaultPwd = passwordEncoder.encode(DEFAULT_INITIAL_PASSWORD);
        DataFormatter formatter = new DataFormatter();

        List<ImportUserRowResult> results = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();
        int okCount = 0;
        int failCount = 0;

        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new BusinessException("File Excel không có trang tính dữ liệu nào.");
            }
            Sheet sheet = workbook.getSheetAt(0);
            int lastRow = sheet.getLastRowNum();

            for (int r = 1; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String code = readCell(formatter, row, 0);
                String fullName = readCell(formatter, row, 1);
                String email = readCell(formatter, row, 2).toLowerCase(Locale.ROOT);
                String phone = readCell(formatter, row, 3);
                String unit = trimToNull(readCell(formatter, row, 4));
                String loaiRaw = readCell(formatter, row, 5);
                String usernameRaw = readCell(formatter, row, 6);

                if (code.isEmpty() && fullName.isEmpty() && email.isEmpty() && phone.isEmpty()) {
                    continue;
                }

                String username = usernameRaw.isEmpty() ? code.toLowerCase(Locale.ROOT) : usernameRaw;
                int excelLine = r + 1;

                String err = validateImportRow(code, fullName, email, phone, loaiRaw, username,
                        seenCodes, seenEmails, seenUsernames);
                if (err != null) {
                    results.add(new ImportUserRowResult(excelLine, code, username, email, false, err));
                    failCount++;
                    continue;
                }

                LoaiNguoiMuon loai = LoaiNguoiMuon.valueOf(loaiRaw.trim());

                NguoiDung nd = new NguoiDung();
                nd.setMaNguoiDung(code);
                nd.setHoTen(fullName);
                nd.setEmail(email);
                nd.setSoDienThoai(phone);
                nd.setDonViKhoa(unit);
                nd.setLoaiNguoiMuon(loai);
                nd.setDaXoa(false);
                nd.setNgayXoa(null);
                nd = nguoiDungRepository.save(nd);

                TaiKhoan tk = new TaiKhoan();
                tk.setNguoiDung(nd);
                tk.setVaiTro(borrowerRole);
                tk.setTenDangNhap(username);
                tk.setMatKhau(encodedDefaultPwd);
                tk.setTrangThai(true);
                tk.setSoLanSaiMatKhau(0);
                tk.setThoiGianKhoaDen(null);
                tk.setBatBuocDoiMatKhau(true);
                taiKhoanRepository.save(tk);

                seenCodes.add(code.toLowerCase(Locale.ROOT));
                seenEmails.add(email);
                seenUsernames.add(username.toLowerCase(Locale.ROOT));

                results.add(new ImportUserRowResult(excelLine, code, username, email, true, "Tạo tài khoản thành công"));
                okCount++;
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Không thể đọc file Excel. Vui lòng kiểm tra đúng định dạng .xlsx.");
        }

        if (results.isEmpty()) {
            throw new BusinessException("File Excel không có dòng dữ liệu người mượn nào (tính từ dòng 2).");
        }

        return new ImportUsersResponse(results.size(), okCount, failCount, DEFAULT_INITIAL_PASSWORD, results);
    }

    private String validateImportRow(String code, String fullName, String email, String phone,
                                     String loaiRaw, String username,
                                     Set<String> seenCodes, Set<String> seenEmails, Set<String> seenUsernames) {
        if (!StringUtils.hasText(code) || !CODE_PATTERN.matcher(code).matches()) {
            return "Mã người dùng không hợp lệ (2–20 ký tự chữ/số/_/-)";
        }
        if (!StringUtils.hasText(fullName) || fullName.length() < 2 || fullName.length() > 100) {
            return "Họ và tên phải từ 2 đến 100 ký tự";
        }
        if (!StringUtils.hasText(email) || email.length() > 100 || !EMAIL_PATTERN.matcher(email).matches()) {
            return "Email không đúng định dạng";
        }
        if (!StringUtils.hasText(phone) || !PHONE_PATTERN.matcher(phone).matches()) {
            return "Số điện thoại phải gồm đúng 10 chữ số bắt đầu bằng 0";
        }
        try {
            LoaiNguoiMuon.valueOf(loaiRaw.trim());
        } catch (Exception ex) {
            return "Đối tượng phải là SinhVien, GiangVien hoặc CanBo";
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            return "Tên đăng nhập không hợp lệ (3–50 ký tự chữ/số/./_/-)";
        }
        String codeKey = code.toLowerCase(Locale.ROOT);
        String userKey = username.toLowerCase(Locale.ROOT);
        if (seenCodes.contains(codeKey) || nguoiDungRepository.existsByMaNguoiDungIgnoreCase(code)) {
            return "Trùng mã người dùng '" + code + "'";
        }
        if (seenEmails.contains(email) || nguoiDungRepository.existsByEmailIgnoreCase(email)) {
            return "Trùng email '" + email + "'";
        }
        if (seenUsernames.contains(userKey) || taiKhoanRepository.existsByTenDangNhapIgnoreCase(username)) {
            return "Trùng tên đăng nhập '" + username + "'";
        }
        return null;
    }

    private String readCell(DataFormatter formatter, Row row, int col) {
        Cell cell = row.getCell(col);
        if (cell == null) return "";
        return formatter.formatCellValue(cell).trim();
    }

    private VaiTroEnum parseVaiTro(String raw) {
        try {
            return VaiTroEnum.valueOf(raw.trim());
        } catch (Exception ex) {
            throw new BusinessException("Vai trò không hợp lệ. Chỉ chấp nhận: NguoiMuon, NhanVienQL, QuanTriVien.");
        }
    }

    private LoaiNguoiMuon resolveLoaiNguoiMuon(VaiTroEnum role, String raw) {
        if (role != VaiTroEnum.NguoiMuon) {
            return null;
        }
        if (!StringUtils.hasText(raw)) {
            throw new BusinessException("Vui lòng chọn đối tượng người mượn (SinhVien, GiangVien hoặc CanBo).");
        }
        try {
            return LoaiNguoiMuon.valueOf(raw.trim());
        } catch (Exception ex) {
            throw new BusinessException("Đối tượng người mượn không hợp lệ. Chỉ chấp nhận: SinhVien, GiangVien, CanBo.");
        }
    }

    private void validatePasswordComplexity(String password) {
        if (!StringUtils.hasText(password) || password.length() < 8) {
            throw new BusinessException("Mật khẩu phải có ít nhất 8 ký tự.");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new BusinessException("Mật khẩu phải chứa ít nhất 1 chữ cái và 1 chữ số.");
        }
    }

    private boolean containsIgnoreCase(String value, String kwLower) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(kwLower);
    }

    private TaiKhoanAdminResponse toAccountResponse(TaiKhoan tk) {
        NguoiDung nd = tk.getNguoiDung();
        return new TaiKhoanAdminResponse(
                tk.getId(),
                nd.getId(),
                nd.getMaNguoiDung(),
                tk.getTenDangNhap(),
                nd.getHoTen(),
                nd.getEmail(),
                nd.getSoDienThoai(),
                nd.getDonViKhoa(),
                tk.getVaiTro().getTenVaiTro().name(),
                nd.getLoaiNguoiMuon() != null ? nd.getLoaiNguoiMuon().name() : null,
                tk.getTrangThai(),
                nd.getDaXoa(),
                nd.getNgayXoa(),
                tk.getSoLanSaiMatKhau(),
                tk.getThoiGianKhoaDen(),
                tk.getBatBuocDoiMatKhau(),
                tk.getLanDangNhapCuoi()
        );
    }
}
