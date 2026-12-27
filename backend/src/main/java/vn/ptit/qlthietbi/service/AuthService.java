package vn.ptit.qlthietbi.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.common.exception.ResourceNotFoundException;
import vn.ptit.qlthietbi.dto.auth.ChangePasswordRequest;
import vn.ptit.qlthietbi.dto.auth.LoginRequest;
import vn.ptit.qlthietbi.dto.auth.LoginResponse;
import vn.ptit.qlthietbi.dto.auth.ProfileResponse;
import vn.ptit.qlthietbi.dto.auth.UpdateProfileRequest;
import vn.ptit.qlthietbi.entity.CauHinhHeThong;
import vn.ptit.qlthietbi.entity.ChinhSachMuon;
import vn.ptit.qlthietbi.entity.NguoiDung;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.repository.CauHinhHeThongRepository;
import vn.ptit.qlthietbi.repository.ChinhSachMuonRepository;
import vn.ptit.qlthietbi.repository.NguoiDungRepository;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;
import vn.ptit.qlthietbi.security.JwtTokenProvider;
import vn.ptit.qlthietbi.security.TokenBlacklistService;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Xử lý nghiệp vụ xác thực & hồ sơ cá nhân (U1, U2, U3).
 */
@Service
public class AuthService {

    private final TaiKhoanRepository taiKhoanRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final CauHinhHeThongRepository cauHinhHeThongRepository;
    private final ChinhSachMuonRepository chinhSachMuonRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;

    public AuthService(TaiKhoanRepository taiKhoanRepository,
                       NguoiDungRepository nguoiDungRepository,
                       CauHinhHeThongRepository cauHinhHeThongRepository,
                       ChinhSachMuonRepository chinhSachMuonRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       TokenBlacklistService tokenBlacklistService) {
        this.taiKhoanRepository = taiKhoanRepository;
        this.nguoiDungRepository = nguoiDungRepository;
        this.cauHinhHeThongRepository = cauHinhHeThongRepository;
        this.chinhSachMuonRepository = chinhSachMuonRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse login(LoginRequest req) {
        String identifier = req.tenDangNhap().trim();
        TaiKhoan tk = taiKhoanRepository.findByIdentifierWithDetails(identifier)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNAUTHORIZED, "Tên đăng nhập hoặc mật khẩu không chính xác"));

        NguoiDung nd = tk.getNguoiDung();
        if (Boolean.TRUE.equals(nd.getDaXoa()) || !Boolean.TRUE.equals(tk.getTrangThai())) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa. Vui lòng liên hệ Quản trị viên.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (tk.getThoiGianKhoaDen() != null) {
            if (tk.getThoiGianKhoaDen().isAfter(now)) {
                long remainMin = Math.max(1, Duration.between(now, tk.getThoiGianKhoaDen()).toMinutes() + 1);
                throw new BusinessException(
                        HttpStatus.FORBIDDEN,
                        "Tài khoản đang bị tạm khóa do nhập sai mật khẩu nhiều lần. Vui lòng thử lại sau khoảng "
                                + remainMin + " phút.");
            }
            tk.setSoLanSaiMatKhau(0);
            tk.setThoiGianKhoaDen(null);
        }

        int maxFail = Math.max(1, Math.min(getConfigInt("MAX_SAI_MAT_KHAU", 5), 5));
        int lockMinutes = Math.max(1, getConfigInt("PHUT_KHOA_TAM", 15));

