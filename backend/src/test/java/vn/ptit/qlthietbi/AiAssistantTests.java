package vn.ptit.qlthietbi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AiAssistantTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void borrowAssistantSuggestsRealEquipmentAndAnswersPolicy() throws Exception {
        String borrowerToken = login("sv001", "Password@123");

        // Blank question -> 400
        mockMvc.perform(post("/api/ai/tu-van-muon")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cauHoi\":\"   \"}"))
                .andExpect(status().isBadRequest());

        // Scenario query -> suggests real available items + suggested purpose
        MvcResult comboRes = mockMvc.perform(post("/api/ai/tu-van-muon")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cauHoi\":\"Mình cần làm đồ án IoT và thuyết trình ngày mai\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.traLoi").isNotEmpty())
                .andExpect(jsonPath("$.data.mucDichDeXuat").isNotEmpty())
                .andReturn();

        JsonNode comboData = objectMapper.readTree(comboRes.getResponse().getContentAsString()).path("data");
        assertTrue(comboData.path("goiYThietBi").isArray() && comboData.path("goiYThietBi").size() >= 1);
        assertTrue(comboData.path("goiYThietBi").get(0).path("soLuongKhaDung").asLong() > 0);
        assertTrue(comboData.path("tuNgayDeXuat").asText().length() > 0);
        assertTrue(comboData.path("denNgayDeXuat").asText().length() > 0);

        // Policy query -> returns real policy figures from CHINH_SACH_MUON
        MvcResult policyRes = mockMvc.perform(post("/api/ai/tu-van-muon")
                        .header("Authorization", "Bearer " + borrowerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cauHoi\":\"Hạn mức sinh viên tối đa mấy máy, trả trễ phạt bao nhiêu?\"}"))
                .andExpect(status().isOk())
                .andReturn();

        String policyAnswer = objectMapper.readTree(policyRes.getResponse().getContentAsString())
                .path("data").path("traLoi").asText();
        assertTrue(policyAnswer.contains("3"));
        assertTrue(policyAnswer.contains("20.000"));
    }

    @Test
    void kpiInsightRbacBlocksNonAdminAndReturnsStructuredInsightsForAdmin() throws Exception {
        String borrowerToken = login("sv001", "Password@123");
        String staffToken = login("staff01", "Password@123");
        String adminToken = login("admin", "Password@123");

        for (String tok : new String[]{borrowerToken, staffToken}) {
            mockMvc.perform(get("/api/ai/phan-tich-kpi")
                            .header("Authorization", "Bearer " + tok))
                    .andExpect(status().isForbidden());
        }

        MvcResult res = mockMvc.perform(get("/api/ai/phan-tich-kpi")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tomTatDieuHanh").isNotEmpty())
                .andExpect(jsonPath("$.data.nguonPhanTich").isNotEmpty())
                .andReturn();

        JsonNode data = objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
        assertFalse(data.path("diemNoiBat").isEmpty());
        assertFalse(data.path("canhBaoRuiRo").isEmpty());
        assertFalse(data.path("deXuatHanhDong").isEmpty());
    }

    @Test
    void kpiInsightValidatesInvalidDateRange() throws Exception {
        String adminToken = login("admin", "Password@123");
        mockMvc.perform(get("/api/ai/phan-tich-kpi?tuNgay=2026-12-30&denNgay=2026-12-01")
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
