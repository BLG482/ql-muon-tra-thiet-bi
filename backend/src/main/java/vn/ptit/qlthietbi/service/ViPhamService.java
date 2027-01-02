package vn.ptit.qlthietbi.service;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ptit.qlthietbi.common.enums.KenhGui;
import vn.ptit.qlthietbi.common.enums.LoaiNguoiMuon;
import vn.ptit.qlthietbi.common.enums.LoaiThongBao;
import vn.ptit.qlthietbi.common.enums.LoaiViPham;
import vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.common.exception.ResourceNotFoundException;
import vn.ptit.qlthietbi.dto.muontra.ThongBaoResponse;
import vn.ptit.qlthietbi.dto.vipham.CreateViolationRequest;
import vn.ptit.qlthietbi.dto.vipham.SendReminderRequest;
import vn.ptit.qlthietbi.dto.vipham.ViPhamResponse;
import vn.ptit.qlthietbi.dto.vipham.ViolationDetailOptionResponse;
import vn.ptit.qlthietbi.dto.vipham.ViolationPreviewResponse;
import vn.ptit.qlthietbi.entity.ChiTietPhieuMuon;
import vn.ptit.qlthietbi.entity.ChinhSachMuon;
import vn.ptit.qlthietbi.entity.NguoiDung;
import vn.ptit.qlthietbi.entity.PhieuMuon;
import vn.ptit.qlthietbi.entity.PhieuViPham;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.entity.ThongBao;
import vn.ptit.qlthietbi.repository.CauHinhHeThongRepository;
import vn.ptit.qlthietbi.repository.ChiTietPhieuMuonRepository;
import vn.ptit.qlthietbi.repository.ChinhSachMuonRepository;
import vn.ptit.qlthietbi.repository.PhieuMuonRepository;
import vn.ptit.qlthietbi.repository.PhieuViPhamRepository;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;
import vn.ptit.qlthietbi.repository.ThongBaoRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * U13 — Quản lý biên bản vi phạm (Snapshot + Composite FK), xác nhận thu phạt & đôn đốc quá hạn.
 */
@Service
public class ViPhamService {

    private static final DateTimeFormatter MA_TIME = DateTimeFormatter.ofPattern("yyMMddHHmmss");
    private static final DateTimeFormatter VN_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EntityManager entityManager;
    private final TaiKhoanRepository taiKhoanRepository;
    private final PhieuMuonRepository phieuMuonRepository;
    private final ChiTietPhieuMuonRepository chiTietPhieuMuonRepository;
    private final PhieuViPhamRepository phieuViPhamRepository;
    private final ChinhSachMuonRepository chinhSachMuonRepository;
    private final CauHinhHeThongRepository cauHinhHeThongRepository;
    private final ThongBaoRepository thongBaoRepository;

    public ViPhamService(EntityManager entityManager,
                         TaiKhoanRepository taiKhoanRepository,
                         PhieuMuonRepository phieuMuonRepository,
                         ChiTietPhieuMuonRepository chiTietPhieuMuonRepository,
                         PhieuViPhamRepository phieuViPhamRepository,
                         ChinhSachMuonRepository chinhSachMuonRepository,
                         CauHinhHeThongRepository cauHinhHeThongRepository,
                         ThongBaoRepository thongBaoRepository) {
        this.entityManager = entityManager;
        this.taiKhoanRepository = taiKhoanRepository;
        this.phieuMuonRepository = phieuMuonRepository;
        this.chiTietPhieuMuonRepository = chiTietPhieuMuonRepository;
        this.phieuViPhamRepository = phieuViPhamRepository;
        this.chinhSachMuonRepository = chinhSachMuonRepository;
        this.cauHinhHeThongRepository = cauHinhHeThongRepository;
        this.thongBaoRepository = thongBaoRepository;
    }

