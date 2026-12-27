import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  AlertTriangle,
  Ban,
  Bell,
  CalendarPlus,
  CheckCheck,
  CheckCircle2,
  History,
  Loader2,
  Plus,
  RefreshCw,
  Search,
  Wallet,
  X,
} from 'lucide-react';
import { muonTraApi } from '../../api/muonTraApi';
import { useAuth } from '../../context/AuthContext';
import {
  NOTIFICATION_TYPE_LABELS,
  NOTIFICATION_TYPE_STYLES,
  RETURN_CONDITION_LABELS,
  ROLES,
  STATUS_LABELS,
  VIOLATION_TYPE_LABELS,
} from '../../utils/constants';
import { formatCurrencyVND, formatDateTimeVN } from '../../utils/formatters';
import StatusBadge from '../../components/common/StatusBadge';
import ModalShell from '../../components/common/ModalShell';

const STATUS_FILTERS = [
  'ALL',
  'ChoDuyet',
  'DaDuyet',
  'DangMuon',
  'DaHoanThanh',
  'TuChoi',
  'DaHuy',
];

function summarizeItems(chiTiets = []) {
  const counts = {};
  for (const item of chiTiets) {
    counts[item.tenMauTb] = (counts[item.tenMauTb] || 0) + 1;
  }
  return Object.entries(counts).map(([name, qty]) => `${name} × ${qty}`);
}

function toDatetimeLocalValue(isoStr, addDays = 0) {
  const base = isoStr ? new Date(isoStr) : new Date();
  if (Number.isNaN(base.getTime())) return '';
  const dt = new Date(base.getTime() + addDays * 24 * 60 * 60 * 1000);
  const pad = (n) => String(n).padStart(2, '0');
  return `${dt.getFullYear()}-${pad(dt.getMonth() + 1)}-${pad(dt.getDate())}T${pad(
    dt.getHours()
  )}:${pad(dt.getMinutes())}`;
}

function emitUnreadCount(count) {
  window.dispatchEvent(new CustomEvent('ptit:unread-updated', { detail: count }));
}

