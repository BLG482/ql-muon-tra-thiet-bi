package vn.ptit.qlthietbi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.ptit.qlthietbi.entity.NguoiDung;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.repository.NguoiDungRepository;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private NguoiDungRepository nguoiDungRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @AfterEach
    void restoreSeedBorrower() {
        taiKhoanRepository.findByTenDangNhapWithDetails("sv001").ifPresent(tk -> {
            tk.setSoLanSaiMatKhau(0);
            tk.setThoiGianKhoaDen(null);
            tk.setTrangThai(true);
            tk.setBatBuocDoiMatKhau(false);
            tk.setMatKhau(passwordEncoder.encode("Password@123"));
            taiKhoanRepository.save(tk);

            NguoiDung nd = tk.getNguoiDung();
            nd.setEmail("sv001@ptit.edu.vn");
            nd.setSoDienThoai("0901000003");
            nguoiDungRepository.save(nd);
        });
    }

    @Test
    void loginAllThreeRolesAndByEmail() throws Exception {
        loginAndVerifyRole("admin", "Password@123", "QuanTriVien");
        loginAndVerifyRole("staff01", "Password@123", "NhanVienQL");
        loginAndVerifyRole("sv001", "Password@123", "NguoiMuon");
        loginAndVerifyRole("sv001@ptit.edu.vn", "Password@123", "NguoiMuon");
    }

    @Test
    void wrongPasswordLocksTemporarilyAfterMaxAttempts() throws Exception {
        for (int i = 1; i <= 4; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tenDangNhap\":\"sv001\",\"matKhau\":\"WrongPass1\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.success").value(false));
        }

        // Lần sai thứ 5 -> tạm khóa
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv001\",\"matKhau\":\"WrongPass1\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        TaiKhoan locked = taiKhoanRepository.findByTenDangNhap("sv001").orElseThrow();
        assertEquals(5, locked.getSoLanSaiMatKhau());
        assertNotNull(locked.getThoiGianKhoaDen());

        // Dù nhập đúng mật khẩu trong lúc đang bị tạm khóa vẫn phải trả 403
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv001\",\"matKhau\":\"Password@123\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void profileUpdateValidationAndPasswordChangeAndLogoutBlacklist() throws Exception {
        String token = loginAndVerifyRole("sv001", "Password@123", "NguoiMuon");

        // GET /api/auth/me
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maNguoiDung").value("SV001"))
                .andExpect(jsonPath("$.data.soTbToiDa").value(3))
                .andExpect(jsonPath("$.data.soNgayMuonToiDa").value(7));

        // PUT /api/auth/me — lỗi SĐT sai định dạng
        mockMvc.perform(put("/api/auth/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sv001@ptit.edu.vn\",\"soDienThoai\":\"12345\"}"))
                .andExpect(status().isBadRequest());

        // PUT /api/auth/me — lỗi trùng email với admin
        mockMvc.perform(put("/api/auth/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@ptit.edu.vn\",\"soDienThoai\":\"0912345678\"}"))
                .andExpect(status().isBadRequest());

        // PUT /api/auth/me — cập nhật hợp lệ
        mockMvc.perform(put("/api/auth/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sv001.updated@ptit.edu.vn\",\"soDienThoai\":\"0912345678\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("sv001.updated@ptit.edu.vn"))
                .andExpect(jsonPath("$.data.soDienThoai").value("0912345678"));

        // PUT /api/auth/password — đổi mật khẩu thành công
        mockMvc.perform(put("/api/auth/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matKhauHienTai\":\"Password@123\",\"matKhauMoi\":\"NewPass@2026\",\"xacNhanMatKhauMoi\":\"NewPass@2026\"}"))
                .andExpect(status().isOk());

        // Mật khẩu cũ không đăng nhập được nữa, mật khẩu mới thành công
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv001\",\"matKhau\":\"Password@123\"}"))
                .andExpect(status().isUnauthorized());

        String newToken = loginAndVerifyRole("sv001", "NewPass@2026", "NguoiMuon");

        // Logout -> token bị thu hồi không gọi được /api/auth/me nữa
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + newToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + newToken))
                .andExpect(status().isUnauthorized());

        // RBAC: người mượn không truy cập được /api/admin/**
        mockMvc.perform(get("/api/admin/dashboard/kpi").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    private String loginAndVerifyRole(String username, String password, String expectedRole) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"tenDangNhap\":\"%s\",\"matKhau\":\"%s\"}", username, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.vaiTro").value(expectedRole))
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = root.path("data").path("accessToken").asText();
        assertTrue(token != null && !token.isBlank());
        return token;
    }
}
