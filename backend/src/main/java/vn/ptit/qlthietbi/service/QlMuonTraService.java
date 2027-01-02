package vn.ptit.qlthietbi.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ptit.qlthietbi.common.enums.KenhGui;
import vn.ptit.qlthietbi.common.enums.LoaiNguoiMuon;
import vn.ptit.qlthietbi.common.enums.LoaiThongBao;
import vn.ptit.qlthietbi.common.enums.LoaiViPham;
import vn.ptit.qlthietbi.common.enums.TinhTrangKhiTra;
import vn.ptit.qlthietbi.common.enums.TrangThaiGiaHan;
import vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon;
import vn.ptit.qlthietbi.common.enums.TrangThaiThietBi;
import vn.ptit.qlthietbi.common.enums.VaiTroEnum;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.common.exception.ResourceNotFoundException;
import vn.ptit.qlthietbi.dto.muontra.BorrowerOverviewResponse;
import vn.ptit.qlthietbi.dto.muontra.BorrowerViolationSummaryResponse;
import vn.ptit.qlthietbi.dto.muontra.CancelLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.CreateExtensionRequest;
import vn.ptit.qlthietbi.dto.muontra.CreateLoanItemRequest;
import vn.ptit.qlthietbi.dto.muontra.CreateLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.HandoverItemRequest;
import vn.ptit.qlthietbi.dto.muontra.HandoverLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.LoanDetailItemResponse;
import vn.ptit.qlthietbi.dto.muontra.LoanHistoryLogResponse;
import vn.ptit.qlthietbi.dto.muontra.PhieuMuonResponse;
import vn.ptit.qlthietbi.dto.muontra.RejectLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.ReturnItemRequest;
import vn.ptit.qlthietbi.dto.muontra.ReturnLoanRequest;
import vn.ptit.qlthietbi.dto.muontra.ReviewExtensionRequest;
import vn.ptit.qlthietbi.dto.muontra.ThongBaoResponse;
import vn.ptit.qlthietbi.dto.muontra.YeuCauGiaHanResponse;
import vn.ptit.qlthietbi.entity.ChiTietPhieuMuon;
import vn.ptit.qlthietbi.entity.ChinhSachMuon;
import vn.ptit.qlthietbi.entity.LichSuTrangThaiPhieu;
import vn.ptit.qlthietbi.entity.MauThietBi;
import vn.ptit.qlthietbi.entity.NguoiDung;
import vn.ptit.qlthietbi.entity.PhieuMuon;
import vn.ptit.qlthietbi.entity.PhieuViPham;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.entity.ThietBi;
import vn.ptit.qlthietbi.entity.ThongBao;
import vn.ptit.qlthietbi.entity.YeuCauGiaHan;
import vn.ptit.qlthietbi.repository.CauHinhHeThongRepository;
import vn.ptit.qlthietbi.repository.ChiTietPhieuMuonRepository;
import vn.ptit.qlthietbi.repository.ChinhSachMuonRepository;
import vn.ptit.qlthietbi.repository.LichSuTrangThaiPhieuRepository;
import vn.ptit.qlthietbi.repository.MauThietBiRepository;
import vn.ptit.qlthietbi.repository.PhieuMuonRepository;
import vn.ptit.qlthietbi.repository.PhieuViPhamRepository;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;
import vn.ptit.qlthietbi.repository.ThietBiRepository;
import vn.ptit.qlthietbi.repository.ThongBaoRepository;
import vn.ptit.qlthietbi.repository.YeuCauGiaHanRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Ánh xạ lớp điều khiển :QLMuonTra_Ctrl (Hình 3.8–3.11) — U5..U13.
 *
 * Bao gồm 3 thuật toán cốt lõi ở Chương III (Thiết kế xử lý):
 * - Xử lý 1 (Overbooking Check): kiểm tra nợ phạt, hạn mức và giao thoa [T_batDau, T_ketThuc).
 * - Xử lý 2 (ACID Transaction xuất kho): BEGIN + SELECT ... FOR UPDATE, quét QR gán cá thể.
 * - Xử lý 3 (Nhận trả & tính phạt Snapshot): cập nhật trạng thái TB, sinh PHIEU_VI_PHAM & đóng phiếu.
 */
@Service
public class QlMuonTraService {

    private static final DateTimeFormatter MA_TIME = DateTimeFormatter.ofPattern("yyMMddHHmmss");
    private static final DateTimeFormatter VN_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TaiKhoanRepository taiKhoanRepository;
    private final ChinhSachMuonRepository chinhSachMuonRepository;
    private final MauThietBiRepository mauThietBiRepository;
    private final ThietBiRepository thietBiRepository;
    private final LoanAvailabilityService availability;
    private final PhieuMuonRepository phieuMuonRepository;
    private final ChiTietPhieuMuonRepository chiTietPhieuMuonRepository;
    private final PhieuViPhamRepository phieuViPhamRepository;
    private final LichSuTrangThaiPhieuRepository lichSuTrangThaiPhieuRepository;
    private final YeuCauGiaHanRepository yeuCauGiaHanRepository;
    private final ThongBaoRepository thongBaoRepository;
    private final CauHinhHeThongRepository cauHinhHeThongRepository;

    public QlMuonTraService(TaiKhoanRepository taiKhoanRepository,
                            ChinhSachMuonRepository chinhSachMuonRepository,
                            MauThietBiRepository mauThietBiRepository,
                            ThietBiRepository thietBiRepository,
                            LoanAvailabilityService availability,
                            PhieuMuonRepository phieuMuonRepository,
                            ChiTietPhieuMuonRepository chiTietPhieuMuonRepository,
                            PhieuViPhamRepository phieuViPhamRepository,
                            LichSuTrangThaiPhieuRepository lichSuTrangThaiPhieuRepository,
                            YeuCauGiaHanRepository yeuCauGiaHanRepository,
                            ThongBaoRepository thongBaoRepository,
                            CauHinhHeThongRepository cauHinhHeThongRepository) {
        this.taiKhoanRepository = taiKhoanRepository;
        this.chinhSachMuonRepository = chinhSachMuonRepository;
        this.mauThietBiRepository = mauThietBiRepository;
        this.thietBiRepository = thietBiRepository;
        this.availability = availability;
        this.phieuMuonRepository = phieuMuonRepository;
        this.chiTietPhieuMuonRepository = chiTietPhieuMuonRepository;
        this.phieuViPhamRepository = phieuViPhamRepository;
        this.lichSuTrangThaiPhieuRepository = lichSuTrangThaiPhieuRepository;
        this.yeuCauGiaHanRepository = yeuCauGiaHanRepository;
        this.thongBaoRepository = thongBaoRepository;
        this.cauHinhHeThongRepository = cauHinhHeThongRepository;
    }

    /**
     * Xử lý 1 — Overbooking Check (U5).
     */
    // Đọc lịch mới nhất sau khi chờ khóa mẫu thiết bị, kể cả khi giao dịch đã đọc thông tin người mượn.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PhieuMuonResponse createLoan(String username, CreateLoanRequest request) {
        NguoiDung nguoiMuon = getNguoiDungByUsername(username);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = request.ngayMuonDuKien();
        LocalDateTime end = request.hanTra();

        if (start.isBefore(now.minusMinutes(5))) {
            throw new BusinessException("Thời gian mượn dự kiến không được nằm trong quá khứ");
        }
        if (!end.isAfter(start)) {
            throw new BusinessException("Hạn trả phải lớn hơn thời gian mượn dự kiến");
        }
        if (!end.isAfter(now)) {
            throw new BusinessException("Hạn trả phải sau thời điểm hiện tại");
        }

        var hours = WarehouseHours.load(cauHinhHeThongRepository);
        hours.check(start);
        hours.check(end);

