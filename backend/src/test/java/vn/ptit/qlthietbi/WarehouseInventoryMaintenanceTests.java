package vn.ptit.qlthietbi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WarehouseInventoryMaintenanceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long maxBaoTriId;
    private long maxCtkkId;
    private long maxKkId;
    private long maxTbId;

    @BeforeEach
    void captureBaseline() {
        maxBaoTriId = maxId("PHIEU_BAO_TRI");
        maxCtkkId = maxId("CHI_TIET_KIEM_KE");
        maxKkId = maxId("PHIEN_KIEM_KE");
        maxTbId = maxId("THIET_BI");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM PHIEU_BAO_TRI WHERE id > ?", maxBaoTriId);
        jdbcTemplate.update("DELETE FROM CHI_TIET_KIEM_KE WHERE id > ?", maxCtkkId);
        jdbcTemplate.update("DELETE FROM PHIEN_KIEM_KE WHERE id > ?", maxKkId);
        jdbcTemplate.update("DELETE FROM THIET_BI WHERE id > ?", maxTbId);
        jdbcTemplate.update("UPDATE THIET_BI SET trang_thai = 'SanSang', da_xoa = FALSE, ngay_xoa = NULL WHERE id IN (1, 2)");
    }

    private long maxId(String table) {
        Long v = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + table, Long.class);
        return v != null ? v : 0L;
    }

    @Test
    void unitCrudDuplicateQrAndSoftDeleteDistinction() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");
        String today = LocalDate.now().toString();

        // RBAC: BORROWER bị chặn 403 trên U14/U15/U16
        mockMvc.perform(post("/api/thiet-bi")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"maThietBi\":\"TB_RBAC_01\",\"mauTbId\":1,\"phongKhoId\":1,\"soSerial\":\"SN-RBAC-0001\",\"maQr\":\"QR-RBAC-0001\",\"ngayNhap\":\"%s\",\"giaTri\":1000000}",
                                today)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/thiet-bi/1/qr")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/kho/kiem-ke")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/kho/bao-tri")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());

        // Tạo cá thể mới TB_TEST_01
        String createBody = String.format(
                "{\"maThietBi\":\"TB_TEST_01\",\"mauTbId\":1,\"phongKhoId\":1,\"soSerial\":\"SN-TEST-0001\",\"maQr\":\"QR-TEST-0001\",\"ngayNhap\":\"%s\",\"giaTri\":12500000,\"ghiChu\":\"Thiết bị test\"}",
                today);
        MvcResult createRes = mockMvc.perform(post("/api/thiet-bi")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("SanSang"))
                .andExpect(jsonPath("$.data.daXoa").value(false))
                .andReturn();
        long unitId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Chặn trùng mã TB / Serial / QR
        mockMvc.perform(post("/api/thiet-bi")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/thiet-bi")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"maThietBi\":\"TB_TEST_02\",\"mauTbId\":1,\"phongKhoId\":1,\"soSerial\":\"SN-TEST-0001\",\"maQr\":\"QR-TEST-0002\",\"ngayNhap\":\"%s\",\"giaTri\":1000000}",
                                today)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/thiet-bi")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"maThietBi\":\"TB_TEST_03\",\"mauTbId\":1,\"phongKhoId\":1,\"soSerial\":\"SN-TEST-0003\",\"maQr\":\"QR-TEST-0001\",\"ngayNhap\":\"%s\",\"giaTri\":1000000}",
                                today)))
                .andExpect(status().isBadRequest());

        // Sinh tem QR PNG Base64 thật
        MvcResult qrRes = mockMvc.perform(get("/api/thiet-bi/" + unitId + "/qr")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maQr").value("QR-TEST-0001"))
                .andReturn();
        String dataUri = objectMapper.readTree(qrRes.getResponse().getContentAsString())
                .path("data").path("qrPngBase64").asText();
        assertTrue(dataUri.startsWith("data:image/png;base64,") && dataUri.length() > 200);

        // Phân biệt nghiệp vụ DaThanhLy / DaMat vs xóa mềm da_xoa
        mockMvc.perform(put("/api/thiet-bi/" + unitId)
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"phongKhoId\":1,\"soSerial\":\"SN-TEST-0001\",\"maQr\":\"QR-TEST-0001\",\"ngayNhap\":\"%s\",\"giaTri\":12500000,\"trangThai\":\"DaThanhLy\",\"ghiChu\":\"Thanh lý thử\"}",
                                today)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DaThanhLy"))
                .andExpect(jsonPath("$.data.daXoa").value(false));

        mockMvc.perform(put("/api/thiet-bi/" + unitId)
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"phongKhoId\":1,\"soSerial\":\"SN-TEST-0001\",\"maQr\":\"QR-TEST-0001\",\"ngayNhap\":\"%s\",\"giaTri\":12500000,\"trangThai\":\"DaMat\",\"ghiChu\":\"Báo mất\"}",
                                today)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DaMat"))
                .andExpect(jsonPath("$.data.daXoa").value(false));

        // Xóa mềm -> da_xoa = TRUE, ngay_xoa != NULL, giữ nguyên trang_thai = DaMat
        MvcResult delRes = mockMvc.perform(delete("/api/thiet-bi/" + unitId)
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daXoa").value(true))
                .andExpect(jsonPath("$.data.trangThai").value("DaMat"))
                .andReturn();
        assertNotNull(objectMapper.readTree(delRes.getResponse().getContentAsString())
                .path("data").path("ngayXoa").asText(null));

        // Chặn xóa mềm thiết bị đang bảo trì
        jdbcTemplate.update("UPDATE THIET_BI SET trang_thai = 'DangBaoTri' WHERE id = 1");
        mockMvc.perform(delete("/api/thiet-bi/1")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void inventorySessionViewScanAndImmutableTrigger() throws Exception {
        String staffToken = login("staff01", "Password@123");
        String adminToken = login("admin", "Password@123");

        // Mở phiên kiểm kê kho 1 (KHO_A1) dựa trên số máy thực tế trong CSDL
        int bookCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM THIET_BI WHERE phong_kho_id = 1 AND da_xoa = FALSE AND trang_thai NOT IN ('DaThanhLy', 'DaMat')",
                Integer.class);
        MvcResult openRes = mockMvc.perform(post("/api/kho/kiem-ke")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phongKhoId\":1,\"ghiChu\":\"Kiểm kê T06\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soLuongSoSach").value(bookCount))
                .andExpect(jsonPath("$.data.soLuongThucTe").value(0))
                .andExpect(jsonPath("$.data.chenhLech").value(-bookCount))
                .andReturn();
        long kkId = objectMapper.readTree(openRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Chặn mở 2 phiên cùng phòng kho
        mockMvc.perform(post("/api/kho/kiem-ke")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phongKhoId\":1,\"ghiChu\":\"Mở trùng\"}"))
                .andExpect(status().isBadRequest());

        // Quét MC-001 (Khop), MC-002 (HongPhatHien), KIT-001 (SaiPhongKho)
        mockMvc.perform(post("/api/kho/kiem-ke/" + kkId + "/quet")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maQrOrSerial\":\"QR-TB-MC-001\",\"ketQuaDoiChieu\":\"Khop\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soLuongThucTe").value(1))
                .andExpect(jsonPath("$.data.chenhLech").value(-(bookCount - 1)));

        mockMvc.perform(post("/api/kho/kiem-ke/" + kkId + "/quet")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maQrOrSerial\":\"QR-TB-MC-002\",\"ketQuaDoiChieu\":\"HongPhatHien\",\"ghiChu\":\"Mờ bóng đèn\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soLuongThucTe").value(2))
                .andExpect(jsonPath("$.data.chenhLech").value(-(bookCount - 2)));

        mockMvc.perform(post("/api/kho/kiem-ke/" + kkId + "/quet")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maQrOrSerial\":\"QR-TB-KIT-001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soLuongSoSach").value(bookCount + 1))
                .andExpect(jsonPath("$.data.soLuongThucTe").value(3))
                .andExpect(jsonPath("$.data.chenhLech").value(-(bookCount - 2)));

        // Quét lại thiết bị khác kho không được biến thành Khớp hoặc tăng số máy đã quét.
        mockMvc.perform(post("/api/kho/kiem-ke/" + kkId + "/quet")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maQrOrSerial\":\"QR-TB-KIT-001\",\"ketQuaDoiChieu\":\"Khop\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soLuongThucTe").value(3))
                .andExpect(jsonPath("$.data.chiTiets[?(@.maQr == 'QR-TB-KIT-001')].ketQuaDoiChieu")
                        .value(org.hamcrest.Matchers.contains("SaiPhongKho")));

        // Admin chốt phiên -> DaChot + MC-002 chuyển HongChoBaoTri
        mockMvc.perform(post("/api/kho/kiem-ke/" + kkId + "/chot")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DaChot"));

        String mc2Status = jdbcTemplate.queryForObject(
                "SELECT trang_thai FROM THIET_BI WHERE ma_qr = 'QR-TB-MC-002'", String.class);
        assertEquals("HongChoBaoTri", mc2Status);

        // Chặn sửa sau khi DaChot cả ở tầng API & Trigger MySQL (trg_kk_lock_immutable)
        mockMvc.perform(post("/api/kho/kiem-ke/" + kkId + "/quet")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maQrOrSerial\":\"QR-TB-LT-001\"}"))
                .andExpect(status().isBadRequest());

        assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
                "UPDATE CHI_TIET_KIEM_KE SET ghi_chu = 'tamper' WHERE phien_kiem_ke_id = ?", kkId));
    }

    @Test
    void maintenanceCreateAndAcceptToSanSangOrDaThanhLy() throws Exception {
        String staffToken = login("staff01", "Password@123");
        String adminToken = login("admin", "Password@123");

        // Lập bảo trì cho TB id=1 (QR-TB-MC-001) -> DangBaoTri
        MvcResult bt1Res = mockMvc.perform(post("/api/kho/bao-tri")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"thietBiId\":1,\"donViSuaChua\":\"Epson VN\",\"noiDungSuaChua\":\"Thay bóng đèn máy chiếu\",\"chiPhi\":350000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiBaoTri").value("DangSua"))
                .andExpect(jsonPath("$.data.trangThaiThietBi").value("DangBaoTri"))
                .andReturn();
        long bt1Id = objectMapper.readTree(bt1Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Chặn lập trùng bảo trì khi đang sửa
        mockMvc.perform(post("/api/kho/bao-tri")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"thietBiId\":1,\"noiDungSuaChua\":\"Lập trùng phiếu\"}"))
                .andExpect(status().isBadRequest());

        // Nghiệm thu HoanThanh -> SanSang
        mockMvc.perform(put("/api/kho/bao-tri/" + bt1Id + "/nghiem-thu")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ketQua\":\"HoanThanh\",\"chiPhi\":400000,\"ghiChuNghiemThu\":\"Sáng đẹp\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiBaoTri").value("HoanThanh"))
                .andExpect(jsonPath("$.data.trangThaiThietBi").value("SanSang"));

        // Admin lập & nghiệm thu KhongSuaDuoc cho TB id=2 -> DaThanhLy (da_xoa = FALSE)
        MvcResult bt2Res = mockMvc.perform(post("/api/kho/bao-tri")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"thietBiId\":2,\"noiDungSuaChua\":\"Cháy mainboard không khắc phục được\",\"chiPhi\":0}"))
                .andExpect(status().isOk())
                .andReturn();
        long bt2Id = objectMapper.readTree(bt2Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(put("/api/kho/bao-tri/" + bt2Id + "/nghiem-thu")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ketQua\":\"KhongSuaDuoc\",\"ghiChuNghiemThu\":\"Đề xuất thanh lý\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiThietBi").value("DaThanhLy"));

        Boolean daXoa = jdbcTemplate.queryForObject("SELECT da_xoa FROM THIET_BI WHERE id = 2", Boolean.class);
        assertEquals(Boolean.FALSE, daXoa);
    }

    private String login(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"tenDangNhap\":\"%s\",\"matKhau\":\"%s\"}", username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}
