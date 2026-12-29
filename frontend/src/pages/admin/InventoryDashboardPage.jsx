import { useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  AlertTriangle,
  Boxes,
  Check,
  Clock,
  Copy,
  Download,
  FileSpreadsheet,
  FileText,
  Loader2,
  PackageCheck,
  RefreshCw,
  Sparkles,
  Wallet,
  X,
} from 'lucide-react';
import { quanTriApi } from '../../api/quanTriApi';
import { aiApi } from '../../api/aiApi';
import { formatCurrencyVND, formatDateTimeVN } from '../../utils/formatters';

const STATUS_CHART_COLORS = {
  SanSang: '#059669',
  DangMuon: '#2563EB',
  HongChoBaoTri: '#D97706',
  DangBaoTri: '#7C3AED',
  DaThanhLy: '#6B7280',
  DaMat: '#C8102E',
};

export default function InventoryDashboardPage() {
  const [kpi, setKpi] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [tuNgay, setTuNgay] = useState('');
  const [denNgay, setDenNgay] = useState('');
  const [exporting, setExporting] = useState(''); // '' | 'excel' | 'pdf'
  const [aiInsight, setAiInsight] = useState(null);
  const [aiLoading, setAiLoading] = useState(false);
  const [aiError, setAiError] = useState('');
  const [copiedInsight, setCopiedInsight] = useState(false);

  const loadKpi = async (start = tuNgay, end = denNgay) => {
    if (start && end && end < start) {
      setError('Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.');
      return;
    }
    setError('');
    setLoading(true);
    try {
      const params = {};
      if (start) params.tuNgay = start;
      if (end) params.denNgay = end;
      const res = await quanTriApi.getDashboardKpi(params);
      setKpi(res.data || null);
    } catch (err) {
      setError(err.response?.data?.message || 'Không tải được số liệu tổng quan KPI.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadKpi('', '');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleFilterSubmit = (e) => {
    e.preventDefault();
    setAiInsight(null);
    setAiError('');
    loadKpi(tuNgay, denNgay);
  };

  const handleReset = () => {
    setTuNgay('');
    setDenNgay('');
    setAiInsight(null);
    setAiError('');
    loadKpi('', '');
  };

  const handleAnalyzeKpi = async () => {
    if (tuNgay && denNgay && denNgay < tuNgay) {
      setAiError('Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.');
      return;
    }
    setAiError('');
    setAiLoading(true);
    setCopiedInsight(false);
    try {
      const params = {};
      if (tuNgay) params.tuNgay = tuNgay;
      if (denNgay) params.denNgay = denNgay;
      const res = await aiApi.analyzeKpi(params);
      setAiInsight(res.data || null);
    } catch (err) {
      setAiError(err.response?.data?.message || 'Không thể chạy phân tích AI cho KPI hiện tại.');
    } finally {
      setAiLoading(false);
    }
  };

  const handleCopyInsight = async () => {
    if (!aiInsight) return;
    const text = [
      `TÓM TẮT ĐIỀU HÀNH (${aiInsight.nguonPhanTich})`,
      aiInsight.tomTatDieuHanh,
      '',
      'ĐIỂM NỔI BẬT:',
      ...(aiInsight.diemNoiBat || []).map((x) => `- ${x}`),
      '',
      'CẢNH BÁO RỦI RO:',
      ...(aiInsight.canhBaoRuiRo || []).map((x) => `- ${x}`),
      '',
      'ĐỀ XUẤT HÀNH ĐỘNG:',
      ...(aiInsight.deXuatHanhDong || []).map((x) => `- ${x}`),
    ].join('\n');
    try {
      await navigator.clipboard.writeText(text);
      setCopiedInsight(true);
      setTimeout(() => setCopiedInsight(false), 2000);
    } catch {
      // Bỏ qua lỗi quyền clipboard
    }
  };

  const handleExport = async (format) => {
    if (tuNgay && denNgay && denNgay < tuNgay) {
      setError('Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.');
      return;
    }
    setError('');
    setExporting(format);
    try {
      const params = { format };
      if (tuNgay) params.tuNgay = tuNgay;
      if (denNgay) params.denNgay = denNgay;
      const blob = await quanTriApi.exportReport(params);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = format === 'pdf' ? 'bao_cao_kho_ptit.pdf' : 'bao_cao_kho_ptit.xlsx';
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError(err.response?.data?.message || `Xuất báo cáo ${format.toUpperCase()} thất bại.`);
    } finally {
      setExporting('');
    }
  };

  const totalUnits = kpi?.tongThietBi || 0;

  return (
    <div className="space-y-4">
      {/* Header */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-lg font-bold tracking-tight text-[#1D2126]">Tổng quan kho và KPI</h1>
          <p className="mt-0.5 text-xs text-[#5C6370]">
            Thống kê tồn kho, lượt mượn, vi phạm công nợ và xuất báo cáo Excel / PDF.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            disabled={aiLoading}
            onClick={handleAnalyzeKpi}
            className="inline-flex items-center gap-1.5 whitespace-nowrap rounded border border-[#FECDD3] bg-[#FFF1F2] px-3 py-1.5 text-xs font-semibold text-[#C8102E] transition hover:bg-[#FFE4E6] disabled:opacity-50"
          >
            {aiLoading ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Sparkles className="h-3.5 w-3.5" />
            )}
            Phân tích AI
          </button>
          <button
            type="button"
            disabled={exporting !== ''}
            onClick={() => handleExport('excel')}
            className="inline-flex items-center gap-1.5 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-xs font-medium text-[#1D2126] transition hover:bg-neutral-50 disabled:opacity-50"
          >
            {exporting === 'excel' ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin text-emerald-700" />
            ) : (
              <FileSpreadsheet className="h-3.5 w-3.5 text-emerald-700" />
            )}
            Xuất Excel
          </button>
          <button
            type="button"
            disabled={exporting !== ''}
            onClick={() => handleExport('pdf')}
            className="inline-flex items-center gap-1.5 whitespace-nowrap rounded bg-[#C8102E] px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-[#A30D25] disabled:opacity-50"
          >
            {exporting === 'pdf' ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <FileText className="h-3.5 w-3.5" />
            )}
            Xuất PDF
          </button>
        </div>
      </div>

      {/* Date Range Filter Bar */}
      <form
        onSubmit={handleFilterSubmit}
        className="flex flex-wrap items-end gap-2.5 rounded border border-[#D8DCE3] bg-white px-4 py-2.5 text-xs"
      >
        <div>
          <label className="mb-1 block font-semibold text-[#5C6370]">Từ ngày</label>
          <input
            type="date"
            value={tuNgay}
            onChange={(e) => setTuNgay(e.target.value)}
            className="tabular-nums rounded border border-[#D8DCE3] px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
          />
        </div>
        <div>
          <label className="mb-1 block font-semibold text-[#5C6370]">Đến ngày</label>
          <input
            type="date"
            value={denNgay}
            onChange={(e) => setDenNgay(e.target.value)}
            className="tabular-nums rounded border border-[#D8DCE3] px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
          />
        </div>
        <button
          type="submit"
          className="rounded bg-[#2E333A] px-3.5 py-1.5 font-semibold text-white hover:bg-[#1E2228]"
        >
          Lọc
        </button>
        <button
          type="button"
          onClick={handleReset}
          className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-3 py-1.5 font-medium text-[#1D2126] hover:bg-neutral-50"
        >
          <RefreshCw className="h-3.5 w-3.5 text-[#5C6370]" />
          Đặt lại
        </button>
        {kpi && (
          <span className="tabular-nums ml-auto text-[11px] text-[#5C6370]">
            Tài khoản hoạt động:{' '}
            <strong className="text-[#1D2126]">{kpi.tongNguoiDungHoatDong}</strong>
          </span>
        )}
      </form>

      {error && (
        <div className="flex items-center gap-2 rounded border border-rose-200 bg-[#FFF1F2] px-3.5 py-2.5 text-xs text-rose-900">
          <AlertCircle className="h-4 w-4 shrink-0 text-[#C8102E]" />
          {error}
        </div>
      )}

      {loading ? (
        <div className="flex h-60 items-center justify-center rounded border border-[#D8DCE3] bg-white text-xs text-[#5C6370]">
          <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
          Đang tổng hợp số liệu KPI...
        </div>
      ) : kpi ? (
        <>
          {/* 4 KPI Cards (Hình 3.22) */}
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
            <KpiCard
              title="Tổng thiết bị kho"
              value={kpi.tongThietBi}
              subLine1={`Sẵn sàng: ${kpi.thietBiSanSang}`}
              subLine2={`Giá trị: ${formatCurrencyVND(kpi.tongGiaTriKho)}`}
              icon={Boxes}
              accentClass="border-t-[#262A30]"
            />
            <KpiCard
              title="Đang cho mượn"
              value={kpi.thietBiDangMuon}
              subLine1={`Phiếu đang mượn: ${kpi.phieuDangMuon}`}
              subLine2={`Phiếu chờ duyệt: ${kpi.phieuChoDuyet}`}
              icon={PackageCheck}
              accentClass="border-t-blue-600"
            />
            <KpiCard
              title="Cần xử lý / Quá hạn"
              value={kpi.thietBiCanXuLy}
              subLine1="Thiết bị hỏng & đang bảo trì"
              subLine2={`Phiếu quá hạn trả: ${kpi.phieuQuaHan}`}
              icon={Clock}
              accentClass="border-t-amber-600"
              highlightSub2={kpi.phieuQuaHan > 0}
            />
            <KpiCard
              title="Vi phạm & Tiền phạt"
              value={kpi.viPhamChuaThanhToan}
              subLine1={`Chưa thu: ${formatCurrencyVND(kpi.tongTienPhatChuaThu)}`}
              subLine2={`Đã thu: ${formatCurrencyVND(kpi.tongTienPhatDaThu)}`}
              icon={Wallet}
              accentClass="border-t-[#C8102E]"
              highlightSub1={kpi.viPhamChuaThanhToan > 0}
            />
          </div>

          {/* AI Executive Insights Panel */}
          {(aiLoading || aiError || aiInsight) && (
            <section className="overflow-hidden rounded border border-t-[3px] border-[#D8DCE3] border-t-[#C8102E] bg-white">
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#E8EBF0] bg-[#F9FAFB] px-4 py-2.5">
                <div className="flex flex-wrap items-center gap-2">
                  <Sparkles className="h-4 w-4 text-[#C8102E]" />
                  <h2 className="text-xs font-bold text-[#111827]">
                    Phân tích &amp; Đề xuất điều hành (AI)
                  </h2>
                  {aiInsight?.nguonPhanTich && (
                    <span
                      className={`rounded-full px-2 py-0.5 text-[10.5px] font-medium ${
                        aiInsight.dungGemini
                          ? 'bg-[#DCFCE7] text-[#15803D]'
                          : 'border border-[#D8DCE3] bg-white text-[#4B5563]'
                      }`}
                    >
                      {aiInsight.nguonPhanTich}
                    </span>
                  )}
                </div>
                <div className="flex items-center gap-1.5">
                  {aiInsight && (
                    <>
                      <button
                        type="button"
                        onClick={handleCopyInsight}
                        className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2.5 py-1 text-[11px] font-medium text-[#374151] hover:bg-[#F3F4F6]"
                      >
                        {copiedInsight ? (
                          <Check className="h-3 w-3 text-emerald-600" />
                        ) : (
                          <Copy className="h-3 w-3" />
                        )}
                        {copiedInsight ? 'Đã sao chép' : 'Sao chép'}
                      </button>
                      <button
                        type="button"
                        disabled={aiLoading}
                        onClick={handleAnalyzeKpi}
                        className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2.5 py-1 text-[11px] font-medium text-[#374151] hover:bg-[#F3F4F6] disabled:opacity-50"
                      >
                        <RefreshCw className="h-3 w-3" />
                        Phân tích lại
                      </button>
                    </>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      setAiInsight(null);
                      setAiError('');
                    }}
                    aria-label="Đóng nhận xét AI"
                    className="rounded p-1 text-[#6B7280] hover:bg-[#F3F4F6] hover:text-[#111827]"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>

              <div className="p-4 text-xs">
                {aiLoading ? (
                  <div className="flex items-center gap-2 py-2 text-[#6B7280]">
                    <Loader2 className="h-4 w-4 animate-spin text-[#C8102E]" />
                    Đang đọc số liệu KPI thực tế và tổng hợp nhận xét điều hành...
                  </div>
                ) : aiError ? (
                  <div className="flex items-center gap-2 rounded border border-rose-200 bg-[#FFF1F2] px-3 py-2 text-rose-900">
                    <AlertCircle className="h-4 w-4 shrink-0 text-[#C8102E]" />
                    <span>{aiError}</span>
                  </div>
                ) : (
                  aiInsight && (
                    <div className="space-y-3.5">
                      <p className="rounded border border-[#E5E7EB] bg-[#F9FAFB] px-3.5 py-2.5 leading-relaxed text-[#111827]">
                        {aiInsight.tomTatDieuHanh}
                      </p>
                      <div className="grid grid-cols-1 gap-3 lg:grid-cols-3">
                        <div className="rounded border border-emerald-200 bg-emerald-50/60 p-3">
                          <h3 className="mb-1.5 text-[11.5px] font-bold text-emerald-800">
                            Điểm nổi bật
                          </h3>
                          <ul className="list-disc space-y-1 pl-4 leading-relaxed text-emerald-950">
                            {(aiInsight.diemNoiBat || []).map((line) => (
                              <li key={line}>{line}</li>
                            ))}
                          </ul>
                        </div>
                        <div className="rounded border border-rose-200 bg-[#FFF1F2]/70 p-3">
                          <h3 className="mb-1.5 text-[11.5px] font-bold text-[#C8102E]">
                            Cảnh báo rủi ro
                          </h3>
                          <ul className="list-disc space-y-1 pl-4 leading-relaxed text-rose-950">
                            {(aiInsight.canhBaoRuiRo || []).map((line) => (
                              <li key={line}>{line}</li>
                            ))}
                          </ul>
                        </div>
                        <div className="rounded border border-[#D8DCE3] bg-[#F8FAFC] p-3">
                          <h3 className="mb-1.5 text-[11.5px] font-bold text-[#1D2126]">
                            Đề xuất hành động
                          </h3>
                          <ul className="list-disc space-y-1 pl-4 leading-relaxed text-[#374151]">
                            {(aiInsight.deXuatHanhDong || []).map((line) => (
                              <li key={line}>{line}</li>
                            ))}
                          </ul>
                        </div>
                      </div>
                    </div>
                  )
                )}
              </div>
            </section>
          )}

          {/* 2 Pure-SVG Charts */}
          <div className="grid grid-cols-1 gap-4 xl:grid-cols-12">
            <div className="rounded border border-[#D8DCE3] bg-white p-4 xl:col-span-7">
              <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-sm font-semibold text-[#1D2126]">
                  Lượt mượn 6 tháng gần nhất
                </h2>
                <div className="flex flex-wrap items-center gap-3 text-[11px] text-[#5C6370]">
                  <span className="inline-flex items-center gap-1">
                    <span className="inline-block h-2.5 w-2.5 rounded-sm bg-[#262A30]" />
                    Tổng phiếu
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <span className="inline-block h-2.5 w-2.5 rounded-sm bg-emerald-600" />
                    Hoàn thành
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <span className="inline-block h-2.5 w-2.5 rounded-sm bg-[#C8102E]" />
                    Quá hạn / Vi phạm
                  </span>
                </div>
              </div>
              <MonthlyBarChart data={kpi.luotMuonTheoThang || []} />
            </div>

            <div className="rounded border border-[#D8DCE3] bg-white p-4 xl:col-span-5">
              <h2 className="mb-3 text-sm font-semibold text-[#1D2126]">
                Cơ cấu tình trạng thiết bị
              </h2>
              <StatusDonutChart items={kpi.tinhTrangThietBi || []} total={totalUnits} />
            </div>
          </div>

          {/* Category Stock Table */}
          <div className="overflow-hidden rounded border border-[#D8DCE3] bg-white">
            <div className="flex items-center justify-between border-b border-[#E8EBF0] bg-[#F9FAFB] px-4 py-2.5">
              <h2 className="text-sm font-semibold text-[#1D2126]">Tồn kho theo danh mục</h2>
              <button
                type="button"
                onClick={() => handleExport('excel')}
                className="inline-flex items-center gap-1 text-[11px] font-medium text-[#5C6370] hover:text-[#1D2126]"
              >
                <Download className="h-3 w-3" />
                Tải bảng chi tiết (.xlsx)
              </button>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-[#D8DCE3] bg-[#F6F7F8] text-[#5C6370]">
                  <tr>
                    <th className="whitespace-nowrap px-3.5 py-2 font-semibold">Mã DM</th>
                    <th className="whitespace-nowrap px-3.5 py-2 font-semibold">Tên danh mục</th>
                    <th className="whitespace-nowrap px-3.5 py-2 text-center font-semibold">
                      Tổng SL
                    </th>
                    <th className="whitespace-nowrap px-3.5 py-2 text-center font-semibold">
                      Sẵn sàng
                    </th>
                    <th className="whitespace-nowrap px-3.5 py-2 text-center font-semibold">
                      Đang mượn
                    </th>
                    <th className="whitespace-nowrap px-3.5 py-2 text-center font-semibold">
                      Hỏng / BT
                    </th>
                    <th className="whitespace-nowrap px-3.5 py-2 text-right font-semibold">
                      Giá trị tồn
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E8EBF0]">
                  {(kpi.tonKhoTheoDanhMuc || []).map((c) => (
                    <tr key={c.maDanhMuc} className="hover:bg-[#F9FAFB]">
                      <td className="px-3.5 py-2 font-mono font-semibold text-[#1D2126]">
                        {c.maDanhMuc}
                      </td>
                      <td className="px-3.5 py-2 font-medium text-[#1D2126]">{c.tenDanhMuc}</td>
                      <td className="tabular-nums px-3.5 py-2 text-center font-semibold">
                        {c.tongSoLuong}
                      </td>
                      <td className="tabular-nums px-3.5 py-2 text-center text-emerald-700">
                        {c.sanSang}
                      </td>
                      <td className="tabular-nums px-3.5 py-2 text-center text-blue-700">
                        {c.dangMuon}
                      </td>
                      <td className="tabular-nums px-3.5 py-2 text-center text-amber-700">
                        {c.hongBaoTri}
                      </td>
                      <td className="tabular-nums whitespace-nowrap px-3.5 py-2 text-right font-medium text-[#1D2126]">
                        {formatCurrencyVND(c.tongGiaTri)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Alerts & Top Models */}
          <div className="grid grid-cols-1 gap-4 xl:grid-cols-12">
            <div className="overflow-hidden rounded border border-[#D8DCE3] bg-white xl:col-span-7">
              <div className="border-b border-[#E8EBF0] bg-[#F9FAFB] px-4 py-2.5">
                <h2 className="flex items-center gap-1.5 text-sm font-semibold text-[#1D2126]">
                  <AlertTriangle className="h-4 w-4 text-[#C8102E]" />
                  Cảnh báo quá hạn &amp; Vi phạm gần đây
                </h2>
              </div>
              {(kpi.canhBaoGanDay || []).length === 0 ? (
                <div className="p-6 text-center text-xs text-[#5C6370]">
                  Hiện không có phiếu quá hạn hoặc biên bản vi phạm chưa thanh toán.
                </div>
              ) : (
                <div className="divide-y divide-[#E8EBF0] text-xs">
                  {kpi.canhBaoGanDay.map((a, idx) => (
                    <div
                      key={`${a.loai}-${a.maThamChieu}-${idx}`}
                      className="flex flex-wrap items-start justify-between gap-2 px-4 py-2.5"
                    >
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-1.5">
                          <span
                            className={`rounded-sm border px-1.5 py-0.5 text-[10.5px] font-medium ${
                              a.loai === 'QuaHan'
                                ? 'border-amber-200 bg-amber-50 text-amber-800'
                                : 'border-rose-200 bg-[#FFF1F2] text-[#C8102E]'
                            }`}
                          >
                            {a.loai === 'QuaHan' ? 'Quá hạn' : 'Vi phạm'}
                          </span>
                          <span className="font-mono font-semibold text-[#1D2126]">
                            {a.maThamChieu}
                          </span>
                          <span className="text-[#5C6370]">· {a.nguoiLienQuan}</span>
                        </div>
                        <p className="mt-0.5 text-[11.5px] text-[#5C6370]">{a.moTa}</p>
                      </div>
                      <div className="tabular-nums text-right">
                        {a.soTien != null && (
                          <div className="font-semibold text-[#C8102E]">
                            {formatCurrencyVND(a.soTien)}
                          </div>
                        )}
                        <div className="text-[10.5px] text-neutral-400">
                          {formatDateTimeVN(a.thoiGian)}
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="overflow-hidden rounded border border-[#D8DCE3] bg-white xl:col-span-5">
              <div className="border-b border-[#E8EBF0] bg-[#F9FAFB] px-4 py-2.5">
                <h2 className="text-sm font-semibold text-[#1D2126]">
                  Top mẫu thiết bị mượn nhiều
                </h2>
              </div>
              {(kpi.topMauMuonNhieu || []).length === 0 ? (
                <div className="p-6 text-center text-xs text-[#5C6370]">
                  Chưa có lượt mượn nào trong kỳ báo cáo.
                </div>
              ) : (
                <div className="divide-y divide-[#E8EBF0] text-xs">
                  {kpi.topMauMuonNhieu.map((m, idx) => (
                    <div
                      key={m.maMauTb}
                      className="flex items-center justify-between gap-2 px-4 py-2.5"
                    >
                      <div className="flex min-w-0 items-center gap-2.5">
                        <span className="tabular-nums flex h-5 w-5 shrink-0 items-center justify-center rounded-sm bg-[#F3F4F6] font-mono text-[11px] font-bold text-[#1D2126]">
                          {idx + 1}
                        </span>
                        <div className="min-w-0">
                          <div className="truncate font-semibold text-[#1D2126]">{m.tenMauTb}</div>
                          <div className="font-mono text-[10.5px] text-[#5C6370]">
                            {m.maMauTb} · {m.tenDanhMuc}
                          </div>
                        </div>
                      </div>
                      <span className="tabular-nums shrink-0 rounded-sm border border-[#D8DCE3] bg-[#F9FAFB] px-2 py-0.5 text-[11px] font-semibold text-[#1D2126]">
                        {m.soLuotMuon} lượt
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </>
      ) : null}
    </div>
  );
}

function KpiCard({
  title,
  value,
  subLine1,
  subLine2,
  icon: Icon,
  accentClass,
  highlightSub1 = false,
  highlightSub2 = false,
}) {
  return (
    <div
      className={`rounded border border-t-[3px] border-[#D8DCE3] ${accentClass} bg-white p-3.5`}
    >
      <div className="flex items-start justify-between gap-2">
        <div className="text-xs font-semibold text-[#5C6370]">{title}</div>
        <div className="rounded bg-[#F3F4F6] p-1.5 text-[#262A30]">
          <Icon className="h-4 w-4" />
        </div>
      </div>
      <div className="tabular-nums mt-1.5 text-2xl font-bold tracking-tight text-[#1D2126]">
        {value}
      </div>
      <div className="tabular-nums mt-1.5 space-y-0.5 border-t border-[#E8EBF0] pt-1.5 text-[11px]">
        <div className={highlightSub1 ? 'font-semibold text-[#C8102E]' : 'text-[#5C6370]'}>
          {subLine1}
        </div>
        <div className={highlightSub2 ? 'font-semibold text-[#C8102E]' : 'text-[#5C6370]'}>
          {subLine2}
        </div>
      </div>
    </div>
  );
}

function MonthlyBarChart({ data }) {
  const maxVal = useMemo(() => {
    let m = 4;
    for (const d of data) {
      m = Math.max(m, d.tongPhieu || 0, d.daHoanThanh || 0, d.quaHanHoacViPham || 0);
    }
    return Math.ceil(m / 2) * 2;
  }, [data]);

  const width = 560;
  const height = 210;
  const padLeft = 34;
  const padRight = 14;
  const padTop = 18;
  const padBottom = 30;
  const chartW = width - padLeft - padRight;
  const chartH = height - padTop - padBottom;
  const groupW = data.length > 0 ? chartW / data.length : chartW;
  const barW = Math.min(16, (groupW - 18) / 3);
  const ticks = [0, Math.round(maxVal / 2), maxVal];

  return (
    <div className="w-full overflow-x-auto">
      <svg viewBox={`0 0 ${width} ${height}`} className="h-auto w-full min-w-[360px]">
        {ticks.map((t) => {
          const y = padTop + chartH - (t / maxVal) * chartH;
          return (
            <g key={t}>
              <line
                x1={padLeft}
                y1={y}
                x2={width - padRight}
                y2={y}
                stroke="#E8EBF0"
                strokeDasharray={t === 0 ? undefined : '3 3'}
              />
              <text
                x={padLeft - 8}
                y={y + 3.5}
                textAnchor="end"
                fontSize="10"
                fill="#5C6370"
              >
                {t}
              </text>
            </g>
          );
        })}

        {data.map((d, idx) => {
          const cx = padLeft + idx * groupW + groupW / 2;
          const totalBarsW = barW * 3 + 6;
          const startX = cx - totalBarsW / 2;
          const series = [
            { val: d.tongPhieu || 0, color: '#262A30' },
            { val: d.daHoanThanh || 0, color: '#059669' },
            { val: d.quaHanHoacViPham || 0, color: '#C8102E' },
          ];
          return (
            <g key={d.thang}>
              {series.map((s, sIdx) => {
                const bh = Math.max(s.val > 0 ? 3 : 0, (s.val / maxVal) * chartH);
                const x = startX + sIdx * (barW + 3);
                const y = padTop + chartH - bh;
                return (
                  <g key={sIdx}>
                    <rect x={x} y={y} width={barW} height={bh} rx={1.5} fill={s.color} />
                    {s.val > 0 && (
                      <text
                        x={x + barW / 2}
                        y={y - 3}
                        textAnchor="middle"
                        fontSize="9"
                        fill="#1D2126"
                        fontWeight="600"
                      >
                        {s.val}
                      </text>
                    )}
                  </g>
                );
              })}
              <text
                x={cx}
                y={height - 10}
                textAnchor="middle"
                fontSize="10.5"
                fill="#5C6370"
              >
                {d.thang}
              </text>
            </g>
          );
        })}
      </svg>
    </div>
  );
}

function StatusDonutChart({ items, total }) {
  const radius = 58;
  const strokeWidth = 18;
  const circumference = 2 * Math.PI * radius;

  const segments = useMemo(() => {
    if (total <= 0) return [];
    let offset = 0;
    return items
      .filter((it) => it.soLuong > 0)
      .map((it) => {
        const len = (it.soLuong / total) * circumference;
        const seg = {
          ...it,
          color: STATUS_CHART_COLORS[it.trangThai] || '#6B7280',
          dashArray: `${len} ${circumference - len}`,
          dashOffset: -offset,
        };
        offset += len;
        return seg;
      });
  }, [items, total, circumference]);

  return (
    <div className="flex flex-col items-center gap-4 sm:flex-row">
      <div className="relative h-36 w-36 shrink-0">
        <svg viewBox="0 0 160 160" className="h-full w-full -rotate-90">
          <circle
            cx="80"
            cy="80"
            r={radius}
            fill="none"
            stroke="#EEF1F4"
            strokeWidth={strokeWidth}
          />
          {segments.map((s) => (
            <circle
              key={s.trangThai}
              cx="80"
              cy="80"
              r={radius}
              fill="none"
              stroke={s.color}
              strokeWidth={strokeWidth}
              strokeDasharray={s.dashArray}
              strokeDashoffset={s.dashOffset}
            />
          ))}
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center text-center">
          <span className="tabular-nums text-xl font-bold text-[#1D2126]">{total}</span>
          <span className="text-[10px] text-[#5C6370]">thiết bị</span>
        </div>
      </div>

      <ul className="w-full space-y-1.5 text-xs">
        {items.map((it) => {
          const pct = total > 0 ? ((it.soLuong * 100) / total).toFixed(1) : '0.0';
          return (
            <li key={it.trangThai} className="flex items-center justify-between gap-2">
              <span className="flex items-center gap-2 text-[#1D2126]">
                <span
                  className="inline-block h-2.5 w-2.5 shrink-0 rounded-sm"
                  style={{ backgroundColor: STATUS_CHART_COLORS[it.trangThai] || '#6B7280' }}
                />
                {it.nhan}
              </span>
              <span className="tabular-nums whitespace-nowrap text-[#5C6370]">
                <strong className="text-[#1D2126]">{it.soLuong}</strong> ({pct}%)
              </span>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