        if (phieuMuonRepository.existsOverdueByNguoiMuon(nguoiMuon.getId(), now)) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Bạn đang có phiếu mượn quá hạn chưa trả. Vui lòng hoàn trả thiết bị trước khi đăng ký mượn mới.");
        }
        if (phieuViPhamRepository.existsByPhieuMuonNguoiMuonIdAndDaThanhToanFalse(nguoiMuon.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Bạn đang có biên bản vi phạm chưa thanh toán. Vui lòng hoàn tất đóng phạt trước khi đăng ký mượn mới.");
        }

        ChinhSachMuon policy = getPolicyFor(nguoiMuon);
        Duration loanDuration = Duration.between(start, end);
        if (loanDuration.compareTo(Duration.ofDays(policy.getSoNgayMuonToiDa())) > 0) {
            throw new BusinessException(
                    "Thời gian mượn vượt quá hạn mức tối đa (" + policy.getSoNgayMuonToiDa() + " ngày) của bạn.");
        }

        Map<Long, Integer> qtyByMau = new LinkedHashMap<>();
        int requestedTotal = 0;
        for (CreateLoanItemRequest item : request.items()) {
            qtyByMau.merge(item.mauTbId(), item.soLuong(), Integer::sum);
            requestedTotal += item.soLuong();
        }

        long activeHeld = chiTietPhieuMuonRepository.countActiveHeldByNguoiMuon(nguoiMuon.getId(), now);
        if (activeHeld + requestedTotal > policy.getSoTbToiDa()) {
            throw new BusinessException(
                    "Vượt quá hạn mức số lượng thiết bị được mượn tối đa (" + policy.getSoTbToiDa()
                            + " thiết bị). Hiện bạn đang giữ/chờ duyệt " + activeHeld + " thiết bị.");
        }

        List<Long> sortedMauIds = qtyByMau.keySet().stream().sorted().toList();
        List<MauThietBi> lockedModels = mauThietBiRepository.findAllByIdInForUpdate(sortedMauIds);
        if (lockedModels.size() != sortedMauIds.size()) {
            throw new ResourceNotFoundException("Có mẫu thiết bị không tồn tại trong hệ thống");
        }
        Map<Long, MauThietBi> mauMap = lockedModels.stream()
                .collect(Collectors.toMap(MauThietBi::getId, Function.identity()));

        Map<Long, Long> peakHeld = availability.peakHeldByModel(sortedMauIds, null, start, end, now);
        for (Long mauId : sortedMauIds) {
            int reqQty = qtyByMau.get(mauId);
            MauThietBi mau = mauMap.get(mauId);
            long usablePool = thietBiRepository.countUsableByMauTbId(mauId);
            long available = Math.max(0, usablePool - peakHeld.getOrDefault(mauId, 0L));
            if (reqQty > available) {
                throw new BusinessException(
                        "Mẫu thiết bị '" + mau.getTenMauTb() + "' không đủ số lượng khả dụng trong khung giờ đã chọn (còn "
                                + available + " máy, yêu cầu " + reqQty + " máy).");
            }
        }

        PhieuMuon pm = new PhieuMuon();
        pm.setMaPhieu(generateCode("PM", now));
        pm.setNguoiMuon(nguoiMuon);
        pm.setNgayMuonDuKien(start);
        pm.setHanTra(end);
        pm.setMucDichSuDung(request.mucDichSuDung().trim());
        pm.setTrangThaiPhieu(TrangThaiPhieuMuon.ChoDuyet);
        PhieuMuon savedPm = phieuMuonRepository.saveAndFlush(pm);

        List<ChiTietPhieuMuon> details = new ArrayList<>();
        for (Long mauId : sortedMauIds) {
            int reqQty = qtyByMau.get(mauId);
            MauThietBi mau = mauMap.get(mauId);
            for (int i = 0; i < reqQty; i++) {
                ChiTietPhieuMuon ct = new ChiTietPhieuMuon();
                ct.setPhieuMuon(savedPm);
                ct.setMauThietBi(mau);
                ct.setThietBi(null);
                details.add(ct);
            }
        }
        List<ChiTietPhieuMuon> savedDetails = chiTietPhieuMuonRepository.saveAll(details);
        return toResponse(savedPm, savedDetails, List.of(), List.of(), policy, now, getDueSoonWarningHours());
    }

    /**
     * U6 — Hủy phiếu mượn ở trạng thái ChoDuyet hoặc DaDuyet.
     */
    @Transactional
    public PhieuMuonResponse cancelLoan(String username, Long phieuId, CancelLoanRequest request) {
        Long currentUserId = getNguoiDungByUsername(username).getId();
        PhieuMuon pm = phieuMuonRepository.findByIdWithNguoiMuon(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));

        if (!pm.getNguoiMuon().getId().equals(currentUserId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền hủy phiếu mượn của người khác");
        }
        if (pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.ChoDuyet
                && pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DaDuyet) {
            throw new BusinessException("Chỉ có thể hủy phiếu đang ở trạng thái Chờ duyệt hoặc Đã duyệt");
        }

        String reason = (request != null && StringUtils.hasText(request.lyDoHuy()))
                ? request.lyDoHuy().trim()
                : "Người mượn tự hủy phiếu";

        pm.setTrangThaiPhieu(TrangThaiPhieuMuon.DaHuy);
        pm.setLyDoTuChoiHuy(reason);
        PhieuMuon updated = phieuMuonRepository.saveAndFlush(pm);
        return loadSingleResponse(updated);
    }

    @Transactional(readOnly = true)
    public List<PhieuMuonResponse> getMyLoans(String username) {
        Long userId = getNguoiDungByUsername(username).getId();
        List<PhieuMuon> loans = phieuMuonRepository.findByNguoiMuonIdOrderByNgayTaoDesc(userId);
        return mapLoansToResponses(loans, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<LoanHistoryLogResponse> getLoanAuditLogs(String username, Long phieuId) {
        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + username));
        PhieuMuon pm = phieuMuonRepository.findByIdWithNguoiMuon(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));

        VaiTroEnum role = tk.getVaiTro().getTenVaiTro();
        if (role == VaiTroEnum.NguoiMuon && !pm.getNguoiMuon().getId().equals(tk.getNguoiDung().getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem lịch sử phiếu mượn của người khác");
        }

        List<LichSuTrangThaiPhieu> logs = lichSuTrangThaiPhieuRepository.findByPhieuMuonIdWithActor(phieuId);
        return logs.stream()
                .map(ls -> new LoanHistoryLogResponse(
                        ls.getId(),
                        ls.getTrangThaiCu() != null ? ls.getTrangThaiCu().name() : null,
                        ls.getTrangThaiMoi().name(),
                        ls.getNguoiThucHien() != null ? ls.getNguoiThucHien().getMaNguoiDung() : null,
                        ls.getNguoiThucHien() != null ? ls.getNguoiThucHien().getHoTen() : null,
                        ls.getLyDo(),
                        ls.getThoiGianThayDoi()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PhieuMuonResponse> listLoansForStaff(String tab, String keyword) {
        LocalDateTime now = LocalDateTime.now();
        List<PhieuMuon> allLoans = phieuMuonRepository.findAllWithUsersOrderByNgayTaoDesc();
        List<PhieuMuonResponse> responses = mapLoansToResponses(allLoans, now);

        String tabKey = StringUtils.hasText(tab) ? tab.trim().toUpperCase(Locale.ROOT) : "ALL";
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        return responses.stream()
                .filter(pm -> matchesTab(pm, tabKey))
                .filter(pm -> matchesKeyword(pm, kw))
                .toList();
    }

    /**
     * U9 — Phê duyệt giữ chỗ (ChoDuyet -> DaDuyet).
     */
    @Transactional
    public PhieuMuonResponse approveLoan(String staffUsername, Long phieuId) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));

        if (pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.ChoDuyet) {
            throw new BusinessException("Chỉ có thể phê duyệt phiếu đang ở trạng thái Chờ duyệt");
        }
        if (!pm.getHanTra().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Đã qua hạn trả. Vui lòng từ chối phiếu và đề nghị người mượn đăng ký lại.");
        }

        checkPickupDeadline(pm, LocalDateTime.now());
        pm.setNvDuyet(staff);
        pm.setNgayDuyet(clampNotBefore(LocalDateTime.now().withNano(0), pm.getNgayTao()));
        pm.setTrangThaiPhieu(TrangThaiPhieuMuon.DaDuyet);
        PhieuMuon saved = phieuMuonRepository.saveAndFlush(pm);
        createNotification(
                saved.getNguoiMuon(),
                staff,
                saved,
                LoaiThongBao.KetQuaDuyet,
                "Phiếu mượn đã được phê duyệt",
                "Phiếu mượn " + saved.getMaPhieu() + " đã được duyệt giữ chỗ. Vui lòng đến kho đúng hẹn để nhận thiết bị."
        );
        return loadSingleResponse(saved);
    }

    /**
     * U9 — Từ chối phiếu mượn kèm lý do bắt buộc (ChoDuyet -> TuChoi).
     */
    @Transactional
    public PhieuMuonResponse rejectLoan(String staffUsername, Long phieuId, RejectLoanRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));

        if (pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.ChoDuyet) {
            throw new BusinessException("Chỉ có thể từ chối phiếu đang ở trạng thái Chờ duyệt");
        }

        String reason = request.lyDoTuChoi().trim();
        if (reason.length() < 5) {
            throw new BusinessException("Lý do từ chối phải có ít nhất 5 ký tự");
        }

        pm.setNvDuyet(staff);
        pm.setNgayDuyet(clampNotBefore(LocalDateTime.now().withNano(0), pm.getNgayTao()));
        pm.setTrangThaiPhieu(TrangThaiPhieuMuon.TuChoi);
        pm.setLyDoTuChoiHuy(reason);
        PhieuMuon saved = phieuMuonRepository.saveAndFlush(pm);
        createNotification(
                saved.getNguoiMuon(),
                staff,
                saved,
                LoaiThongBao.KetQuaDuyet,
                "Phiếu mượn bị từ chối",
                "Phiếu mượn " + saved.getMaPhieu() + " đã bị từ chối. Lý do: " + reason
        );
        return loadSingleResponse(saved);
    }

    /**
     * Xử lý 2 — ACID Transaction xuất kho bàn giao QR/Serial (U11).
     * Khóa PHIEU_MUON và từng THIET_BI theo id ASC bằng SELECT ... FOR UPDATE;
     * bất kỳ lỗi nào (sai mẫu, đã xóa, không SanSang, trùng máy) sẽ rollback toàn bộ.
     */
    @Transactional
    public PhieuMuonResponse handoverLoan(String staffUsername, Long phieuId, HandoverLoanRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));

        if (pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DaDuyet) {
            throw new BusinessException("Chỉ có thể xuất kho bàn giao cho phiếu đã được duyệt (DaDuyet)");
        }

        List<ChiTietPhieuMuon> details = chiTietPhieuMuonRepository.findByPhieuMuonIdInWithDetails(List.of(phieuId));
        Map<Long, ChiTietPhieuMuon> detailMap = details.stream()
                .collect(Collectors.toMap(ChiTietPhieuMuon::getId, Function.identity()));

        if (request.items().size() != details.size()) {
            throw new BusinessException(
                    "Vui lòng quét đầy đủ mã QR/Serial cho tất cả " + details.size() + " thiết bị trong phiếu");
        }

        Set<Long> seenDetailIds = new HashSet<>();
        Map<Long, ThietBi> unitPreviewByDetail = new LinkedHashMap<>();
        Set<Long> unitIds = new HashSet<>();

        for (HandoverItemRequest item : request.items()) {
            if (!seenDetailIds.add(item.chiTietPmId())) {
                throw new BusinessException("Trùng dòng chi tiết phiếu mượn trong yêu cầu bàn giao");
            }
            if (!detailMap.containsKey(item.chiTietPmId())) {
                throw new BusinessException("Dòng chi tiết id=" + item.chiTietPmId() + " không thuộc phiếu mượn này");
            }
            String code = item.maQrOrSerial().trim();
            ThietBi tb = thietBiRepository.findByCode(code)
                    .orElseThrow(() -> new BusinessException(
                            "Không tìm thấy thiết bị vật lý với mã QR / Serial: " + code));
            if (!unitIds.add(tb.getId())) {
                throw new BusinessException(
                        "Mã thiết bị '" + tb.getMaQr() + "' bị gán trùng cho nhiều dòng trong cùng một phiếu");
            }
            unitPreviewByDetail.put(item.chiTietPmId(), tb);
        }

        // Khóa SELECT ... FOR UPDATE theo thứ tự id ASC chống deadlock & xuất trùng đồng thời
        List<Long> sortedUnitIds = unitIds.stream().sorted().toList();
        Map<Long, ThietBi> lockedUnits = thietBiRepository.findAllByIdInForUpdate(sortedUnitIds).stream()
                .collect(Collectors.toMap(ThietBi::getId, Function.identity()));

        for (HandoverItemRequest item : request.items()) {
            ChiTietPhieuMuon ct = detailMap.get(item.chiTietPmId());
            Long tbId = unitPreviewByDetail.get(item.chiTietPmId()).getId();
            ThietBi tb = lockedUnits.get(tbId);

            if (tb == null || Boolean.TRUE.equals(tb.getDaXoa())) {
                throw new BusinessException("Thiết bị đã bị xóa mềm khỏi kho, không thể bàn giao");
            }
            if (!tb.getMauThietBi().getId().equals(ct.getMauThietBi().getId())) {
                throw new BusinessException(
                        "Thiết bị '" + tb.getMaQr() + "' (" + tb.getMauThietBi().getTenMauTb()
                                + ") không khớp với mẫu yêu cầu '" + ct.getMauThietBi().getTenMauTb() + "'");
            }
            if (tb.getTrangThai() != TrangThaiThietBi.SanSang) {
                throw new BusinessException(
                        "Thiết bị '" + tb.getMaQr() + "' hiện không sẵn sàng (trạng thái: "
                                + tb.getTrangThai().name() + ")");
            }
        }

        LocalDateTime handoverTime = clampNotBefore(LocalDateTime.now().withNano(0), pm.getNgayTao());
        if (!pm.getHanTra().isAfter(handoverTime)) {
            throw new BusinessException("Đã qua hạn trả, không thể bàn giao. Vui lòng đề nghị người mượn đăng ký lại.");
        }
        if (handoverTime.isBefore(pm.getNgayMuonDuKien())) {
            throw new BusinessException("Chưa đến giờ nhận thiết bị. Giờ hẹn " + pm.getNgayMuonDuKien().format(VN_TIME));
        }
        checkPickupDeadline(pm, handoverTime);
        pm.setNvGiao(staff);
        pm.setNgayGiaoThucTe(handoverTime);
        pm.setTrangThaiPhieu(TrangThaiPhieuMuon.DangMuon);
        phieuMuonRepository.saveAndFlush(pm);

        for (HandoverItemRequest item : request.items()) {
            ChiTietPhieuMuon ct = detailMap.get(item.chiTietPmId());
            ThietBi tb = lockedUnits.get(unitPreviewByDetail.get(item.chiTietPmId()).getId());
            String condition = StringUtils.hasText(item.tinhTrangKhiGiao())
                    ? item.tinhTrangKhiGiao().trim()
                    : "Bình thường, đầy đủ phụ kiện";

            ct.setThietBi(tb);
            ct.setTinhTrangKhiGiao(condition);
            tb.setTrangThai(TrangThaiThietBi.DangMuon);
        }

        // Trigger trg_ctpm_sync_thietbi & uq_ctpm_thietbi_dang_giu đồng bộ và bảo vệ kép ở tầng MySQL
        chiTietPhieuMuonRepository.saveAllAndFlush(details);
        return loadSingleResponse(pm);
    }

    /**
     * Xử lý 3 — Nhận trả & Tính phạt Snapshot (U12).
     * Đồng bộ trạng thái THIET_BI (Tot->SanSang, Mat->DaMat, HuHong->HongChoBaoTri),
     * tự sinh PHIEU_VI_PHAM nếu quá hạn theo đơn giá Snapshot tại thời điểm trả,
     * chỉ đóng phiếu sang DaHoanThanh khi đã thu hồi đủ máy và không còn vi phạm chưa đóng.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PhieuMuonResponse returnLoan(String staffUsername, Long phieuId, ReturnLoanRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));

        if (pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DangMuon) {
            throw new BusinessException("Chỉ có thể nhận trả thiết bị cho phiếu đang ở trạng thái Đang mượn");
        }

        List<ChiTietPhieuMuon> details = chiTietPhieuMuonRepository.findByPhieuMuonIdInWithDetails(List.of(phieuId));
        Map<Long, ChiTietPhieuMuon> detailMap = details.stream()
                .collect(Collectors.toMap(ChiTietPhieuMuon::getId, Function.identity()));

        LocalDateTime returnTime = clampNotBefore(LocalDateTime.now().withNano(0), pm.getNgayGiaoThucTe());
        boolean isOverdue = returnTime.isAfter(pm.getHanTra());
        ChinhSachMuon policy = isOverdue ? getPolicyFor(pm.getNguoiMuon()) : null;
        List<PhieuViPham> existingViolations = isOverdue
                ? phieuViPhamRepository.findByPhieuMuonIdIn(List.of(phieuId)) : List.of();

        Set<Long> seenDetailIds = new HashSet<>();
        List<ChiTietPhieuMuon> updatedDetails = new ArrayList<>();
        List<PhieuViPham> createdViolations = new ArrayList<>();

        for (ReturnItemRequest item : request.items()) {
            if (!seenDetailIds.add(item.chiTietPmId())) {
                throw new BusinessException("Trùng dòng chi tiết phiếu mượn trong yêu cầu nhận trả");
            }
            ChiTietPhieuMuon ct = detailMap.get(item.chiTietPmId());
            if (ct == null) {
                throw new BusinessException("Dòng chi tiết id=" + item.chiTietPmId() + " không thuộc phiếu mượn này");
            }
            if (ct.getThietBi() == null) {
                throw new BusinessException("Dòng chi tiết chưa được gán thiết bị vật lý để nhận trả");
            }
            if (ct.getNgayTraThucTe() != null) {
                throw new BusinessException("Thiết bị '" + ct.getThietBi().getMaQr() + "' đã được ghi nhận trả trước đó");
            }

            TinhTrangKhiTra returnStatus = item.tinhTrangKhiTra();
            ct.setNgayTraThucTe(returnTime);
            ct.setTinhTrangKhiTra(returnStatus);
            ct.setNvNhanTra(staff);
            ct.setGhiChu(StringUtils.hasText(item.ghiChu()) ? item.ghiChu().trim() : null);

            ThietBi tb = ct.getThietBi();
            tb.setTrangThai(mapReturnConditionToUnitStatus(returnStatus));
            updatedDetails.add(ct);

            if (isOverdue && existingViolations.stream().noneMatch(vp -> vp.overlapsLateFee(ct.getId()))) {
                int soNgayTre = (int) Math.max(1,
                        Math.ceil(Duration.between(pm.getHanTra(), returnTime).toSeconds() / 86400.0));
                BigDecimal tienPhatTre = policy.getDonGiaPhatTre().multiply(BigDecimal.valueOf(soNgayTre));

                PhieuViPham vp = new PhieuViPham();
                vp.setMaViPham(generateCode("VP", returnTime));
                vp.setPhieuMuon(pm);
                vp.setChiTietPmId(ct.getId());
                vp.setNvLap(staff);
                vp.setLoaiViPham(LoaiViPham.TreHan);
                vp.setMoTa("Trả thiết bị " + tb.getMaThietBi() + " trễ hạn " + soNgayTre + " ngày");
                vp.setSoNgayTre(soNgayTre);
                vp.setTienPhatTre(tienPhatTre);
                vp.setChiPhiDenBu(BigDecimal.ZERO);
                vp.setDaThanhToan(false);
                createdViolations.add(vp);
            }
        }

        chiTietPhieuMuonRepository.saveAllAndFlush(updatedDetails);
        if (!createdViolations.isEmpty()) {
            phieuViPhamRepository.saveAllAndFlush(createdViolations);
            BigDecimal totalNewFine = createdViolations.stream()
                    .map(vp -> vp.getTienPhatTre().add(vp.getChiPhiDenBu()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            createNotification(
                    pm.getNguoiMuon(),
                    staff,
                    pm,
                    LoaiThongBao.ViPham,
                    "Phát sinh biên bản vi phạm trả trễ hạn",
                    "Phiếu " + pm.getMaPhieu() + " phát sinh " + createdViolations.size()
                            + " biên bản phạt trễ hạn với tổng tiền " + totalNewFine.toPlainString()
                            + "đ. Vui lòng hoàn tất thanh toán để chốt phiếu."
            );
        }

        boolean allReturned = details.stream().allMatch(ct -> ct.getNgayTraThucTe() != null);
        if (allReturned) {
            for (YeuCauGiaHan yc : yeuCauGiaHanRepository.findByPhieuMuonIdAndTrangThai(phieuId, TrangThaiGiaHan.ChoDuyet)) {
                yc.setTrangThai(TrangThaiGiaHan.TuChoi);
                yc.setLyDoTuChoi("Hệ thống tự đóng yêu cầu vì toàn bộ thiết bị đã được trả.");
                yc.setNgayDuyet(clampNotBefore(returnTime, yc.getNgayYeuCau()));
            }
        }
        boolean hasUnpaidViolation = phieuViPhamRepository.existsByPhieuMuonIdAndDaThanhToanFalse(pm.getId());
        if (allReturned && !hasUnpaidViolation) {
            pm.setTrangThaiPhieu(TrangThaiPhieuMuon.DaHoanThanh);
            phieuMuonRepository.saveAndFlush(pm);
        }

        return loadSingleResponse(pm);
    }

    /**
     * U7 — Người mượn gửi yêu cầu gia hạn cho phiếu đang mượn.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public YeuCauGiaHanResponse requestExtension(String username, Long phieuId, CreateExtensionRequest request) {
        NguoiDung borrower = getNguoiDungByUsername(username);
        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));

        if (!pm.getNguoiMuon().getId().equals(borrower.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền xin gia hạn phiếu mượn của người khác");
        }
        if (pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DangMuon) {
            throw new BusinessException("Chỉ có thể xin gia hạn phiếu đang ở trạng thái Đang mượn");
        }

        LocalDateTime now = LocalDateTime.now();
        if (!pm.getHanTra().isAfter(now)) {
            throw new BusinessException("Phiếu mượn đã quá hạn trả, không thể xin gia hạn. Vui lòng liên hệ kho thiết bị để hoàn trả.");
        }
        if (phieuViPhamRepository.existsByPhieuMuonNguoiMuonIdAndDaThanhToanFalse(borrower.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Bạn đang có biên bản vi phạm chưa thanh toán. Vui lòng hoàn tất đóng phạt trước khi xin gia hạn.");
        }

        List<ChiTietPhieuMuon> unreturnedDetails = chiTietPhieuMuonRepository
                .findByPhieuMuonIdInWithDetails(List.of(phieuId))
                .stream()
                .filter(ct -> ct.getNgayTraThucTe() == null)
                .toList();
        if (unreturnedDetails.isEmpty()) {
            throw new BusinessException("Tất cả thiết bị trong phiếu đã được hoàn trả, không thể xin gia hạn");
        }

        if (yeuCauGiaHanRepository.existsByPhieuMuonIdAndTrangThai(phieuId, TrangThaiGiaHan.ChoDuyet)) {
            throw new BusinessException("Phiếu mượn này đang có một yêu cầu gia hạn chờ duyệt");
        }

        ChinhSachMuon policy = getPolicyFor(borrower);
        long approvedCount = yeuCauGiaHanRepository.countByPhieuMuonIdAndTrangThai(phieuId, TrangThaiGiaHan.DaDuyet);
        if (approvedCount >= policy.getSoLanGiaHanToiDa()) {
            throw new BusinessException(
                    "Phiếu mượn đã đạt giới hạn tối đa " + policy.getSoLanGiaHanToiDa() + " lần gia hạn được duyệt.");
        }

        LocalDateTime proposedDue = request.hanTraDeXuat();
        if (!proposedDue.isAfter(pm.getHanTra())) {
            throw new BusinessException("Hạn trả đề xuất mới phải lớn hơn hạn trả hiện tại (" + pm.getHanTra().format(VN_TIME) + ")");
        }
        WarehouseHours.load(cauHinhHeThongRepository).check(proposedDue);
        Duration extra = Duration.between(pm.getHanTra(), proposedDue);
        if (extra.compareTo(Duration.ofDays(policy.getSoNgayGiaHanToiDa())) > 0) {
            throw new BusinessException(
                    "Thời gian xin gia hạn vượt quá giới hạn tối đa (" + policy.getSoNgayGiaHanToiDa() + " ngày/lần) của bạn.");
        }

        String reason = request.lyDoGiaHan().trim();
        if (reason.length() < 5) {
            throw new BusinessException("Lý do gia hạn phải có ít nhất 5 ký tự");
        }

        // Overbooking Check cho khung giờ gia hạn [hanTraCu, hanTraDeXuat)
        checkExtensionOverbooking(pm.getId(), unreturnedDetails, pm.getHanTra(), proposedDue, now);

        YeuCauGiaHan yc = new YeuCauGiaHan();
        yc.setPhieuMuon(pm);
        yc.setHanTraCu(pm.getHanTra());
        yc.setHanTraDeXuat(proposedDue);
        yc.setLyDoGiaHan(reason);
        yc.setTrangThai(TrangThaiGiaHan.ChoDuyet);
        YeuCauGiaHan saved = yeuCauGiaHanRepository.saveAndFlush(yc);

        return toExtensionResponse(saved, summarizeDeviceNames(unreturnedDetails));
    }

    /**
     * U10 — Danh sách yêu cầu gia hạn cho Nhân viên QL TB / Quản trị viên.
     */
    @Transactional(readOnly = true)
    public List<YeuCauGiaHanResponse> listExtensionRequests(String trangThai, String keyword) {
        TrangThaiGiaHan statusFilter = null;
        if (StringUtils.hasText(trangThai) && !"ALL".equalsIgnoreCase(trangThai.trim())) {
            try {
                statusFilter = TrangThaiGiaHan.valueOf(trangThai.trim());
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Trạng thái yêu cầu gia hạn không hợp lệ: " + trangThai);
            }
        }

        List<YeuCauGiaHan> list = yeuCauGiaHanRepository.findAllWithDetails(statusFilter);
        if (list.isEmpty()) return List.of();

        List<Long> phieuIds = list.stream().map(yc -> yc.getPhieuMuon().getId()).distinct().toList();
        Map<Long, List<ChiTietPhieuMuon>> detailsByPhieu = chiTietPhieuMuonRepository
                .findByPhieuMuonIdInWithDetails(phieuIds)
                .stream()
                .collect(Collectors.groupingBy(ct -> ct.getPhieuMuon().getId()));

        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        return list.stream()
                .map(yc -> toExtensionResponse(
                        yc,
                        summarizeDeviceNames(detailsByPhieu.getOrDefault(yc.getPhieuMuon().getId(), List.of()))))
                .filter(dto -> matchesExtensionKeyword(dto, kw))
                .toList();
    }

    /**
     * U10 — Phê duyệt hoặc từ chối yêu cầu gia hạn (NhanVienQL, QuanTriVien).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public YeuCauGiaHanResponse reviewExtension(String staffUsername, Long ycId, ReviewExtensionRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        YeuCauGiaHan yc = yeuCauGiaHanRepository.findByIdForUpdate(ycId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu gia hạn id=" + ycId));

        if (yc.getTrangThai() != TrangThaiGiaHan.ChoDuyet) {
            throw new BusinessException("Yêu cầu gia hạn này đã được xử lý trước đó");
        }

        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(yc.getPhieuMuon().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn liên quan"));
        if (request.chapNhan() && pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DangMuon) {
            throw new BusinessException("Chỉ có thể xử lý gia hạn cho phiếu đang ở trạng thái Đang mượn");
        }

        List<ChiTietPhieuMuon> details = chiTietPhieuMuonRepository.findByPhieuMuonIdInWithDetails(List.of(pm.getId()));
        List<ChiTietPhieuMuon> unreturned = details.stream().filter(ct -> ct.getNgayTraThucTe() == null).toList();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime reviewTime = clampNotBefore(now.withNano(0), yc.getNgayYeuCau());

        if (request.chapNhan()) {
            if (!pm.getHanTra().isAfter(now)) {
                throw new BusinessException("Đã đến hạn trả cũ, không thể duyệt gia hạn.");
            }
            if (phieuViPhamRepository.existsByPhieuMuonNguoiMuonIdAndDaThanhToanFalse(pm.getNguoiMuon().getId())) {
                throw new BusinessException("Người mượn cần thanh toán tiền phạt trước khi được gia hạn.");
            }
            WarehouseHours.load(cauHinhHeThongRepository).check(yc.getHanTraDeXuat());
            if (unreturned.isEmpty()) {
                throw new BusinessException("Tất cả thiết bị trong phiếu đã được hoàn trả, không thể duyệt gia hạn");
            }
            ChinhSachMuon policy = getPolicyFor(pm.getNguoiMuon());
            long approvedCount = yeuCauGiaHanRepository.countByPhieuMuonIdAndTrangThai(pm.getId(), TrangThaiGiaHan.DaDuyet);
            if (approvedCount >= policy.getSoLanGiaHanToiDa()) {
                throw new BusinessException("Phiếu mượn đã đạt số lần gia hạn tối đa được duyệt");
            }
            if (!yc.getHanTraDeXuat().isAfter(pm.getHanTra())) {
                throw new BusinessException("Hạn trả đề xuất không còn lớn hơn hạn trả hiện tại");
            }
            if (!yc.getHanTraDeXuat().isAfter(now)) {
                throw new BusinessException("Hạn trả đề xuất đã qua, không thể duyệt gia hạn.");
            }
            checkExtensionOverbooking(pm.getId(), unreturned, pm.getHanTra(), yc.getHanTraDeXuat(), now);

            pm.setHanTra(yc.getHanTraDeXuat());
            phieuMuonRepository.saveAndFlush(pm);

            yc.setTrangThai(TrangThaiGiaHan.DaDuyet);
            yc.setNvDuyet(staff);
            yc.setNgayDuyet(reviewTime);
            yc.setLyDoTuChoi(null);
            YeuCauGiaHan saved = yeuCauGiaHanRepository.saveAndFlush(yc);

            createNotification(
                    pm.getNguoiMuon(),
                    staff,
                    pm,
                    LoaiThongBao.KetQuaDuyet,
                    "Yêu cầu gia hạn đã được phê duyệt",
                    "Phiếu " + pm.getMaPhieu() + " được gia hạn thành công đến "
                            + yc.getHanTraDeXuat().format(VN_TIME) + "."
            );
            return toExtensionResponse(saved, summarizeDeviceNames(details));
        }

        String reason = request.lyDoTuChoi() != null ? request.lyDoTuChoi().trim() : "";
        if (reason.length() < 5) {
            throw new BusinessException("Lý do từ chối gia hạn phải có ít nhất 5 ký tự");
        }

        yc.setTrangThai(TrangThaiGiaHan.TuChoi);
        yc.setLyDoTuChoi(reason);
        yc.setNvDuyet(staff);
        yc.setNgayDuyet(reviewTime);
        YeuCauGiaHan saved = yeuCauGiaHanRepository.saveAndFlush(yc);

        createNotification(
                pm.getNguoiMuon(),
                staff,
                pm,
                LoaiThongBao.KetQuaDuyet,
                "Yêu cầu gia hạn bị từ chối",
                "Yêu cầu gia hạn phiếu " + pm.getMaPhieu() + " bị từ chối. Lý do: " + reason
        );
        return toExtensionResponse(saved, summarizeDeviceNames(details));
    }

    /**
     * U8 — Tổng quan công nợ, cảnh báo hạn trả 24h & thông báo của người mượn.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BorrowerOverviewResponse getBorrowerOverview(String username) {
        NguoiDung borrower = getNguoiDungByUsername(username);
        LocalDateTime now = LocalDateTime.now();
        int warnHours = getDueSoonWarningHours();

        List<PhieuMuon> loans = phieuMuonRepository.findOutstandingByNguoiMuonId(borrower.getId());
        syncDueSoonNotifications(borrower, loans, now, warnHours);

        int dueSoonCount = 0;
        int overdueCount = 0;
        for (PhieuMuon pm : loans) {
            if (isOverdue(pm, now)) {
                overdueCount++;
            } else if (isDueSoon(pm, now, warnHours)) {
                dueSoonCount++;
            }
        }

        List<PhieuViPham> violations = phieuViPhamRepository.findByNguoiMuonIdWithDetails(borrower.getId());
        int unpaidCount = 0;
        BigDecimal totalDebt = BigDecimal.ZERO;
        List<BorrowerViolationSummaryResponse> violationDtos = new ArrayList<>();
        for (PhieuViPham vp : violations) {
            BigDecimal total = vp.getTongTienPhat() != null
                    ? vp.getTongTienPhat()
                    : vp.getTienPhatTre().add(vp.getChiPhiDenBu());
            boolean paid = Boolean.TRUE.equals(vp.getDaThanhToan());
            if (!paid) {
                unpaidCount++;
                totalDebt = totalDebt.add(total);
            }
            violationDtos.add(new BorrowerViolationSummaryResponse(
                    vp.getId(),
                    vp.getMaViPham(),
                    vp.getPhieuMuon().getId(),
                    vp.getPhieuMuon().getMaPhieu(),
                    vp.getLoaiViPham().name(),
                    vp.getMoTa(),
                    vp.getSoNgayTre(),
                    vp.getTienPhatTre(),
                    vp.getChiPhiDenBu(),
                    total,
                    paid,
                    vp.getNgayLap()
            ));
        }

        List<ThongBaoResponse> notificationDtos = thongBaoRepository
                .findByNguoiNhanIdWithDetails(borrower.getId())
                .stream()
                .map(this::toNotificationResponse)
                .toList();
        long unreadCount = thongBaoRepository.countByNguoiNhanIdAndDaDocFalse(borrower.getId());

        long held = chiTietPhieuMuonRepository.countActiveHeldByNguoiMuon(borrower.getId(), now);
        long remaining = Math.max(0, getPolicyFor(borrower).getSoTbToiDa() - held);
        return new BorrowerOverviewResponse(
                unreadCount,
                unpaidCount,
                totalDebt,
                dueSoonCount,
                overdueCount,
                held,
                remaining,
                notificationDtos,
                violationDtos
        );
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<ThongBaoResponse> getMyNotifications(String username) {
        NguoiDung user = getNguoiDungByUsername(username);
        LocalDateTime now = LocalDateTime.now();
        List<PhieuMuon> loans = phieuMuonRepository.findOutstandingByNguoiMuonId(user.getId());
        syncDueSoonNotifications(user, loans, now, getDueSoonWarningHours());
        return thongBaoRepository.findByNguoiNhanIdWithDetails(user.getId())
                .stream()
                .map(this::toNotificationResponse)
                .toList();
    }

    @Transactional
    public ThongBaoResponse markNotificationRead(String username, Long notificationId) {
        NguoiDung user = getNguoiDungByUsername(username);
        ThongBao tb = thongBaoRepository.findByIdAndNguoiNhanId(notificationId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo id=" + notificationId));
        if (!Boolean.TRUE.equals(tb.getDaDoc())) {
            tb.setDaDoc(true);
            tb = thongBaoRepository.saveAndFlush(tb);
        }
        return toNotificationResponse(tb);
    }

    @Transactional
    public int markAllNotificationsRead(String username) {
        NguoiDung user = getNguoiDungByUsername(username);
        return thongBaoRepository.markAllAsReadByNguoiNhanId(user.getId());
    }

    private void checkExtensionOverbooking(Long phieuId,
                                           List<ChiTietPhieuMuon> unreturnedDetails,
                                           LocalDateTime windowStart,
                                           LocalDateTime windowEnd,
                                           LocalDateTime now) {
        Map<Long, Integer> qtyByMau = new LinkedHashMap<>();
        for (ChiTietPhieuMuon ct : unreturnedDetails) {
            qtyByMau.merge(ct.getMauThietBi().getId(), 1, Integer::sum);
        }
        List<Long> sortedMauIds = qtyByMau.keySet().stream().sorted().toList();
        Map<Long, MauThietBi> lockedModels = mauThietBiRepository.findAllByIdInForUpdate(sortedMauIds).stream()
                .collect(Collectors.toMap(MauThietBi::getId, Function.identity()));
        Map<Long, Long> peakHeld = availability.peakHeldByModel(sortedMauIds, phieuId, windowStart, windowEnd, now);

        for (Long mauId : sortedMauIds) {
            int qty = qtyByMau.get(mauId);
            MauThietBi mau = lockedModels.get(mauId);
            long usablePool = thietBiRepository.countUsableByMauTbId(mauId);
            if (peakHeld.getOrDefault(mauId, 0L) + qty > usablePool) {
                throw new BusinessException(
                        "Không thể gia hạn: mẫu thiết bị '" + (mau != null ? mau.getTenMauTb() : "#" + mauId)
                                + "' bị trùng lịch đặt trước trong khoảng thời gian gia hạn.");
            }
        }
    }

    private void syncDueSoonNotifications(NguoiDung borrower,
                                          List<PhieuMuon> loans,
                                          LocalDateTime now,
                                          int warnHours) {
        for (PhieuMuon pm : loans) {
            if (!isDueSoon(pm, now, warnHours)) continue;
            // The scheduled sweep and the notification menu may run concurrently.
            if (phieuMuonRepository.findByIdForUpdate(pm.getId()).isEmpty()
                    || !phieuMuonRepository.hasOutstandingUnits(pm.getId())) continue;
            var previous = thongBaoRepository.findTopByPhieuMuonIdAndLoaiThongBaoOrderByThoiGianGuiDescIdDesc(
                    pm.getId(), LoaiThongBao.NhacHan24h);
            if (previous.isEmpty() || !previous.get().getNoiDung().contains(pm.getHanTra().format(VN_TIME))) {
                createNotification(
                        borrower,
                        null,
                        pm,
                        LoaiThongBao.NhacHan24h,
                        "Nhắc hạn trả thiết bị sắp đến hạn",
                        "Phiếu mượn " + pm.getMaPhieu() + " sẽ đến hạn trả vào "
                                + pm.getHanTra().format(VN_TIME)
                                + ". Vui lòng sắp xếp trả thiết bị đúng hạn hoặc gửi yêu cầu gia hạn."
                );
            }
        }
    }

    private void createNotification(NguoiDung recipient,
                                    NguoiDung sender,
                                    PhieuMuon pm,
                                    LoaiThongBao type,
                                    String title,
                                    String content) {
        ThongBao tb = new ThongBao();
        tb.setNguoiNhan(recipient);
        tb.setNguoiGui(sender);
        tb.setPhieuMuon(pm);
        tb.setLoaiThongBao(type);
        tb.setKenhGui(KenhGui.CaHai);
        tb.setTieuDe(truncate(title, 150));
        tb.setNoiDung(truncate(content, 500));
        tb.setDaDoc(false);
        thongBaoRepository.save(tb);
    }

    private LocalDateTime pickupDeadline(PhieuMuon pm, ChinhSachMuon policy) {
        var deadline = pm.getNgayMuonDuKien().plusHours(policy.getGioTuDongHuy());
        return deadline.isBefore(pm.getHanTra()) ? deadline : pm.getHanTra();
    }

    private void checkPickupDeadline(PhieuMuon pm, LocalDateTime now) {
        if (!pickupDeadline(pm, getPolicyFor(pm.getNguoiMuon())).isAfter(now)) {
            throw new BusinessException("Phiếu đã hết hạn nhận máy. Vui lòng đăng ký lại.");
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void processDeadline(Long id, LocalDateTime now, int warningHours) {
        var pm = phieuMuonRepository.findByIdForUpdate(id).orElse(null);
        if (pm == null) return;
        var borrower = pm.getNguoiMuon();
        if (pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.ChoDuyet
                || pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DaDuyet) {
            if (pickupDeadline(pm, getPolicyFor(borrower)).isAfter(now)) return;
            pm.setTrangThaiPhieu(TrangThaiPhieuMuon.DaHuy);
            pm.setLyDoTuChoiHuy("Hệ thống tự hủy vì đã hết hạn nhận thiết bị.");
            createNotification(borrower, null, pm, LoaiThongBao.HeThong, "Phiếu mượn đã hết hạn nhận",
                    "Phiếu " + pm.getMaPhieu() + " đã tự hủy. Bạn có thể đăng ký lại nếu vẫn cần thiết bị.");
        } else if (pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DangMuon
                && phieuMuonRepository.hasOutstandingUnits(id)) {
            if (pm.getHanTra().isAfter(now)) {
                syncDueSoonNotifications(borrower, List.of(pm), now, warningHours);
                return;
            }
            for (var yc : yeuCauGiaHanRepository.findByPhieuMuonIdAndTrangThai(id, TrangThaiGiaHan.ChoDuyet)) {
                yc.setTrangThai(TrangThaiGiaHan.TuChoi);
                yc.setLyDoTuChoi("Đã đến hạn trả cũ khi yêu cầu vẫn chờ duyệt.");
                yc.setNgayDuyet(clampNotBefore(now.withNano(0), yc.getNgayYeuCau()));
                createNotification(borrower, null, pm, LoaiThongBao.KetQuaDuyet, "Yêu cầu gia hạn đã hết hạn",
                        "Phiếu " + pm.getMaPhieu() + " đã đến hạn trả. Vui lòng hoàn trả thiết bị.");
            }
        }
    }

    int getDueSoonWarningHours() {
        return cauHinhHeThongRepository.findByMaThamSo("GIO_NHAC_HAN_TRUOC")
                .map(cfg -> {
                    try {
                        int val = Integer.parseInt(cfg.getGiaTri().trim());
                        return val > 0 ? val : 24;
                    } catch (NumberFormatException ex) {
                        return 24;
                    }
                })
                .orElse(24);
    }

    private boolean isOverdue(PhieuMuon pm, LocalDateTime now) {
        return pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DangMuon
                && pm.getHanTra() != null
                && pm.getHanTra().isBefore(now);
    }

    private boolean isDueSoon(PhieuMuon pm, LocalDateTime now, int warnHours) {
        return pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DangMuon
                && pm.getHanTra() != null
                && !pm.getHanTra().isBefore(now)
                && !pm.getHanTra().isAfter(now.plusHours(warnHours));
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    private List<String> summarizeDeviceNames(List<ChiTietPhieuMuon> details) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ChiTietPhieuMuon ct : details) {
            counts.merge(ct.getMauThietBi().getTenMauTb(), 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .map(e -> e.getKey() + " × " + e.getValue())
                .toList();
    }

    private boolean matchesExtensionKeyword(YeuCauGiaHanResponse dto, String kwLower) {
        if (kwLower == null) return true;
        if (contains(dto.maPhieu(), kwLower)
                || contains(dto.tenNguoiMuon(), kwLower)
                || contains(dto.maNguoiMuon(), kwLower)
                || contains(dto.lyDoGiaHan(), kwLower)) {
            return true;
        }
        return dto.tomTatThietBi().stream().anyMatch(s -> contains(s, kwLower));
    }

    private YeuCauGiaHanResponse toExtensionResponse(YeuCauGiaHan yc, List<String> deviceSummary) {
        PhieuMuon pm = yc.getPhieuMuon();
        return new YeuCauGiaHanResponse(
                yc.getId(),
                pm.getId(),
                pm.getMaPhieu(),
                pm.getNguoiMuon().getId(),
                pm.getNguoiMuon().getMaNguoiDung(),
                pm.getNguoiMuon().getHoTen(),
                yc.getHanTraCu(),
                yc.getHanTraDeXuat(),
                yc.getLyDoGiaHan(),
                yc.getTrangThai().name(),
                yc.getNvDuyet() != null ? yc.getNvDuyet().getHoTen() : null,
                yc.getLyDoTuChoi(),
                yc.getNgayYeuCau(),
                yc.getNgayDuyet(),
                deviceSummary
        );
    }

    private ThongBaoResponse toNotificationResponse(ThongBao tb) {
        return new ThongBaoResponse(
                tb.getId(),
                tb.getPhieuMuon() != null ? tb.getPhieuMuon().getId() : null,
                tb.getPhieuMuon() != null ? tb.getPhieuMuon().getMaPhieu() : null,
                tb.getLoaiThongBao().name(),
                tb.getKenhGui().name(),
                tb.getTieuDe(),
                tb.getNoiDung(),
                Boolean.TRUE.equals(tb.getDaDoc()),
                tb.getNguoiGui() != null ? tb.getNguoiGui().getHoTen() : "Hệ thống",
                tb.getThoiGianGui()
        );
    }

    private TrangThaiThietBi mapReturnConditionToUnitStatus(TinhTrangKhiTra condition) {
        return switch (condition) {
            case Tot -> TrangThaiThietBi.SanSang;
            case Mat -> TrangThaiThietBi.DaMat;
            case HuHongNhe, HuHongNang -> TrangThaiThietBi.HongChoBaoTri;
        };
    }

    private boolean matchesTab(PhieuMuonResponse pm, String tabKey) {
        return switch (tabKey) {
            case "ALL" -> true;
            case "CHO_DUYET" -> "ChoDuyet".equals(pm.trangThaiPhieu());
            case "CHO_GIA_HAN" -> pm.coYeuCauGiaHanChoDuyet();
            case "DA_DUYET" -> "DaDuyet".equals(pm.trangThaiPhieu());
            case "DANG_MUON" -> "DangMuon".equals(pm.trangThaiPhieu()) && !pm.quaHan() && !pm.choThanhToan();
            case "CHO_THANH_TOAN" -> pm.choThanhToan();
            case "QUA_HAN" -> pm.quaHan();
            case "DA_HOAN_THANH" -> "DaHoanThanh".equals(pm.trangThaiPhieu());
            case "DA_HUY_TU_CHOI" -> "DaHuy".equals(pm.trangThaiPhieu()) || "TuChoi".equals(pm.trangThaiPhieu());
            default -> true;
        };
    }

    private boolean matchesKeyword(PhieuMuonResponse pm, String kwLower) {
        if (kwLower == null) return true;
        if (contains(pm.maPhieu(), kwLower)
                || contains(pm.tenNguoiMuon(), kwLower)
                || contains(pm.maNguoiMuon(), kwLower)
                || contains(pm.mucDichSuDung(), kwLower)) {
            return true;
        }
        return pm.chiTiets().stream().anyMatch(ct ->
                contains(ct.tenMauTb(), kwLower)
                        || contains(ct.maMauTb(), kwLower)
                        || contains(ct.maThietBi(), kwLower)
                        || contains(ct.soSerial(), kwLower)
                        || contains(ct.maQr(), kwLower));
    }

    private boolean contains(String val, String kwLower) {
        return val != null && val.toLowerCase(Locale.ROOT).contains(kwLower);
    }

    private LocalDateTime clampNotBefore(LocalDateTime candidate, LocalDateTime minTime) {
        if (minTime != null && candidate.isBefore(minTime)) {
            return minTime;
        }
        return candidate;
    }

    private NguoiDung getNguoiDungByUsername(String username) {
        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + username));
        return tk.getNguoiDung();
    }

    private ChinhSachMuon getPolicyFor(NguoiDung nguoiMuon) {
        LoaiNguoiMuon loai = nguoiMuon.getLoaiNguoiMuon() != null
                ? nguoiMuon.getLoaiNguoiMuon()
                : LoaiNguoiMuon.SinhVien;
        return chinhSachMuonRepository.findByLoaiNguoiMuon(loai)
                .orElseThrow(() -> new BusinessException("Chưa cấu hình chính sách mượn cho đối tượng: " + loai));
    }

    private String generateCode(String prefix, LocalDateTime now) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase();
        return prefix + now.format(MA_TIME) + "_" + suffix;
    }

    private PhieuMuonResponse loadSingleResponse(PhieuMuon pm) {
        List<ChiTietPhieuMuon> details = chiTietPhieuMuonRepository.findByPhieuMuonIdInWithDetails(List.of(pm.getId()));
        List<PhieuViPham> violations = phieuViPhamRepository.findByPhieuMuonIdIn(List.of(pm.getId()));
        List<YeuCauGiaHan> extensions = yeuCauGiaHanRepository.findByPhieuMuonIdInWithDetails(List.of(pm.getId()));
        ChinhSachMuon policy = getPolicyFor(pm.getNguoiMuon());
        return toResponse(pm, details, violations, extensions, policy, LocalDateTime.now(), getDueSoonWarningHours());
    }

    private List<PhieuMuonResponse> mapLoansToResponses(List<PhieuMuon> loans, LocalDateTime now) {
        if (loans.isEmpty()) return List.of();
        List<Long> ids = loans.stream().map(PhieuMuon::getId).toList();
        int warnHours = getDueSoonWarningHours();
        Map<Long, List<ChiTietPhieuMuon>> detailsByPhieu = chiTietPhieuMuonRepository
                .findByPhieuMuonIdInWithDetails(ids)
                .stream()
                .collect(Collectors.groupingBy(ct -> ct.getPhieuMuon().getId()));
        Map<Long, List<PhieuViPham>> violationsByPhieu = phieuViPhamRepository
                .findByPhieuMuonIdIn(ids)
                .stream()
                .collect(Collectors.groupingBy(vp -> vp.getPhieuMuon().getId()));
        Map<Long, List<YeuCauGiaHan>> extensionsByPhieu = yeuCauGiaHanRepository
                .findByPhieuMuonIdInWithDetails(ids)
                .stream()
                .collect(Collectors.groupingBy(yc -> yc.getPhieuMuon().getId()));
        Map<LoaiNguoiMuon, ChinhSachMuon> policyByType = new LinkedHashMap<>();

        return loans.stream()
                .map(pm -> {
                    LoaiNguoiMuon loai = pm.getNguoiMuon().getLoaiNguoiMuon() != null
                            ? pm.getNguoiMuon().getLoaiNguoiMuon()
                            : LoaiNguoiMuon.SinhVien;
                    ChinhSachMuon policy = policyByType.computeIfAbsent(loai, t -> getPolicyFor(pm.getNguoiMuon()));
                    return toResponse(
                            pm,
                            detailsByPhieu.getOrDefault(pm.getId(), List.of()),
                            violationsByPhieu.getOrDefault(pm.getId(), List.of()),
                            extensionsByPhieu.getOrDefault(pm.getId(), List.of()),
                            policy,
                            now,
                            warnHours);
                })
                .toList();
    }

    private PhieuMuonResponse toResponse(PhieuMuon pm,
                                         List<ChiTietPhieuMuon> details,
                                         List<PhieuViPham> violations,
                                         List<YeuCauGiaHan> extensions,
                                         ChinhSachMuon policy,
                                         LocalDateTime now,
                                         int warnHours) {
        List<LoanDetailItemResponse> itemDtos = details.stream()
                .map(ct -> new LoanDetailItemResponse(
                        ct.getId(),
                        ct.getMauThietBi().getId(),
                        ct.getMauThietBi().getMaMauTb(),
                        ct.getMauThietBi().getTenMauTb(),
                        ct.getThietBi() != null ? ct.getThietBi().getId() : null,
                        ct.getThietBi() != null ? ct.getThietBi().getMaThietBi() : null,
                        ct.getThietBi() != null ? ct.getThietBi().getSoSerial() : null,
                        ct.getThietBi() != null ? ct.getThietBi().getMaQr() : null,
                        ct.getTinhTrangKhiGiao(),
                        ct.getNgayTraThucTe(),
                        ct.getTinhTrangKhiTra() != null ? ct.getTinhTrangKhiTra().name() : null,
                        ct.getNvNhanTra() != null ? ct.getNvNhanTra().getHoTen() : null,
                        ct.getGhiChu()
                ))
                .toList();

        boolean hasUnreturned = details.stream().anyMatch(ct -> ct.getNgayTraThucTe() == null);
        boolean quaHan = hasUnreturned && isOverdue(pm, now);
        boolean sapDenHan24h = hasUnreturned && isDueSoon(pm, now, warnHours);

        int unpaidCount = 0;
        BigDecimal unpaidTotal = BigDecimal.ZERO;
        for (PhieuViPham vp : violations) {
            if (!Boolean.TRUE.equals(vp.getDaThanhToan())) {
                unpaidCount++;
                BigDecimal amt = vp.getTongTienPhat() != null
                        ? vp.getTongTienPhat()
                        : vp.getTienPhatTre().add(vp.getChiPhiDenBu());
                unpaidTotal = unpaidTotal.add(amt);
            }
        }

        List<String> summary = summarizeDeviceNames(details);
        int approvedExtensions = 0;
        boolean hasPendingExtension = false;
        List<YeuCauGiaHanResponse> extensionDtos = new ArrayList<>();
        for (YeuCauGiaHan yc : extensions) {
            if (yc.getTrangThai() == TrangThaiGiaHan.DaDuyet) approvedExtensions++;
            if (yc.getTrangThai() == TrangThaiGiaHan.ChoDuyet) hasPendingExtension = true;
            extensionDtos.add(toExtensionResponse(yc, summary));
        }

        return new PhieuMuonResponse(
                pm.getId(),
                pm.getMaPhieu(),
                pm.getNguoiMuon().getId(),
                pm.getNguoiMuon().getMaNguoiDung(),
                pm.getNguoiMuon().getHoTen(),
                pm.getNvDuyet() != null ? pm.getNvDuyet().getHoTen() : null,
                pm.getNgayDuyet(),
                pm.getNvGiao() != null ? pm.getNvGiao().getHoTen() : null,
                pm.getNgayTao(),
                pm.getNgayMuonDuKien(),
                pm.getHanTra(),
                pickupDeadline(pm, policy),
                pm.getNgayGiaoThucTe(),
                pm.getMucDichSuDung(),
                pm.getTrangThaiPhieu().name(),
                pm.getLyDoTuChoiHuy(),
                quaHan,
                pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DangMuon && !hasUnreturned && unpaidCount > 0,
                unpaidCount,
                unpaidTotal,
                itemDtos.size(),
                itemDtos,
                sapDenHan24h,
                approvedExtensions,
                policy.getSoLanGiaHanToiDa(),
                policy.getSoNgayGiaHanToiDa(),
                hasPendingExtension,
                extensionDtos
        );
    }
}
