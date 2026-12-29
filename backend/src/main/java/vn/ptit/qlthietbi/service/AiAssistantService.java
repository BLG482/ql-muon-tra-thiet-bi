package vn.ptit.qlthietbi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import vn.ptit.qlthietbi.common.enums.LoaiNguoiMuon;
import vn.ptit.qlthietbi.dto.admin.CategoryStockItem;
import vn.ptit.qlthietbi.dto.admin.DashboardKpiResponse;
import vn.ptit.qlthietbi.dto.admin.MonthlyLoanStat;
import vn.ptit.qlthietbi.dto.admin.RecentAlertItem;
import vn.ptit.qlthietbi.dto.admin.StatusCountItem;
import vn.ptit.qlthietbi.dto.admin.TopModelBorrowItem;
import vn.ptit.qlthietbi.dto.ai.AiBorrowAssistRequest;
import vn.ptit.qlthietbi.dto.ai.AiBorrowAssistResponse;
import vn.ptit.qlthietbi.dto.ai.AiKpiInsightResponse;
import vn.ptit.qlthietbi.dto.ai.AiSuggestedItem;
import vn.ptit.qlthietbi.dto.thietbi.AvailableMauThietBiResponse;
import vn.ptit.qlthietbi.entity.CauHinhHeThong;
import vn.ptit.qlthietbi.entity.ChinhSachMuon;
import vn.ptit.qlthietbi.entity.NguoiDung;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.repository.CauHinhHeThongRepository;
import vn.ptit.qlthietbi.repository.ChinhSachMuonRepository;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tích hợp AI kép (Gemini API khi có GEMINI_API_KEY, tự động fallback về
 * engine phân tích tiếng Việt nội bộ đọc dữ liệu thực từ MySQL khi chưa cấu hình key).
 */
