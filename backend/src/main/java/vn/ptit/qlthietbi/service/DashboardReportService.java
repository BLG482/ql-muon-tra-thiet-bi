package vn.ptit.qlthietbi.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.ptit.qlthietbi.common.enums.TrangThaiPhieuMuon;
import vn.ptit.qlthietbi.common.enums.TrangThaiThietBi;
import vn.ptit.qlthietbi.common.exception.BusinessException;
import vn.ptit.qlthietbi.dto.admin.CategoryStockItem;
import vn.ptit.qlthietbi.dto.admin.DashboardKpiResponse;
import vn.ptit.qlthietbi.dto.admin.MonthlyLoanStat;
import vn.ptit.qlthietbi.dto.admin.RecentAlertItem;
import vn.ptit.qlthietbi.dto.admin.StatusCountItem;
import vn.ptit.qlthietbi.dto.admin.TopModelBorrowItem;
import vn.ptit.qlthietbi.entity.ChiTietPhieuMuon;
import vn.ptit.qlthietbi.entity.DanhMucThietBi;
import vn.ptit.qlthietbi.entity.PhieuMuon;
import vn.ptit.qlthietbi.entity.PhieuViPham;
import vn.ptit.qlthietbi.entity.TaiKhoan;
import vn.ptit.qlthietbi.entity.ThietBi;
import vn.ptit.qlthietbi.repository.ChiTietPhieuMuonRepository;
import vn.ptit.qlthietbi.repository.DanhMucThietBiRepository;
import vn.ptit.qlthietbi.repository.PhieuMuonRepository;
import vn.ptit.qlthietbi.repository.PhieuViPhamRepository;
import vn.ptit.qlthietbi.repository.TaiKhoanRepository;
import vn.ptit.qlthietbi.repository.ThietBiRepository;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * U20 — Thống kê Dashboard KPI & Xuất báo cáo tổng hợp Excel / PDF.
 */
