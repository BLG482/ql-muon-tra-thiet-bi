package vn.ptit.qlthietbi.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ptit.qlthietbi.common.enums.TrangThaiThietBi;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.common.exception.ResourceNotFoundException;
import vn.ptit.qlthietbi.dto.thietbi.AvailableMauThietBiResponse;
import vn.ptit.qlthietbi.dto.thietbi.CreateThietBiRequest;
import vn.ptit.qlthietbi.dto.thietbi.MauThietBiDetailResponse;
import vn.ptit.qlthietbi.dto.thietbi.ThietBiFiltersResponse;
import vn.ptit.qlthietbi.dto.thietbi.ThietBiQrResponse;
import vn.ptit.qlthietbi.dto.thietbi.ThietBiUnitResponse;
import vn.ptit.qlthietbi.dto.thietbi.UpdateThietBiRequest;
import vn.ptit.qlthietbi.entity.MauThietBi;
import vn.ptit.qlthietbi.entity.PhongKho;
import vn.ptit.qlthietbi.entity.ThietBi;
import vn.ptit.qlthietbi.repository.ChiTietPhieuMuonRepository;
import vn.ptit.qlthietbi.repository.DanhMucThietBiRepository;
import vn.ptit.qlthietbi.repository.MauThietBiRepository;
import vn.ptit.qlthietbi.repository.PhongKhoRepository;
import vn.ptit.qlthietbi.repository.ThietBiRepository;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Tra cứu, lọc mẫu thiết bị khả dụng theo khung giờ & quản lý cá thể (U4, U14).
 */
@Service
public class ThietBiService {

    private final DanhMucThietBiRepository danhMucThietBiRepository;
    private final MauThietBiRepository mauThietBiRepository;
    private final PhongKhoRepository phongKhoRepository;
    private final ThietBiRepository thietBiRepository;
    private final ChiTietPhieuMuonRepository chiTietPhieuMuonRepository;

    public ThietBiService(DanhMucThietBiRepository danhMucThietBiRepository,
                          MauThietBiRepository mauThietBiRepository,
                          PhongKhoRepository phongKhoRepository,
                          ThietBiRepository thietBiRepository,
                          ChiTietPhieuMuonRepository chiTietPhieuMuonRepository) {
        this.danhMucThietBiRepository = danhMucThietBiRepository;
        this.mauThietBiRepository = mauThietBiRepository;
        this.phongKhoRepository = phongKhoRepository;
        this.thietBiRepository = thietBiRepository;
        this.chiTietPhieuMuonRepository = chiTietPhieuMuonRepository;
    }

    @Transactional(readOnly = true)
    public ThietBiFiltersResponse getFilters() {
        List<ThietBiFiltersResponse.DanhMucItem> danhMucs = danhMucThietBiRepository.findAll().stream()
                .map(dm -> new ThietBiFiltersResponse.DanhMucItem(dm.getId(), dm.getMaDanhMuc(), dm.getTenDanhMuc()))
                .toList();
        List<ThietBiFiltersResponse.PhongKhoItem> phongKhos = phongKhoRepository.findAll().stream()
                .map(pk -> new ThietBiFiltersResponse.PhongKhoItem(
                        pk.getId(), pk.getMaPhong(), pk.getTenPhong(), pk.getViTri()))
                .toList();
        return new ThietBiFiltersResponse(danhMucs, phongKhos);
    }

    @Transactional(readOnly = true)
    public List<AvailableMauThietBiResponse> searchAvailable(String keyword,
                                                             Long danhMucId,
                                                             Long phongKhoId,
                                                             LocalDateTime tuNgay,
                                                             LocalDateTime denNgay) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = tuNgay != null ? tuNgay : now;
        LocalDateTime end = denNgay != null ? denNgay : start.plusDays(1);

        if (!end.isAfter(start)) {
            throw new BusinessException("Thời gian trả phải lớn hơn thời gian mượn dự kiến");
        }

        List<MauThietBi> models = mauThietBiRepository.findAllWithDanhMuc();
        if (models.isEmpty()) {
            return List.of();
        }

        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        List<MauThietBi> filteredModels = models.stream()
                .filter(m -> danhMucId == null || m.getDanhMuc().getId().equals(danhMucId))
                .filter(m -> {
                    if (kw == null) return true;
                    return containsIgnoreCase(m.getTenMauTb(), kw)
                            || containsIgnoreCase(m.getMaMauTb(), kw)
                            || containsIgnoreCase(m.getHangSanXuat(), kw)
                            || containsIgnoreCase(m.getModel(), kw)
                            || containsIgnoreCase(m.getThongSoKyThuat(), kw);
                })
                .toList();