    @Transactional(readOnly = true)
    public List<ViPhamResponse> listViolations(Long phieuMuonId, Boolean daThanhToan, String keyword) {
        List<PhieuViPham> list = phieuViPhamRepository.findAllWithDetails(phieuMuonId, daThanhToan);
        if (list.isEmpty()) return List.of();

        List<Long> phieuIds = list.stream().map(vp -> vp.getPhieuMuon().getId()).distinct().toList();
        Map<Long, ChiTietPhieuMuon> detailById = chiTietPhieuMuonRepository
                .findByPhieuMuonIdInWithDetails(phieuIds)
                .stream()
                .collect(Collectors.toMap(ChiTietPhieuMuon::getId, Function.identity()));

        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        return list.stream()
                .map(vp -> toResponse(vp, vp.getChiTietPmId() != null ? detailById.get(vp.getChiTietPmId()) : null))
                .filter(dto -> matchesKeyword(dto, kw))
                .toList();
    }

    @Transactional(readOnly = true)
    public ViolationPreviewResponse getViolationPreview(Long phieuId) {
        PhieuMuon pm = phieuMuonRepository.findByIdWithNguoiMuon(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));
        ChinhSachMuon policy = getPolicyFor(pm.getNguoiMuon());
        int tyLeHongNang = getIntConfig("TY_LE_DEN_BU_HONG_NANG", 50);
        int overdueDays = computeOverdueDays(pm, LocalDateTime.now());

        List<ViolationDetailOptionResponse> details = chiTietPhieuMuonRepository
                .findByPhieuMuonIdInWithDetails(List.of(phieuId))
                .stream()
                .map(ct -> {
                    BigDecimal giaTri = ct.getThietBi() != null && ct.getThietBi().getGiaTri() != null
                            ? ct.getThietBi().getGiaTri()
                            : ct.getMauThietBi().getNguyenGiaMacDinh();
                    return new ViolationDetailOptionResponse(
                            ct.getId(),
                            ct.getMauThietBi().getTenMauTb(),
                            ct.getThietBi() != null ? ct.getThietBi().getMaThietBi() : null,
                            ct.getThietBi() != null ? ct.getThietBi().getMaQr() : null,
                            giaTri
                    );
                })
                .toList();

