package vn.ptit.qlthietbi.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.ptit.qlthietbi.common.dto.ApiResponse;
import vn.ptit.qlthietbi.dto.auth.ChangePasswordRequest;
import vn.ptit.qlthietbi.dto.auth.LoginRequest;
import vn.ptit.qlthietbi.dto.auth.LoginResponse;
import vn.ptit.qlthietbi.dto.auth.ProfileResponse;
import vn.ptit.qlthietbi.dto.auth.UpdateProfileRequest;
import vn.ptit.qlthietbi.service.AuthService;

/**
 * U1–U3: Đăng nhập, đăng xuất, hồ sơ cá nhân & đổi mật khẩu
 * Xem quy hoạch endpoint chi tiết tại docs/README_API_ENDPOINTS.md
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request), "Đăng nhập thành công");
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        authService.logout(authHeader);
        return ApiResponse.ok(null, "Đăng xuất thành công");
    }

    @GetMapping("/me")
    public ApiResponse<ProfileResponse> getProfile(Authentication authentication) {
        return ApiResponse.ok(authService.getProfile(authentication.getName()));
    }

    @PutMapping("/me")
    public ApiResponse<ProfileResponse> updateProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(
                authService.updateProfile(authentication.getName(), request),
                "Cập nhật thông tin cá nhân thành công");
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(authentication.getName(), request);
        return ApiResponse.ok(null, "Đổi mật khẩu thành công");
    }
}