        if (filteredModels.isEmpty()) {
            return List.of();
        }

        List<Long> mauIds = filteredModels.stream().map(MauThietBi::getId).toList();
        Map<Long, List<ThietBi>> unitsByMau = thietBiRepository.findActiveByMauIds(mauIds).stream()
                .collect(Collectors.groupingBy(tb -> tb.getMauThietBi().getId()));

        List<AvailableMauThietBiResponse> results = new ArrayList<>();
        for (MauThietBi m : filteredModels) {
            List<ThietBi> allUnits = unitsByMau.getOrDefault(m.getId(), List.of());

            if (phongKhoId != null) {
                boolean hasInRoom = allUnits.stream()
                        .anyMatch(tb -> tb.getPhongKho().getId().equals(phongKhoId));
                if (!hasInRoom) {
                    continue;
                }
            }

            long modelUsable = allUnits.stream().filter(this::isUsable).count();
            long modelSanSang = allUnits.stream()
                    .filter(tb -> tb.getTrangThai() == TrangThaiThietBi.SanSang)
                    .count();
            long overlappingHeld = chiTietPhieuMuonRepository.countOverlappingByMauTbId(m.getId(), start, end, now);
            long modelAvailable = Math.max(0, modelUsable - overlappingHeld);

            long displayTotal = modelUsable;
            long displaySanSang = modelSanSang;
            long displayAvailable = modelAvailable;
            List<String> roomNames;

            if (phongKhoId != null) {
                List<ThietBi> roomUnits = allUnits.stream()
                        .filter(tb -> tb.getPhongKho().getId().equals(phongKhoId))
                        .toList();
                long roomUsable = roomUnits.stream().filter(this::isUsable).count();
                long roomSanSang = roomUnits.stream()
                        .filter(tb -> tb.getTrangThai() == TrangThaiThietBi.SanSang)
                        .count();
                displayTotal = roomUsable;
                displaySanSang = roomSanSang;
                displayAvailable = Math.min(roomUsable, modelAvailable);
                roomNames = roomUnits.stream().map(tb -> tb.getPhongKho().getTenPhong()).distinct().toList();
            } else {
                roomNames = allUnits.stream().map(tb -> tb.getPhongKho().getTenPhong()).distinct().toList();
            }

            results.add(new AvailableMauThietBiResponse(
                    m.getId(),
                    m.getMaMauTb(),
                    m.getDanhMuc().getId(),
                    m.getDanhMuc().getTenDanhMuc(),
                    m.getTenMauTb(),
                    m.getHangSanXuat(),
                    m.getModel(),
                    m.getThongSoKyThuat(),
                    m.getPhuKienKemTheo(),
                    m.getNguyenGiaMacDinh(),
                    m.getHinhAnhUrl(),
                    roomNames,
                    displayTotal,
                    displaySanSang,
                    displayAvailable
            ));
        }

