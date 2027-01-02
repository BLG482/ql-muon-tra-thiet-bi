package vn.ptit.qlthietbi.service;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ptit.qlthietbi.common.enums.KetQuaDoiChieu;
import vn.ptit.qlthietbi.common.enums.TrangThaiBaoTri;
import vn.ptit.qlthietbi.common.enums.TrangThaiKiemKe;
import vn.ptit.qlthietbi.common.enums.TrangThaiThietBi;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.common.exception.ResourceNotFoundException;
import vn.ptit.qlthietbi.dto.kho.ChiTietKiemKeResponse;
import vn.ptit.qlthietbi.dto.kho.CompleteMaintenanceRequest;
import vn.ptit.qlthietbi.dto.kho.CreateMaintenanceRequest;
import vn.ptit.qlthietbi.dto.kho.OpenInventoryRequest;
import vn.ptit.qlthietbi.dto.kho.PhienKiemKeResponse;
import vn.ptit.qlthietbi.dto.kho.PhieuBaoTriResponse;
import vn.ptit.qlthietbi.dto.kho.ScanInventoryRequest;
import vn.ptit.qlthietbi.entity.ChiTietKiemKe;
import vn.ptit.qlthietbi.entity.ChiTietPhieuMuon;
import vn.ptit.qlthietbi.entity.NguoiDung;
import vn.ptit.qlthietbi.entity.PhienKiemKe;
import vn.ptit.qlthietbi.entity.PhieuBaoTri;
import vn.ptit.qlthietbi.entity.PhongKho;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.entity.ThietBi;
import vn.ptit.qlthietbi.repository.ChiTietKiemKeRepository;
import vn.ptit.qlthietbi.repository.ChiTietPhieuMuonRepository;
import vn.ptit.qlthietbi.repository.PhienKiemKeRepository;
import vn.ptit.qlthietbi.repository.PhieuBaoTriRepository;
import vn.ptit.qlthietbi.repository.PhongKhoRepository;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;
import vn.ptit.qlthietbi.repository.ThietBiRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Ánh xạ lớp điều khiển :QLKho_Ctrl (Hình 3.12) — U15, U16 (Kiểm kê & Bảo trì).
 */
@Service
public class QlKhoService {

    private static final DateTimeFormatter MA_TIME = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private final EntityManager entityManager;
    private final TaiKhoanRepository taiKhoanRepository;
    private final PhongKhoRepository phongKhoRepository;
    private final ThietBiRepository thietBiRepository;
    private final PhienKiemKeRepository phienKiemKeRepository;
    private final ChiTietKiemKeRepository chiTietKiemKeRepository;
    private final PhieuBaoTriRepository phieuBaoTriRepository;
    private final ChiTietPhieuMuonRepository chiTietPhieuMuonRepository;

    public QlKhoService(EntityManager entityManager,
                        TaiKhoanRepository taiKhoanRepository,
                        PhongKhoRepository phongKhoRepository,
                        ThietBiRepository thietBiRepository,
                        PhienKiemKeRepository phienKiemKeRepository,
                        ChiTietKiemKeRepository chiTietKiemKeRepository,
                        PhieuBaoTriRepository phieuBaoTriRepository,
                        ChiTietPhieuMuonRepository chiTietPhieuMuonRepository) {
        this.entityManager = entityManager;
        this.taiKhoanRepository = taiKhoanRepository;
        this.phongKhoRepository = phongKhoRepository;
        this.thietBiRepository = thietBiRepository;
        this.phienKiemKeRepository = phienKiemKeRepository;
        this.chiTietKiemKeRepository = chiTietKiemKeRepository;
        this.phieuBaoTriRepository = phieuBaoTriRepository;
        this.chiTietPhieuMuonRepository = chiTietPhieuMuonRepository;
    }

    // ==================== U15 — KIỂM KÊ KHO ĐỊNH KỲ ====================

