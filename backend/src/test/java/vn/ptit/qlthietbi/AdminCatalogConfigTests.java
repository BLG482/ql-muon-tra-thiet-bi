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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
class AdminCatalogConfigTests {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final byte[] TINY_PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String uploadedFilename;

    private long maxThongBaoId;
    private long maxGiaHanId;
    private long maxViPhamId;
    private long maxCtpmId;
    private long maxLsttId;
    private long maxPhieuId;
    private long maxTbId;
    private long maxMauId;
    private long maxDmId;
    private long maxPkId;

    @BeforeEach
    void captureBaseline() {
        maxThongBaoId = maxId("THONG_BAO");
        maxGiaHanId = maxId("YEU_CAU_GIA_HAN");
        maxViPhamId = maxId("PHIEU_VI_PHAM");
        maxCtpmId = maxId("CHI_TIET_PHIEU_MUON");
        maxLsttId = maxId("LICH_SU_TRANG_THAI_PHIEU");
        maxPhieuId = maxId("PHIEU_MUON");
        maxTbId = maxId("THIET_BI");
        maxMauId = maxId("MAU_THIET_BI");
        maxDmId = maxId("DANH_MUC_THIET_BI");
        maxPkId = maxId("PHONG_KHO");
    }

    @AfterEach
    void cleanup() throws Exception {
        jdbcTemplate.update("DELETE FROM THONG_BAO WHERE id > ?", maxThongBaoId);
        jdbcTemplate.update("DELETE FROM YEU_CAU_GIA_HAN WHERE id > ?", maxGiaHanId);
        jdbcTemplate.update("DELETE FROM PHIEU_VI_PHAM WHERE id > ?", maxViPhamId);
        jdbcTemplate.update("DELETE FROM CHI_TIET_PHIEU_MUON WHERE id > ?", maxCtpmId);
        jdbcTemplate.update("DELETE FROM LICH_SU_TRANG_THAI_PHIEU WHERE id > ?", maxLsttId);
        jdbcTemplate.update("DELETE FROM PHIEU_MUON WHERE id > ?", maxPhieuId);
        jdbcTemplate.update("DELETE FROM THIET_BI WHERE id > ?", maxTbId);
        jdbcTemplate.update("DELETE FROM MAU_THIET_BI WHERE id > ?", maxMauId);
        jdbcTemplate.update("DELETE FROM DANH_MUC_THIET_BI WHERE id > ?", maxDmId);
        jdbcTemplate.update("DELETE FROM PHONG_KHO WHERE id > ?", maxPkId);
        jdbcTemplate.update("UPDATE CHINH_SACH_MUON SET don_gia_phat_tre = 20000.00, so_tb_toi_da = 3, nv_cap_nhat_id = 1 WHERE loai_nguoi_muon = 'SinhVien'");
        jdbcTemplate.update("UPDATE CAU_HINH_HE_THONG SET gia_tri = '12', nv_cap_nhat_id = 1 WHERE ma_tham_so = 'GIO_GIAN_CACH_DON_DOC'");
        if (uploadedFilename != null) {
            Path p = Paths.get("uploads/images").toAbsolutePath().normalize().resolve(uploadedFilename);
            Files.deleteIfExists(p);
            uploadedFilename = null;
        }
    }

