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
import vn.ptit.qlthietbi.dto.muontra.HandoverItemRequest;
import vn.ptit.qlthietbi.dto.muontra.HandoverLoanRequest;
import vn.ptit.qlthietbi.service.QlMuonTraService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class StaffLoanFlowTests {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private QlMuonTraService qlMuonTraService;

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
    void fullStaffApproveRejectHandoverReturnAndRbac() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");
        String adminToken = login("admin", "Password@123");

        // 1. Tạo phiếu 1 (2 máy chiếu Epson) & kiểm tra từ chối thiếu/ngắn lý do
        JsonNode loan1 = createLoan(borrowerToken, 1, 2, 1, 3);
        long id1 = loan1.path("id").asLong();

        // RBAC: người mượn bị chặn duyệt; nhân viên QL bị chặn /api/admin/**
        mockMvc.perform(post("/api/phieu-muon/" + id1 + "/duyet")
                        .header("Authorization", "Bearer " + borrowerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/phieu-muon/" + id1 + "/ban-giao")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"chiTietPmId\":1,\"maQrOrSerial\":\"QR-TB-MC-001\"}]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/phieu-muon/" + id1 + "/nhan-tra")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"chiTietPmId\":1,\"tinhTrangKhiTra\":\"Tot\"}]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/dashboard/kpi")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());

        // Từ chối thiếu lý do & quá ngắn -> 400
        mockMvc.perform(post("/api/phieu-muon/" + id1 + "/tu-choi")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDoTuChoi\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/phieu-muon/" + id1 + "/tu-choi")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDoTuChoi\":\"abc\"}"))
                .andExpect(status().isBadRequest());

        // Từ chối hợp lệ -> TuChoi & giải phóng chỗ
        mockMvc.perform(post("/api/phieu-muon/" + id1 + "/tu-choi")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDoTuChoi\":\"Phòng kho đang kiểm kê đột xuất\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("TuChoi"));

        // 2. Tạo phiếu 2 (2 máy chiếu Epson) -> Duyệt -> Test rollback xuất kho sai mẫu / trùng QR -> Xuất đúng
        JsonNode loan2 = createLoan(borrowerToken, 1, 2, 1, 3);
        long id2 = loan2.path("id").asLong();
        long ct2a = loan2.path("chiTiets").get(0).path("id").asLong();
        long ct2b = loan2.path("chiTiets").get(1).path("id").asLong();

        mockMvc.perform(post("/api/phieu-muon/" + id2 + "/duyet")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DaDuyet"));

        // Gợi ý cá thể sẵn sàng
        mockMvc.perform(get("/api/thiet-bi/available-units")
                        .header("Authorization", "Bearer " + staffToken)
                        .param("mauTbId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        // Sai mẫu thiết bị (QR laptop cho dòng máy chiếu) -> 400 rollback
        jdbcTemplate.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id = ?", id2);
        mockMvc.perform(post("/api/phieu-muon/" + id2 + "/ban-giao")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-MC-001\"},{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-LT-001\"}]}",
                                ct2a, ct2b)))
                .andExpect(status().isBadRequest());
        assertEquals("SanSang", getUnitStatus("QR-TB-MC-001"));
        assertEquals("DaDuyet", getLoanStatus(id2));

        // Trùng QR trong cùng phiếu -> 400
        mockMvc.perform(post("/api/phieu-muon/" + id2 + "/ban-giao")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-MC-001\"},{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-MC-001\"}]}",
                                ct2a, ct2b)))
                .andExpect(status().isBadRequest());

        // Bàn giao đúng 2 máy chiếu -> DangMuon + Trigger đồng bộ THIET_BI
        mockMvc.perform(post("/api/phieu-muon/" + id2 + "/ban-giao")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-MC-001\"},{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-MC-002\"}]}",
                                ct2a, ct2b)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DangMuon"));
        assertEquals("DangMuon", getUnitStatus("QR-TB-MC-001"));
        assertEquals("DangMuon", getUnitStatus("QR-TB-MC-002"));

        // 3. Nhận trả một phần: trả ct2a tình trạng Tot -> máy về SanSang, phiếu vẫn DangMuon
        mockMvc.perform(post("/api/phieu-muon/" + id2 + "/nhan-tra")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"tinhTrangKhiTra\":\"Tot\",\"ghiChu\":\"Đủ phụ kiện\"}]}",
                                ct2a)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DangMuon"));
        assertEquals("SanSang", getUnitStatus("QR-TB-MC-001"));
        assertEquals("DangMuon", getUnitStatus("QR-TB-MC-002"));

        // Trả nốt ct2b tình trạng HuHongNang -> máy sang HongChoBaoTri, phiếu chốt DaHoanThanh (không quá hạn)
        mockMvc.perform(post("/api/phieu-muon/" + id2 + "/nhan-tra")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"tinhTrangKhiTra\":\"HuHongNang\",\"ghiChu\":\"Hỏng đèn chiếu\"}]}",
                                ct2b)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DaHoanThanh"));
        assertEquals("HongChoBaoTri", getUnitStatus("QR-TB-MC-002"));

        // 4. Truy vết lịch sử trạng thái phiếu (ChoDuyet -> DaDuyet -> DangMuon -> DaHoanThanh) cho cả 3 vai trò
        for (String tok : List.of(borrowerToken, staffToken, adminToken)) {
            mockMvc.perform(get("/api/phieu-muon/" + id2 + "/lich-su")
                            .header("Authorization", "Bearer " + tok))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(4))
                    .andExpect(jsonPath("$.data[0].trangThaiMoi").value("ChoDuyet"))
                    .andExpect(jsonPath("$.data[1].trangThaiMoi").value("DaDuyet"))
                    .andExpect(jsonPath("$.data[2].trangThaiMoi").value("DangMuon"))
                    .andExpect(jsonPath("$.data[3].trangThaiMoi").value("DaHoanThanh"));
        }
    }

    @Test
    void overdueReturnCreatesSnapshotViolationAndBlocksClose() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");

        JsonNode loan = createLoan(borrowerToken, 2, 1, 1, 3);
        long id = loan.path("id").asLong();
        long ctId = loan.path("chiTiets").get(0).path("id").asLong();

        mockMvc.perform(post("/api/phieu-muon/" + id + "/duyet")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        jdbcTemplate.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id = ?", id);
        mockMvc.perform(post("/api/phieu-muon/" + id + "/ban-giao")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-LT-001\"}]}", ctId)))
                .andExpect(status().isOk());

        // Mô phỏng phiếu quá hạn 2 ngày (đảm bảo han_tra > ngay_muon_du_kien)
        LocalDateTime now = LocalDateTime.now().withNano(0);
        jdbcTemplate.update(
                "UPDATE PHIEU_MUON SET ngay_tao = ?, ngay_muon_du_kien = ?, han_tra = ?, ngay_giao_thuc_te = ? WHERE id = ?",
                now.minusDays(5), now.minusDays(5), now.minusDays(2).plusHours(2), now.minusDays(5), id);

        // Nhận trả báo Mat -> THIET_BI sang DaMat, tự sinh PHIEU_VI_PHAM TreHan 2 ngày (40,000đ) và GIỮ DangMuon
        mockMvc.perform(post("/api/phieu-muon/" + id + "/nhan-tra")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"tinhTrangKhiTra\":\"Mat\",\"ghiChu\":\"Báo mất\"}]}",
                                ctId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DangMuon"))
                .andExpect(jsonPath("$.data.soViPhamChuaThanhToan").value(1));

        assertEquals("DaMat", getUnitStatus("QR-TB-LT-001"));
        BigDecimal totalFine = jdbcTemplate.queryForObject(
                "SELECT tong_tien_phat FROM PHIEU_VI_PHAM WHERE phieu_muon_id = ?", BigDecimal.class, id);
        assertEquals(0, new BigDecimal("40000.00").compareTo(totalFine));
    }

    @Test
    void concurrentHandoverAllowsOnlyOneStaffToIssueSameQr() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");

        // Tạo 2 phiếu khác nhau (khung giờ không giao nhau để cùng tạo & duyệt hợp lệ)
        JsonNode loanA = createLoan(borrowerToken, 1, 1, 1, 2);
        JsonNode loanB = createLoan(borrowerToken, 1, 1, 4, 5);
        long idA = loanA.path("id").asLong();
        long ctA = loanA.path("chiTiets").get(0).path("id").asLong();
        long idB = loanB.path("id").asLong();
        long ctB = loanB.path("chiTiets").get(0).path("id").asLong();

        mockMvc.perform(post("/api/phieu-muon/" + idA + "/duyet").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/phieu-muon/" + idB + "/duyet").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());

        jdbcTemplate.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id IN (?, ?)", idA, idB);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        Future<?> f1 = pool.submit(() -> {
            ready.countDown();
            try {
                start.await();
                qlMuonTraService.handoverLoan("staff01", idA,
                        new HandoverLoanRequest(List.of(new HandoverItemRequest(ctA, "QR-TB-MC-001", "Tốt"))));
                successCount.incrementAndGet();
            } catch (Exception ex) {
                failCount.incrementAndGet();
            }
        });
        Future<?> f2 = pool.submit(() -> {
            ready.countDown();
            try {
                start.await();
                qlMuonTraService.handoverLoan("staff01", idB,
                        new HandoverLoanRequest(List.of(new HandoverItemRequest(ctB, "QR-TB-MC-001", "Tốt"))));
                successCount.incrementAndGet();
            } catch (Exception ex) {
                failCount.incrementAndGet();
            }
        });

        ready.await();
        start.countDown();
        f1.get();
        f2.get();
        pool.shutdown();

        assertEquals(1, successCount.get(), "Chỉ đúng 1 nhân viên được xuất thành công QR-TB-MC-001");
        assertEquals(1, failCount.get(), "Nhân viên thứ 2 phải bị chặn và rollback");
        assertEquals("DangMuon", getUnitStatus("QR-TB-MC-001"));
    }

    @Test
    void adminInheritsFullStaffOperationsAndAuditTrailRecordsAdmin() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String adminToken = login("admin", "Password@123");

        JsonNode loan = createLoan(borrowerToken, 2, 1, 1, 3);
        long id = loan.path("id").asLong();
        long ctId = loan.path("chiTiets").get(0).path("id").asLong();

        // Admin trực tiếp thực hiện trọn luồng: duyệt -> xuất kho QR -> nhận trả
        mockMvc.perform(post("/api/phieu-muon/" + id + "/duyet")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DaDuyet"));

        jdbcTemplate.update("UPDATE PHIEU_MUON SET ngay_muon_du_kien = NOW() WHERE id = ?", id);
        mockMvc.perform(post("/api/phieu-muon/" + id + "/ban-giao")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"maQrOrSerial\":\"QR-TB-LT-001\"}]}", ctId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DangMuon"));
        assertEquals("DangMuon", getUnitStatus("QR-TB-LT-001"));

        mockMvc.perform(post("/api/phieu-muon/" + id + "/nhan-tra")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"items\":[{\"chiTietPmId\":%d,\"tinhTrangKhiTra\":\"Tot\",\"ghiChu\":\"Admin nhận trả\"}]}",
                                ctId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThaiPhieu").value("DaHoanThanh"));
        assertEquals("SanSang", getUnitStatus("QR-TB-LT-001"));

        // Truy vết ghi nhận đủ 4 mốc với người thực hiện là AD001 ở bước duyệt/giao/nhận
        mockMvc.perform(get("/api/phieu-muon/" + id + "/lich-su")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4))
                .andExpect(jsonPath("$.data[0].maNguoiThucHien").value("SV001"))
                .andExpect(jsonPath("$.data[1].maNguoiThucHien").value("AD001"))
                .andExpect(jsonPath("$.data[2].maNguoiThucHien").value("AD001"))
                .andExpect(jsonPath("$.data[3].maNguoiThucHien").value("AD001"));
    }

    private JsonNode createLoan(String token, int mauTbId, int qty, int plusStartDays, int plusEndDays) throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(plusStartDays).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = LocalDateTime.now().plusDays(plusEndDays).withHour(9).withMinute(0).withSecond(0).withNano(0);
        String body = String.format(
                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Kiểm thử T03\",\"items\":[{\"mauTbId\":%d,\"soLuong\":%d}]}",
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

    private String getUnitStatus(String maQr) {
        return jdbcTemplate.queryForObject("SELECT trang_thai FROM THIET_BI WHERE ma_qr = ?", String.class, maQr);
    }

    private String getLoanStatus(long phieuId) {
        return jdbcTemplate.queryForObject("SELECT trang_thai_phieu FROM PHIEU_MUON WHERE id = ?", String.class, phieuId);
    }
}