        return results;
    }

    @Transactional(readOnly = true)
    public MauThietBiDetailResponse getDetail(Long id) {
        MauThietBi m = mauThietBiRepository.findByIdWithDanhMuc(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mẫu thiết bị id=" + id));

        List<MauThietBiDetailResponse.UnitSummary> units = thietBiRepository.findActiveByMauIds(List.of(m.getId()))
                .stream()
                .map(tb -> new MauThietBiDetailResponse.UnitSummary(
                        tb.getId(),
                        tb.getMaThietBi(),
                        tb.getSoSerial(),
                        tb.getMaQr(),
                        tb.getPhongKho().getTenPhong(),
                        tb.getPhongKho().getViTri(),
                        tb.getTrangThai().name()
                ))
                .toList();

        return new MauThietBiDetailResponse(
                m.getId(),
                m.getMaMauTb(),
                m.getDanhMuc().getId(),
                m.getDanhMuc().getTenDanhMuc(),
                m.getTenMauTb(),
                m.getHangSanXuat(),
                m.getModel(),
                m.getThongSoKyThuat(),
                m.getPhuKienKemTheo(),
                m.getNguyenGiaMacDinh(),
                m.getHinhAnhUrl(),
                units
        );
    }

    @Transactional(readOnly = true)
    public List<MauThietBiDetailResponse.UnitSummary> getReadyUnits(Long mauTbId) {
        return thietBiRepository.findReadyUnitsByMauTbId(mauTbId).stream()
                .map(tb -> new MauThietBiDetailResponse.UnitSummary(
                        tb.getId(),
                        tb.getMaThietBi(),
                        tb.getSoSerial(),
                        tb.getMaQr(),
                        tb.getPhongKho().getTenPhong(),
                        tb.getPhongKho().getViTri(),
                        tb.getTrangThai().name()
                ))
                .toList();
    }

    private static final Pattern MA_TB_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{3,20}$");

    @Transactional(readOnly = true)
    public List<ThietBiUnitResponse> listUnits(String keyword,
                                               Long mauTbId,
                                               Long phongKhoId,
                                               String trangThai,
                                               boolean includeDeleted) {
        TrangThaiThietBi statusFilter = null;
        if (StringUtils.hasText(trangThai) && !"ALL".equalsIgnoreCase(trangThai.trim())) {
            try {
                statusFilter = TrangThaiThietBi.valueOf(trangThai.trim());
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Trạng thái thiết bị không hợp lệ: " + trangThai);
            }
        }
        TrangThaiThietBi finalStatus = statusFilter;
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        return thietBiRepository.findAllWithDetails(includeDeleted).stream()
                .filter(tb -> mauTbId == null || tb.getMauThietBi().getId().equals(mauTbId))
                .filter(tb -> phongKhoId == null || tb.getPhongKho().getId().equals(phongKhoId))
                .filter(tb -> finalStatus == null || tb.getTrangThai() == finalStatus)
                .filter(tb -> kw == null
                        || containsIgnoreCase(tb.getMaThietBi(), kw)
                        || containsIgnoreCase(tb.getSoSerial(), kw)
                        || containsIgnoreCase(tb.getMaQr(), kw)
                        || containsIgnoreCase(tb.getMauThietBi().getTenMauTb(), kw)
                        || containsIgnoreCase(tb.getPhongKho().getTenPhong(), kw))
                .map(this::toUnitResponse)
                .toList();
    }

    @Transactional
    public ThietBiUnitResponse createUnit(CreateThietBiRequest request) {
        String maTb = request.maThietBi().trim().toUpperCase(Locale.ROOT);
        if (!MA_TB_PATTERN.matcher(maTb).matches()) {
            throw new BusinessException("Mã thiết bị chỉ được gồm chữ, số, '_', '-' (3–20 ký tự)");
        }
        String serial = request.soSerial().trim();
        String maQr = StringUtils.hasText(request.maQr())
                ? request.maQr().trim()
                : "QR-" + maTb.replace('_', '-');

        if (thietBiRepository.existsByMaThietBiIgnoreCase(maTb)) {
            throw new BusinessException("Mã thiết bị '" + maTb + "' đã tồn tại trong hệ thống");
        }
        if (thietBiRepository.existsBySoSerialIgnoreCase(serial)) {
            throw new BusinessException("Số Serial '" + serial + "' đã tồn tại trong hệ thống");
        }
        if (thietBiRepository.existsByMaQrIgnoreCase(maQr)) {
            throw new BusinessException("Mã QR '" + maQr + "' đã tồn tại trong hệ thống");
        }

        MauThietBi mau = mauThietBiRepository.findByIdWithDanhMuc(request.mauTbId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mẫu thiết bị id=" + request.mauTbId()));
        PhongKho phongKho = phongKhoRepository.findById(request.phongKhoId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng kho id=" + request.phongKhoId()));

        ThietBi tb = new ThietBi();
        tb.setMaThietBi(maTb);
        tb.setMauThietBi(mau);
        tb.setPhongKho(phongKho);
        tb.setSoSerial(serial);
        tb.setMaQr(maQr);
        tb.setNgayNhap(request.ngayNhap());
        tb.setGiaTri(request.giaTri());
        tb.setTrangThai(TrangThaiThietBi.SanSang);
        tb.setGhiChu(StringUtils.hasText(request.ghiChu()) ? request.ghiChu().trim() : null);
        tb.setDaXoa(false);
        tb.setNgayXoa(null);

        ThietBi saved = thietBiRepository.saveAndFlush(tb);
        return toUnitResponse(saved);
    }

    @Transactional
    public ThietBiUnitResponse updateUnit(Long id, UpdateThietBiRequest request) {
        ThietBi tb = thietBiRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cá thể thiết bị id=" + id));

        if (Boolean.TRUE.equals(tb.getDaXoa())) {
            throw new BusinessException("Thiết bị đã bị xóa mềm kỹ thuật, không thể chỉnh sửa");
        }

        String serial = request.soSerial().trim();
        String maQr = request.maQr().trim();
        if (thietBiRepository.existsBySoSerialIgnoreCaseAndIdNot(serial, id)) {
            throw new BusinessException("Số Serial '" + serial + "' đã thuộc cá thể thiết bị khác");
        }
        if (thietBiRepository.existsByMaQrIgnoreCaseAndIdNot(maQr, id)) {
            throw new BusinessException("Mã QR '" + maQr + "' đã thuộc cá thể thiết bị khác");
        }

        PhongKho phongKho = phongKhoRepository.findById(request.phongKhoId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng kho id=" + request.phongKhoId()));

        if (request.trangThai() != null && request.trangThai() != tb.getTrangThai()) {
            if (tb.getTrangThai() == TrangThaiThietBi.DangMuon
                    || tb.getTrangThai() == TrangThaiThietBi.DangBaoTri) {
                throw new BusinessException(
                        "Không thể đổi trạng thái thủ công khi thiết bị đang " + tb.getTrangThai().name());
            }
            if (request.trangThai() == TrangThaiThietBi.DangMuon
                    || request.trangThai() == TrangThaiThietBi.DangBaoTri) {
                throw new BusinessException(
                        "Trạng thái DangMuon / DangBaoTri chỉ được cập nhật qua quy trình Xuất kho hoặc Lập phiếu bảo trì");
            }
            tb.setTrangThai(request.trangThai());
        }

        tb.setPhongKho(phongKho);
        tb.setSoSerial(serial);
        tb.setMaQr(maQr);
        tb.setNgayNhap(request.ngayNhap());
        tb.setGiaTri(request.giaTri());
        tb.setGhiChu(StringUtils.hasText(request.ghiChu()) ? request.ghiChu().trim() : null);

        ThietBi saved = thietBiRepository.saveAndFlush(tb);
        return toUnitResponse(saved);
    }

    @Transactional
    public ThietBiUnitResponse softDeleteUnit(Long id) {
        ThietBi tb = thietBiRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cá thể thiết bị id=" + id));

        if (Boolean.TRUE.equals(tb.getDaXoa())) {
            throw new BusinessException("Thiết bị này đã được xóa mềm trước đó");
        }
        if (tb.getTrangThai() == TrangThaiThietBi.DangMuon
                || tb.getTrangThai() == TrangThaiThietBi.DangBaoTri) {
            throw new BusinessException(
                    "Không thể xóa mềm thiết bị đang được mượn hoặc đang bảo trì");
        }

        tb.setDaXoa(true);
        tb.setNgayXoa(LocalDateTime.now().withNano(0));
        ThietBi saved = thietBiRepository.saveAndFlush(tb);
        return toUnitResponse(saved);
    }

    @Transactional(readOnly = true)
    public ThietBiQrResponse generateQrSticker(Long id) {
        ThietBi tb = thietBiRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy cá thể thiết bị id=" + id));
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = writer.encode(tb.getMaQr(), BarcodeFormat.QR_CODE, 260, 260, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            String dataUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
            return new ThietBiQrResponse(
                    tb.getId(),
                    tb.getMaThietBi(),
                    tb.getMauThietBi().getTenMauTb(),
                    tb.getSoSerial(),
                    tb.getMaQr(),
                    tb.getPhongKho().getTenPhong(),
                    tb.getTrangThai().name(),
                    dataUri
            );
        } catch (Exception ex) {
            throw new BusinessException("Không thể sinh mã QR cho thiết bị: " + ex.getMessage());
        }
    }

    private ThietBiUnitResponse toUnitResponse(ThietBi tb) {
        return new ThietBiUnitResponse(
                tb.getId(),
                tb.getMaThietBi(),
                tb.getMauThietBi().getId(),
                tb.getMauThietBi().getMaMauTb(),
                tb.getMauThietBi().getTenMauTb(),
                tb.getPhongKho().getId(),
                tb.getPhongKho().getTenPhong(),
                tb.getPhongKho().getViTri(),
                tb.getSoSerial(),
                tb.getMaQr(),
                tb.getNgayNhap(),
                tb.getGiaTri(),
                tb.getTrangThai().name(),
                tb.getGhiChu(),
                Boolean.TRUE.equals(tb.getDaXoa()),
                tb.getNgayXoa()
        );
    }

    private boolean isUsable(ThietBi tb) {
        return tb.getTrangThai() == TrangThaiThietBi.SanSang
                || tb.getTrangThai() == TrangThaiThietBi.DangMuon;
    }

    private boolean containsIgnoreCase(String value, String kwLower) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(kwLower);
    }
}