export default function BorrowHistoryPage() {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();
  const isBorrower = user?.vaiTro === ROLES.BORROWER;
  const isAuditor = user?.vaiTro === ROLES.STAFF || user?.vaiTro === ROLES.ADMIN;

  const [loans, setLoans] = useState([]);
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [keyword, setKeyword] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [feedback, setFeedback] = useState(null);
  const [showNotifications, setShowNotifications] = useState(
    searchParams.get('panel') === 'notifications'
  );

  const [cancelTarget, setCancelTarget] = useState(null);
  const [cancelReason, setCancelReason] = useState('');
  const [canceling, setCanceling] = useState(false);

  const [extTarget, setExtTarget] = useState(null);
  const [extDueDate, setExtDueDate] = useState('');
  const [extReason, setExtReason] = useState('');
  const [extError, setExtError] = useState('');
  const [extSubmitting, setExtSubmitting] = useState(false);

  const [auditTarget, setAuditTarget] = useState(null);
  const [auditLogs, setAuditLogs] = useState([]);
  const [auditLoading, setAuditLoading] = useState(false);
  const [auditError, setAuditError] = useState('');

  useEffect(() => {
    if (searchParams.get('panel') === 'notifications') {
      setShowNotifications(true);
    }
  }, [searchParams]);

  const loadLoans = async (kw = appliedKeyword) => {
    setLoading(true);
    try {
      if (isAuditor) {
        const res = await muonTraApi.listLoans(kw.trim() ? { keyword: kw.trim() } : {});
        setLoans(res.data || []);
        setOverview(null);
      } else {
        const [loansRes, ovRes] = await Promise.all([
          muonTraApi.getMyLoans(),
          muonTraApi.getMyOverview(),
        ]);
        setLoans(loansRes.data || []);
        setOverview(ovRes.data || null);
        emitUnreadCount(ovRes.data?.soThongBaoChuaDoc || 0);
      }
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không tải được lịch sử phiếu mượn.',
      });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadLoans('');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isAuditor]);

  const handleMarkRead = async (notificationId) => {
    try {
      await muonTraApi.markNotificationRead(notificationId);
      const ovRes = await muonTraApi.getMyOverview();
      setOverview(ovRes.data || null);
      emitUnreadCount(ovRes.data?.soThongBaoChuaDoc || 0);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không thể đánh dấu thông báo đã đọc.',
      });
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await muonTraApi.markAllNotificationsRead();
      const ovRes = await muonTraApi.getMyOverview();
      setOverview(ovRes.data || null);
      emitUnreadCount(0);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không thể đánh dấu tất cả thông báo đã đọc.',
      });
    }
  };

  const openExtensionModal = (loan) => {
    setExtTarget(loan);
    setExtDueDate(toDatetimeLocalValue(loan.hanTra, 1));
    setExtReason('');
    setExtError('');
  };

  const handleSubmitExtension = async (e) => {
    e.preventDefault();
    if (!extTarget) return;
    setExtError('');

    if (!extDueDate) {
      setExtError('Vui lòng chọn hạn trả đề xuất mới.');
      return;
    }
    const oldDue = new Date(extTarget.hanTra);
    const newDue = new Date(extDueDate);
    if (Number.isNaN(newDue.getTime()) || newDue <= oldDue) {
      setExtError('Hạn trả đề xuất mới phải lớn hơn hạn trả hiện tại.');
      return;
    }
    const maxDays = extTarget.soNgayGiaHanToiDa || 3;
    if (newDue.getTime() - oldDue.getTime() > maxDays * 24 * 60 * 60 * 1000) {
      setExtError(`Thời gian xin gia hạn vượt quá giới hạn tối đa (${maxDays} ngày/lần).`);
      return;
    }
    const trimmedReason = extReason.trim();
    if (trimmedReason.length < 5) {
      setExtError('Lý do gia hạn phải có ít nhất 5 ký tự.');
      return;
    }

    setExtSubmitting(true);
    setFeedback(null);
    try {
      await muonTraApi.requestExtension(extTarget.id, {
        hanTraDeXuat: extDueDate.length === 16 ? `${extDueDate}:00` : extDueDate,
        lyDoGiaHan: trimmedReason,
      });
      const maPhieu = extTarget.maPhieu;
      setExtTarget(null);
      setFeedback({
        type: 'success',
        text: `Đã gửi yêu cầu gia hạn cho phiếu ${maPhieu}.`,
      });
      await loadLoans();
    } catch (err) {
      setExtError(err.response?.data?.message || 'Gửi yêu cầu gia hạn thất bại.');
    } finally {
      setExtSubmitting(false);
    }
  };

  const handleSearch = (e) => {
    e.preventDefault();
    const trimmed = keyword.trim();
    setAppliedKeyword(trimmed);
    if (isAuditor) loadLoans(trimmed);
  };

  const handleReset = () => {
    setKeyword('');
    setAppliedKeyword('');
    setStatusFilter('ALL');
    loadLoans('');
  };

  const openAuditModal = async (loan) => {
    setAuditTarget(loan);
    setAuditLogs([]);
    setAuditError('');
    setAuditLoading(true);
    try {
      const res = await muonTraApi.getLoanHistoryLogs(loan.id);
      setAuditLogs(res.data || []);
    } catch (err) {
      setAuditError(err.response?.data?.message || 'Không tải được nhật ký trạng thái.');
    } finally {
      setAuditLoading(false);
    }
  };

  const handleConfirmCancel = async (e) => {
    e.preventDefault();
    if (!cancelTarget) return;
    setCanceling(true);
    setFeedback(null);
    try {
      const res = await muonTraApi.cancelLoan(cancelTarget.id, {
        lyDoHuy: cancelReason.trim() || undefined,
      });
      setCancelTarget(null);
      setCancelReason('');
      setFeedback({
        type: 'success',
        text: `Đã hủy phiếu ${res.data.maPhieu} và giải phóng thiết bị giữ chỗ.`,
      });
      await loadLoans();
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không thể hủy phiếu mượn.',
      });
    } finally {
      setCanceling(false);
    }
  };

  const kwLower = !isAuditor && appliedKeyword ? appliedKeyword.toLowerCase() : '';
  const filtered = loans
    .filter((l) => statusFilter === 'ALL' || l.trangThaiPhieu === statusFilter)
    .filter((l) => {
      if (!kwLower) return true;
      return (
        l.maPhieu?.toLowerCase().includes(kwLower) ||
        l.mucDichSuDung?.toLowerCase().includes(kwLower) ||
        l.chiTiets?.some(
          (ct) =>
            ct.tenMauTb?.toLowerCase().includes(kwLower) ||
            ct.maQr?.toLowerCase().includes(kwLower) ||
            ct.soSerial?.toLowerCase().includes(kwLower)
        )
      );
    });

  return (
    <div className="space-y-4">
      {/* Page Header */}
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold tracking-tight text-[#1D2126]">Lịch sử mượn trả</h1>
          <p className="mt-0.5 text-[13px] text-slate-500">
            {isAuditor
              ? 'Truy vết toàn bộ phiếu mượn, nhân sự duyệt và thiết bị theo thời gian thực.'
              : 'Theo dõi trạng thái phiếu, nhắc hạn trả, công nợ vi phạm và gia hạn.'}
          </p>
        </div>

        {isBorrower && (
          <div className="flex shrink-0 items-center gap-2">
            <button
              type="button"
              onClick={() => setShowNotifications((prev) => !prev)}
              className="relative inline-flex items-center justify-center gap-1.5 rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-xs font-semibold text-[#1D2126] transition hover:bg-slate-50"
            >
              <Bell className="h-3.5 w-3.5 text-[#C8102E]" />
              Thông báo
              {overview?.soThongBaoChuaDoc > 0 && (
                <span className="tabular-nums inline-flex min-w-[18px] items-center justify-center rounded-sm bg-[#C8102E] px-1 text-[10px] font-semibold leading-4 text-white">
                  {overview.soThongBaoChuaDoc}
                </span>
              )}
            </button>
            <Link
              to="/borrow/catalog"
              className="inline-flex items-center justify-center gap-1.5 rounded bg-[#2E333A] px-3.5 py-1.5 text-xs font-semibold text-white transition hover:bg-[#1E2228]"
            >
              <Plus className="h-3.5 w-3.5" />
              Đăng ký mượn mới
            </Link>
          </div>
        )}
      </div>

      {/* Borrower Alerts & Notifications */}
      {isBorrower && overview && (
        <div className="space-y-3">
          {overview.soViPhamChuaThanhToan > 0 && (
            <div className="rounded border border-rose-200 bg-[#FFF1F2] p-4 text-xs text-rose-900">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2 font-semibold text-[#C8102E]">
                  <Wallet className="h-4 w-4 shrink-0" />
                  <span className="tabular-nums">
                    Công nợ vi phạm chưa thanh toán: {formatCurrencyVND(overview.tongNoPhat)} (
                    {overview.soViPhamChuaThanhToan} biên bản)
                  </span>
                </div>
                <span className="text-[11px] font-medium text-rose-700">
                  Cần hoàn tất thanh toán trước khi mượn hoặc gia hạn mới.
                </span>
              </div>
              <ul className="mt-2 space-y-1 border-t border-rose-200/70 pt-2">
                {(overview.viPhams || [])
                  .filter((vp) => !vp.daThanhToan)
                  .map((vp) => (
                    <li key={vp.id} className="flex flex-wrap items-center justify-between gap-2">
                      <span>
                        <strong className="font-mono">{vp.maViPham}</strong> (
                        {VIOLATION_TYPE_LABELS[vp.loaiViPham] || vp.loaiViPham}, {vp.maPhieu}) —{' '}
                        {vp.moTa}
                      </span>
                      <strong className="tabular-nums text-[#C8102E]">
                        {formatCurrencyVND(vp.tongTienPhat)}
                      </strong>
                    </li>
                  ))}
              </ul>
            </div>
          )}

          {(overview.soPhieuQuaHan > 0 || overview.soPhieuSapDenHan24h > 0) && (
            <div className="flex flex-wrap items-center gap-2 rounded border border-amber-200 bg-amber-50 px-3.5 py-2 text-xs text-amber-900">
              <AlertTriangle className="h-4 w-4 shrink-0 text-amber-600" />
              <span>
                {overview.soPhieuQuaHan > 0 && (
                  <strong className="text-rose-700">
                    Bạn có {overview.soPhieuQuaHan} phiếu đã quá hạn trả.{' '}
                  </strong>
                )}
                {overview.soPhieuSapDenHan24h > 0 && (
                  <span>
                    Có <strong>{overview.soPhieuSapDenHan24h} phiếu sắp đến hạn trả</strong> trong
                    vòng 24 giờ tới.
                  </span>
                )}
              </span>
            </div>
          )}

          {showNotifications && (
            <div className="overflow-hidden rounded border border-[#D8DCE3] bg-white">
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#E8EBF0] bg-[#F9FAFB] px-5 py-2.5 text-xs">
                <div className="flex items-center gap-2 font-semibold text-[#1D2126]">
                  <Bell className="h-4 w-4 text-[#C8102E]" />
                  <span>Thông báo và nhắc hạn trả</span>
                  <span className="tabular-nums rounded-sm border border-[#FECDD3] bg-[#FFF1F2] px-2 py-0.5 text-[11px] font-medium text-[#C8102E]">
                    {overview.soThongBaoChuaDoc} chưa đọc
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  {overview.soThongBaoChuaDoc > 0 && (
                    <button
                      type="button"
                      onClick={handleMarkAllRead}
                      className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                    >
                      <CheckCheck className="h-3.5 w-3.5 text-emerald-600" />
                      Đánh dấu tất cả đã đọc
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => setShowNotifications(false)}
                    className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
                    aria-label="Đóng bảng thông báo"
                  >
                    <X className="h-4 w-4" />
                  </button>
                </div>
              </div>
              <div className="max-h-72 divide-y divide-[#E8EBF0] overflow-y-auto">
                {(overview.thongBaos || []).length === 0 ? (
                  <div className="p-6 text-center text-xs text-slate-400">
                    Chưa có thông báo nào.
                  </div>
                ) : (
                  (overview.thongBaos || []).map((tb) => (
                    <div
                      key={tb.id}
                      className={`flex items-start justify-between gap-3 px-5 py-3 text-xs ${
                        tb.daDoc ? 'bg-white' : 'bg-[#FFF1F2]/40'
                      }`}
                    >
                      <div className="min-w-0 flex-1 space-y-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span
                            className={`rounded-sm px-2 py-0.5 text-[11px] font-medium ${
                              NOTIFICATION_TYPE_STYLES[tb.loaiThongBao] ||
                              'border border-slate-200 bg-slate-50 text-slate-700'
                            }`}
                          >
                            {NOTIFICATION_TYPE_LABELS[tb.loaiThongBao] || tb.loaiThongBao}
                          </span>
                          <span className="font-semibold text-[#1D2126]">{tb.tieuDe}</span>
                          {!tb.daDoc && <span className="h-2 w-2 rounded-full bg-[#C8102E]" />}
                        </div>
                        <p className="text-slate-600">{tb.noiDung}</p>
                        <div className="tabular-nums text-[11px] text-slate-400">
                          {formatDateTimeVN(tb.thoiGianGui)} — {tb.tenNguoiGui || 'Hệ thống'}
                          {tb.maPhieu ? `, ${tb.maPhieu}` : ''}
                        </div>
                      </div>
                      {!tb.daDoc && (
                        <button
                          type="button"
                          onClick={() => handleMarkRead(tb.id)}
                          className="shrink-0 rounded border border-[#D8DCE3] bg-white px-2.5 py-1 text-[11px] font-medium text-slate-700 hover:border-[#FECDD3] hover:text-[#C8102E]"
                        >
                          Đã đọc
                        </button>
                      )}
                    </div>
                  ))
                )}
              </div>
            </div>
          )}
        </div>
      )}

      {/* Unified Ledger Sheet */}
      <div className="overflow-hidden rounded border border-[#D8DCE3] bg-white">
        <form
          onSubmit={handleSearch}
          className="flex flex-col items-stretch justify-between gap-2 border-b border-[#E8EBF0] bg-[#F9FAFB] px-3.5 py-2 sm:flex-row sm:items-center"
        >
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute top-2 left-3 h-3.5 w-3.5 text-slate-400" />
            <input
              type="text"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder={
                isAuditor
                  ? 'Tìm theo mã phiếu, người mượn, số Serial, mã QR hoặc tên thiết bị'
                  : 'Tìm theo mã phiếu, mục đích, mã QR hoặc tên thiết bị'
              }
              className="w-full rounded border border-[#D8DCE3] bg-white py-1.5 pr-3 pl-8 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
            />
          </div>
          <div className="flex gap-2">
            <button
              type="submit"
              className="rounded bg-[#C8102E] px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25]"
            >
              Tìm
            </button>
            <button
              type="button"
              onClick={handleReset}
              className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              Tải lại
            </button>
          </div>
        </form>

        {/* Status Filter Pills */}
        <div className="flex flex-wrap items-center gap-1.5 border-b border-[#E8EBF0] px-3.5 py-2 text-xs">
          {STATUS_FILTERS.map((st) => {
            const active = statusFilter === st;
            const count =
              st === 'ALL'
                ? loans.length
                : loans.filter((l) => l.trangThaiPhieu === st).length;
            return (
              <button
                key={st}
                type="button"
                onClick={() => setStatusFilter(st)}
                className={`tabular-nums rounded-sm px-3 py-1 font-medium transition ${
                  active
                    ? 'bg-[#C8102E] text-white'
                    : 'bg-[#F1F3F6] text-slate-600 hover:bg-slate-200'
                }`}
              >
                {st === 'ALL' ? 'Tất cả' : STATUS_LABELS[st]} ({count})
              </button>
            );
          })}
        </div>

        {feedback && (
          <div
            className={`mx-4 mt-4 flex items-start gap-2 rounded border p-3 text-xs ${
              feedback.type === 'success'
                ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                : 'border-rose-200 bg-[#FFF1F2] text-rose-900'
            }`}
          >
            {feedback.type === 'success' ? (
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
            ) : (
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C8102E]" />
            )}
            <span>{feedback.text}</span>
          </div>
        )}

        <div>
          {loading ? (
            <div className="flex h-40 items-center justify-center text-sm text-slate-500">
              <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
              Đang tải lịch sử mượn trả...
            </div>
          ) : filtered.length === 0 ? (
            <div className="p-10 text-center text-sm text-slate-400">
              Chưa có phiếu mượn nào phù hợp với điều kiện lọc.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-[#E8EBF0] bg-[#F9FAFB] text-slate-600">
                  <tr>
                    <th className="px-3.5 py-2 font-semibold">Mã phiếu</th>
                    {isAuditor && <th className="px-3.5 py-2 font-semibold">Người mượn</th>}
                    <th className="px-3.5 py-2 font-semibold">Thiết bị và mục đích</th>
                    <th className="px-3.5 py-2 font-semibold">Khung thời gian</th>
                    <th className="px-3.5 py-2 font-semibold">Trạng thái</th>
                    <th className="px-3.5 py-2 text-right font-semibold">Thao tác</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E8EBF0]">
                  {filtered.map((loan) => {
                    const canCancel =
                      isBorrower &&
                      (loan.trangThaiPhieu === 'ChoDuyet' ||
                        loan.trangThaiPhieu === 'DaDuyet');
                    const canExtend =
                      isBorrower &&
                      loan.trangThaiPhieu === 'DangMuon' &&
                      !loan.quaHan &&
                      !loan.coYeuCauGiaHanChoDuyet &&
                      (loan.soLanGiaHanDaDuyet || 0) < (loan.soLanGiaHanToiDa || 1) &&
                      loan.chiTiets?.some((ct) => !ct.ngayTraThucTe);
                    const latestExt =
                      loan.yeuCauGiaHans && loan.yeuCauGiaHans.length > 0
                        ? loan.yeuCauGiaHans[0]
                        : null;
                    return (
                      <tr key={loan.id} className="hover:bg-[#F9FAFB]">
                        <td className="px-3.5 py-2 align-top">
                          <div className="font-mono font-semibold text-[#1D2126]">
                            {loan.maPhieu}
                          </div>
                          <div className="tabular-nums mt-0.5 text-[11px] text-slate-400">
                            Tạo: {formatDateTimeVN(loan.ngayTao)}
                          </div>
                          {isAuditor && (loan.tenNvDuyet || loan.tenNvGiao) && (
                            <div className="mt-1 space-y-0.5 text-[11px] text-slate-500">
                              {loan.tenNvDuyet && <div>Duyệt: {loan.tenNvDuyet}</div>}
                              {loan.tenNvGiao && <div>Giao: {loan.tenNvGiao}</div>}
                            </div>
                          )}
                        </td>

                        {isAuditor && (
                          <td className="px-3.5 py-2 align-top">
                            <div className="font-semibold text-[#1D2126]">{loan.tenNguoiMuon}</div>
                            <div className="font-mono text-[11px] text-slate-500">
                              {loan.maNguoiMuon}
                            </div>
                          </td>
                        )}

                        <td className="px-3.5 py-2 align-top">
                          {loan.chiTiets.some((ct) => ct.maQr) ? (
                            <ul className="space-y-1 text-slate-700">
                              {loan.chiTiets.map((ct) => (
                                <li key={ct.id}>
                                  <span className="font-medium text-[#1D2126]">{ct.tenMauTb}</span>{' '}
                                  <span className="font-mono text-[11px] text-slate-500">
                                    ({ct.maQr}
                                    {ct.soSerial ? `, ${ct.soSerial}` : ''})
                                  </span>
                                  {ct.ngayTraThucTe && (
                                    <span className="ml-1.5 inline-flex rounded-sm border border-emerald-200 bg-emerald-50 px-1.5 py-0.5 text-[10px] font-medium text-emerald-800">
                                      Đã trả:{' '}
                                      {RETURN_CONDITION_LABELS[ct.tinhTrangKhiTra] ||
                                        ct.tinhTrangKhiTra}
                                    </span>
                                  )}
                                </li>
                              ))}
                            </ul>
                          ) : (
                            <ul className="space-y-0.5 text-slate-800">
                              {summarizeItems(loan.chiTiets).map((line) => (
                                <li key={line} className="font-medium">
                                  {line}
                                </li>
                              ))}
                            </ul>
                          )}
                          <div className="mt-1 text-slate-500">{loan.mucDichSuDung}</div>
                          {loan.lyDoTuChoiHuy && (
                            <div className="mt-1 text-rose-700">
                              <strong>Lý do:</strong> {loan.lyDoTuChoiHuy}
                            </div>
                          )}
                          {latestExt && (
                            <div
                              className={`tabular-nums mt-1.5 rounded border px-2.5 py-1.5 text-[11px] ${
                                latestExt.trangThai === 'ChoDuyet'
                                  ? 'border-amber-200 bg-amber-50 text-amber-900'
                                  : latestExt.trangThai === 'DaDuyet'
                                  ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                                  : 'border-rose-200 bg-[#FFF1F2] text-rose-900'
                              }`}
                            >
                              <strong>
                                Gia hạn{' '}
                                {latestExt.trangThai === 'ChoDuyet'
                                  ? 'chờ duyệt'
                                  : latestExt.trangThai === 'DaDuyet'
                                  ? 'đã duyệt'
                                  : 'bị từ chối'}
                                :
                              </strong>{' '}
                              {formatDateTimeVN(latestExt.hanTraCu)} đến{' '}
                              {formatDateTimeVN(latestExt.hanTraDeXuat)}
                              {latestExt.lyDoTuChoi ? ` — Lý do: ${latestExt.lyDoTuChoi}` : ''}
                            </div>
                          )}
                        </td>

                        <td className="tabular-nums whitespace-nowrap px-3.5 py-2 align-top text-slate-700">
                          <div>Dự kiến: {formatDateTimeVN(loan.ngayMuonDuKien)}</div>
                          {loan.ngayGiaoThucTe && (
                            <div className="text-blue-700">
                              Giao: {formatDateTimeVN(loan.ngayGiaoThucTe)}
                            </div>
                          )}
                          <div
                            className={
                              loan.quaHan
                                ? 'font-semibold text-rose-700'
                                : loan.sapDenHan24h
                                ? 'font-semibold text-amber-700'
                                : 'text-slate-500'
                            }
                          >
                            Hạn trả: {formatDateTimeVN(loan.hanTra)}
                          </div>
                        </td>

                        <td className="px-3.5 py-2 align-top">
                          <div className="flex flex-col items-start gap-1">
                            <StatusBadge status={loan.trangThaiPhieu} />
                            {loan.quaHan && (
                              <span className="whitespace-nowrap rounded-sm border border-rose-200 bg-rose-50 px-2 py-0.5 text-[11px] font-medium text-rose-800">
                                Quá hạn
                              </span>
                            )}
                            {!loan.quaHan && loan.sapDenHan24h && (
                              <span className="whitespace-nowrap rounded-sm border border-amber-200 bg-amber-50 px-2 py-0.5 text-[11px] font-medium text-amber-800">
                                Sắp đến hạn (&lt;24h)
                              </span>
                            )}
                            {loan.coYeuCauGiaHanChoDuyet && (
                              <span className="whitespace-nowrap rounded-sm border border-sky-200 bg-sky-50 px-2 py-0.5 text-[11px] font-medium text-sky-800">
                                Chờ duyệt gia hạn
                              </span>
                            )}
                            {loan.soLanGiaHanDaDuyet > 0 && (
                              <span className="whitespace-nowrap rounded-sm border border-emerald-200 bg-emerald-50 px-2 py-0.5 text-[11px] font-medium text-emerald-800">
                                Đã gia hạn {loan.soLanGiaHanDaDuyet}/{loan.soLanGiaHanToiDa} lần
                              </span>
                            )}
                          </div>
                        </td>

                        <td className="px-3.5 py-2 text-right align-top">
                          <div className="flex flex-wrap justify-end gap-1.5">
                            <button
                              type="button"
                              onClick={() => openAuditModal(loan)}
                              className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 font-medium text-[#1D2126] hover:bg-slate-50"
                            >
                              <History className="h-3.5 w-3.5" />
                              Truy vết
                            </button>
                            {canExtend && (
                              <button
                                type="button"
                                onClick={() => openExtensionModal(loan)}
                                className="inline-flex items-center gap-1 rounded border border-sky-200 bg-sky-50 px-2.5 py-1.5 font-semibold text-sky-800 hover:bg-sky-100"
                              >
                                <CalendarPlus className="h-3.5 w-3.5" />
                                Xin gia hạn
                              </button>
                            )}
                            {canCancel && (
                              <button
                                type="button"
                                onClick={() => {
                                  setCancelTarget(loan);
                                  setCancelReason('');
                                }}
                                className="inline-flex items-center gap-1 rounded border border-rose-200 bg-[#FFF1F2] px-2.5 py-1.5 font-semibold text-[#C8102E] hover:bg-rose-100"
                              >
                                <Ban className="h-3.5 w-3.5" />
                                Hủy phiếu
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="tabular-nums border-t border-[#E8EBF0] bg-[#F9FAFB] px-3.5 py-2 text-xs text-slate-500">
          Tổng số phiếu: <strong className="text-[#1D2126]">{filtered.length}</strong>
        </div>
      </div>

      {/* Audit Trail Modal */}
      {auditTarget && (
        <ModalShell
          title={`Truy vết phiếu ${auditTarget.maPhieu}`}
          subtitle={`${auditTarget.tenNguoiMuon} (${auditTarget.maNguoiMuon})`}
          onClose={() => setAuditTarget(null)}
          wide
        >
          <div className="max-h-[72vh] space-y-5 overflow-y-auto p-5 text-xs">
            <div className="grid grid-cols-1 gap-2 rounded border border-[#E8EBF0] bg-[#F8F9FB] p-3.5 sm:grid-cols-2">
              <div className="tabular-nums">
                <span className="text-slate-500">Thời gian tạo:</span>{' '}
                <strong className="text-[#1D2126]">{formatDateTimeVN(auditTarget.ngayTao)}</strong>
              </div>
              <div>
                <span className="text-slate-500">Người duyệt:</span>{' '}
                <strong className="text-[#1D2126]">{auditTarget.tenNvDuyet || '—'}</strong>
              </div>
              <div>
                <span className="text-slate-500">Người xuất kho:</span>{' '}
                <strong className="text-[#1D2126]">{auditTarget.tenNvGiao || '—'}</strong>
              </div>
              <div className="tabular-nums">
                <span className="text-slate-500">Hạn trả hiện tại:</span>{' '}
                <strong className="text-[#1D2126]">{formatDateTimeVN(auditTarget.hanTra)}</strong>
              </div>
            </div>

            <div>
              <h4 className="mb-2.5 font-semibold text-[#1D2126]">Nhật ký chuyển trạng thái</h4>
              {auditLoading ? (
                <div className="flex items-center gap-2 text-slate-500">
                  <Loader2 className="h-4 w-4 animate-spin text-[#C8102E]" />
                  Đang tải nhật ký...
                </div>
              ) : auditError ? (
                <div className="rounded border border-rose-200 bg-[#FFF1F2] p-3 text-rose-900">
                  {auditError}
                </div>
              ) : auditLogs.length === 0 ? (
                <div className="text-slate-400">Chưa có bản ghi nhật ký.</div>
              ) : (
                <ol className="space-y-2 border-l-2 border-[#D8DCE3] pl-4">
                  {auditLogs.map((log) => (
                    <li
                      key={log.id}
                      className="relative rounded border border-[#E8EBF0] bg-white p-3"
                    >
                      <span className="absolute top-4 -left-[22px] h-2.5 w-2.5 rounded-sm border-2 border-white bg-[#C8102E]" />
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex flex-wrap items-center gap-1.5">
                          {log.trangThaiCu ? (
                            <>
                              <StatusBadge status={log.trangThaiCu} />
                              <span className="text-slate-400">sang</span>
                            </>
                          ) : (
                            <span className="text-slate-500">Khởi tạo:</span>
                          )}
                          <StatusBadge status={log.trangThaiMoi} />
                        </div>
                        <span className="tabular-nums font-mono text-[11px] text-slate-500">
                          {formatDateTimeVN(log.thoiGianThayDoi)}
                        </span>
                      </div>
                      <div className="mt-1.5 text-slate-600">
                        Thực hiện bởi:{' '}
                        <strong className="text-[#1D2126]">
                          {log.tenNguoiThucHien || 'Hệ thống'}
                        </strong>
                        {log.maNguoiThucHien && (
                          <span className="font-mono text-slate-400">
                            {' '}
                            ({log.maNguoiThucHien})
                          </span>
                        )}
                      </div>
                      {log.lyDo && (
                        <div className="mt-0.5 text-slate-500">Ghi chú: {log.lyDo}</div>
                      )}
                    </li>
                  ))}
                </ol>
              )}
            </div>

            <div>
              <h4 className="mb-2 font-semibold text-[#1D2126]">
                Chi tiết cá thể ({auditTarget.chiTiets?.length || 0})
              </h4>
              <div className="overflow-x-auto rounded border border-[#D8DCE3]">
                <table className="w-full text-left">
                  <thead className="border-b border-[#D8DCE3] bg-[#F8F9FB] text-slate-600">
                    <tr>
                      <th className="px-3 py-2 font-semibold">Mẫu thiết bị</th>
                      <th className="px-3 py-2 font-semibold">Mã QR và Serial</th>
                      <th className="px-3 py-2 font-semibold">Nhận trả</th>
                      <th className="px-3 py-2 font-semibold">Người nhận</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#E8EBF0]">
                    {(auditTarget.chiTiets || []).map((ct) => (
                      <tr key={ct.id}>
                        <td className="px-3 py-2 font-medium text-[#1D2126]">{ct.tenMauTb}</td>
                        <td className="px-3 py-2 font-mono text-slate-600">
                          {ct.maQr ? `${ct.maQr} / ${ct.soSerial || '—'}` : 'Chưa gán'}
                        </td>
                        <td className="tabular-nums px-3 py-2 text-slate-600">
                          {ct.ngayTraThucTe
                            ? `${formatDateTimeVN(ct.ngayTraThucTe)} (${
                                RETURN_CONDITION_LABELS[ct.tinhTrangKhiTra] || ct.tinhTrangKhiTra
                              })`
                            : 'Chưa trả'}
                        </td>
                        <td className="px-3 py-2 text-slate-600">{ct.tenNvNhanTra || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div className="flex justify-end border-t border-[#E8EBF0] px-5 py-3">
            <button
              type="button"
              onClick={() => setAuditTarget(null)}
              className="rounded border border-[#D8DCE3] bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Đóng
            </button>
          </div>
        </ModalShell>
      )}

      {/* Request Extension Modal */}
      {extTarget && (
        <ModalShell
          title={`Xin gia hạn phiếu ${extTarget.maPhieu}`}
          onClose={() => setExtTarget(null)}
        >
          <form onSubmit={handleSubmitExtension}>
            <div className="space-y-3 p-5 text-xs text-slate-600">
              <div className="space-y-1 rounded border border-[#E8EBF0] bg-[#F8F9FB] p-3">
                <div className="tabular-nums">
                  Hạn trả hiện tại:{' '}
                  <strong className="text-[#1D2126]">{formatDateTimeVN(extTarget.hanTra)}</strong>
                </div>
                <div className="tabular-nums">
                  Đã dùng{' '}
                  <strong>
                    {extTarget.soLanGiaHanDaDuyet || 0}/{extTarget.soLanGiaHanToiDa || 1} lần
                  </strong>
                  , tối đa <strong>{extTarget.soNgayGiaHanToiDa || 3} ngày</strong> mỗi lần.
                </div>
              </div>

              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Hạn trả đề xuất mới
                </label>
                <input
                  type="datetime-local"
                  value={extDueDate}
                  onChange={(e) => setExtDueDate(e.target.value)}
                  className="tabular-nums w-full rounded border border-[#D8DCE3] px-3 py-2 text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
                />
              </div>

              <div>
                <div className="mb-1 flex items-center justify-between">
                  <label className="font-semibold text-slate-700">Lý do gia hạn</label>
                  <span className="tabular-nums text-[11px] text-slate-400">
                    {extReason.length}/255
                  </span>
                </div>
                <textarea
                  rows={3}
                  maxLength={255}
                  value={extReason}
                  onChange={(e) => setExtReason(e.target.value)}
                  placeholder="Ví dụ: Cần thêm thời gian hoàn thiện demo đồ án tại phòng Lab"
                  className="w-full rounded border border-[#D8DCE3] px-3 py-2 text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
                />
              </div>

              {extError && (
                <div className="rounded border border-rose-200 bg-[#FFF1F2] p-2.5 text-rose-900">
                  {extError}
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-[#E8EBF0] px-5 py-3">
              <button
                type="button"
                onClick={() => setExtTarget(null)}
                className="rounded border border-[#D8DCE3] bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={extSubmitting}
                className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25] disabled:opacity-60"
              >
                {extSubmitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Xác nhận
              </button>
            </div>
          </form>
        </ModalShell>
      )}

      {/* Confirm Cancel Modal */}
      {cancelTarget && (
        <ModalShell
          title="Xác nhận hủy phiếu mượn"
          onClose={() => setCancelTarget(null)}
        >
          <form onSubmit={handleConfirmCancel}>
            <div className="space-y-3 p-5 text-xs text-slate-600">
              <p>
                Hủy phiếu{' '}
                <strong className="font-mono text-[#1D2126]">{cancelTarget.maPhieu}</strong>? Số
                lượng thiết bị đang giữ chỗ sẽ được giải phóng ngay.
              </p>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Lý do hủy (không bắt buộc)
                </label>
                <textarea
                  rows={2}
                  maxLength={255}
                  value={cancelReason}
                  onChange={(e) => setCancelReason(e.target.value)}
                  placeholder="Ví dụ: Đổi lịch thực hành"
                  className="w-full rounded border border-[#D8DCE3] px-3 py-2 text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
                />
              </div>
            </div>
            <div className="flex justify-end gap-2 border-t border-[#E8EBF0] px-5 py-3">
              <button
                type="button"
                onClick={() => setCancelTarget(null)}
                className="rounded border border-[#D8DCE3] bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={canceling}
                className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25] disabled:opacity-60"
              >
                {canceling && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Xác nhận
              </button>
            </div>
          </form>
        </ModalShell>
      )}
    </div>
  );
}
