package vn.ptit.qlthietbi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminUserManagementTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long maxNdId;

    @BeforeEach
    void captureBaseline() {
        Long v = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM NGUOI_DUNG", Long.class);
        maxNdId = v != null ? v : 0L;
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("UPDATE TAI_KHOAN SET trang_thai = TRUE, vai_tro_id = 1, so_lan_sai_mat_khau = 0, thoi_gian_khoa_den = NULL, bat_buoc_doi_mat_khau = FALSE WHERE nguoi_dung_id = 1");
        jdbcTemplate.update("UPDATE NGUOI_DUNG SET da_xoa = FALSE, ngay_xoa = NULL WHERE id <= ?", maxNdId);
        jdbcTemplate.update("DELETE FROM TAI_KHOAN WHERE nguoi_dung_id > ?", maxNdId);
        jdbcTemplate.update("DELETE FROM NGUOI_DUNG WHERE id > ?", maxNdId);
    }

    @Test
    void rbacBlocksStaffAndBorrowerOnAccountEndpoints() throws Exception {
        String staffToken = login("staff01", "Password@123");
        String borrowerToken = login("sv001", "Password@123");
        MockMultipartFile dummyFile = new MockMultipartFile(
                "file", "test.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new byte[]{1, 2, 3});

        for (String tok : new String[]{staffToken, borrowerToken}) {
            mockMvc.perform(get("/api/admin/tai-khoan").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/admin/tai-khoan")
                            .header("Authorization", "Bearer " + tok)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "maNguoiDung": "SV800",
                                      "tenDangNhap": "sv800",
                                      "hoTen": "Test RBAC",
                                      "email": "sv800@ptit.edu.vn",
                                      "soDienThoai": "0911111800",
                                      "vaiTro": "NguoiMuon",
                                      "loaiNguoiMuon": "SinhVien"
                                    }
                                    """))
                    .andExpect(status().isForbidden());
            mockMvc.perform(multipart("/api/admin/tai-khoan/import")
                            .file(dummyFile)
                            .header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/tai-khoan/import-template")
                            .header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void crudLockUnlockResetPasswordSoftDeleteAndRestoreWorkEndToEnd() throws Exception {
        String adminToken = login("admin", "Password@123");

        // Create new borrower account (default password Password@123, batBuocDoiMatKhau = true)
        MvcResult createRes = mockMvc.perform(post("/api/admin/tai-khoan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maNguoiDung": "SV_TEST_01",
                                  "tenDangNhap": "sv_test_01",
                                  "hoTen": "Nguyễn Test Một",
                                  "email": "sv_test_01@ptit.edu.vn",
                                  "soDienThoai": "0912345001",
                                  "donViKhoa": "Khoa CNTT",
                                  "vaiTro": "NguoiMuon",
                                  "loaiNguoiMuon": "SinhVien"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenDangNhap").value("sv_test_01"))
                .andExpect(jsonPath("$.data.batBuocDoiMatKhau").value(true))
                .andReturn();
        long accountId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        long userId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("nguoiDungId").asLong();

        // Duplicate code/email rejected with 409
        mockMvc.perform(post("/api/admin/tai-khoan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maNguoiDung": "SV_TEST_01",
                                  "tenDangNhap": "sv_test_dup",
                                  "hoTen": "Trùng Mã",
                                  "email": "dup@ptit.edu.vn",
                                  "soDienThoai": "0912345099",
                                  "vaiTro": "NguoiMuon",
                                  "loaiNguoiMuon": "SinhVien"
                                }
                                """))
                .andExpect(status().isConflict());

        // New user can login with default password and receives batBuocDoiMatKhau=true
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv_test_01\",\"matKhau\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batBuocDoiMatKhau").value(true));

        // Update info and borrower type
        mockMvc.perform(put("/api/admin/tai-khoan/" + accountId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maNguoiDung": "SV_TEST_01",
                                  "hoTen": "Nguyễn Test Đã Sửa",
                                  "email": "sv_test_01_new@ptit.edu.vn",
                                  "soDienThoai": "0912345002",
                                  "donViKhoa": "Khoa Viễn thông",
                                  "vaiTro": "NguoiMuon",
                                  "loaiNguoiMuon": "CanBo"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hoTen").value("Nguyễn Test Đã Sửa"))
                .andExpect(jsonPath("$.data.loaiNguoiMuon").value("CanBo"));

        // Lock account -> login returns 403
        mockMvc.perform(post("/api/admin/tai-khoan/" + accountId + "/trang-thai")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trangThai\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value(false));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv_test_01\",\"matKhau\":\"Password@123\"}"))
                .andExpect(status().isForbidden());

        // Unlock -> login works again
        mockMvc.perform(post("/api/admin/tai-khoan/" + accountId + "/trang-thai")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trangThai\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value(true));

        // Reset password -> old fails (401), new succeeds (200) with batBuocDoiMatKhau=true
        mockMvc.perform(post("/api/admin/tai-khoan/" + accountId + "/reset-password")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matKhauMoi\":\"NewPass@456\",\"batBuocDoiMatKhau\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv_test_01\",\"matKhau\":\"Password@123\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv_test_01\",\"matKhau\":\"NewPass@456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batBuocDoiMatKhau").value(true));

        // Soft delete -> verify da_xoa=TRUE and ngay_xoa IS NOT NULL, login blocked (403)
        mockMvc.perform(delete("/api/admin/tai-khoan/" + accountId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daXoa").value(true));
        Boolean daXoa = jdbcTemplate.queryForObject("SELECT da_xoa FROM NGUOI_DUNG WHERE id = ?", Boolean.class, userId);
        Object ngayXoa = jdbcTemplate.queryForObject("SELECT ngay_xoa FROM NGUOI_DUNG WHERE id = ?", Object.class, userId);
        assertEquals(Boolean.TRUE, daXoa);
        assertNotNull(ngayXoa);
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv_test_01\",\"matKhau\":\"NewPass@456\"}"))
                .andExpect(status().isForbidden());

        // Hidden by default, shown with includeDeleted=true
        MvcResult hiddenRes = mockMvc.perform(get("/api/admin/tai-khoan?keyword=sv_test_01")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        assertEquals(0, objectMapper.readTree(hiddenRes.getResponse().getContentAsString()).path("data").size());
        MvcResult shownRes = mockMvc.perform(get("/api/admin/tai-khoan?keyword=sv_test_01&includeDeleted=true")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        assertEquals(1, objectMapper.readTree(shownRes.getResponse().getContentAsString()).path("data").size());

        // Restore -> da_xoa=FALSE, ngay_xoa=NULL, login works
        mockMvc.perform(post("/api/admin/tai-khoan/" + accountId + "/khoi-phuc")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daXoa").value(false))
                .andExpect(jsonPath("$.data.trangThai").value(true));
        assertNull(jdbcTemplate.queryForObject("SELECT ngay_xoa FROM NGUOI_DUNG WHERE id = ?", Object.class, userId));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv_test_01\",\"matKhau\":\"NewPass@456\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void protectsAgainstSelfLockSelfDeleteAndLastActiveAdmin() throws Exception {
        String adminToken = login("admin", "Password@123");

        // Self-lock / self-delete / self-demote rejected
        mockMvc.perform(post("/api/admin/tai-khoan/1/trang-thai")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trangThai\":false}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/admin/tai-khoan/1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/admin/tai-khoan/1")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maNguoiDung": "AD001",
                                  "hoTen": "Quản trị viên Hệ thống",
                                  "email": "admin@ptit.edu.vn",
                                  "soDienThoai": "0901000001",
                                  "donViKhoa": "Trung tâm CNTT",
                                  "vaiTro": "NhanVienQL"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Create second admin, lock admin #1 -> succeeds, then second admin cannot lock/demote/delete self
        MvcResult createAdmin2 = mockMvc.perform(post("/api/admin/tai-khoan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maNguoiDung": "AD_TEST_02",
                                  "tenDangNhap": "admin02",
                                  "hoTen": "Admin Phụ",
                                  "email": "admin02@ptit.edu.vn",
                                  "soDienThoai": "0901000099",
                                  "donViKhoa": "Trung tâm CNTT",
                                  "vaiTro": "QuanTriVien",
                                  "batBuocDoiMatKhau": false
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long admin2Id = objectMapper.readTree(createAdmin2.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        String admin2Token = login("admin02", "Password@123");
        mockMvc.perform(post("/api/admin/tai-khoan/1/trang-thai")
                        .header("Authorization", "Bearer " + admin2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trangThai\":false}"))
                .andExpect(status().isOk());

        // Now admin2 is the last active admin -> cannot lock or demote or delete self
        mockMvc.perform(post("/api/admin/tai-khoan/" + admin2Id + "/trang-thai")
                        .header("Authorization", "Bearer " + admin2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trangThai\":false}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/admin/tai-khoan/" + admin2Id)
                        .header("Authorization", "Bearer " + admin2Token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void excelTemplateAndBulkImportValidateDuplicatesAndFormat() throws Exception {
        String adminToken = login("admin", "Password@123");

        // 1. Download template and parse with XSSFWorkbook
        MvcResult tplRes = mockMvc.perform(get("/api/admin/tai-khoan/import-template")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] tplBytes = tplRes.getResponse().getContentAsByteArray();
        assertTrue(tplBytes.length > 0);
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(tplBytes))) {
            assertEquals("NguoiMuon", wb.getSheetAt(0).getSheetName());
            assertTrue(wb.getSheetAt(0).getLastRowNum() >= 2);
        }

        // 2. Build test Excel with 5 rows (2 valid, 3 invalid)
        byte[] excelBytes;
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("NguoiMuon");
            Row hdr = sheet.createRow(0);
            String[] cols = {"Mã", "Họ tên", "Email", "SĐT", "Đơn vị", "Đối tượng", "Username"};
            for (int i = 0; i < cols.length; i++) hdr.createCell(i).setCellValue(cols[i]);

            writeRow(sheet.createRow(1), "SV901", "Trần Sinh Viên 901", "sv901@ptit.edu.vn", "0912345678", "Khoa CNTT", "SinhVien", "sv901");
            writeRow(sheet.createRow(2), "GV901", "PGS. Lê Giảng Viên", "gv901@ptit.edu.vn", "0912345679", "Khoa Điện tử", "GiangVien", "gv901");
            writeRow(sheet.createRow(3), "SV902", "Trùng Email DB", "sv001@ptit.edu.vn", "0912345680", "Khoa CNTT", "SinhVien", "sv902");
            writeRow(sheet.createRow(4), "SV901", "Trùng Mã Trong File", "sv901b@ptit.edu.vn", "0912345681", "Khoa CNTT", "SinhVien", "sv901b");
            writeRow(sheet.createRow(5), "SV903", "Sai Số ĐT", "sv903@ptit.edu.vn", "12345", "Khoa CNTT", "SinhVien", "sv903");
            wb.write(out);
            excelBytes = out.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file", "import_users.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                excelBytes);

        MvcResult importRes = mockMvc.perform(multipart("/api/admin/tai-khoan/import")
                        .file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tongSoDong").value(5))
                .andExpect(jsonPath("$.data.thanhCong").value(2))
                .andExpect(jsonPath("$.data.thatBai").value(3))
                .andExpect(jsonPath("$.data.matKhauMacDinh").value("Password@123"))
                .andReturn();

        JsonNode details = objectMapper.readTree(importRes.getResponse().getContentAsString())
                .path("data").path("ketQuaChiTiet");
        assertEquals(5, details.size());
        assertTrue(details.get(0).path("thanhCong").asBoolean());
        assertTrue(details.get(1).path("thanhCong").asBoolean());
        assertTrue(!details.get(2).path("thanhCong").asBoolean());
        assertTrue(!details.get(3).path("thanhCong").asBoolean());
        assertTrue(!details.get(4).path("thanhCong").asBoolean());

        // Imported user can log in immediately with default password and must change password
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"sv901\",\"matKhau\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batBuocDoiMatKhau").value(true))
                .andExpect(jsonPath("$.data.vaiTro").value("NguoiMuon"));
    }

    private void writeRow(Row row, String... vals) {
        for (int i = 0; i < vals.length; i++) {
            row.createCell(i).setCellValue(vals[i]);
        }
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenDangNhap\":\"" + username + "\",\"matKhau\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}