@Service
public class AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);
    private static final DateTimeFormatter DT_SHORT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter ISO_DT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final Pattern PATTERN_DAYS = Pattern.compile("(\\d{1,2})\\s*ngay");
    private static final Pattern PATTERN_WEEKDAY = Pattern.compile("(?:thu\\s*([2-7])|\\bt([2-7])\\b)");

    private final ThietBiService thietBiService;
    private final DashboardReportService dashboardReportService;
    private final ChinhSachMuonRepository chinhSachMuonRepository;
    private final CauHinhHeThongRepository cauHinhHeThongRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final String geminiApiKey;
    private final String geminiModel;
    private final String geminiBaseUrl;

    public AiAssistantService(ThietBiService thietBiService,
                              DashboardReportService dashboardReportService,
                              ChinhSachMuonRepository chinhSachMuonRepository,
                              CauHinhHeThongRepository cauHinhHeThongRepository,
                              TaiKhoanRepository taiKhoanRepository,
                              ObjectMapper objectMapper,
                              @Value("${app.ai.gemini-api-key:}") String geminiApiKey,
                              @Value("${app.ai.gemini-model:gemini-2.5-flash}") String geminiModel,
                              @Value("${app.ai.gemini-base-url:https://generativelanguage.googleapis.com/v1beta}") String geminiBaseUrl) {
        this.thietBiService = thietBiService;
        this.dashboardReportService = dashboardReportService;
        this.chinhSachMuonRepository = chinhSachMuonRepository;
        this.cauHinhHeThongRepository = cauHinhHeThongRepository;
        this.taiKhoanRepository = taiKhoanRepository;
        this.objectMapper = objectMapper;
        this.geminiApiKey = geminiApiKey != null ? geminiApiKey.trim() : "";
        this.geminiModel = StringUtils.hasText(geminiModel) ? geminiModel.trim() : "gemini-2.5-flash";
        this.geminiBaseUrl = StringUtils.hasText(geminiBaseUrl)
                ? geminiBaseUrl.trim().replaceAll("/+$", "")
                : "https://generativelanguage.googleapis.com/v1beta";

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(8000);
        factory.setReadTimeout(15000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Transactional(readOnly = true)
    public AiBorrowAssistResponse assistBorrow(String username, AiBorrowAssistRequest req) {
        String question = req.cauHoi().trim();
        String normQ = normalize(question);

        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username).orElse(null);
        NguoiDung nd = tk != null ? tk.getNguoiDung() : null;
        LoaiNguoiMuon loai = nd != null ? nd.getLoaiNguoiMuon() : null;

        List<ChinhSachMuon> allPolicies = chinhSachMuonRepository.findAll();
        ChinhSachMuon userPolicy = allPolicies.stream()
                .filter(p -> loai != null && p.getLoaiNguoiMuon() == loai)
                .findFirst()
                .orElse(null);
        int maxQuota = userPolicy != null ? userPolicy.getSoTbToiDa() : 3;
        int maxDays = userPolicy != null ? userPolicy.getSoNgayMuonToiDa() : 7;

        Map<String, String> configs = loadPublicConfigs();
        LocalDateTime[] timeRange = resolveTimeRange(normQ, req.tuNgay(), req.denNgay(), maxDays);
        LocalDateTime start = timeRange[0];
        LocalDateTime end = timeRange[1];

        List<AvailableMauThietBiResponse> catalog = thietBiService.searchAvailable(null, null, null, start, end);
        Map<Long, AvailableMauThietBiResponse> catalogById = new LinkedHashMap<>();
        for (AvailableMauThietBiResponse item : catalog) {
            catalogById.put(item.id(), item);
        }

        if (isGeminiEnabled()) {
            try {
                AiBorrowAssistResponse geminiRes = callGeminiBorrow(
                        question, loai, userPolicy, allPolicies, configs, catalog, catalogById, start, end, maxQuota);
                if (geminiRes != null) {
                    return geminiRes;
                }
            } catch (Exception ex) {
                log.warn("Gemini borrow assist failed, falling back to local engine: {}", ex.getMessage());
            }
        }

        return buildLocalBorrowResponse(
                question, normQ, loai, userPolicy, allPolicies, configs, catalog, start, end, maxQuota);
    }

    @Transactional(readOnly = true)
    public AiKpiInsightResponse analyzeDashboardKpi(LocalDate tuNgay, LocalDate denNgay) {
        DashboardKpiResponse kpi = dashboardReportService.getDashboardKpi(tuNgay, denNgay);

        if (isGeminiEnabled()) {
            try {
                AiKpiInsightResponse geminiRes = callGeminiKpi(kpi, tuNgay, denNgay);
                if (geminiRes != null) {
                    return geminiRes;
                }
            } catch (Exception ex) {
                log.warn("Gemini KPI analysis failed, falling back to local engine: {}", ex.getMessage());
            }
        }

        return buildLocalKpiInsight(kpi, tuNgay, denNgay);
    }

    // =========================================================================
    // Gemini API Integration (JSON Structured Output)
    // =========================================================================

    private boolean isGeminiEnabled() {
        return StringUtils.hasText(geminiApiKey);
    }

    private AiBorrowAssistResponse callGeminiBorrow(String question,
                                                    LoaiNguoiMuon loai,
                                                    ChinhSachMuon userPolicy,
                                                    List<ChinhSachMuon> allPolicies,
                                                    Map<String, String> configs,
                                                    List<AvailableMauThietBiResponse> catalog,
                                                    Map<Long, AvailableMauThietBiResponse> catalogById,
                                                    LocalDateTime start,
                                                    LocalDateTime end,
                                                    int maxQuota) throws Exception {
        List<Map<String, Object>> catalogSummary = new ArrayList<>();
        for (AvailableMauThietBiResponse m : catalog) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("mauTbId", m.id());
            row.put("maMauTb", m.maMauTb());
            row.put("tenMauTb", m.tenMauTb());
            row.put("tenDanhMuc", m.tenDanhMuc());
            row.put("thongSo", m.thongSoKyThuat());
            row.put("soLuongKhaDung", m.soLuongKhaDung());
            row.put("tongSoLuong", m.tongSoLuong());
            row.put("phongKho", m.phongKhos());
            catalogSummary.add(row);
        }

        List<Map<String, Object>> policySummary = new ArrayList<>();
        for (ChinhSachMuon p : allPolicies) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("loaiNguoiMuon", p.getLoaiNguoiMuon().name());
            row.put("soTbToiDa", p.getSoTbToiDa());
            row.put("soNgayMuonToiDa", p.getSoNgayMuonToiDa());
            row.put("soLanGiaHanToiDa", p.getSoLanGiaHanToiDa());
            row.put("soNgayGiaHanToiDa", p.getSoNgayGiaHanToiDa());
            row.put("donGiaPhatTre", p.getDonGiaPhatTre());
            policySummary.add(row);
        }

        String prompt = """
                Bạn là Trợ lý AI của Hệ thống Quản lý Mượn/Trả Thiết bị PTIT.
                Chỉ sử dụng dữ liệu thật dưới đây, không bịa thiết bị không có trong danh sách.
                Khung giờ kiểm tra mặc định: %s đến %s.
                Vai trò đối tượng người hỏi: %s (hạn mức tối đa %d máy).
                Danh sách mẫu thiết bị và tồn kho khả dụng:
                %s
                Chính sách mượn hiện hành:
                %s
                Cấu hình chung: %s
                Câu hỏi người dùng: "%s"

                Hãy trả về ĐÚNG một đối tượng JSON theo schema:
                {
                  "traLoi": "câu trả lời tiếng Việt ngắn gọn, rõ ràng, thân thiện (tối đa 4-5 câu)",
                  "goiYThietBi": [
                    { "mauTbId": <long>, "soLuongDeXuat": <int >= 1>, "lyDo": "lý do ngắn gọn" }
                  ],
                  "mucDichDeXuat": "câu mục đích sử dụng ngắn gọn chuẩn học thuật (hoặc chuỗi rỗng nếu chỉ hỏi quy định)",
                  "ghiChuChinhSach": ["ghi chú 1", "ghi chú 2"]
                }
                Quy tắc:
                - Chỉ đề xuất mẫu có soLuongKhaDung > 0 và tổng soLuongDeXuat <= %d.
                - Nếu người dùng chỉ hỏi chính sách/quy định, để goiYThietBi là mảng rỗng [].
                """.formatted(
                start.format(ISO_DT),
                end.format(ISO_DT),
                loai != null ? loai.name() : "QuanLy/TraCuu",
                maxQuota,
                objectMapper.writeValueAsString(catalogSummary),
                objectMapper.writeValueAsString(policySummary),
                objectMapper.writeValueAsString(configs),
                question,
                maxQuota
        );

        JsonNode root = invokeGeminiJson(prompt);
        if (root == null) return null;

        String traLoi = root.path("traLoi").asText("").trim();
        if (traLoi.isEmpty()) return null;

        List<AiSuggestedItem> suggestions = new ArrayList<>();
        int usedQuota = 0;
        JsonNode arr = root.path("goiYThietBi");
        if (arr.isArray()) {
            for (JsonNode n : arr) {
                if (usedQuota >= maxQuota) break;
                long id = n.path("mauTbId").asLong(-1);
                AvailableMauThietBiResponse real = catalogById.get(id);
                if (real == null || real.soLuongKhaDung() <= 0) continue;
                int reqQty = Math.max(1, n.path("soLuongDeXuat").asInt(1));
                int allowed = (int) Math.min(Math.min(reqQty, real.soLuongKhaDung()), maxQuota - usedQuota);
                if (allowed <= 0) continue;
                usedQuota += allowed;
                suggestions.add(new AiSuggestedItem(
                        real.id(),
                        real.maMauTb(),
                        real.tenMauTb(),
                        real.tenDanhMuc(),
                        allowed,
                        real.soLuongKhaDung(),
                        n.path("lyDo").asText("Phù hợp nhu cầu sử dụng").trim()
                ));
            }
        }

        List<String> notes = readStringList(root.path("ghiChuChinhSach"));
        if (notes.isEmpty()) {
            notes = buildPolicyNotes(userPolicy, configs);
        }

        String mucDich = root.path("mucDichDeXuat").asText("").trim();
        return new AiBorrowAssistResponse(
                traLoi,
                suggestions,
                mucDich,
                start,
                end,
                notes,
                "Gemini AI (" + geminiModel + ")",
                true
        );
    }

    private AiKpiInsightResponse callGeminiKpi(DashboardKpiResponse kpi,
                                               LocalDate tuNgay,
                                               LocalDate denNgay) throws Exception {
        String period = (tuNgay != null || denNgay != null)
                ? ("Từ " + (tuNgay != null ? tuNgay : "đầu kỳ") + " đến " + (denNgay != null ? denNgay : "hôm nay"))
                : "Toàn bộ thời gian";

        String prompt = """
                Bạn là chuyên gia phân tích vận hành kho thiết bị đại học PTIT.
                Dựa CHÍNH XÁC vào số liệu KPI thật sau (kỳ lọc: %s):
                %s

                Hãy trả về ĐÚNG một đối tượng JSON tiếng Việt súc tích, chuyên nghiệp theo schema:
                {
                  "tomTatDieuHanh": "1 đoạn 2-3 câu tóm tắt tình hình kho, tỷ lệ sẵn sàng, quá hạn và công nợ",
                  "diemNoiBat": ["2-4 gạch đầu dòng có số liệu cụ thể"],
                  "canhBaoRuiRo": ["2-4 gạch đầu dòng rủi ro thực tế từ dữ liệu (quá hạn, vi phạm chưa thu, máy hỏng/bảo trì, danh mục thiếu hụt)"],
                  "deXuatHanhDong": ["3-4 khuyến nghị cụ thể, khả thi cho Quản trị viên"]
                }
                """.formatted(period, objectMapper.writeValueAsString(kpi));

        JsonNode root = invokeGeminiJson(prompt);
        if (root == null) return null;

        String summary = root.path("tomTatDieuHanh").asText("").trim();
        if (summary.isEmpty()) return null;

        return new AiKpiInsightResponse(
                summary,
                readStringList(root.path("diemNoiBat")),
                readStringList(root.path("canhBaoRuiRo")),
                readStringList(root.path("deXuatHanhDong")),
                "Gemini AI (" + geminiModel + ")",
                true,
                LocalDateTime.now()
        );
    }

    private JsonNode invokeGeminiJson(String prompt) throws Exception {
        String url = geminiBaseUrl + "/models/" + geminiModel + ":generateContent?key=" + geminiApiKey;
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of(
                        "parts", List.of(Map.of("text", prompt))
                )),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "responseMimeType", "application/json"
                )
        );

        String raw = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        if (!StringUtils.hasText(raw)) return null;
        JsonNode envelope = objectMapper.readTree(raw);
        JsonNode textNode = envelope.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (textNode.isMissingNode() || !StringUtils.hasText(textNode.asText())) {
            return null;
        }
        String text = textNode.asText().trim();
        if (text.startsWith("```")) {
            text = text.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
        }
        return objectMapper.readTree(text);
    }

    private List<String> readStringList(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode n : node) {
                String v = n.asText("").trim();
                if (!v.isEmpty()) list.add(v);
            }
        }
        return list;
    }

    // =========================================================================
    // Local Intelligent Vietnamese Fallback Engine (Always-On, Zero External Deps)
    // =========================================================================

    private AiBorrowAssistResponse buildLocalBorrowResponse(String question,
                                                            String normQ,
                                                            LoaiNguoiMuon loai,
                                                            ChinhSachMuon userPolicy,
                                                            List<ChinhSachMuon> allPolicies,
                                                            Map<String, String> configs,
                                                            List<AvailableMauThietBiResponse> catalog,
                                                            LocalDateTime start,
                                                            LocalDateTime end,
                                                            int maxQuota) {
        boolean isPolicyQuestion = containsAny(normQ,
                "han muc", "toi da", "may may", "bao nhieu may", "may ngay", "bao nhieu ngay",
                "phat", "tre han", "qua han", "gia han", "gio mo", "mo cua", "den bu", "quy dinh", "chinh sach", "noi quy");

        Set<String> targetCategories = new LinkedHashSet<>();
        Set<String> explicitModelHints = new LinkedHashSet<>();
        List<String> purposeParts = new ArrayList<>();

        if (containsAny(normQ, "quay", "chup", "su kien", "truyen thong", "video", "podcast", "ghi hinh", "thu am", "anh", "camera", "may anh", "mic", "micro", "sony a6400", "rode")) {
            targetCategories.add("DM_AV");
            purposeParts.add("quay chụp và ghi âm sự kiện");
        }
        if (containsAny(normQ, "thuyet trinh", "bao ve", "hoi thao", "slide", "giang day", "may chieu", "projector", "epson", "sony vpl")) {
            targetCategories.add("DM_MC");
            purposeParts.add("trình chiếu thuyết trình / hội thảo");
        }
        if (containsAny(normQ, "iot", "vi dieu khien", "nhung", "cam bien", "esp32", "esp", "raspberry", "rpi", "stm32", "arduino", "do an", "kit")) {
            targetCategories.add("DM_KIT");
            purposeParts.add("thực hành đồ án IoT / vi điều khiển");
        }
        if (containsAny(normQ, "laptop", "may tinh", "code", "lap trinh", "mo phong", "dell", "thinkpad", "lenovo")) {
            targetCategories.add("DM_LT");
            purposeParts.add("lập trình và mô phỏng thực hành");
        }
        if (containsAny(normQ, "mang", "ccna", "vlan", "switch", "cisco", "dinh tuyen", "router")) {
            targetCategories.add("DM_NET");
            purposeParts.add("thực hành cấu hình mạng máy tính");
        }
        if (containsAny(normQ, "do dien", "hien song", "oscilloscope", "mach", "dong ho", "van nang", "rigol", "fluke", "do kiem", "dien tu")) {
            targetCategories.add("DM_DO");
            purposeParts.add("đo kiểm mạch điện tử");
        }

        // Direct model keyword matching for priority ranking
        for (AvailableMauThietBiResponse m : catalog) {
            String normName = normalize(m.tenMauTb() + " " + m.hangSanXuat() + " " + m.model() + " " + m.maMauTb());
            if (containsTokenMatch(normQ, "epson") && normName.contains("epson")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "sony") && normQ.contains("chieu") && normName.contains("phz51")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "dell") && normName.contains("dell")) explicitModelHints.add(m.maMauTb());
            if ((containsTokenMatch(normQ, "thinkpad") || containsTokenMatch(normQ, "lenovo")) && normName.contains("thinkpad")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "esp32") && normName.contains("esp32")) explicitModelHints.add(m.maMauTb());
            if ((containsTokenMatch(normQ, "raspberry") || containsTokenMatch(normQ, "rpi")) && normName.contains("raspberry")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "stm32") && normName.contains("stm32")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "a6400") && normName.contains("a6400")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "rode") && normName.contains("rode")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "cisco") && normName.contains("cisco")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "rigol") && normName.contains("rigol")) explicitModelHints.add(m.maMauTb());
            if (containsTokenMatch(normQ, "fluke") && normName.contains("fluke")) explicitModelHints.add(m.maMauTb());
        }

        List<String> policyNotes = buildPolicyNotes(userPolicy, configs);

        // Pure policy Q&A when no equipment intent is mentioned
        if (isPolicyQuestion && targetCategories.isEmpty() && explicitModelHints.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            if (userPolicy != null) {
                sb.append(String.format(
                        "Với đối tượng %s: bạn được mượn tối đa %d thiết bị cùng lúc, thời hạn tối đa %d ngày/lượt, gia hạn tối đa %d lần (+%d ngày/lần) và mức phạt trả trễ là %s/ngày.",
                        labelBorrowerType(userPolicy.getLoaiNguoiMuon()),
                        userPolicy.getSoTbToiDa(),
                        userPolicy.getSoNgayMuonToiDa(),
                        userPolicy.getSoLanGiaHanToiDa(),
                        userPolicy.getSoNgayGiaHanToiDa(),
                        formatVnd(userPolicy.getDonGiaPhatTre())
                ));
            } else {
                sb.append("Chính sách mượn hiện hành tại PTIT: ");
                List<String> parts = new ArrayList<>();
                for (ChinhSachMuon p : allPolicies) {
                    parts.add(String.format("%s tối đa %d máy/%d ngày (phạt %s/ngày)",
                            labelBorrowerType(p.getLoaiNguoiMuon()),
                            p.getSoTbToiDa(),
                            p.getSoNgayMuonToiDa(),
                            formatVnd(p.getDonGiaPhatTre())));
                }
                sb.append(String.join("; ", parts)).append(".");
            }
            sb.append(String.format(" Kho thiết bị mở cửa %s", configs.getOrDefault("GIO_MO_CUA_KHO", "07:30-17:00")));
            sb.append(String.format(" và nhắc hạn trả trước %s giờ.", configs.getOrDefault("GIO_NHAC_HAN_TRUOC", "24")));
            sb.append(String.format(" Tỷ lệ đền bù hư hỏng nặng hiện là %s%% nguyên giá.", configs.getOrDefault("TY_LE_DEN_BU_HONG_NANG", "50")));

            return new AiBorrowAssistResponse(
                    sb.toString(),
                    List.of(),
                    "",
                    start,
                    end,
                    policyNotes,
                    "Trợ lý nội bộ (dữ liệu thực từ kho PTIT)",
                    false
            );
        }

        // Build real equipment recommendations from matched categories / explicit hints
        List<AiSuggestedItem> suggestions = new ArrayList<>();
        List<String> outOfStockNotes = new ArrayList<>();
        int usedQuota = 0;

        // First prioritize explicit model hints
        for (AvailableMauThietBiResponse m : catalog) {
            if (!explicitModelHints.contains(m.maMauTb())) continue;
            if (m.soLuongKhaDung() <= 0) {
                outOfStockNotes.add(m.tenMauTb() + " hiện đã hết máy trong khung giờ này");
                continue;
            }
            if (usedQuota >= maxQuota) break;
            usedQuota++;
            suggestions.add(new AiSuggestedItem(
                    m.id(),
                    m.maMauTb(),
                    m.tenMauTb(),
                    m.tenDanhMuc(),
                    1,
                    m.soLuongKhaDung(),
                    "Khớp trực tiếp mẫu bạn nhắc tới (còn " + m.soLuongKhaDung() + "/" + m.tongSoLuong() + " máy)"
            ));
        }

        // Fill best available item(s) per matched category
        Set<String> alreadyAddedCodes = new LinkedHashSet<>();
        for (AiSuggestedItem s : suggestions) {
            alreadyAddedCodes.add(s.maMauTb());
        }

        if (!targetCategories.isEmpty()) {
            // Sort category candidates by highest availability descending
            for (String catName : targetCategories) {
                if (usedQuota >= maxQuota) break;
                List<AvailableMauThietBiResponse> inCat = catalog.stream()
                        .filter(m -> mapCategoryToCode(m.tenDanhMuc()).equals(catName))
                        .sorted(Comparator.comparingLong(AvailableMauThietBiResponse::soLuongKhaDung).reversed())
                        .toList();

                boolean pickedInCat = suggestions.stream()
                        .anyMatch(s -> mapCategoryToCode(s.tenDanhMuc()).equals(catName));
                if (pickedInCat && targetCategories.size() > 1) continue;

                for (AvailableMauThietBiResponse m : inCat) {
                    if (alreadyAddedCodes.contains(m.maMauTb())) continue;
                    if (m.soLuongKhaDung() <= 0) {
                        outOfStockNotes.add(m.tenMauTb() + " hiện tạm hết");
                        continue;
                    }
                    if (usedQuota >= maxQuota) break;
                    usedQuota++;
                    alreadyAddedCodes.add(m.maMauTb());
                    suggestions.add(new AiSuggestedItem(
                            m.id(),
                            m.maMauTb(),
                            m.tenMauTb(),
                            m.tenDanhMuc(),
                            1,
                            m.soLuongKhaDung(),
                            "Còn " + m.soLuongKhaDung() + "/" + m.tongSoLuong() + " máy khả dụng tại " +
                                    (m.phongKhos() != null && !m.phongKhos().isEmpty() ? String.join(", ", m.phongKhos()) : "kho PTIT")
                    ));
                    // Pick 1 best per category when multiple categories requested, up to 2 when single category
                    if (targetCategories.size() > 1 || suggestions.size() >= Math.min(2, maxQuota)) {
                        break;
                    }
                }
            }
        }

        // General fallback: recommend top 2 highest-availability models if question was very broad
        if (suggestions.isEmpty() && targetCategories.isEmpty() && explicitModelHints.isEmpty()) {
            List<AvailableMauThietBiResponse> topAvail = catalog.stream()
                    .filter(m -> m.soLuongKhaDung() > 0)
                    .sorted(Comparator.comparingLong(AvailableMauThietBiResponse::soLuongKhaDung).reversed())
                    .limit(Math.min(2, maxQuota))
                    .toList();
            for (AvailableMauThietBiResponse m : topAvail) {
                suggestions.add(new AiSuggestedItem(
                        m.id(),
                        m.maMauTb(),
                        m.tenMauTb(),
                        m.tenDanhMuc(),
                        1,
                        m.soLuongKhaDung(),
                        "Hiện đang dồi dào (" + m.soLuongKhaDung() + "/" + m.tongSoLuong() + " máy sẵn sàng)"
                ));
            }
        }

        StringBuilder reply = new StringBuilder();
        if (!suggestions.isEmpty()) {
            reply.append(String.format("Trong khung giờ %s → %s, hệ thống tìm thấy %d mẫu thiết bị phù hợp và còn sẵn (trong hạn mức tối đa %d máy): ",
                    start.format(DT_SHORT), end.format(DT_SHORT), suggestions.size(), maxQuota));
            List<String> names = suggestions.stream()
                    .map(s -> s.tenMauTb() + " (còn " + s.soLuongKhaDung() + ")")
                    .toList();
            reply.append(String.join(", ", names)).append(".");
        } else {
            reply.append(String.format("Trong khung giờ %s → %s hiện không còn máy trống khớp yêu cầu. Bạn thử dời sang buổi kế tiếp hoặc chọn mẫu khác cùng danh mục nhé.",
                    start.format(DT_SHORT), end.format(DT_SHORT)));
        }

        if (!outOfStockNotes.isEmpty()) {
            reply.append(" Lưu ý: ").append(String.join("; ", outOfStockNotes)).append(" — mình đã ưu tiên gợi ý mẫu còn sẵn thay thế.");
        }

        if (isPolicyQuestion && userPolicy != null) {
            reply.append(String.format(" Hạn mức %s: tối đa %d máy/%d ngày, phạt trễ %s/ngày.",
                    labelBorrowerType(userPolicy.getLoaiNguoiMuon()),
                    userPolicy.getSoTbToiDa(),
                    userPolicy.getSoNgayMuonToiDa(),
                    formatVnd(userPolicy.getDonGiaPhatTre())));
        }

        String suggestedPurpose = purposeParts.isEmpty()
                ? "Phục vụ học tập, thực hành và báo cáo môn học tại PTIT"
                : "Phục vụ " + String.join(" kết hợp ", purposeParts) + " tại PTIT";

        return new AiBorrowAssistResponse(
                reply.toString(),
                suggestions,
                suggestions.isEmpty() ? "" : suggestedPurpose,
                start,
                end,
                policyNotes,
                "Trợ lý nội bộ (dữ liệu thực từ kho PTIT)",
                false
        );
    }

    private AiKpiInsightResponse buildLocalKpiInsight(DashboardKpiResponse kpi,
                                                      LocalDate tuNgay,
                                                      LocalDate denNgay) {
        long total = kpi.tongThietBi();
        long ready = kpi.thietBiSanSang();
        long borrowed = kpi.thietBiDangMuon();
        long issues = kpi.thietBiCanXuLy();
        double readyPct = total > 0 ? (ready * 100.0 / total) : 0.0;
        double borrowPct = total > 0 ? (borrowed * 100.0 / total) : 0.0;

        String periodLabel = (tuNgay != null || denNgay != null)
                ? String.format("giai đoạn %s – %s",
                tuNgay != null ? tuNgay.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "đầu kỳ",
                denNgay != null ? denNgay.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "hiện tại")
                : "toàn thời gian";

        String summary = String.format(
                "Báo cáo %s ghi nhận %d thiết bị đang quản lý (tổng giá trị %s), trong đó %d máy sẵn sàng (%.1f%%) và %d máy đang cho mượn (%.1f%%). Hiện có %d phiếu chờ duyệt, %d phiếu quá hạn trả và %d biên bản vi phạm chưa thanh toán (%s).",
                periodLabel, total, formatVnd(kpi.tongGiaTriKho()),
                ready, readyPct, borrowed, borrowPct,
                kpi.phieuChoDuyet(), kpi.phieuQuaHan(),
                kpi.viPhamChuaThanhToan(), formatVnd(kpi.tongTienPhatChuaThu())
        );

        List<String> highlights = new ArrayList<>();
        highlights.add(String.format("Tỷ lệ thiết bị sẵn sàng phục vụ đạt %.1f%% (%d/%d máy); đang hoạt động với %d tài khoản.",
                readyPct, ready, total, kpi.tongNguoiDungHoatDong()));

        List<TopModelBorrowItem> topModels = kpi.topMauMuonNhieu() != null ? kpi.topMauMuonNhieu() : List.of();
        if (!topModels.isEmpty()) {
            TopModelBorrowItem top = topModels.get(0);
            highlights.add(String.format("Mẫu được mượn nhiều nhất là %s (%s) với %d lượt mượn.",
                    top.tenMauTb(), top.tenDanhMuc(), top.soLuotMuon()));
        }

        List<MonthlyLoanStat> monthly = kpi.luotMuonTheoThang() != null ? kpi.luotMuonTheoThang() : List.of();
        long sumLoans6m = monthly.stream().mapToLong(MonthlyLoanStat::tongPhieu).sum();
        long sumCompleted6m = monthly.stream().mapToLong(MonthlyLoanStat::daHoanThanh).sum();
        if (sumLoans6m > 0) {
            highlights.add(String.format("6 tháng gần nhất phát sinh %d phiếu mượn, trong đó %d phiếu đã hoàn thành đúng chu trình (%.1f%%).",
                    sumLoans6m, sumCompleted6m, sumCompleted6m * 100.0 / sumLoans6m));
        }
        highlights.add(String.format("Tổng tiền phạt đã thu hồi đạt %s.", formatVnd(kpi.tongTienPhatDaThu())));

        List<String> risks = new ArrayList<>();
        if (kpi.phieuQuaHan() > 0) {
            risks.add(String.format("Có %d phiếu mượn đang quá hạn trả — cần gửi đôn đốc và thu hồi ngay để tránh ảnh hưởng lịch đặt kế tiếp.", kpi.phieuQuaHan()));
        }
        if (kpi.viPhamChuaThanhToan() > 0) {
            risks.add(String.format("Còn %d biên bản vi phạm chưa thu phạt với tổng công nợ %s.",
                    kpi.viPhamChuaThanhToan(), formatVnd(kpi.tongTienPhatChuaThu())));
        }
        if (issues > 0) {
            risks.add(String.format("Có %d thiết bị đang hỏng chờ bảo trì hoặc đang sửa chữa (chiếm %.1f%% tổng kho).",
                    issues, total > 0 ? issues * 100.0 / total : 0.0));
        }

        // Check low-availability categories
        List<CategoryStockItem> cats = kpi.tonKhoTheoDanhMuc() != null ? kpi.tonKhoTheoDanhMuc() : List.of();
        cats.stream()
                .filter(c -> c.tongSoLuong() > 0 && c.sanSang() <= 1)
                .forEach(c -> risks.add(String.format("Danh mục %s chỉ còn %d/%d máy sẵn sàng — nguy cơ thiếu hụt khi nhu cầu tăng.",
                        c.tenDanhMuc(), c.sanSang(), c.tongSoLuong())));

        // Check lost/liquidated units
        List<StatusCountItem> statuses = kpi.tinhTrangThietBi() != null ? kpi.tinhTrangThietBi() : List.of();
        long lost = statuses.stream().filter(s -> "DaMat".equals(s.trangThai())).mapToLong(StatusCountItem::soLuong).sum();
        if (lost > 0) {
            risks.add(String.format("Có %d thiết bị ghi nhận trạng thái Đã mất — cần đối chiếu hồ sơ bồi thường.", lost));
        }
        if (risks.isEmpty()) {
            risks.add("Không ghi nhận rủi ro nghiêm trọng về quá hạn, công nợ hay thiếu hụt tồn kho trong kỳ này.");
        }

        List<String> recommendations = new ArrayList<>();
        if (kpi.phieuChoDuyet() > 0) {
            recommendations.add(String.format("Ưu tiên xét duyệt %d phiếu đang ở trạng thái Chờ duyệt trong giờ hành chính để đảm bảo tiến độ thực hành.", kpi.phieuChoDuyet()));
        }
        if (kpi.phieuQuaHan() > 0 || kpi.viPhamChuaThanhToan() > 0) {
            recommendations.add("Gửi thông báo đôn đốc trên màn hình Quản lý mượn, trả và tạm khóa quyền mượn mới (đã có ràng buộc tự động) cho đến khi hoàn tất công nợ.");
        }
        if (issues > 0) {
            recommendations.add(String.format("Đẩy nhanh nghiệm thu bảo trì %d máy đang lỗi; nếu chi phí sửa vượt quá 50%% nguyên giá thì cân nhắc thanh lý (DaThanhLy).", issues));
        }
        if (!topModels.isEmpty()) {
            recommendations.add(String.format("Cân nhắc bổ sung số lượng dự phòng cho nhóm thiết bị nhu cầu cao như %s trước mùa bảo vệ đồ án.", topModels.get(0).tenMauTb()));
        }
        if (recommendations.size() < 2) {
            recommendations.add("Duy trì kiểm kê định kỳ bằng mã QR để đảm bảo số liệu sổ sách khớp thực tế (vw_thong_ke_kiem_ke).");
        }

        List<RecentAlertItem> alerts = kpi.canhBaoGanDay() != null ? kpi.canhBaoGanDay() : List.of();
        if (!alerts.isEmpty() && recommendations.size() < 4) {
            RecentAlertItem first = alerts.get(0);
            recommendations.add(String.format("Xử lý đầu tiên cảnh báo %s (%s) của %s.",
                    first.maThamChieu(), first.moTa(), first.nguoiLienQuan()));
        }

        return new AiKpiInsightResponse(
                summary,
                highlights,
                risks,
                recommendations,
                "Phân tích nội bộ (dữ liệu thực từ kho PTIT)",
                false,
                LocalDateTime.now()
        );
    }

    // =========================================================================
    // Helper Methods
    // =========================================================================

    private Map<String, String> loadPublicConfigs() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("GIO_MO_CUA_KHO", "07:30-17:00");
        map.put("GIO_NHAC_HAN_TRUOC", "24");
        map.put("TY_LE_DEN_BU_HONG_NANG", "50");
        for (CauHinhHeThong cfg : cauHinhHeThongRepository.findAll()) {
            if (map.containsKey(cfg.getMaThamSo()) && StringUtils.hasText(cfg.getGiaTri())) {
                map.put(cfg.getMaThamSo(), cfg.getGiaTri().trim());
            }
        }
        return map;
    }

    private List<String> buildPolicyNotes(ChinhSachMuon userPolicy, Map<String, String> configs) {
        List<String> notes = new ArrayList<>();
        if (userPolicy != null) {
            notes.add(String.format("Hạn mức %s: tối đa %d thiết bị · %d ngày/lượt",
                    labelBorrowerType(userPolicy.getLoaiNguoiMuon()),
                    userPolicy.getSoTbToiDa(),
                    userPolicy.getSoNgayMuonToiDa()));
            notes.add(String.format("Phạt trễ hạn: %s/ngày · Gia hạn tối đa %d lần (+%d ngày/lần)",
                    formatVnd(userPolicy.getDonGiaPhatTre()),
                    userPolicy.getSoLanGiaHanToiDa(),
                    userPolicy.getSoNgayGiaHanToiDa()));
        }
        notes.add("Giờ mở kho: " + configs.getOrDefault("GIO_MO_CUA_KHO", "07:30-17:00"));
        return notes;
    }

    private LocalDateTime[] resolveTimeRange(String normQ,
                                             LocalDateTime reqStart,
                                             LocalDateTime reqEnd,
                                             int maxDays) {
        LocalDateTime now = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
        LocalDate baseDate = null;
        boolean explicitDate = false;

        if (normQ.contains("ngay mai") || normQ.contains("mai")) {
            baseDate = LocalDate.now().plusDays(1);
            explicitDate = true;
        } else if (normQ.contains("hom nay")) {
            baseDate = LocalDate.now();
            explicitDate = true;
        } else {
            Matcher wdMatcher = PATTERN_WEEKDAY.matcher(normQ);
            if (wdMatcher.find()) {
                String digit = wdMatcher.group(1) != null ? wdMatcher.group(1) : wdMatcher.group(2);
                int targetIsoDay = Integer.parseInt(digit) - 1; // Thứ 2 -> 1 (MONDAY), Thứ 7 -> 6 (SATURDAY)
                DayOfWeek dow = DayOfWeek.of(targetIsoDay);
                baseDate = LocalDate.now().with(TemporalAdjusters.nextOrSame(dow));
                if (normQ.contains("tuan sau") || !baseDate.isAfter(LocalDate.now())) {
                    baseDate = LocalDate.now().with(TemporalAdjusters.next(dow));
                }
                explicitDate = true;
            } else if (normQ.contains("tuan sau")) {
                baseDate = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
                explicitDate = true;
            }
        }

        if (explicitDate && baseDate != null) {
            LocalTime startTime = LocalTime.of(7, 30);
            LocalTime endTime = LocalTime.of(17, 0);
            if (normQ.contains("sang")) {
                startTime = LocalTime.of(7, 30);
                endTime = LocalTime.of(11, 30);
            } else if (normQ.contains("chieu")) {
                startTime = LocalTime.of(13, 0);
                endTime = LocalTime.of(17, 0);
            }
            LocalDateTime start = LocalDateTime.of(baseDate, startTime);
            LocalDateTime end = LocalDateTime.of(baseDate, endTime);

            Matcher daysMatcher = PATTERN_DAYS.matcher(normQ);
            if (daysMatcher.find()) {
                int d = Math.min(Math.max(1, Integer.parseInt(daysMatcher.group(1))), maxDays);
                end = start.plusDays(d);
            }
            if (!start.isAfter(LocalDateTime.now())) {
                start = now.plusHours(1);
                if (!end.isAfter(start)) {
                    end = start.plusHours(4);
                }
            }
            return new LocalDateTime[]{start, end};
        }

        LocalDateTime start = reqStart != null ? reqStart : now.plusHours(1);
        LocalDateTime end = reqEnd != null && reqEnd.isAfter(start) ? reqEnd : start.plusDays(Math.min(2, maxDays));
        return new LocalDateTime[]{start, end};
    }

    private String mapCategoryToCode(String tenDanhMuc) {
        String n = normalize(tenDanhMuc);
        if (n.contains("may chieu")) return "DM_MC";
        if (n.contains("laptop")) return "DM_LT";
        if (n.contains("iot") || n.contains("vi dieu khien") || n.contains("kit")) return "DM_KIT";
        if (n.contains("quay chup") || n.contains("am thanh") || n.contains("media")) return "DM_AV";
        if (n.contains("mang")) return "DM_NET";
        if (n.contains("do kiem") || n.contains("dien tu")) return "DM_DO";
        return "";
    }

    private String labelBorrowerType(LoaiNguoiMuon loai) {
        if (loai == null) return "Người mượn";
        return switch (loai) {
            case SinhVien -> "Sinh viên";
            case GiangVien -> "Giảng viên";
            case CanBo -> "Cán bộ";
        };
    }

    private String formatVnd(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.of("vi", "VN"));
        sym.setGroupingSeparator('.');
        sym.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0", sym);
        return df.format(safe) + " ₫";
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private boolean containsTokenMatch(String haystack, String word) {
        return haystack.contains(word);
    }

    private String normalize(String input) {
        if (input == null) return "";
        String lower = input.toLowerCase(Locale.ROOT)
                .replace('đ', 'd')
                .replace('Đ', 'd');
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "").replaceAll("\\s+", " ").trim();
    }
}
