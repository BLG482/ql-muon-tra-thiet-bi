package vn.ptit.qlthietbi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ViolationAndReminderTests {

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
        jdbcTemplate.update("UPDATE CHINH_SACH_MUON SET don_gia_phat_tre = 20000.00 WHERE loai_nguoi_muon = 'SinhVien'");
    }

    private long maxId(String table) {
        Long v = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + table, Long.class);
        return v != null ? v : 0L;
    }

    @Test
    void createViolationSnapshotCompositeFkAndPaymentAutoClose() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");
        String adminToken = login("admin", "Password@123");

        // RBAC: BORROWER bị chặn 403 trên tất cả endpoint /api/vi-pham/**
        mockMvc.perform(get("/api/vi-pham").header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/vi-pham")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phieuMuonId\":1,\"loaiViPham\":\"HuHong\",\"moTa\":\"Test RBAC\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/vi-pham/1/thanh-toan")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/vi-pham/don-doc/1")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());

        // Tạo 2 phiếu A và B
        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusDays(2);
        JsonNode loanA = createLoan(borrowerToken, 2, 1, start, end);
        JsonNode loanB = createLoan(borrowerToken, 3, 1, start, end);
        long idA = loanA.path("id").asLong();
        long ctA = loanA.path("chiTiets").get(0).path("id").asLong();
        long idB = loanB.path("id").asLong();
        long ctB = loanB.path("chiTiets").get(0).path("id").asLong();

        // Không cho lập vi phạm cho phiếu đang ChoDuyet
        mockMvc.perform(post("/api/vi-pham")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"phieuMuonId\":%d,\"loaiViPham\":\"HuHong\",\"moTa\":\"Chưa giao máy\",\"chiPhiDenBu\":100000}",
                                idA)))
                .andExpect(status().isBadRequest());

        // Duyệt & xuất kho cả 2 phiếu
        approveAndHandover(staffToken, idA, ctA, "QR-TB-LT-001");
        approveAndHandover(staffToken, idB, ctB, "QR-TB-KIT-001");

        // Composite FK check ở tầng API: không cho ghi chiTietPmId của phiếu B vào phiếu A -> 400
        mockMvc.perform(post("/api/vi-pham")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"phieuMuonId\":%d,\"chiTietPmId\":%d,\"loaiViPham\":\"HuHong\",\"moTa\":\"Ghi nhầm thiết bị\",\"chiPhiDenBu\":200000}",
                                idA, ctB)))
                .andExpect(status().isBadRequest());

        // Composite FK check trực tiếp ở tầng MySQL -> DataIntegrityViolationException
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "INSERT INTO PHIEU_VI_PHAM (ma_vi_pham, phieu_muon_id, chi_tiet_pm_id, nv_lap_id, loai_vi_pham, mo_ta, so_ngay_tre, tien_phat_tre, chi_phi_den_bu) " +
                        "VALUES ('VP_BAD_FK', ?, ?, 2, 'HuHong', 'Sai Composite FK', 0, 0, 100000)",
                idA, ctB));

        // Validation: mô tả ngắn, tổng tiền 0đ, TreHan với 0 ngày -> 400
        mockMvc.perform(post("/api/vi-pham")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"phieuMuonId\":%d,\"loaiViPham\":\"HuHong\",\"moTa\":\"abc\",\"chiPhiDenBu\":100000}",
                                idA)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/vi-pham")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"phieuMuonId\":%d,\"loaiViPham\":\"HuHong\",\"moTa\":\"Không có tiền phạt\",\"chiPhiDenBu\":0,\"soNgayTre\":0}",
                                idA)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/vi-pham")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"phieuMuonId\":%d,\"loaiViPham\":\"TreHan\",\"moTa\":\"Trễ hạn không ngày\",\"soNgayTre\":0}",
                                idA)))
                .andExpect(status().isBadRequest());

        // Lập biên bản HuHong 500,000đ -> MySQL GENERATED tong_tien_phat = 500000.00 + THONG_BAO
        MvcResult vp1Res = mockMvc.perform(post("/api/vi-pham")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"phieuMuonId\":%d,\"chiTietPmId\":%d,\"loaiViPham\":\"HuHong\",\"moTa\":\"Vỡ màn hình laptop\",\"soNgayTre\":0,\"chiPhiDenBu\":500000}",
                                idA, ctA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daThanhToan").value(false))
                .andReturn();
        JsonNode vp1 = objectMapper.readTree(vp1Res.getResponse().getContentAsString()).path("data");
        long vp1Id = vp1.path("id").asLong();
        assertEquals(0, new BigDecimal("500000.00").compareTo(new BigDecimal(vp1.path("tongTienPhat").asText())));

        // Mô phỏng phiếu A quá hạn 2 ngày và nhận trả máy Tot -> tự sinh biên bản TreHan 40,000đ, giữ DangMuon
        LocalDateTime now = LocalDateTime.now().withNano(0);
        jdbcTemplate.update(
                "UPDATE PHIEU_MUON SET ngay_tao = ?, ngay_muon_du_kien = ?, han_tra = ?, ngay_giao_thuc_te = ? WHERE id = ?",
                now.minusDays(5), now.minusDays(5), now.minusDays(2).plusHours(2), now.minusDays(5), idA);
        mockMvc.perform(post("/api/phieu-muon/" + idA + "/nhan-tra")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"items\":[{\"chiTietPmId\":%d,\"tinhTrangKhiTra\":\"Tot\"}]}", ctA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DangMuon"))
                .andExpect(jsonPath("$.data.choThanhToan").value(true))
                .andExpect(jsonPath("$.data.quaHan").value(false))
                .andExpect(jsonPath("$.data.soViPhamChuaThanhToan").value(2));

        mockMvc.perform(post("/api/vi-pham/don-doc/" + idA)
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        Long vp2Id = jdbcTemplate.queryForObject(
                "SELECT id FROM PHIEU_VI_PHAM WHERE phieu_muon_id = ? AND loai_vi_pham = 'TreHan'", Long.class, idA);

        // Snapshot check: đổi đơn giá phạt mới -> biên bản cũ không bị hồi tố
        jdbcTemplate.update("UPDATE CHINH_SACH_MUON SET don_gia_phat_tre = 99000.00 WHERE loai_nguoi_muon = 'SinhVien'");
        BigDecimal oldFine = jdbcTemplate.queryForObject(
                "SELECT tong_tien_phat FROM PHIEU_VI_PHAM WHERE id = ?", BigDecimal.class, vp2Id);
        assertEquals(0, new BigDecimal("40000.00").compareTo(oldFine));

        // Preview gợi ý hoạt động bình thường
        mockMvc.perform(get("/api/vi-pham/goi-y/" + idA)
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tyLeDenBuHongNang").value(50));

        // Thanh toán biên bản 1 -> vẫn DangMuon; thanh toán lại -> 400
        mockMvc.perform(post("/api/vi-pham/" + vp1Id + "/thanh-toan")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daThanhToan").value(true))
                .andExpect(jsonPath("$.data.phieuDaHoanThanh").value(false));

        mockMvc.perform(post("/api/vi-pham/" + vp1Id + "/thanh-toan")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isBadRequest());

        // Admin (kế thừa RBAC) thanh toán biên bản 2 -> tự động chốt phiếu A sang DaHoanThanh
        mockMvc.perform(post("/api/vi-pham/" + vp2Id + "/thanh-toan")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.daThanhToan").value(true))
                .andExpect(jsonPath("$.data.phieuDaHoanThanh").value(true));

        String statusA = jdbcTemplate.queryForObject(
                "SELECT trang_thai_phieu FROM PHIEU_MUON WHERE id = ?", String.class, idA);
        assertEquals("DaHoanThanh", statusA);
    }

    @Test
    void overdueReminderIntervalAndNotifications() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");
        String adminToken = login("admin", "Password@123");

        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusDays(2);
        JsonNode loan = createLoan(borrowerToken, 1, 1, start, end);
        long id = loan.path("id").asLong();
        long ctId = loan.path("chiTiets").get(0).path("id").asLong();
        approveAndHandover(staffToken, id, ctId, "QR-TB-MC-001");

        // Chưa quá hạn -> không cho gửi đôn đốc
        mockMvc.perform(post("/api/vi-pham/don-doc/" + id)
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"noiDungBoSung\":\"Nhắc thử\"}"))
                .andExpect(status().isBadRequest());

        // Mô phỏng quá hạn
        LocalDateTime now = LocalDateTime.now().withNano(0);
        jdbcTemplate.update(
                "UPDATE PHIEU_MUON SET ngay_tao = ?, ngay_muon_du_kien = ?, han_tra = ?, ngay_giao_thuc_te = ? WHERE id = ?",
                now.minusDays(4), now.minusDays(4), now.minusHours(10), now.minusDays(4), id);

        // Lần 1 thành công
        mockMvc.perform(post("/api/vi-pham/don-doc/" + id)
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"noiDungBoSung\":\"Vui lòng trả trong hôm nay\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.loaiThongBao").value("DonDocQuaHan"));

        // Lần 2 ngay lập tức -> bị chặn bởi giãn cách 12h
        mockMvc.perform(post("/api/vi-pham/don-doc/" + id)
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"noiDungBoSung\":\"Nhắc lặp lại\"}"))
                .andExpect(status().isBadRequest());

        // Lùi thời gian gửi thông báo 13 giờ -> Admin gửi lần 2 thành công
        jdbcTemplate.update(
                "UPDATE THONG_BAO SET thoi_gian_gui = ? WHERE phieu_muon_id = ? AND loai_thong_bao = 'DonDocQuaHan'",
                now.minusHours(13), id);

        mockMvc.perform(post("/api/vi-pham/don-doc/" + id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"noiDungBoSung\":\"Đôn đốc lần 2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.loaiThongBao").value("DonDocQuaHan"));

        Integer cnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM THONG_BAO WHERE phieu_muon_id = ? AND loai_thong_bao = 'DonDocQuaHan'",
                Integer.class, id);
        assertEquals(2, cnt);
    }

    private void approveAndHandover(String staffToken, long phieuId, long ctId, String qr) throws Exception {
        mockMvc.perform(post("/api/phieu-muon/" + phieuId + "/duyet")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        jdbcTemplate.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id = ?", phieuId);
        mockMvc.perform(post("/api/phieu-muon/" + phieuId + "/ban-giao")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"%s\"}]}", ctId, qr)))
                .andExpect(status().isOk());
    }

    private JsonNode createLoan(String token, int mauTbId, int qty, LocalDateTime start, LocalDateTime end) throws Exception {
        String body = String.format(
                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Kiểm thử T05\",\"items\":[{\"mauTbId\":%d,\"soLuong\":%d}]}",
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
