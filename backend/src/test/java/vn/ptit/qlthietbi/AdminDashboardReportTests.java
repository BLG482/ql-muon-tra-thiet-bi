package vn.ptit.qlthietbi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminDashboardReportTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long maxThongBaoId;
    private long maxGiaHanId;
    private long maxViPhamId;
    private long maxCtpmId;
    private long maxLsttId;
    private long maxPhieuId;

    @BeforeEach
    void captureBaseline() {
        maxThongBaoId = maxId("THONG_BAO");
        maxGiaHanId = maxId("YEU_CAU_GIA_HAN");
        maxViPhamId = maxId("PHIEU_VI_PHAM");
        maxCtpmId = maxId("CHI_TIET_PHIEU_MUON");
        maxLsttId = maxId("LICH_SU_TRANG_THAI_PHIEU");
        maxPhieuId = maxId("PHIEU_MUON");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM THONG_BAO WHERE id > ?", maxThongBaoId);
        jdbcTemplate.update("DELETE FROM YEU_CAU_GIA_HAN WHERE id > ?", maxGiaHanId);
        jdbcTemplate.update("DELETE FROM PHIEU_VI_PHAM WHERE id > ?", maxViPhamId);
        jdbcTemplate.update("DELETE FROM CHI_TIET_PHIEU_MUON WHERE id > ?", maxCtpmId);
        jdbcTemplate.update("DELETE FROM LICH_SU_TRANG_THAI_PHIEU WHERE id > ?", maxLsttId);
        jdbcTemplate.update("DELETE FROM PHIEU_MUON WHERE id > ?", maxPhieuId);
        jdbcTemplate.update("UPDATE THIET_BI SET trang_thai = 'SanSang' WHERE id <= 6");
    }

    private long maxId(String table) {
        Long v = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + table, Long.class);
        return v != null ? v : 0L;
    }

    @Test
    void rbacBlocksStaffAndBorrowerOnDashboardAndExport() throws Exception {
        String adminToken = login("admin", "Password@123");
        String staffToken = login("staff01", "Password@123");
        String borrowerToken = login("sv001", "Password@123");

        for (String tok : new String[]{adminToken, staffToken, borrowerToken}) {
            mockMvc.perform(get("/api/cau-hinh/cong-khai").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.gioMoCuaKho").isNotEmpty());
        }

        for (String tok : new String[]{staffToken, borrowerToken}) {
            mockMvc.perform(get("/api/admin/dashboard/kpi").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/bao-cao/export?format=excel").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/bao-cao/export?format=pdf").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void kpiStatsMatchDatabaseAndHandleInvalidDateRange() throws Exception {
        String adminToken = login("admin", "Password@123");

        // Read baseline KPI before inserting synthetic test records
        MvcResult beforeRes = mockMvc.perform(get("/api/admin/dashboard/kpi")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode before = objectMapper.readTree(beforeRes.getResponse().getContentAsString()).path("data");
        int baseTong = before.path("tongThietBi").asInt();
        int baseDangMuon = before.path("thietBiDangMuon").asInt();
        int baseSanSang = before.path("thietBiSanSang").asInt();
        int baseQuaHan = before.path("phieuQuaHan").asInt();
        int baseViPham = before.path("viPhamChuaThanhToan").asInt();
        double baseTienPhat = before.path("tongTienPhatChuaThu").asDouble();

        // Invalid date range returns 400
        mockMvc.perform(get("/api/admin/dashboard/kpi?tuNgay=2026-12-30&denNgay=2026-12-01")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Insert 1 overdue loan (DangMuon, han_tra 2 days ago) + 1 unpaid violation (40,000 VND)
        LocalDateTime created = LocalDateTime.now().minusDays(5);
        LocalDateTime start = LocalDateTime.now().minusDays(4);
        LocalDateTime due = LocalDateTime.now().minusDays(2);
        jdbcTemplate.update(
                "INSERT INTO PHIEU_MUON (ma_phieu, nguoi_muon_id, nv_duyet_id, ngay_duyet, nv_giao_id, ngay_tao, ngay_muon_du_kien, han_tra, ngay_giao_thuc_te, muc_dich_su_dung, trang_thai_phieu) " +
                "VALUES (?, 3, 2, ?, 2, ?, ?, ?, ?, ?, 'DangMuon')",
                "PM_KPI_01", start, created, start, due, start, "Kiểm thử KPI quá hạn");
        Long pmId = jdbcTemplate.queryForObject("SELECT id FROM PHIEU_MUON WHERE ma_phieu = 'PM_KPI_01'", Long.class);
        assertNotNull(pmId);
        jdbcTemplate.update(
                "INSERT INTO CHI_TIET_PHIEU_MUON (phieu_muon_id, mau_tb_id, thiet_bi_id, tinh_trang_khi_giao) VALUES (?, 1, 1, 'Tốt')",
                pmId);
        jdbcTemplate.update(
                "INSERT INTO PHIEU_VI_PHAM (ma_vi_pham, phieu_muon_id, chi_tiet_pm_id, nv_lap_id, loai_vi_pham, mo_ta, so_ngay_tre, tien_phat_tre, chi_phi_den_bu, da_thanh_toan) " +
                "VALUES ('VP_KPI_01', ?, NULL, 2, 'TreHan', 'Trễ hạn 2 ngày kiểm thử KPI', 2, 40000.00, 0.00, FALSE)",
                pmId);
        jdbcTemplate.update("UPDATE THIET_BI SET trang_thai = 'DangMuon' WHERE id = 1");

        MvcResult res = mockMvc.perform(get("/api/admin/dashboard/kpi")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tongThietBi").value(baseTong))
                .andExpect(jsonPath("$.data.thietBiDangMuon").value(baseDangMuon + 1))
                .andExpect(jsonPath("$.data.thietBiSanSang").value(baseSanSang - 1))
                .andExpect(jsonPath("$.data.phieuQuaHan").value(baseQuaHan + 1))
                .andExpect(jsonPath("$.data.viPhamChuaThanhToan").value(baseViPham + 1))
                .andExpect(jsonPath("$.data.tongTienPhatChuaThu").value(baseTienPhat + 40000.0))
                .andReturn();

        JsonNode data = objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
        assertEquals(6, data.path("luotMuonTheoThang").size());
        assertEquals(6, data.path("tinhTrangThietBi").size());
        assertTrue(data.path("tonKhoTheoDanhMuc").size() >= 3);
        assertTrue(data.path("topMauMuonNhieu").size() >= 1);
        assertTrue(data.path("canhBaoGanDay").size() >= 2);
    }

    @Test
    void exportExcelAndPdfReturnValidDocumentsAndRejectUnsupportedFormat() throws Exception {
        String adminToken = login("admin", "Password@123");

        // Excel export
        MvcResult xlsxRes = mockMvc.perform(get("/api/admin/bao-cao/export?format=excel")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] xlsxBytes = xlsxRes.getResponse().getContentAsByteArray();
        assertTrue(xlsxBytes.length > 500);
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxBytes))) {
            assertEquals(4, wb.getNumberOfSheets());
            assertEquals("TongQuanKPI", wb.getSheetAt(0).getSheetName());
            assertEquals("TonKhoTheoDanhMuc", wb.getSheetAt(1).getSheetName());
            assertEquals("PhieuMuon", wb.getSheetAt(2).getSheetName());
            assertEquals("ViPhamPhat", wb.getSheetAt(3).getSheetName());
        }

        // PDF export
        MvcResult pdfRes = mockMvc.perform(get("/api/admin/bao-cao/export?format=pdf")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 1000);
        assertEquals("application/pdf", pdfRes.getResponse().getContentType());
        assertTrue(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF-"));

        // Unsupported format returns 400
        mockMvc.perform(get("/api/admin/bao-cao/export?format=docx")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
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