        return new ViolationPreviewResponse(
                pm.getId(),
                pm.getMaPhieu(),
                policy.getDonGiaPhatTre(),
                overdueDays,
                tyLeHongNang,
                details
        );
    }

    /**
     * Lập biên bản vi phạm mới (Snapshot đơn giá tại thời điểm lập + kiểm tra Composite FK).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ViPhamResponse createViolation(String staffUsername, CreateViolationRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(request.phieuMuonId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + request.phieuMuonId()));

        if (pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DangMuon
                && pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DaHoanThanh) {
            throw new BusinessException("Chỉ có thể lập biên bản vi phạm cho phiếu đang mượn hoặc đã hoàn thành");
        }

        String moTa = request.moTa().trim();
        if (moTa.length() < 5) {
            throw new BusinessException("Mô tả vi phạm phải có ít nhất 5 ký tự");
        }

        ChiTietPhieuMuon matchedDetail = null;
        if (request.chiTietPmId() != null) {
            matchedDetail = chiTietPhieuMuonRepository.findById(request.chiTietPmId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy dòng chi tiết thiết bị id=" + request.chiTietPmId()));
            if (!matchedDetail.getPhieuMuon().getId().equals(pm.getId())) {
                throw new BusinessException("Chi tiết thiết bị không thuộc phiếu mượn đã chọn");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        ChinhSachMuon policy = getPolicyFor(pm.getNguoiMuon());
        int soNgayTre = request.soNgayTre() != null
                ? request.soNgayTre()
                : (request.loaiViPham() == LoaiViPham.TreHan ? computeOverdueDays(pm, now) : 0);

        if (request.loaiViPham() == LoaiViPham.TreHan && soNgayTre <= 0) {
            throw new BusinessException("Vi phạm trễ hạn phải có số ngày trễ lớn hơn 0");
        }
        if (soNgayTre > 0 && phieuViPhamRepository.findByPhieuMuonIdIn(List.of(pm.getId())).stream()
                .anyMatch(vp -> vp.overlapsLateFee(request.chiTietPmId()))) {
            throw new BusinessException("Đã có biên bản tính phạt trễ cho toàn bộ hoặc một phần thiết bị đã chọn. "
                    + "Nếu chỉ thu tiền đền bù, hãy đặt số ngày trễ bằng 0.");
        }

        BigDecimal tienPhatTre = soNgayTre > 0
                ? policy.getDonGiaPhatTre().multiply(BigDecimal.valueOf(soNgayTre))
                : BigDecimal.ZERO;
        BigDecimal chiPhiDenBu = request.chiPhiDenBu() != null ? request.chiPhiDenBu() : BigDecimal.ZERO;

        if (tienPhatTre.add(chiPhiDenBu).compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Tổng tiền phạt (phạt trễ + đền bù) phải lớn hơn 0đ");
        }

        PhieuViPham vp = new PhieuViPham();
        vp.setMaViPham(generateCode("VP", now));
        vp.setPhieuMuon(pm);
        vp.setChiTietPmId(matchedDetail != null ? matchedDetail.getId() : null);
        vp.setNvLap(staff);
        vp.setLoaiViPham(request.loaiViPham());
        vp.setMoTa(moTa);
        vp.setSoNgayTre(soNgayTre);
        vp.setTienPhatTre(tienPhatTre);
        vp.setChiPhiDenBu(chiPhiDenBu);
        vp.setDaThanhToan(false);

        PhieuViPham saved = phieuViPhamRepository.saveAndFlush(vp);
        entityManager.refresh(saved); // Đọc tong_tien_phat (GENERATED) và ngay_lap từ MySQL

        BigDecimal totalFine = saved.getTongTienPhat() != null
                ? saved.getTongTienPhat()
                : tienPhatTre.add(chiPhiDenBu);

        createNotification(
                pm.getNguoiMuon(),
                staff,
                pm,
                LoaiThongBao.ViPham,
                "Biên bản vi phạm mới: " + saved.getMaViPham(),
                "Phiếu " + pm.getMaPhieu() + " phát sinh biên bản vi phạm "
                        + formatViolationType(saved.getLoaiViPham()) + " (" + totalFine.toPlainString()
                        + "đ). Nội dung: " + moTa
        );

        return toResponse(saved, matchedDetail);
    }

    /**
     * Xác nhận thu phạt; nếu đã thu hồi đủ máy và không còn nợ phạt thì tự động chốt phiếu DaHoanThanh.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ViPhamResponse confirmPayment(String staffUsername, Long viPhamId) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhieuViPham vp = phieuViPhamRepository.findByIdForUpdate(viPhamId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biên bản vi phạm id=" + viPhamId));

        if (Boolean.TRUE.equals(vp.getDaThanhToan())) {
            throw new BusinessException("Biên bản vi phạm này đã được thanh toán trước đó");
        }

        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(vp.getPhieuMuon().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn liên quan"));

        LocalDateTime payTime = clampNotBefore(LocalDateTime.now().withNano(0), vp.getNgayLap());
        vp.setDaThanhToan(true);
        vp.setNvThu(staff);
        vp.setNgayThanhToan(payTime);
        PhieuViPham saved = phieuViPhamRepository.saveAndFlush(vp);

        List<ChiTietPhieuMuon> details = chiTietPhieuMuonRepository.findByPhieuMuonIdInWithDetails(List.of(pm.getId()));
        boolean autoClosed = false;
        if (pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DangMuon) {
            boolean allReturned = details.stream().allMatch(ct -> ct.getNgayTraThucTe() != null);
            boolean hasRemainingUnpaid = phieuViPhamRepository.existsByPhieuMuonIdAndDaThanhToanFalse(pm.getId());
            if (allReturned && !hasRemainingUnpaid) {
                pm.setTrangThaiPhieu(TrangThaiPhieuMuon.DaHoanThanh);
                phieuMuonRepository.saveAndFlush(pm);
                autoClosed = true;
            }
        }

        BigDecimal totalFine = saved.getTongTienPhat() != null
                ? saved.getTongTienPhat()
                : saved.getTienPhatTre().add(saved.getChiPhiDenBu());
        String msg = "Biên bản " + saved.getMaViPham() + " (" + totalFine.toPlainString()
                + "đ) đã được xác nhận thanh toán.";
        if (autoClosed) {
            msg += " Phiếu " + pm.getMaPhieu() + " đã hoàn tất thu hồi và chuyển sang Đã hoàn thành.";
        }
        createNotification(
                pm.getNguoiMuon(),
                staff,
                pm,
                LoaiThongBao.ViPham,
                "Đã xác nhận thu phạt: " + saved.getMaViPham(),
                msg
        );

        ChiTietPhieuMuon matchedDetail = saved.getChiTietPmId() != null
                ? details.stream().filter(ct -> ct.getId().equals(saved.getChiTietPmId())).findFirst().orElse(null)
                : null;
        return toResponse(saved, matchedDetail);
    }

    /**
     * Gửi thông báo đôn đốc quá hạn, kiểm soát giãn cách theo GIO_GIAN_CACH_DON_DOC.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ThongBaoResponse sendOverdueReminder(String staffUsername, Long phieuId, SendReminderRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhieuMuon pm = phieuMuonRepository.findByIdForUpdate(phieuId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn id=" + phieuId));

        LocalDateTime now = LocalDateTime.now();
        int overdueDays = computeOverdueDays(pm, now);
        if (overdueDays == 0) {
            throw new BusinessException("Chỉ có thể gửi đôn đốc khi còn thiết bị quá hạn chưa trả");
        }

        int intervalHours = getIntConfig("GIO_GIAN_CACH_DON_DOC", 12);
        Optional<ThongBao> latestOpt = thongBaoRepository
                .findTopByPhieuMuonIdAndLoaiThongBaoOrderByThoiGianGuiDescIdDesc(phieuId, LoaiThongBao.DonDocQuaHan);
        if (latestOpt.isPresent()) {
            ThongBao last = latestOpt.get();
            LocalDateTime nextAllowed = last.getThoiGianGui().plusHours(intervalHours);
            if (nextAllowed.isAfter(now)) {
                throw new BusinessException(
                        "Đã gửi thông báo đôn đốc gần nhất lúc " + last.getThoiGianGui().format(VN_TIME)
                                + ". Vui lòng đợi đủ " + intervalHours + " giờ giữa 2 lần gửi đôn đốc (tiếp theo sau "
                                + nextAllowed.format(VN_TIME) + ").");
            }
        }

        String baseContent = "Phiếu mượn " + pm.getMaPhieu() + " đã quá hạn trả " + overdueDays
                + " ngày (hạn trả: " + pm.getHanTra().format(VN_TIME)
                + "). Đề nghị hoàn trả thiết bị ngay tại phòng kho để hạn chế phát sinh thêm tiền phạt.";
        if (request != null && StringUtils.hasText(request.noiDungBoSung())) {
            baseContent += " Ghi chú: " + request.noiDungBoSung().trim();
        }

        ThongBao saved = createNotification(
                pm.getNguoiMuon(),
                staff,
                pm,
                LoaiThongBao.DonDocQuaHan,
                "Đôn đốc trả thiết bị quá hạn (" + pm.getMaPhieu() + ")",
                baseContent
        );
        thongBaoRepository.flush();
        entityManager.refresh(saved);

        return new ThongBaoResponse(
                saved.getId(),
                pm.getId(),
                pm.getMaPhieu(),
                saved.getLoaiThongBao().name(),
                saved.getKenhGui().name(),
                saved.getTieuDe(),
                saved.getNoiDung(),
                Boolean.TRUE.equals(saved.getDaDoc()),
                staff.getHoTen(),
                saved.getThoiGianGui()
        );
    }

    private ThongBao createNotification(NguoiDung recipient,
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
        return thongBaoRepository.save(tb);
    }

    private int computeOverdueDays(PhieuMuon pm, LocalDateTime now) {
        if (pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DangMuon
                || pm.getHanTra() == null
                || !pm.getHanTra().isBefore(now)
                || !phieuMuonRepository.hasOutstandingUnits(pm.getId())) {
            return 0;
        }
        return (int) Math.max(1, Math.ceil(Duration.between(pm.getHanTra(), now).toSeconds() / 86400.0));
    }

    private int getIntConfig(String key, int fallback) {
        return cauHinhHeThongRepository.findByMaThamSo(key)
                .map(cfg -> {
                    try {
                        int val = Integer.parseInt(cfg.getGiaTri().trim());
                        return val > 0 ? val : fallback;
                    } catch (NumberFormatException ex) {
                        return fallback;
                    }
                })
                .orElse(fallback);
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

    private LocalDateTime clampNotBefore(LocalDateTime candidate, LocalDateTime minTime) {
        if (minTime != null && candidate.isBefore(minTime)) {
            return minTime;
        }
        return candidate;
    }

    private String generateCode(String prefix, LocalDateTime now) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase();
        return prefix + now.format(MA_TIME) + "_" + suffix;
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    private String formatViolationType(LoaiViPham type) {
        return switch (type) {
            case TreHan -> "trễ hạn";
            case HuHong -> "hư hỏng";
            case MatThietBi -> "mất thiết bị";
        };
    }

    private boolean matchesKeyword(ViPhamResponse dto, String kwLower) {
        if (kwLower == null) return true;
        return contains(dto.maViPham(), kwLower)
                || contains(dto.maPhieu(), kwLower)
                || contains(dto.tenNguoiMuon(), kwLower)
                || contains(dto.maNguoiMuon(), kwLower)
                || contains(dto.moTa(), kwLower)
                || contains(dto.maQr(), kwLower);
    }

    private boolean contains(String val, String kwLower) {
        return val != null && val.toLowerCase(Locale.ROOT).contains(kwLower);
    }

    private ViPhamResponse toResponse(PhieuViPham vp, ChiTietPhieuMuon detail) {
        PhieuMuon pm = vp.getPhieuMuon();
        BigDecimal total = vp.getTongTienPhat() != null
                ? vp.getTongTienPhat()
                : vp.getTienPhatTre().add(vp.getChiPhiDenBu());
        return new ViPhamResponse(
                vp.getId(),
                vp.getMaViPham(),
                pm.getId(),
                pm.getMaPhieu(),
                vp.getChiTietPmId(),
                detail != null ? detail.getMauThietBi().getTenMauTb() : null,
                detail != null && detail.getThietBi() != null ? detail.getThietBi().getMaQr() : null,
                pm.getNguoiMuon().getId(),
                pm.getNguoiMuon().getMaNguoiDung(),
                pm.getNguoiMuon().getHoTen(),
                vp.getLoaiViPham().name(),
                vp.getMoTa(),
                vp.getSoNgayTre(),
                vp.getTienPhatTre(),
                vp.getChiPhiDenBu(),
                total,
                Boolean.TRUE.equals(vp.getDaThanhToan()),
                vp.getNgayLap(),
                vp.getNvLap() != null ? vp.getNvLap().getHoTen() : null,
                vp.getNvThu() != null ? vp.getNvThu().getHoTen() : null,
                vp.getNgayThanhToan(),
                pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DaHoanThanh
        );
    }
}