@Service
public class DashboardReportService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final Map<TrangThaiThietBi, String> UNIT_STATUS_LABELS = new EnumMap<>(TrangThaiThietBi.class);
    static {
        UNIT_STATUS_LABELS.put(TrangThaiThietBi.SanSang, "Sẵn sàng");
        UNIT_STATUS_LABELS.put(TrangThaiThietBi.DangMuon, "Đang mượn");
        UNIT_STATUS_LABELS.put(TrangThaiThietBi.HongChoBaoTri, "Hỏng chờ bảo trì");
        UNIT_STATUS_LABELS.put(TrangThaiThietBi.DangBaoTri, "Đang bảo trì");
        UNIT_STATUS_LABELS.put(TrangThaiThietBi.DaThanhLy, "Đã thanh lý");
        UNIT_STATUS_LABELS.put(TrangThaiThietBi.DaMat, "Đã mất");
    }

    private final ThietBiRepository thietBiRepository;
    private final DanhMucThietBiRepository danhMucRepository;
    private final PhieuMuonRepository phieuMuonRepository;
    private final ChiTietPhieuMuonRepository chiTietPhieuMuonRepository;
    private final PhieuViPhamRepository phieuViPhamRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    public DashboardReportService(ThietBiRepository thietBiRepository,
                                  DanhMucThietBiRepository danhMucRepository,
                                  PhieuMuonRepository phieuMuonRepository,
                                  ChiTietPhieuMuonRepository chiTietPhieuMuonRepository,
                                  PhieuViPhamRepository phieuViPhamRepository,
                                  TaiKhoanRepository taiKhoanRepository) {
        this.thietBiRepository = thietBiRepository;
        this.danhMucRepository = danhMucRepository;
        this.phieuMuonRepository = phieuMuonRepository;
        this.chiTietPhieuMuonRepository = chiTietPhieuMuonRepository;
        this.phieuViPhamRepository = phieuViPhamRepository;
        this.taiKhoanRepository = taiKhoanRepository;
    }

    @Transactional(readOnly = true)
    public DashboardKpiResponse getDashboardKpi(LocalDate tuNgay, LocalDate denNgay) {
        validateDateRange(tuNgay, denNgay);
        ReportSnapshot snap = buildSnapshot(tuNgay, denNgay);
        return snap.kpi();
    }

    @Transactional(readOnly = true)
    public byte[] exportReportExcel(LocalDate tuNgay, LocalDate denNgay) {
        validateDateRange(tuNgay, denNgay);
        ReportSnapshot snap = buildSnapshot(tuNgay, denNgay);
        DashboardKpiResponse kpi = snap.kpi();

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle boldStyle = wb.createCellStyle();
            org.apache.poi.ss.usermodel.Font boldFont = wb.createFont();
            boldFont.setBold(true);
            boldStyle.setFont(boldFont);

            CellStyle moneyStyle = wb.createCellStyle();
            DataFormat df = wb.createDataFormat();
            moneyStyle.setDataFormat(df.getFormat("#,##0"));

            // Sheet 1: TongQuanKPI
            Sheet s1 = wb.createSheet("TongQuanKPI");
            Row titleRow = s1.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("BÁO CÁO TỔNG QUAN KHO & KPI — HỆ THỐNG QUẢN LÝ THIẾT BỊ PTIT");
            titleCell.setCellStyle(boldStyle);

            Row metaRow = s1.createRow(1);
            metaRow.createCell(0).setCellValue("Kỳ báo cáo:");
            metaRow.createCell(1).setCellValue(formatRangeLabel(tuNgay, denNgay));
            Row timeRow = s1.createRow(2);
            timeRow.createCell(0).setCellValue("Thời điểm xuất:");
            timeRow.createCell(1).setCellValue(LocalDateTime.now().format(DT_FMT));

            Row hdr1 = s1.createRow(4);
            createHeaderCell(hdr1, 0, "Chỉ tiêu KPI", boldStyle);
            createHeaderCell(hdr1, 1, "Giá trị", boldStyle);

            Object[][] kpiRows = {
                    {"Tổng số thiết bị hoạt động", kpi.tongThietBi()},
                    {"Thiết bị sẵn sàng", kpi.thietBiSanSang()},
                    {"Thiết bị đang cho mượn", kpi.thietBiDangMuon()},
                    {"Thiết bị hỏng / đang bảo trì", kpi.thietBiCanXuLy()},
                    {"Tổng giá trị kho còn sử dụng (VNĐ)", kpi.tongGiaTriKho()},
                    {"Phiếu mượn chờ duyệt", kpi.phieuChoDuyet()},
                    {"Phiếu đang mượn", kpi.phieuDangMuon()},
                    {"Phiếu quá hạn trả", kpi.phieuQuaHan()},
                    {"Biên bản vi phạm chưa thanh toán", kpi.viPhamChuaThanhToan()},
                    {"Tổng tiền phạt chưa thu (VNĐ)", kpi.tongTienPhatChuaThu()},
                    {"Tổng tiền phạt đã thu (VNĐ)", kpi.tongTienPhatDaThu()},
                    {"Tổng tài khoản đang hoạt động", kpi.tongNguoiDungHoatDong()},
            };
            for (int i = 0; i < kpiRows.length; i++) {
                Row r = s1.createRow(5 + i);
                r.createCell(0).setCellValue((String) kpiRows[i][0]);
                Cell vCell = r.createCell(1);
                Object v = kpiRows[i][1];
                if (v instanceof BigDecimal bd) {
                    vCell.setCellValue(bd.doubleValue());
                    vCell.setCellStyle(moneyStyle);
                } else {
                    vCell.setCellValue(((Number) v).doubleValue());
                }
            }
            s1.setColumnWidth(0, 40 * 256);
            s1.setColumnWidth(1, 24 * 256);

            // Sheet 2: TonKhoTheoDanhMuc
            Sheet s2 = wb.createSheet("TonKhoTheoDanhMuc");
            String[] s2Headers = {"Mã danh mục", "Tên danh mục", "Tổng SL", "Sẵn sàng", "Đang mượn", "Hỏng / Bảo trì", "Tổng giá trị (VNĐ)"};
            Row h2 = s2.createRow(0);
            for (int i = 0; i < s2Headers.length; i++) {
                createHeaderCell(h2, i, s2Headers[i], boldStyle);
            }
            int r2 = 1;
            for (CategoryStockItem item : kpi.tonKhoTheoDanhMuc()) {
                Row row = s2.createRow(r2++);
                row.createCell(0).setCellValue(item.maDanhMuc());
                row.createCell(1).setCellValue(item.tenDanhMuc());
                row.createCell(2).setCellValue(item.tongSoLuong());
                row.createCell(3).setCellValue(item.sanSang());
                row.createCell(4).setCellValue(item.dangMuon());
                row.createCell(5).setCellValue(item.hongBaoTri());
                Cell gv = row.createCell(6);
                gv.setCellValue(item.tongGiaTri().doubleValue());
                gv.setCellStyle(moneyStyle);
            }
            int[] s2Widths = {16, 30, 12, 12, 14, 16, 22};
            for (int i = 0; i < s2Widths.length; i++) s2.setColumnWidth(i, s2Widths[i] * 256);

            // Sheet 3: PhieuMuon
            Sheet s3 = wb.createSheet("PhieuMuon");
            String[] s3Headers = {"Mã phiếu", "Người mượn", "Ngày tạo", "Nhận dự kiến", "Hạn trả", "Trạng thái", "Mục đích sử dụng"};
            Row h3 = s3.createRow(0);
            for (int i = 0; i < s3Headers.length; i++) createHeaderCell(h3, i, s3Headers[i], boldStyle);
            int r3 = 1;
            for (PhieuMuon pm : snap.filteredLoans()) {
                Row row = s3.createRow(r3++);
                row.createCell(0).setCellValue(pm.getMaPhieu());
                row.createCell(1).setCellValue(pm.getNguoiMuon().getHoTen() + " (" + pm.getNguoiMuon().getMaNguoiDung() + ")");
                row.createCell(2).setCellValue(pm.getNgayTao() != null ? pm.getNgayTao().format(DT_FMT) : "");
                row.createCell(3).setCellValue(pm.getNgayMuonDuKien() != null ? pm.getNgayMuonDuKien().format(DT_FMT) : "");
                row.createCell(4).setCellValue(pm.getHanTra() != null ? pm.getHanTra().format(DT_FMT) : "");
                boolean awaitingPayment = pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DangMuon
                        && !snap.outstandingLoanIds().contains(pm.getId());
                row.createCell(5).setCellValue(awaitingPayment ? "Chờ thanh toán" : loanStatusLabel(pm.getTrangThaiPhieu()));
                row.createCell(6).setCellValue(pm.getMucDichSuDung() != null ? pm.getMucDichSuDung() : "");
            }
            int[] s3Widths = {16, 30, 18, 18, 18, 16, 36};
            for (int i = 0; i < s3Widths.length; i++) s3.setColumnWidth(i, s3Widths[i] * 256);

            // Sheet 4: ViPhamPhat
            Sheet s4 = wb.createSheet("ViPhamPhat");
            String[] s4Headers = {"Mã vi phạm", "Mã phiếu", "Người mượn", "Loại", "Số ngày trễ", "Tổng tiền phạt (VNĐ)", "Trạng thái thanh toán", "Ngày lập", "Mô tả"};
            Row h4 = s4.createRow(0);
            for (int i = 0; i < s4Headers.length; i++) createHeaderCell(h4, i, s4Headers[i], boldStyle);
            int r4 = 1;
            for (PhieuViPham vp : snap.filteredViolations()) {
                Row row = s4.createRow(r4++);
                row.createCell(0).setCellValue(vp.getMaViPham());
                row.createCell(1).setCellValue(vp.getPhieuMuon().getMaPhieu());
                row.createCell(2).setCellValue(vp.getPhieuMuon().getNguoiMuon().getHoTen());
                row.createCell(3).setCellValue(vp.getLoaiViPham().name());
                row.createCell(4).setCellValue(vp.getSoNgayTre() != null ? vp.getSoNgayTre() : 0);
                Cell tv = row.createCell(5);
                BigDecimal total = vp.getTongTienPhat() != null ? vp.getTongTienPhat()
                        : safe(vp.getTienPhatTre()).add(safe(vp.getChiPhiDenBu()));
                tv.setCellValue(total.doubleValue());
                tv.setCellStyle(moneyStyle);
                row.createCell(6).setCellValue(Boolean.TRUE.equals(vp.getDaThanhToan()) ? "Đã thanh toán" : "Chưa thanh toán");
                row.createCell(7).setCellValue(vp.getNgayLap() != null ? vp.getNgayLap().format(DT_FMT) : "");
                row.createCell(8).setCellValue(vp.getMoTa() != null ? vp.getMoTa() : "");
            }
            int[] s4Widths = {16, 16, 24, 14, 12, 20, 20, 18, 36};
            for (int i = 0; i < s4Widths.length; i++) s4.setColumnWidth(i, s4Widths[i] * 256);

            wb.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Không thể xuất báo cáo Excel: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportReportPdf(LocalDate tuNgay, LocalDate denNgay) {
        validateDateRange(tuNgay, denNgay);
        ReportSnapshot snap = buildSnapshot(tuNgay, denNgay);
        DashboardKpiResponse kpi = snap.kpi();

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 40, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            BaseFont bfRegular = loadUnicodeFont(false);
            BaseFont bfBold = loadUnicodeFont(true);
            Font fTitle = new Font(bfBold, 14, Font.NORMAL, new Color(29, 33, 38));
            Font fSub = new Font(bfRegular, 10, Font.NORMAL, new Color(92, 99, 112));
            Font fSection = new Font(bfBold, 11, Font.NORMAL, new Color(200, 16, 46));
            Font fHeader = new Font(bfBold, 9, Font.NORMAL, new Color(29, 33, 38));
            Font fBody = new Font(bfRegular, 9, Font.NORMAL, new Color(29, 33, 38));

            Paragraph org = new Paragraph("HỌC VIỆN CÔNG NGHỆ BƯU CHÍNH VIỄN THÔNG — PHÒNG QUẢN TRỊ THIẾT BỊ", fSub);
            org.setAlignment(Element.ALIGN_CENTER);
            doc.add(org);

            Paragraph title = new Paragraph("BÁO CÁO TỔNG QUAN KHO & KPI MƯỢN TRẢ", fTitle);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingBefore(4);
            doc.add(title);

            Paragraph meta = new Paragraph(
                    "Kỳ báo cáo: " + formatRangeLabel(tuNgay, denNgay) + "   |   Xuất lúc: " + LocalDateTime.now().format(DT_FMT),
                    fSub);
            meta.setAlignment(Element.ALIGN_CENTER);
            meta.setSpacingAfter(14);
            doc.add(meta);

            // Section 1: KPI summary
            doc.add(sectionTitle("1. CHỈ SỐ TỔNG QUAN (KPI)", fSection));
            PdfPTable kpiTbl = new PdfPTable(new float[]{3f, 1.5f, 3f, 1.5f});
            kpiTbl.setWidthPercentage(100);
            kpiTbl.setSpacingAfter(12);
            addKvRow(kpiTbl, "Tổng thiết bị kho", String.valueOf(kpi.tongThietBi()),
                    "Thiết bị sẵn sàng", String.valueOf(kpi.thietBiSanSang()), fHeader, fBody);
            addKvRow(kpiTbl, "Đang cho mượn", String.valueOf(kpi.thietBiDangMuon()),
                    "Hỏng / Đang bảo trì", String.valueOf(kpi.thietBiCanXuLy()), fHeader, fBody);
            addKvRow(kpiTbl, "Phiếu chờ duyệt", String.valueOf(kpi.phieuChoDuyet()),
                    "Phiếu quá hạn trả", String.valueOf(kpi.phieuQuaHan()), fHeader, fBody);
            addKvRow(kpiTbl, "Vi phạm chưa thanh toán", String.valueOf(kpi.viPhamChuaThanhToan()),
                    "Tiền phạt chưa thu", formatVnd(kpi.tongTienPhatChuaThu()), fHeader, fBody);
            addKvRow(kpiTbl, "Tiền phạt đã thu", formatVnd(kpi.tongTienPhatDaThu()),
                    "Tổng giá trị kho", formatVnd(kpi.tongGiaTriKho()), fHeader, fBody);
            doc.add(kpiTbl);

            // Section 2: Status breakdown
            doc.add(sectionTitle("2. CƠ CẤU TÌNH TRẠNG THIẾT BỊ", fSection));
            PdfPTable stTbl = new PdfPTable(new float[]{4f, 1.5f, 1.5f});
            stTbl.setWidthPercentage(100);
            stTbl.setSpacingAfter(12);
            addHeaderCells(stTbl, new String[]{"Trạng thái", "Số lượng", "Tỷ lệ (%)"}, fHeader);
            long denom = Math.max(1, kpi.tongThietBi());
            for (StatusCountItem sc : kpi.tinhTrangThietBi()) {
                double pct = (sc.soLuong() * 100.0) / denom;
                addDataRow(stTbl, new String[]{
                        sc.nhan(),
                        String.valueOf(sc.soLuong()),
                        String.format(Locale.US, "%.1f%%", pct)
                }, fBody);
            }
            doc.add(stTbl);

            // Section 3: Category stock
            doc.add(sectionTitle("3. TỒN KHO THEO DANH MỤC", fSection));
            PdfPTable catTbl = new PdfPTable(new float[]{1.5f, 3f, 1f, 1f, 1f, 1.2f, 2f});
            catTbl.setWidthPercentage(100);
            catTbl.setSpacingAfter(12);
            addHeaderCells(catTbl, new String[]{"Mã DM", "Tên danh mục", "Tổng", "Sẵn", "Mượn", "Hỏng/BT", "Giá trị"}, fHeader);
            for (CategoryStockItem c : kpi.tonKhoTheoDanhMuc()) {
                addDataRow(catTbl, new String[]{
                        c.maDanhMuc(),
                        c.tenDanhMuc(),
                        String.valueOf(c.tongSoLuong()),
                        String.valueOf(c.sanSang()),
                        String.valueOf(c.dangMuon()),
                        String.valueOf(c.hongBaoTri()),
                        formatVnd(c.tongGiaTri())
                }, fBody);
            }
            doc.add(catTbl);

            // Section 4: Recent alerts
            doc.add(sectionTitle("4. CẢNH BÁO QUÁ HẠN & VI PHẠM GẦN ĐÂY", fSection));
            if (kpi.canhBaoGanDay().isEmpty()) {
                Paragraph empty = new Paragraph("Hiện không có phiếu quá hạn hoặc biên bản vi phạm chưa thanh toán.", fSub);
                empty.setSpacingAfter(8);
                doc.add(empty);
            } else {
                PdfPTable alertTbl = new PdfPTable(new float[]{1.4f, 1.6f, 2.2f, 3.2f, 1.6f});
                alertTbl.setWidthPercentage(100);
                addHeaderCells(alertTbl, new String[]{"Loại", "Mã", "Người liên quan", "Mô tả", "Số tiền"}, fHeader);
                for (RecentAlertItem a : kpi.canhBaoGanDay()) {
                    addDataRow(alertTbl, new String[]{
                            "QuaHan".equals(a.loai()) ? "Quá hạn" : "Vi phạm",
                            a.maThamChieu(),
                            a.nguoiLienQuan(),
                            a.moTa(),
                            a.soTien() != null ? formatVnd(a.soTien()) : "—"
                    }, fBody);
                }
                doc.add(alertTbl);
            }

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Không thể xuất báo cáo PDF: " + ex.getMessage());
        }
    }

    private ReportSnapshot buildSnapshot(LocalDate tuNgay, LocalDate denNgay) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDt = tuNgay != null ? tuNgay.atStartOfDay() : null;
        LocalDateTime endDt = denNgay != null ? denNgay.atTime(LocalTime.MAX) : null;

        List<ThietBi> units = thietBiRepository.findAllWithDetails(false);
        List<DanhMucThietBi> categories = danhMucRepository.findAll();

        long tongThietBi = units.size();
        long sanSang = 0;
        long dangMuon = 0;
        long canXuLy = 0;
        BigDecimal tongGiaTriKho = BigDecimal.ZERO;

        Map<TrangThaiThietBi, Long> statusCounts = new EnumMap<>(TrangThaiThietBi.class);
        for (TrangThaiThietBi st : TrangThaiThietBi.values()) statusCounts.put(st, 0L);

        Map<Long, long[]> catCounters = new HashMap<>(); // [tong, sanSang, dangMuon, hongBaoTri]
        Map<Long, BigDecimal> catValues = new HashMap<>();

        for (ThietBi tb : units) {
            TrangThaiThietBi st = tb.getTrangThai();
            statusCounts.put(st, statusCounts.getOrDefault(st, 0L) + 1L);
            if (st == TrangThaiThietBi.SanSang) sanSang++;
            else if (st == TrangThaiThietBi.DangMuon) dangMuon++;
            else if (st == TrangThaiThietBi.HongChoBaoTri || st == TrangThaiThietBi.DangBaoTri) canXuLy++;

            BigDecimal val = safe(tb.getGiaTri());
            boolean usableAsset = st != TrangThaiThietBi.DaThanhLy && st != TrangThaiThietBi.DaMat;
            if (usableAsset) {
                tongGiaTriKho = tongGiaTriKho.add(val);
            }

            Long dmId = tb.getMauThietBi().getDanhMuc().getId();
            long[] arr = catCounters.computeIfAbsent(dmId, k -> new long[4]);
            arr[0]++;
            if (st == TrangThaiThietBi.SanSang) arr[1]++;
            else if (st == TrangThaiThietBi.DangMuon) arr[2]++;
            else if (st == TrangThaiThietBi.HongChoBaoTri || st == TrangThaiThietBi.DangBaoTri) arr[3]++;

            if (usableAsset) {
                catValues.put(dmId, catValues.getOrDefault(dmId, BigDecimal.ZERO).add(val));
            }
        }

        List<StatusCountItem> tinhTrangList = new ArrayList<>();
        for (TrangThaiThietBi st : TrangThaiThietBi.values()) {
            tinhTrangList.add(new StatusCountItem(st.name(), UNIT_STATUS_LABELS.get(st), statusCounts.getOrDefault(st, 0L)));
        }

        List<CategoryStockItem> tonKhoList = new ArrayList<>();
        for (DanhMucThietBi dm : categories) {
            long[] arr = catCounters.getOrDefault(dm.getId(), new long[4]);
            tonKhoList.add(new CategoryStockItem(
                    dm.getMaDanhMuc(),
                    dm.getTenDanhMuc(),
                    arr[0], arr[1], arr[2], arr[3],
                    catValues.getOrDefault(dm.getId(), BigDecimal.ZERO)
            ));
        }

        List<PhieuMuon> allLoans = phieuMuonRepository.findAllWithUsersOrderByNgayTaoDesc();
        Set<Long> outstandingLoanIds = phieuMuonRepository.findOutstandingLoanIds();
        List<PhieuMuon> filteredLoans = allLoans.stream()
                .filter(pm -> inRange(pm.getNgayTao(), startDt, endDt))
                .toList();

        List<PhieuViPham> allViolations = phieuViPhamRepository.findAllWithDetails(null, null);
        List<PhieuViPham> filteredViolations = allViolations.stream()
                .filter(vp -> inRange(vp.getNgayLap(), startDt, endDt))
                .toList();

        Set<Long> violatedLoanIds = new HashSet<>();
        long vpChuaThanhToan = 0;
        BigDecimal phatChuaThu = BigDecimal.ZERO;
        BigDecimal phatDaThu = BigDecimal.ZERO;
        for (PhieuViPham vp : filteredViolations) {
            violatedLoanIds.add(vp.getPhieuMuon().getId());
            BigDecimal total = vp.getTongTienPhat() != null
                    ? vp.getTongTienPhat()
                    : safe(vp.getTienPhatTre()).add(safe(vp.getChiPhiDenBu()));
            if (Boolean.TRUE.equals(vp.getDaThanhToan())) {
                phatDaThu = phatDaThu.add(total);
            } else {
                vpChuaThanhToan++;
                phatChuaThu = phatChuaThu.add(total);
            }
        }

        long phieuChoDuyet = 0;
        long phieuDangMuon = 0;
        long phieuQuaHan = 0;
        for (PhieuMuon pm : filteredLoans) {
            if (pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.ChoDuyet) phieuChoDuyet++;
            else if (outstandingLoanIds.contains(pm.getId())) {
                phieuDangMuon++;
                if (pm.getHanTra() != null && pm.getHanTra().isBefore(now)) phieuQuaHan++;
            }
        }

        // 6-month trend ending at denNgay's month (or current month)
        YearMonth anchor = denNgay != null ? YearMonth.from(denNgay) : YearMonth.now();
        Map<YearMonth, long[]> monthlyMap = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            monthlyMap.put(anchor.minusMonths(i), new long[3]); // [tong, hoanThanh, quaHanHoacViPham]
        }
        for (PhieuMuon pm : allLoans) {
            if (pm.getNgayTao() == null) continue;
            YearMonth ym = YearMonth.from(pm.getNgayTao());
            long[] arr = monthlyMap.get(ym);
            if (arr == null) continue;
            arr[0]++;
            if (pm.getTrangThaiPhieu() == TrangThaiPhieuMuon.DaHoanThanh) arr[1]++;
            boolean isOverdue = outstandingLoanIds.contains(pm.getId())
                    && pm.getHanTra() != null && pm.getHanTra().isBefore(now);
            if (isOverdue || violatedLoanIds.contains(pm.getId())) arr[2]++;
        }
        List<MonthlyLoanStat> monthlyStats = monthlyMap.entrySet().stream()
                .map(e -> new MonthlyLoanStat(e.getKey().format(MONTH_FMT), e.getValue()[0], e.getValue()[1], e.getValue()[2]))
                .toList();

        // Top 5 borrowed models (exclude TuChoi / DaHuy)
        List<Long> activeLoanIds = filteredLoans.stream()
                .filter(pm -> pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.TuChoi
                        && pm.getTrangThaiPhieu() != TrangThaiPhieuMuon.DaHuy)
                .map(PhieuMuon::getId)
                .toList();

        Map<Long, String[]> modelMeta = new HashMap<>(); // [maMau, tenMau, tenDanhMuc]
        Map<Long, Long> modelCounts = new HashMap<>();
        if (!activeLoanIds.isEmpty()) {
            List<ChiTietPhieuMuon> details = chiTietPhieuMuonRepository.findByPhieuMuonIdInWithDetails(activeLoanIds);
            Map<Long, String> dmNameMap = new HashMap<>();
            for (DanhMucThietBi dm : categories) dmNameMap.put(dm.getId(), dm.getTenDanhMuc());

            for (ChiTietPhieuMuon ct : details) {
                Long mauId = ct.getMauThietBi().getId();
                modelCounts.put(mauId, modelCounts.getOrDefault(mauId, 0L) + 1L);
                if (!modelMeta.containsKey(mauId)) {
                    String dmName = ct.getMauThietBi().getDanhMuc() != null
                            ? dmNameMap.getOrDefault(ct.getMauThietBi().getDanhMuc().getId(), "—")
                            : "—";
                    modelMeta.put(mauId, new String[]{
                            ct.getMauThietBi().getMaMauTb(),
                            ct.getMauThietBi().getTenMauTb(),
                            dmName
                    });
                }
            }
        }
        List<TopModelBorrowItem> topModels = modelCounts.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> {
                    String[] m = modelMeta.get(e.getKey());
                    return new TopModelBorrowItem(m[0], m[1], m[2], e.getValue());
                })
                .toList();

        // Recent alerts (overdue loans + unpaid violations)
        List<RecentAlertItem> alerts = new ArrayList<>();
        for (PhieuMuon pm : filteredLoans) {
            if (outstandingLoanIds.contains(pm.getId())
                    && pm.getHanTra() != null && pm.getHanTra().isBefore(now)) {
                alerts.add(new RecentAlertItem(
                        "QuaHan",
                        pm.getMaPhieu(),
                        pm.getNguoiMuon().getHoTen(),
                        "Quá hạn trả (hạn " + pm.getHanTra().format(DT_FMT) + ")",
                        null,
                        pm.getHanTra()
                ));
            }
        }
        for (PhieuViPham vp : filteredViolations) {
            if (!Boolean.TRUE.equals(vp.getDaThanhToan())) {
                BigDecimal total = vp.getTongTienPhat() != null
                        ? vp.getTongTienPhat()
                        : safe(vp.getTienPhatTre()).add(safe(vp.getChiPhiDenBu()));
                alerts.add(new RecentAlertItem(
                        "ViPham",
                        vp.getMaViPham(),
                        vp.getPhieuMuon().getNguoiMuon().getHoTen(),
                        vp.getMoTa(),
                        total,
                        vp.getNgayLap()
                ));
            }
        }
        alerts.sort(Comparator.comparing(
                RecentAlertItem::thoiGian, Comparator.nullsLast(Comparator.reverseOrder())));
        if (alerts.size() > 8) alerts = alerts.subList(0, 8);

        long activeUsers = taiKhoanRepository.findAllWithDetails().stream()
                .filter(tk -> Boolean.TRUE.equals(tk.getTrangThai()) && !Boolean.TRUE.equals(tk.getNguoiDung().getDaXoa()))
                .count();

        DashboardKpiResponse kpi = new DashboardKpiResponse(
                tongThietBi, sanSang, dangMuon, canXuLy,
                phieuChoDuyet, phieuDangMuon, phieuQuaHan,
                vpChuaThanhToan, phatChuaThu, phatDaThu,
                tongGiaTriKho, activeUsers,
                monthlyStats, tinhTrangList, tonKhoList, topModels, alerts
        );
        return new ReportSnapshot(kpi, filteredLoans, filteredViolations, outstandingLoanIds);
    }

    private void validateDateRange(LocalDate tuNgay, LocalDate denNgay) {
        if (tuNgay != null && denNgay != null && denNgay.isBefore(tuNgay)) {
            throw new BusinessException("Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.");
        }
    }

    private boolean inRange(LocalDateTime dt, LocalDateTime start, LocalDateTime end) {
        if (dt == null) return start == null && end == null;
        if (start != null && dt.isBefore(start)) return false;
        return end == null || !dt.isAfter(end);
    }

    private BigDecimal safe(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private String formatRangeLabel(LocalDate tuNgay, LocalDate denNgay) {
        if (tuNgay == null && denNgay == null) return "Toàn thời gian";
        if (tuNgay != null && denNgay != null) return tuNgay.format(DATE_FMT) + " – " + denNgay.format(DATE_FMT);
        if (tuNgay != null) return "Từ " + tuNgay.format(DATE_FMT);
        return "Đến " + denNgay.format(DATE_FMT);
    }

    private String formatVnd(BigDecimal amount) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.of("vi", "VN"));
        sym.setGroupingSeparator('.');
        DecimalFormat fmt = new DecimalFormat("#,##0", sym);
        return fmt.format(safe(amount)) + " ₫";
    }

    private String loanStatusLabel(TrangThaiPhieuMuon st) {
        return switch (st) {
            case ChoDuyet -> "Chờ duyệt";
            case DaDuyet -> "Đã duyệt";
            case DangMuon -> "Đang mượn";
            case DaHoanThanh -> "Đã hoàn thành";
            case TuChoi -> "Từ chối";
            case DaHuy -> "Đã hủy";
        };
    }

    private void createHeaderCell(Row row, int col, String text, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(text);
        cell.setCellStyle(style);
    }

    private BaseFont loadUnicodeFont(boolean bold) throws Exception {
        String[] candidates = bold
                ? new String[]{
                        "C:\\Windows\\Fonts\\timesbd.ttf",
                        "C:\\Windows\\Fonts\\arialbd.ttf",
                        "/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf",
                        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
                }
                : new String[]{
                        "C:\\Windows\\Fonts\\times.ttf",
                        "C:\\Windows\\Fonts\\arial.ttf",
                        "/usr/share/fonts/truetype/liberation/LiberationSerif-Regular.ttf",
                        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
                };
        for (String path : candidates) {
            if (Files.exists(Path.of(path))) {
                return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            }
        }
        return BaseFont.createFont(bold ? BaseFont.HELVETICA_BOLD : BaseFont.HELVETICA,
                BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
    }

    private Paragraph sectionTitle(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(6);
        p.setSpacingAfter(4);
        return p;
    }

    private void addHeaderCells(PdfPTable table, String[] headers, Font font) {
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, font));
            cell.setBackgroundColor(new Color(243, 244, 246));
            cell.setBorderColor(new Color(216, 220, 227));
            cell.setPadding(5);
            table.addCell(cell);
        }
    }

    private void addDataRow(PdfPTable table, String[] values, Font font) {
        for (String v : values) {
            PdfPCell cell = new PdfPCell(new Phrase(v != null ? v : "", font));
            cell.setBorderColor(new Color(216, 220, 227));
            cell.setPadding(4);
            table.addCell(cell);
        }
    }

    private void addKvRow(PdfPTable table, String k1, String v1, String k2, String v2, Font fKey, Font fVal) {
        PdfPCell c1 = new PdfPCell(new Phrase(k1, fKey));
        c1.setBackgroundColor(new Color(249, 250, 251));
        c1.setBorderColor(new Color(216, 220, 227));
        c1.setPadding(5);
        PdfPCell c2 = new PdfPCell(new Phrase(v1, fVal));
        c2.setBorderColor(new Color(216, 220, 227));
        c2.setPadding(5);
        PdfPCell c3 = new PdfPCell(new Phrase(k2, fKey));
        c3.setBackgroundColor(new Color(249, 250, 251));
        c3.setBorderColor(new Color(216, 220, 227));
        c3.setPadding(5);
        PdfPCell c4 = new PdfPCell(new Phrase(v2, fVal));
        c4.setBorderColor(new Color(216, 220, 227));
        c4.setPadding(5);
        table.addCell(c1);
        table.addCell(c2);
        table.addCell(c3);
        table.addCell(c4);
    }

    private record ReportSnapshot(
            DashboardKpiResponse kpi,
            List<PhieuMuon> filteredLoans,
            List<PhieuViPham> filteredViolations,
            Set<Long> outstandingLoanIds
    ) {
    }
}
