package vn.ptit.qlthietbi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import vn.ptit.qlthietbi.entity.LichSuTrangThaiPhieu;
import vn.ptit.qlthietbi.repository.LichSuTrangThaiPhieuRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LoanBorrowTests {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private LichSuTrangThaiPhieuRepository lichSuRepository;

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
    void cleanupTestLoans() {
        jdbcTemplate.update("DELETE FROM THONG_BAO WHERE id > ?", maxThongBaoId);
        jdbcTemplate.update("DELETE FROM YEU_CAU_GIA_HAN WHERE id > ?", maxGiaHanId);
        jdbcTemplate.update("DELETE FROM PHIEU_VI_PHAM WHERE id > ?", maxViPhamId);
        jdbcTemplate.update("DELETE FROM CHI_TIET_PHIEU_MUON WHERE id > ?", maxCtpmId);
        jdbcTemplate.update("DELETE FROM LICH_SU_TRANG_THAI_PHIEU WHERE id > ?", maxLsttId);
        jdbcTemplate.update("DELETE FROM PHIEU_MUON WHERE id > ?", maxPhieuId);
    }

    private long maxId(String table) {
        Long v = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + table, Long.class);
        return v != null ? v : 0L;
    }

    @Test
    void searchAvailableFiltersAndDetail() throws Exception {
        String token = login("sv001", "Password@123");

        int expectedDm = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM DANH_MUC_THIET_BI", Integer.class);
        int expectedPk = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM PHONG_KHO", Integer.class);
        int expectedMau = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM MAU_THIET_BI", Integer.class);

        mockMvc.perform(get("/api/thiet-bi/filters").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.danhMucs.length()").value(expectedDm))
                .andExpect(jsonPath("$.data.phongKhos.length()").value(expectedPk));

        mockMvc.perform(get("/api/thiet-bi/available").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(expectedMau))
                .andExpect(jsonPath("$.data[0].soLuongKhaDung").value(2));

        mockMvc.perform(get("/api/thiet-bi/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maMauTb").value("MTB_EPSON_X51"))
                .andExpect(jsonPath("$.data.thietBis.length()").value(2));
    }

    @Test
    void createLoanOverbookingCancelAndTriggers() throws Exception {
        String token = login("sv001", "Password@123");

        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusDays(2);
        LocalDateTime laterStart = start.plusDays(4);
        LocalDateTime laterEnd = laterStart.plusDays(2);

        // 1. Tạo phiếu mượn 2 máy chiếu Epson (mauTbId = 1) -> thành công, thiet_bi_id = NULL
        String body = String.format(
                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Thuyết trình PTTKHTTT\",\"items\":[{\"mauTbId\":1,\"soLuong\":2}]}",
                start.format(ISO), end.format(ISO));

        MvcResult createRes = mockMvc.perform(post("/api/phieu-muon")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("ChoDuyet"))
                .andExpect(jsonPath("$.data.tongSoThietBi").value(2))
                .andExpect(jsonPath("$.data.chiTiets[0].thietBiId").isEmpty())
                .andReturn();

        Long phieuId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Trigger trg_pm_log_insert phải tự ghi 1 dòng lịch sử
        List<LichSuTrangThaiPhieu> logsAfterInsert = lichSuRepository.findByPhieuMuonIdOrderByThoiGianThayDoiAsc(phieuId);
        assertEquals(1, logsAfterInsert.size());
        assertEquals("ChoDuyet", logsAfterInsert.get(0).getTrangThaiMoi().name());

        // 2. SL khả dụng ở khung giờ TRÙNG = 0; ở khung giờ KHÔNG TRÙNG = 2
        mockMvc.perform(get("/api/thiet-bi/available")
                        .header("Authorization", "Bearer " + token)
                        .param("tuNgay", start.format(ISO))
                        .param("denNgay", end.format(ISO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].soLuongKhaDung").value(0));

        mockMvc.perform(get("/api/thiet-bi/available")
                        .header("Authorization", "Bearer " + token)
                        .param("tuNgay", laterStart.format(ISO))
                        .param("denNgay", laterEnd.format(ISO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].soLuongKhaDung").value(2));

        // 3. Overbooking check: đặt thêm 1 máy chiếu trùng khung giờ -> bị chặn 400
        String overbookBody = String.format(
                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Đặt trùng lịch\",\"items\":[{\"mauTbId\":1,\"soLuong\":1}]}",
                start.plusHours(2).format(ISO), end.plusHours(2).format(ISO));
        mockMvc.perform(post("/api/phieu-muon")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overbookBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // 4. Vượt hạn mức so_tb_toi_da (đang giữ 2 + yêu cầu 2 = 4 > 3) -> bị chặn 400
        String quotaBody = String.format(
                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Vượt hạn mức\",\"items\":[{\"mauTbId\":2,\"soLuong\":2}]}",
                laterStart.format(ISO), laterEnd.format(ISO));
        mockMvc.perform(post("/api/phieu-muon")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quotaBody))
                .andExpect(status().isBadRequest());

        // 5. Vượt số ngày mượn tối đa (10 ngày > 7 ngày của SinhVien) -> bị chặn 400
        String tooLongBody = String.format(
                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Mượn quá ngày\",\"items\":[{\"mauTbId\":3,\"soLuong\":1}]}",
                laterStart.format(ISO), laterStart.plusDays(10).format(ISO));
        mockMvc.perform(post("/api/phieu-muon")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooLongBody))
                .andExpect(status().isBadRequest());

        // 6. Hủy phiếu -> chuyển DaHuy, Trigger trg_pm_log_update ghi lịch sử, giải phóng giữ chỗ
        mockMvc.perform(post("/api/phieu-muon/" + phieuId + "/huy")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDoHuy\":\"Đổi lịch thuyết trình\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DaHuy"));

        List<LichSuTrangThaiPhieu> logsAfterCancel = lichSuRepository.findByPhieuMuonIdOrderByThoiGianThayDoiAsc(phieuId);
        assertEquals(2, logsAfterCancel.size());
        assertEquals("DaHuy", logsAfterCancel.get(1).getTrangThaiMoi().name());

        mockMvc.perform(get("/api/thiet-bi/available")
                        .header("Authorization", "Bearer " + token)
                        .param("tuNgay", start.format(ISO))
                        .param("denNgay", end.format(ISO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].soLuongKhaDung").value(2));

        // 7. Chặn khi có biên bản vi phạm chưa thanh toán
        jdbcTemplate.update(
                "INSERT INTO PHIEU_VI_PHAM (ma_vi_pham, phieu_muon_id, nv_lap_id, loai_vi_pham, mo_ta, so_ngay_tre, tien_phat_tre, chi_phi_den_bu, da_thanh_toan) " +
                "VALUES (?, ?, 2, 'TreHan', 'Trễ hạn test', 1, 20000.00, 0.00, FALSE)",
                "VP_TEST_01", phieuId);

        mockMvc.perform(post("/api/phieu-muon")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Test nợ phạt\",\"items\":[{\"mauTbId\":3,\"soLuong\":1}]}",
                                start.format(ISO), end.format(ISO))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        // GET /api/phieu-muon/me vẫn trả đúng danh sách phiếu (gồm các phiếu seed cũ + phiếu vừa tạo)
        int expectedMyLoans = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM PHIEU_MUON WHERE nguoi_muon_id = 3", Integer.class);
        MvcResult meRes = mockMvc.perform(get("/api/phieu-muon/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arr = objectMapper.readTree(meRes.getResponse().getContentAsString()).path("data");
        assertTrue(arr.isArray() && arr.size() == expectedMyLoans);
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