    private long maxId(String table) {
        Long v = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + table, Long.class);
        return v != null ? v : 0L;
    }

    @Test
    void rbacAndCrudWithDeleteConstraintsAndImageUpload() throws Exception {
        String staffToken = login("staff01", "Password@123");
        String borrowerToken = login("sv001", "Password@123");
        String adminToken = login("admin", "Password@123");

        // RBAC: non-Admin bị chặn 403 trên /api/admin/**
        for (String tok : new String[]{staffToken, borrowerToken}) {
            mockMvc.perform(get("/api/admin/danh-muc").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/mau-thiet-bi").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/phong-kho").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/chinh-sach").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/cau-hinh").header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
        }

        // Chặn xóa dữ liệu mẫu đang được liên kết
        mockMvc.perform(delete("/api/admin/danh-muc/1").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/admin/mau-thiet-bi/1").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/admin/phong-kho/1").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Upload ảnh hợp lệ PNG & phục vụ công khai qua GET /api/uploads/images/...
        MockMultipartFile validPng = new MockMultipartFile("file", "cam.png", "image/png", TINY_PNG);
        MvcResult upRes = mockMvc.perform(multipart("/api/admin/mau-thiet-bi/upload-image")
                        .file(validPng)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        String imgUrl = objectMapper.readTree(upRes.getResponse().getContentAsString())
                .path("data").path("url").asText();
        assertTrue(imgUrl.startsWith("/api/uploads/images/"));
        uploadedFilename = imgUrl.substring(imgUrl.lastIndexOf('/') + 1);

        mockMvc.perform(get(imgUrl))
                .andExpect(status().isOk());

        // Chặn file không phải ảnh
        MockMultipartFile badTxt = new MockMultipartFile("file", "evil.txt", "text/plain", "hello".getBytes());
        mockMvc.perform(multipart("/api/admin/mau-thiet-bi/upload-image")
                        .file(badTxt)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Full CRUD: Danh mục -> Mẫu TB (kèm ảnh upload) -> chặn xóa DM -> Phòng kho -> sửa -> xóa sạch
        MvcResult dmRes = mockMvc.perform(post("/api/admin/danh-muc")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maDanhMuc\":\"DM_CAM\",\"tenDanhMuc\":\"Máy ảnh & Quay phim\",\"moTa\":\"Thiết bị media\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long dmId = objectMapper.readTree(dmRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult mtbRes = mockMvc.perform(post("/api/admin/mau-thiet-bi")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"maMauTb\":\"MTB_TEST_CAM_01\",\"danhMucId\":%d,\"tenMauTb\":\"Sony Alpha A6400 Test\",\"hangSanXuat\":\"Sony\",\"model\":\"ILCE-6400\",\"nguyenGiaMacDinh\":21000000,\"hinhAnhUrl\":\"%s\"}",
                                dmId, imgUrl)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hinhAnhUrl").value(imgUrl))
                .andReturn();
        long mtbId = objectMapper.readTree(mtbRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Không xóa được danh mục khi còn mẫu TB
        mockMvc.perform(delete("/api/admin/danh-muc/" + dmId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        MvcResult pkRes = mockMvc.perform(post("/api/admin/phong-kho")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maPhong\":\"KHO_C3\",\"tenPhong\":\"Kho Truyền thông C3\",\"viTri\":\"Tầng 3 Tòa C\",\"nvPhuTrachId\":2}"))
                .andExpect(status().isOk())
                .andReturn();
        long pkId = objectMapper.readTree(pkRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(put("/api/admin/phong-kho/" + pkId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maPhong\":\"KHO_C3\",\"tenPhong\":\"Kho Media C3\",\"viTri\":\"Tầng 3 Tòa C\",\"nvPhuTrachId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenPhong").value("Kho Media C3"));

        mockMvc.perform(delete("/api/admin/mau-thiet-bi/" + mtbId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/danh-muc/" + dmId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/phong-kho/" + pkId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void policyTriggerNonAdminBlockedAndSnapshotNonRetroactiveAndConfigs() throws Exception {
        String adminToken = login("admin", "Password@123");
        String borrowerToken = login("sv001", "Password@123");

        // Trigger trg_validate_staff_role chặn non-Admin (nv_cap_nhat_id = 2) sửa CHINH_SACH_MUON
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
                "UPDATE CHINH_SACH_MUON SET nv_cap_nhat_id = 2 WHERE loai_nguoi_muon = 'SinhVien'"));

        // Tạo 1 biên bản vi phạm cũ với đơn giá 20,000đ/ngày × 2 ngày = 40,000đ
        LocalDateTime start = LocalDateTime.now().plusDays(1).withMinute(0).withSecond(0).withNano(0);
        MvcResult loanRes = mockMvc.perform(post("/api/phieu-muon")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"ngayMuonDuKien\":\"%s\",\"hanTra\":\"%s\",\"mucDichSuDung\":\"Test snapshot T07\",\"items\":[{\"mauTbId\":1,\"soLuong\":1}]}",
                                start.format(ISO), start.plusDays(2).format(ISO))))
                .andExpect(status().isOk())
                .andReturn();
        long pmId = objectMapper.readTree(loanRes.getResponse().getContentAsString()).path("data").path("id").asLong();
        jdbcTemplate.update(
                "INSERT INTO PHIEU_VI_PHAM (ma_vi_pham, phieu_muon_id, nv_lap_id, loai_vi_pham, mo_ta, so_ngay_tre, tien_phat_tre, chi_phi_den_bu) " +
                        "VALUES ('VP_SNAP_T07', ?, 2, 'TreHan', 'Snapshot check', 2, 40000.00, 0.00)", pmId);

        // Admin đổi đơn giá phạt SinhVien lên 35,000đ/ngày
        Long svPolicyId = jdbcTemplate.queryForObject(
                "SELECT id FROM CHINH_SACH_MUON WHERE loai_nguoi_muon = 'SinhVien'", Long.class);
        mockMvc.perform(put("/api/admin/chinh-sach/" + svPolicyId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"soTbToiDa\":4,\"soNgayMuonToiDa\":7,\"soLanGiaHanToiDa\":1,\"soNgayGiaHanToiDa\":3,\"donGiaPhatTre\":35000,\"gioTuDongHuy\":24}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.donGiaPhatTre").value(35000));

        // Biên bản cũ vẫn giữ nguyên 40,000.00đ (không hồi tố!)
        BigDecimal oldFine = jdbcTemplate.queryForObject(
                "SELECT tong_tien_phat FROM PHIEU_VI_PHAM WHERE ma_vi_pham = 'VP_SNAP_T07'", BigDecimal.class);
        assertEquals(0, new BigDecimal("40000.00").compareTo(oldFine));

        // Cập nhật CAU_HINH_HE_THONG: chặn chữ cái, chấp nhận số nguyên dương
        Long cfgId = jdbcTemplate.queryForObject(
                "SELECT id FROM CAU_HINH_HE_THONG WHERE ma_tham_so = 'GIO_GIAN_CACH_DON_DOC'", Long.class);
        mockMvc.perform(put("/api/admin/cau-hinh/" + cfgId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"giaTri\":\"abc\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/admin/cau-hinh/" + cfgId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"giaTri\":\"8\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.giaTri").value("8"));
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
