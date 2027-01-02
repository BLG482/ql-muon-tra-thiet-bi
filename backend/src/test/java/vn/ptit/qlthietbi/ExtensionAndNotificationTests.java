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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExtensionAndNotificationTests {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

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
    private java.util.List<Long> seededUnreadIds;

    @BeforeEach
    void captureBaseline() {
        maxThongBaoId = maxId("THONG_BAO");
        maxGiaHanId = maxId("YEU_CAU_GIA_HAN");
        maxViPhamId = maxId("PHIEU_VI_PHAM");
        maxCtpmId = maxId("CHI_TIET_PHIEU_MUON");
        maxLsttId = maxId("LICH_SU_TRANG_THAI_PHIEU");
        maxPhieuId = maxId("PHIEU_MUON");
        seededUnreadIds = jdbcTemplate.queryForList(
                "SELECT id FROM THONG_BAO WHERE nguoi_nhan_id = 3 AND da_doc = FALSE", Long.class);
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
        if (seededUnreadIds != null) {
            for (Long nid : seededUnreadIds) {
                jdbcTemplate.update("UPDATE THONG_BAO SET da_doc = FALSE WHERE id = ?", nid);
            }
        }
    }

    private long maxId(String table) {
        Long v = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + table, Long.class);
        return v != null ? v : 0L;
    }

    @Test
    void extensionRequestValidationOverbookingAndLimit() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");
        String adminToken = login("admin", "Password@123");

        // 1. Tạo phiếu A (1 máy chiếu Epson) — chưa giao -> không cho gia hạn
        LocalDateTime startA = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime dueA = startA.plusDays(2);
        JsonNode loanA = createLoan(borrowerToken, 1, 1, startA, dueA);
        long idA = loanA.path("id").asLong();
        long ctA = loanA.path("chiTiets").get(0).path("id").asLong();

        mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Cần thêm ngày demo\"}",
                                dueA.plusDays(1).format(ISO))))
                .andExpect(status().isBadRequest());

        // RBAC: STAFF không được gọi xin gia hạn; BORROWER không được xem/duyệt gia hạn
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Test RBAC staff\"}",
                                dueA.plusDays(1).format(ISO))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/phieu-muon/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/phieu-muon/gia-han/1/duyet")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chapNhan\":true}"))
                .andExpect(status().isForbidden());

        // Duyệt & xuất kho phiếu A -> DangMuon
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/duyet")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        jdbcTemplate.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id = ?", idA);
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/ban-giao")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-MC-001\"}]}", ctA)))
                .andExpect(status().isOk());

        // 2. Validate ngày đề xuất <= hạn cũ, > 3 ngày (SinhVien), lý do < 5 ký tự -> 400
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Lý do hợp lệ\"}",
                                dueA.minusHours(1).format(ISO))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Lý do hợp lệ\"}",
                                dueA.plusDays(4).format(ISO))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"abc\"}",
                                dueA.plusDays(1).format(ISO))))
                .andExpect(status().isBadRequest());

        // 3. Overbooking conflict: tạo phiếu B đặt hết 2 máy chiếu đúng ngay sau hạn trả của A
        LocalDateTime startB = dueA.plusHours(1);
        LocalDateTime endB = startB.plusDays(2);
        JsonNode loanB = createLoan(borrowerToken, 1, 2, startB, endB);
        long idB = loanB.path("id").asLong();

        mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Gia hạn bị trùng lịch\"}",
                                dueA.plusDays(1).format(ISO))))
                .andExpect(status().isBadRequest());

        // Hủy phiếu B -> hết trùng lịch -> xin gia hạn thành công
        mockMvc.perform(post("/api/phieu-muon/" + idB + "/huy")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDoHuy\":\"Nhường máy chiếu\"}"))
                .andExpect(status().isOk());

        MvcResult ext1Res = mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Cần thêm thời gian bảo vệ đồ án\"}",
                                dueA.plusDays(2).format(ISO))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("ChoDuyet"))
                .andReturn();
        long yc1 = objectMapper.readTree(ext1Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Không cho gửi trùng yêu cầu gia hạn đang ChoDuyet
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Gửi lặp lần hai\"}",
                                dueA.plusDays(1).format(ISO))))
                .andExpect(status().isBadRequest());

        // Staff thấy yêu cầu trong danh sách & tab CHO_GIA_HAN (tính cả dữ liệu seed nếu có)
        int expectedPendingExt = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM YEU_CAU_GIA_HAN WHERE trang_thai = 'ChoDuyet'", Integer.class);
        int expectedPendingLoans = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT phieu_muon_id) FROM YEU_CAU_GIA_HAN WHERE trang_thai = 'ChoDuyet'", Integer.class);
        mockMvc.perform(get("/api/phieu-muon/gia-han")
                        .header("Authorization", "Bearer " + staffToken)
                        .param("trangThai", "ChoDuyet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(expectedPendingExt));
        MvcResult tabRes = mockMvc.perform(get("/api/phieu-muon")
                        .header("Authorization", "Bearer " + staffToken)
                        .param("tab", "CHO_GIA_HAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(expectedPendingLoans))
                .andReturn();
        JsonNode tabArr = objectMapper.readTree(tabRes.getResponse().getContentAsString()).path("data");
        boolean foundLoanA = false;
        for (JsonNode item : tabArr) {
            if (item.path("id").asLong() == idA) foundLoanA = true;
        }
        assertTrue(foundLoanA);

        // 4. Staff từ chối thiếu/ngắn lý do -> 400; từ chối hợp lệ -> TuChoi + THONG_BAO
        mockMvc.perform(post("/api/phieu-muon/gia-han/" + yc1 + "/duyet")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chapNhan\":false,\"lyDoTuChoi\":\"abc\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/phieu-muon/gia-han/" + yc1 + "/duyet")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chapNhan\":false,\"lyDoTuChoi\":\"Kho cần kiểm tra máy chiếu định kỳ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("TuChoi"));

        // 5. Người mượn gửi lại yêu cầu -> Admin phê duyệt (kế thừa RBAC) -> cập nhật han_tra + THONG_BAO
        LocalDateTime proposedDue2 = dueA.plusDays(1);
        MvcResult ext2Res = mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Xin gia hạn thêm đúng 1 ngày\"}",
                                proposedDue2.format(ISO))))
                .andExpect(status().isOk())
                .andReturn();
        long yc2 = objectMapper.readTree(ext2Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(post("/api/phieu-muon/gia-han/" + yc2 + "/duyet")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chapNhan\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DaDuyet"));

        LocalDateTime updatedDue = jdbcTemplate.queryForObject(
                "SELECT han_tra FROM PHIEU_MUON WHERE id = ?", LocalDateTime.class, idA);
        assertEquals(proposedDue2, updatedDue);

        // 6. Vượt so_lan_gia_han_toi_da (SinhVien = 1) -> bị chặn 400
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Xin gia hạn lần hai\"}",
                                proposedDue2.plusDays(1).format(ISO))))
                .andExpect(status().isBadRequest());

        Integer notifCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM THONG_BAO WHERE phieu_muon_id = ? AND loai_thong_bao = 'KetQuaDuyet'",
                Integer.class, idA);
        assertEquals(3, notifCount, "Phải có 3 thông báo KetQuaDuyet (duyệt phiếu + từ chối GH + duyệt GH)");
    }

    @Test
    void overdueAndUnpaidViolationBlockExtension() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");

        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime due = start.plusDays(2);
        JsonNode loan = createLoan(borrowerToken, 2, 1, start, due);
        long id = loan.path("id").asLong();
        long ctId = loan.path("chiTiets").get(0).path("id").asLong();

        mockMvc.perform(post("/api/phieu-muon/" + id + "/duyet").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        jdbcTemplate.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id = ?", id);
        mockMvc.perform(post("/api/phieu-muon/" + id + "/ban-giao")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-LT-001\"}]}", ctId)))
                .andExpect(status().isOk());

        // Phiếu quá hạn -> chặn 400
        LocalDateTime now = LocalDateTime.now().withNano(0);
        jdbcTemplate.update(
                "UPDATE PHIEU_MUON SET ngay_tao = ?, ngay_muon_du_kien = ?, han_tra = ?, ngay_giao_thuc_te = ? WHERE id = ?",
                now.minusDays(4), now.minusDays(4), now.minusHours(2), now.minusDays(4), id);
        mockMvc.perform(post("/api/phieu-muon/" + id + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Xin gia hạn khi quá hạn\"}",
                                now.plusDays(1).format(ISO))))
                .andExpect(status().isBadRequest());

        // Đặt lại chưa quá hạn nhưng có biên bản vi phạm chưa đóng phạt -> chặn 403
        jdbcTemplate.update("UPDATE PHIEU_MUON SET han_tra = ? WHERE id = ?", now.plusDays(1), id);
        jdbcTemplate.update(
                "INSERT INTO PHIEU_VI_PHAM (ma_vi_pham, phieu_muon_id, nv_lap_id, loai_vi_pham, mo_ta, so_ngay_tre, tien_phat_tre, chi_phi_den_bu, da_thanh_toan) " +
                        "VALUES ('VP_EXT_BLK', ?, 2, 'TreHan', 'Nợ phạt test', 1, 20000.00, 0.00, FALSE)", id);
        mockMvc.perform(post("/api/phieu-muon/" + id + "/gia-han")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"hanTraDeXuat\":\"%s\",\"lyDoGiaHan\":\"Xin gia hạn khi còn nợ\"}",
                                now.plusDays(2).format(ISO))))
                .andExpect(status().isForbidden());
    }

    @Test
    void dueSoon24hWarningDebtOverviewAndNotifications() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");

        LocalDateTime now = LocalDateTime.now().withNano(0);
        LocalDateTime start = now.plusDays(1).toLocalDate().atTime(9, 0);
        LocalDateTime due = start.plusHours(2);
        JsonNode loan = createLoan(borrowerToken, 3, 1, start, due);
        long id = loan.path("id").asLong();
        long ctId = loan.path("chiTiets").get(0).path("id").asLong();

        mockMvc.perform(post("/api/phieu-muon/" + id + "/duyet").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        jdbcTemplate.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id = ?", id);
        mockMvc.perform(post("/api/phieu-muon/" + id + "/ban-giao")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-KIT-001\"}]}", ctId)))
                .andExpect(status().isOk());

        jdbcTemplate.update("UPDATE PHIEU_MUON SET han_tra = ? WHERE id = ?", now.plusHours(12), id);
        // Chèn 1 vi phạm chưa thanh toán để kiểm tra tổng quan công nợ
        jdbcTemplate.update(
                "INSERT INTO PHIEU_VI_PHAM (ma_vi_pham, phieu_muon_id, nv_lap_id, loai_vi_pham, mo_ta, so_ngay_tre, tien_phat_tre, chi_phi_den_bu, da_thanh_toan) " +
                        "VALUES ('VP_OV_01', ?, 2, 'TreHan', 'Trễ hạn mẫu', 2, 40000.00, 10000.00, FALSE)", id);

        // GET /me trả sapDenHan24h = true
        mockMvc.perform(get("/api/phieu-muon/me").header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].sapDenHan24h").value(true));

        int baseUnread = seededUnreadIds.size();
        int totalAfterApprove = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM THONG_BAO WHERE nguoi_nhan_id = 3", Integer.class);

        // GET /me/tong-quan gọi 2 lần -> sinh đúng 1 NhacHan24h (idempotent) + 1 KetQuaDuyet đã tạo khi duyệt
        MvcResult ov1 = mockMvc.perform(get("/api/phieu-muon/me/tong-quan")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soPhieuSapDenHan24h").value(1))
                .andExpect(jsonPath("$.data.soViPhamChuaThanhToan").value(1))
                .andExpect(jsonPath("$.data.soThongBaoChuaDoc").value(baseUnread + 2))
                .andReturn();
        JsonNode ovData = objectMapper.readTree(ov1.getResponse().getContentAsString()).path("data");
        assertEquals(0, new BigDecimal("50000.00").compareTo(new BigDecimal(ovData.path("tongNoPhat").asText())));

        mockMvc.perform(get("/api/phieu-muon/me/tong-quan")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.thongBaos.length()").value(totalAfterApprove + 1));

        // Đánh dấu 1 thông báo đã đọc -> giảm 1; đánh dấu tất cả -> còn 0
        long firstNotifId = ovData.path("thongBaos").get(0).path("id").asLong();
        mockMvc.perform(put("/api/thong-bao/" + firstNotifId + "/doc")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daDoc").value(true));

        mockMvc.perform(get("/api/phieu-muon/me/tong-quan")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soThongBaoChuaDoc").value(baseUnread + 1));

        mockMvc.perform(put("/api/thong-bao/doc-tat-ca")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk());

        MvcResult ovFinal = mockMvc.perform(get("/api/phieu-muon/me/tong-quan")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(0, objectMapper.readTree(ovFinal.getResponse().getContentAsString())
                .path("data").path("soThongBaoChuaDoc").asInt());
        assertTrue(ovData.path("viPhams").isArray());
    }

    private JsonNode createLoan(String token, int mauTbId, int qty, LocalDateTime start, LocalDateTime end) throws Exception {
        String body = String.format(
                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Kiểm thử T04\",\"items\":[{\"mauTbId\":%d,\"soLuong\":%d}]}",
                start.format(ISO), end.format(ISO), mauTbId, qty);
        MvcResult res = mockMvc.perform(post("/api/phieu-muon")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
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