    @Transactional(readOnly = true)
    public List<PhienKiemKeResponse> listInventories() {
        List<PhienKiemKe> sessions = phienKiemKeRepository.findAllWithDetails();
        if (sessions.isEmpty()) return List.of();
        Map<Long, long[]> statsMap = loadInventoryViewStats();
        return sessions.stream()
                .map(kk -> toInventoryResponse(kk, statsMap.getOrDefault(kk.getId(), new long[]{0, 0, 0}), List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PhienKiemKeResponse getInventory(Long id) {
        PhienKiemKe kk = phienKiemKeRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên kiểm kê id=" + id));
        return loadFullInventoryResponse(kk);
    }

    @Transactional
    public PhienKiemKeResponse openInventory(String staffUsername, OpenInventoryRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhongKho phongKho = phongKhoRepository.findById(request.phongKhoId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng kho id=" + request.phongKhoId()));

        if (phienKiemKeRepository.existsByPhongKhoIdAndTrangThai(phongKho.getId(), TrangThaiKiemKe.DangKiemKe)) {
            throw new BusinessException(
                    "Phòng kho '" + phongKho.getTenPhong() + "' đang có một phiên kiểm kê chưa chốt.");
        }

        LocalDateTime now = LocalDateTime.now();
        PhienKiemKe kk = new PhienKiemKe();
        kk.setMaKiemKe(generateCode("KK", now));
        kk.setPhongKho(phongKho);
        kk.setNvThucHien(staff);
        kk.setTrangThai(TrangThaiKiemKe.DangKiemKe);
        kk.setGhiChu(StringUtils.hasText(request.ghiChu()) ? request.ghiChu().trim() : null);
        PhienKiemKe saved = phienKiemKeRepository.saveAndFlush(kk);
        entityManager.refresh(saved);

        List<ThietBi> bookUnits = thietBiRepository.findBookUnitsByPhongKho(phongKho.getId());
        List<ChiTietKiemKe> details = new ArrayList<>();
        for (ThietBi tb : bookUnits) {
            ChiTietKiemKe ct = new ChiTietKiemKe();
            ct.setPhienKiemKe(saved);
            ct.setThietBi(tb);
            ct.setTrangThaiSoSach(tb.getTrangThai());
            ct.setKetQuaDoiChieu(KetQuaDoiChieu.Thieu);
            ct.setThoiGianQuet(null);
            details.add(ct);
        }
        chiTietKiemKeRepository.saveAllAndFlush(details);

        return loadFullInventoryResponse(saved);
    }

    @Transactional
    public PhienKiemKeResponse scanInventory(Long phienId, ScanInventoryRequest request) {
        PhienKiemKe kk = phienKiemKeRepository.findByIdForUpdate(phienId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên kiểm kê id=" + phienId));

        if (kk.getTrangThai() == TrangThaiKiemKe.DaChot) {
            throw new BusinessException("Phiên kiểm kê đã chốt sổ READ-ONLY, không thể quét hoặc chỉnh sửa.");
        }

        String code = request.maQrOrSerial().trim();
        ThietBi tb = thietBiRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thiết bị với mã QR / Serial: " + code));

        if (Boolean.TRUE.equals(tb.getDaXoa())) {
            throw new BusinessException("Thiết bị '" + tb.getMaQr() + "' đã bị xóa mềm khỏi kho");
        }
        if (tb.getTrangThai() == TrangThaiThietBi.DaThanhLy || tb.getTrangThai() == TrangThaiThietBi.DaMat) {
            throw new BusinessException(
                    "Thiết bị '" + tb.getMaQr() + "' đã ở trạng thái " + tb.getTrangThai().name()
                            + ", không thuộc diện kiểm kê hoạt động.");
        }

        LocalDateTime now = LocalDateTime.now().withNano(0);
        Optional<ChiTietKiemKe> existingOpt = chiTietKiemKeRepository
                .findByPhienKiemKeIdAndThietBiId(phienId, tb.getId());

        if (existingOpt.isPresent()) {
            ChiTietKiemKe ct = existingOpt.get();
            // Quét lại không biến thiết bị ngoài danh sách của kho thành thiết bị khớp sổ.
            if (ct.getKetQuaDoiChieu() == KetQuaDoiChieu.SaiPhongKho) {
                return loadFullInventoryResponse(kk);
            }
            KetQuaDoiChieu result = request.ketQuaDoiChieu() == KetQuaDoiChieu.HongPhatHien
                    ? KetQuaDoiChieu.HongPhatHien
                    : KetQuaDoiChieu.Khop;
            ct.setKetQuaDoiChieu(result);
            ct.setThoiGianQuet(now);
            ct.setGhiChu(StringUtils.hasText(request.ghiChu()) ? request.ghiChu().trim() : null);
            chiTietKiemKeRepository.saveAndFlush(ct);
        } else {
            ChiTietKiemKe ct = new ChiTietKiemKe();
            ct.setPhienKiemKe(kk);
            ct.setThietBi(tb);
            ct.setTrangThaiSoSach(tb.getTrangThai());
            ct.setKetQuaDoiChieu(KetQuaDoiChieu.SaiPhongKho);
            ct.setThoiGianQuet(now);
            ct.setGhiChu(StringUtils.hasText(request.ghiChu())
                    ? request.ghiChu().trim()
                    : "Thuộc phòng kho: " + tb.getPhongKho().getTenPhong());
            chiTietKiemKeRepository.saveAndFlush(ct);
        }

        return loadFullInventoryResponse(kk);
    }

    @Transactional
    public PhienKiemKeResponse closeInventory(Long phienId) {
        PhienKiemKe kk = phienKiemKeRepository.findByIdForUpdate(phienId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên kiểm kê id=" + phienId));

        if (kk.getTrangThai() == TrangThaiKiemKe.DaChot) {
            throw new BusinessException("Phiên kiểm kê này đã được chốt sổ trước đó.");
        }

        List<ChiTietKiemKe> details = chiTietKiemKeRepository.findByPhienIdWithDetails(phienId);
        for (ChiTietKiemKe ct : details) {
            if (ct.getKetQuaDoiChieu() == KetQuaDoiChieu.HongPhatHien
                    && ct.getThietBi().getTrangThai() == TrangThaiThietBi.SanSang) {
                ct.getThietBi().setTrangThai(TrangThaiThietBi.HongChoBaoTri);
            }
        }
        thietBiRepository.flush();

        kk.setTrangThai(TrangThaiKiemKe.DaChot);
        kk.setNgayChot(clampNotBefore(LocalDateTime.now().withNano(0), kk.getNgayKiemKe()));
        PhienKiemKe saved = phienKiemKeRepository.saveAndFlush(kk);

        return loadFullInventoryResponse(saved);
    }

    // ==================== U16 — BẢO TRÌ & NGHIỆM THU ====================

    @Transactional(readOnly = true)
    public List<PhieuBaoTriResponse> listMaintenances(String trangThai, String keyword) {
        TrangThaiBaoTri statusFilter = null;
        if (StringUtils.hasText(trangThai) && !"ALL".equalsIgnoreCase(trangThai.trim())) {
            try {
                statusFilter = TrangThaiBaoTri.valueOf(trangThai.trim());
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Trạng thái bảo trì không hợp lệ: " + trangThai);
            }
        }
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        return phieuBaoTriRepository.findAllWithDetails(statusFilter).stream()
                .map(this::toMaintenanceResponse)
                .filter(dto -> kw == null
                        || containsIgnoreCase(dto.maBaoTri(), kw)
                        || containsIgnoreCase(dto.maThietBi(), kw)
                        || containsIgnoreCase(dto.maQr(), kw)
                        || containsIgnoreCase(dto.tenMauTb(), kw)
                        || containsIgnoreCase(dto.noiDungSuaChua(), kw)
                        || containsIgnoreCase(dto.donViSuaChua(), kw))
                .toList();
    }

    @Transactional
    public PhieuBaoTriResponse createMaintenance(String staffUsername, CreateMaintenanceRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        ThietBi tb = thietBiRepository.findByIdForUpdate(request.thietBiId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thiết bị id=" + request.thietBiId()));

        if (Boolean.TRUE.equals(tb.getDaXoa())) {
            throw new BusinessException("Thiết bị đã bị xóa mềm, không thể lập phiếu bảo trì");
        }
        if (tb.getTrangThai() != TrangThaiThietBi.SanSang
                && tb.getTrangThai() != TrangThaiThietBi.HongChoBaoTri) {
            throw new BusinessException(
                    "Chỉ có thể lập phiếu bảo trì cho thiết bị Sẵn sàng hoặc Hỏng chờ bảo trì (hiện tại: "
                            + tb.getTrangThai().name() + ").");
        }
        if (phieuBaoTriRepository.existsByThietBiIdAndTrangThaiBaoTri(tb.getId(), TrangThaiBaoTri.DangSua)) {
            throw new BusinessException("Thiết bị này đang có phiếu bảo trì chưa nghiệm thu.");
        }

        String noiDung = request.noiDungSuaChua().trim();
        if (noiDung.length() < 5) {
            throw new BusinessException("Nội dung sửa chữa phải có ít nhất 5 ký tự");
        }

        ChiTietPhieuMuon chiTietPm = null;
        if (request.chiTietPmId() != null) {
            chiTietPm = chiTietPhieuMuonRepository.findById(request.chiTietPmId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy dòng chi tiết phiếu mượn liên quan"));
        }
        ChiTietKiemKe chiTietKk = null;
        if (request.chiTietKkId() != null) {
            chiTietKk = chiTietKiemKeRepository.findById(request.chiTietKkId())
                    .orElseThrow(() -> new BusinessException("Không tìm thấy dòng chi tiết kiểm kê liên quan"));
        }

        LocalDate startDate = request.ngayBatDau() != null ? request.ngayBatDau() : LocalDate.now();
        tb.setTrangThai(TrangThaiThietBi.DangBaoTri);

        PhieuBaoTri bt = new PhieuBaoTri();
        bt.setMaBaoTri(generateCode("BT", LocalDateTime.now()));
        bt.setThietBi(tb);
        bt.setChiTietPm(chiTietPm);
        bt.setChiTietKk(chiTietKk);
        bt.setNvLap(staff);
        bt.setDonViSuaChua(StringUtils.hasText(request.donViSuaChua()) ? request.donViSuaChua().trim() : null);
        bt.setNgayBatDau(startDate);
        bt.setNoiDungSuaChua(noiDung);
        bt.setChiPhi(request.chiPhi() != null ? request.chiPhi() : BigDecimal.ZERO);
        bt.setTrangThaiBaoTri(TrangThaiBaoTri.DangSua);

        PhieuBaoTri saved = phieuBaoTriRepository.saveAndFlush(bt);
        return toMaintenanceResponse(saved);
    }

    @Transactional
    public PhieuBaoTriResponse completeMaintenance(String staffUsername, Long btId, CompleteMaintenanceRequest request) {
        NguoiDung staff = getNguoiDungByUsername(staffUsername);
        PhieuBaoTri bt = phieuBaoTriRepository.findByIdForUpdate(btId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu bảo trì id=" + btId));

        if (bt.getTrangThaiBaoTri() != TrangThaiBaoTri.DangSua) {
            throw new BusinessException("Phiếu bảo trì này đã được nghiệm thu trước đó.");
        }
        if (request.ketQua() != TrangThaiBaoTri.HoanThanh && request.ketQua() != TrangThaiBaoTri.KhongSuaDuoc) {
            throw new BusinessException("Kết quả nghiệm thu chỉ chấp nhận HoanThanh hoặc KhongSuaDuoc.");
        }

        LocalDate finishDate = request.ngayHoanThanh() != null ? request.ngayHoanThanh() : LocalDate.now();
        if (finishDate.isBefore(bt.getNgayBatDau())) {
            throw new BusinessException("Ngày hoàn thành không được nhỏ hơn ngày bắt đầu bảo trì.");
        }

        ThietBi tb = bt.getThietBi();
        tb.setTrangThai(request.ketQua() == TrangThaiBaoTri.HoanThanh
                ? TrangThaiThietBi.SanSang
                : TrangThaiThietBi.DaThanhLy);

        bt.setNvNghiemThu(staff);
        bt.setNgayHoanThanh(finishDate);
        if (request.chiPhi() != null) {
            bt.setChiPhi(request.chiPhi());
        }
        if (StringUtils.hasText(request.ghiChuNghiemThu())) {
            String note = bt.getNoiDungSuaChua() + " | Nghiệm thu: " + request.ghiChuNghiemThu().trim();
            bt.setNoiDungSuaChua(note.length() <= 500 ? note : note.substring(0, 500));
        }
        bt.setTrangThaiBaoTri(request.ketQua());

        PhieuBaoTri saved = phieuBaoTriRepository.saveAndFlush(bt);
        return toMaintenanceResponse(saved);
    }

    // ==================== HELPERS ====================

    private PhienKiemKeResponse loadFullInventoryResponse(PhienKiemKe kk) {
        long[] stats = loadSingleInventoryViewStats(kk.getId());
        List<ChiTietKiemKeResponse> items = chiTietKiemKeRepository.findByPhienIdWithDetails(kk.getId())
                .stream()
                .map(this::toInventoryDetailResponse)
                .toList();
        return toInventoryResponse(kk, stats, items);
    }

    @SuppressWarnings("unchecked")
    private Map<Long, long[]> loadInventoryViewStats() {
        List<Object[]> rows = entityManager
                .createNativeQuery(
                        "SELECT phien_kiem_ke_id, so_luong_so_sach, so_luong_thuc_te, chenh_lech FROM vw_thong_ke_kiem_ke")
                .getResultList();
        Map<Long, long[]> map = new HashMap<>();
        for (Object[] r : rows) {
            long id = ((Number) r[0]).longValue();
            long book = r[1] != null ? ((Number) r[1]).longValue() : 0L;
            long actual = r[2] != null ? ((Number) r[2]).longValue() : 0L;
            long diff = r[3] != null ? ((Number) r[3]).longValue() : 0L;
            map.put(id, new long[]{book, actual, diff});
        }
        return map;
    }

    @SuppressWarnings("unchecked")
    private long[] loadSingleInventoryViewStats(Long phienId) {
        List<Object[]> rows = entityManager
                .createNativeQuery(
                        "SELECT so_luong_so_sach, so_luong_thuc_te, chenh_lech FROM vw_thong_ke_kiem_ke WHERE phien_kiem_ke_id = :id")
                .setParameter("id", phienId)
                .getResultList();
        if (rows.isEmpty()) return new long[]{0, 0, 0};
        Object[] r = rows.get(0);
        return new long[]{
                r[0] != null ? ((Number) r[0]).longValue() : 0L,
                r[1] != null ? ((Number) r[1]).longValue() : 0L,
                r[2] != null ? ((Number) r[2]).longValue() : 0L
        };
    }

    private PhienKiemKeResponse toInventoryResponse(PhienKiemKe kk,
                                                    long[] stats,
                                                    List<ChiTietKiemKeResponse> chiTiets) {
        return new PhienKiemKeResponse(
                kk.getId(),
                kk.getMaKiemKe(),
                kk.getPhongKho().getId(),
                kk.getPhongKho().getTenPhong(),
                kk.getPhongKho().getViTri(),
                kk.getNvThucHien().getHoTen(),
                kk.getTrangThai().name(),
                kk.getNgayKiemKe(),
                kk.getNgayChot(),
                kk.getGhiChu(),
                stats[0],
                stats[1],
                stats[2],
                chiTiets
        );
    }

    private ChiTietKiemKeResponse toInventoryDetailResponse(ChiTietKiemKe ct) {
        ThietBi tb = ct.getThietBi();
        return new ChiTietKiemKeResponse(
                ct.getId(),
                tb.getId(),
                tb.getMaThietBi(),
                tb.getMauThietBi().getTenMauTb(),
                tb.getSoSerial(),
                tb.getMaQr(),
                tb.getPhongKho().getTenPhong(),
                ct.getTrangThaiSoSach().name(),
                ct.getKetQuaDoiChieu().name(),
                ct.getThoiGianQuet(),
                ct.getGhiChu()
        );
    }

    private PhieuBaoTriResponse toMaintenanceResponse(PhieuBaoTri bt) {
        ThietBi tb = bt.getThietBi();
        return new PhieuBaoTriResponse(
                bt.getId(),
                bt.getMaBaoTri(),
                tb.getId(),
                tb.getMaThietBi(),
                tb.getMauThietBi().getTenMauTb(),
                tb.getMaQr(),
                tb.getPhongKho().getTenPhong(),
                tb.getTrangThai().name(),
                bt.getNvLap().getHoTen(),
                bt.getNvNghiemThu() != null ? bt.getNvNghiemThu().getHoTen() : null,
                bt.getDonViSuaChua(),
                bt.getNgayBatDau(),
                bt.getNgayHoanThanh(),
                bt.getNoiDungSuaChua(),
                bt.getChiPhi(),
                bt.getTrangThaiBaoTri().name()
        );
    }

    private NguoiDung getNguoiDungByUsername(String username) {
        TaiKhoan tk = taiKhoanRepository.findByTenDangNhapWithDetails(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản: " + username));
        return tk.getNguoiDung();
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

    private boolean containsIgnoreCase(String value, String kwLower) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(kwLower);
    }
}