        if (!passwordEncoder.matches(req.matKhau(), tk.getMatKhau())) {
            int nextFail = Math.min(tk.getSoLanSaiMatKhau() + 1, maxFail);
            tk.setSoLanSaiMatKhau(nextFail);
            if (nextFail >= maxFail) {
                tk.setThoiGianKhoaDen(now.plusMinutes(lockMinutes));
                taiKhoanRepository.save(tk);
                throw new BusinessException(
                        HttpStatus.FORBIDDEN,
                        "Bạn đã nhập sai mật khẩu " + maxFail + " lần liên tiếp. Tài khoản bị tạm khóa "
                                + lockMinutes + " phút.");
            }
            taiKhoanRepository.save(tk);
            int remaining = maxFail - nextFail;
            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    "Tên đăng nhập hoặc mật khẩu không chính xác (còn " + remaining + " lần thử).");
        }

        tk.setSoLanSaiMatKhau(0);
        tk.setThoiGianKhoaDen(null);
        tk.setLanDangNhapCuoi(now);
        taiKhoanRepository.save(tk);

        String role = tk.getVaiTro().getTenVaiTro().name();
        String token = jwtTokenProvider.generateToken(tk.getTenDangNhap(), role);

        return new LoginResponse(
                token,
                "Bearer",
                tk.getTenDangNhap(),
                nd.getHoTen(),
                role,
                nd.getId(),
                nd.getMaNguoiDung(),
                nd.getEmail(),
                nd.getLoaiNguoiMuon() != null ? nd.getLoaiNguoiMuon().name() : null,
                Boolean.TRUE.equals(tk.getBatBuocDoiMatKhau())
        );
    }

    public void logout(String authorizationHeader) {
        if (StringUtils.hasText(authorizationHeader) && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7);
            if (jwtTokenProvider.validateToken(token)) {
                tokenBlacklistService.blacklist(token, jwtTokenProvider.getExpiration(token));
            }
        }
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(String username) {
        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        return toProfileResponse(tk);
    }

    @Transactional
    public ProfileResponse updateProfile(String username, UpdateProfileRequest req) {
        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
        NguoiDung nd = tk.getNguoiDung();

        String normalizedEmail = req.email().trim().toLowerCase();
        String normalizedPhone = req.soDienThoai().trim();

        if (nguoiDungRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, nd.getId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Email đã được sử dụng bởi tài khoản khác");
        }

        nd.setEmail(normalizedEmail);
        nd.setSoDienThoai(normalizedPhone);
        nguoiDungRepository.save(nd);

        return toProfileResponse(tk);
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest req) {
        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));

        if (!passwordEncoder.matches(req.matKhauHienTai(), tk.getMatKhau())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không chính xác");
        }
        if (!req.matKhauMoi().equals(req.xacNhanMatKhauMoi())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Xác nhận mật khẩu mới không khớp");
        }
        if (req.matKhauMoi().equals(req.matKhauHienTai())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Mật khẩu mới không được trùng mật khẩu hiện tại");
        }
        if (!req.matKhauMoi().matches(".*[A-Za-z].*") || !req.matKhauMoi().matches(".*\\d.*")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải chứa ít nhất 1 chữ cái và 1 chữ số");
        }

        tk.setMatKhau(passwordEncoder.encode(req.matKhauMoi()));
        tk.setBatBuocDoiMatKhau(false);
        taiKhoanRepository.save(tk);
    }

    private ProfileResponse toProfileResponse(TaiKhoan tk) {
        NguoiDung nd = tk.getNguoiDung();
        Integer soTbToiDa = null;
        Integer soNgayMuonToiDa = null;
        if (nd.getLoaiNguoiMuon() != null) {
            ChinhSachMuon cs = chinhSachMuonRepository.findByLoaiNguoiMuon(nd.getLoaiNguoiMuon()).orElse(null);
            if (cs != null) {
                soTbToiDa = cs.getSoTbToiDa();
                soNgayMuonToiDa = cs.getSoNgayMuonToiDa();
            }
        }
        return new ProfileResponse(
                nd.getId(),
                nd.getMaNguoiDung(),
                tk.getTenDangNhap(),
                nd.getHoTen(),
                nd.getEmail(),
                nd.getSoDienThoai(),
                nd.getDonViKhoa(),
                nd.getLoaiNguoiMuon() != null ? nd.getLoaiNguoiMuon().name() : null,
                tk.getVaiTro().getTenVaiTro().name(),
                Boolean.TRUE.equals(tk.getBatBuocDoiMatKhau()),
                tk.getLanDangNhapCuoi(),
                soTbToiDa,
                soNgayMuonToiDa
        );
    }

    private int getConfigInt(String key, int defaultValue) {
        return cauHinhHeThongRepository.findByMaThamSo(key)
                .map(CauHinhHeThong::getGiaTri)
                .map(val -> {
                    try {
                        return Integer.parseInt(val.trim());
                    } catch (NumberFormatException e) {
                        return defaultValue;
                    }
                })
                .orElse(defaultValue);
    }
}
