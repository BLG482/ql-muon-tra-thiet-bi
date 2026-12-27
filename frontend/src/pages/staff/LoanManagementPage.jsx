import { Fragment, useEffect, useState } from 'react';
import {
  AlertCircle,
  AlertTriangle,
  BellRing,
  CalendarDays,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  ClipboardCheck,
  Loader2,
  PackageCheck,
  QrCode,
  RefreshCw,
  RotateCcw,
  Search,
  Wallet,
  XCircle,
} from 'lucide-react';
import { muonTraApi } from '../../api/muonTraApi';
import { thietBiApi } from '../../api/thietBiApi';
import { viPhamApi } from '../../api/viPhamApi';
import { useAuth } from '../../context/AuthContext';
import {
  RETURN_CONDITION_LABELS,
  ROLES,
  VIOLATION_TYPE_LABELS,
} from '../../utils/constants';
import { formatCurrencyVND, formatDateTimeVN } from '../../utils/formatters';
import StatusBadge from '../../components/common/StatusBadge';
import ModalShell from '../../components/common/ModalShell';

const NOTEBOOK_TABS = [
  { key: 'CHO_DUYET', label: 'Chờ duyệt' },
  { key: 'CHO_GIA_HAN', label: 'Chờ duyệt gia hạn' },
  { key: 'DA_DUYET', label: 'Đã duyệt - Chờ giao' },
  { key: 'DANG_MUON', label: 'Đang mượn' },
  { key: 'QUA_HAN', label: 'Quá hạn', danger: true },
  { key: 'DA_HOAN_THANH', label: 'Đã hoàn thành' },
  { key: 'DA_HUY_TU_CHOI', label: 'Đã hủy / Từ chối' },
];

const RETURN_CONDITIONS = [
  { value: 'Tot', label: 'Tốt (về Sẵn sàng)' },
  { value: 'HuHongNhe', label: 'Hư hỏng nhẹ (Chờ bảo trì)' },
  { value: 'HuHongNang', label: 'Hư hỏng nặng (Chờ bảo trì)' },
  { value: 'Mat', label: 'Mất thiết bị (Đã mất)' },
];

const WEEKDAY_FILTERS = [
  { key: 'ALL', label: 'Tất cả' },
  { key: 0, label: 'T2' },
  { key: 1, label: 'T3' },
  { key: 2, label: 'T4' },
  { key: 3, label: 'T5' },
  { key: 4, label: 'T6' },
  { key: 5, label: 'T7' },
  { key: 6, label: 'CN' },
];

const WEEKDAY_NAMES_VI = [
  'Chủ nhật',
  'Thứ 2',
  'Thứ 3',
  'Thứ 4',
  'Thứ 5',
  'Thứ 6',
  'Thứ 7',
];

function getMondayOfWeek(weekOffset = 0) {
  const d = new Date();
  d.setHours(0, 0, 0, 0);
  const day = d.getDay();
  const diffToMon = day === 0 ? -6 : 1 - day;
  d.setDate(d.getDate() + diffToMon + weekOffset * 7);
  return d;
}

function formatShortDate(date) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}`;
}

function getIsoWeekNumber(date) {
  const d = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
  const dayNum = d.getUTCDay() || 7;
  d.setUTCDate(d.getUTCDate() + 4 - dayNum);
  const yearStart = new Date(Date.UTC(d.getUTCFullYear(), 0, 1));
  return Math.ceil(((d - yearStart) / 86400000 + 1) / 7);
}

function getDayIndexMon0(date) {
  const day = date.getDay();
  return day === 0 ? 6 : day - 1;
}

function getLoanDayKey(isoStr) {
  if (!isoStr) return 'unknown';
  const d = new Date(isoStr);
  if (Number.isNaN(d.getTime())) return 'unknown';
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

function formatDayGroupHeader(dayKey) {
  if (dayKey === 'unknown') return 'Chưa xác định ngày';
  const [y, m, d] = dayKey.split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  const pad = (n) => String(n).padStart(2, '0');
  return `${WEEKDAY_NAMES_VI[dt.getDay()]} (${pad(d)}/${pad(m)}/${y})`;
}

function summarizeItems(chiTiets = []) {
  const counts = {};
  for (const item of chiTiets) {
    counts[item.tenMauTb] = (counts[item.tenMauTb] || 0) + 1;
  }
  return Object.entries(counts).map(([name, qty]) => `${name} × ${qty}`);
}

function matchesTab(pm, tabKey) {
  switch (tabKey) {
    case 'CHO_DUYET':
      return pm.trangThaiPhieu === 'ChoDuyet';
    case 'CHO_GIA_HAN':
      return false;
    case 'DA_DUYET':
      return pm.trangThaiPhieu === 'DaDuyet';
    case 'DANG_MUON':
      return pm.trangThaiPhieu === 'DangMuon' && !pm.quaHan;
    case 'QUA_HAN':
      return Boolean(pm.quaHan);
    case 'DA_HOAN_THANH':
      return pm.trangThaiPhieu === 'DaHoanThanh';
    case 'DA_HUY_TU_CHOI':
      return pm.trangThaiPhieu === 'DaHuy' || pm.trangThaiPhieu === 'TuChoi';
    default:
      return true;
  }
}

export default function LoanManagementPage() {
  const { user } = useAuth();
  const canAct = user?.vaiTro === ROLES.STAFF || user?.vaiTro === ROLES.ADMIN;

  const [allLoans, setAllLoans] = useState([]);
  const [pendingExtensions, setPendingExtensions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [activeTab, setActiveTab] = useState('CHO_DUYET');
  const [scheduleMode, setScheduleMode] = useState('ALL'); // 'ALL' | 'WEEK'
  const [weekOffset, setWeekOffset] = useState(0);
  const [weekdayFilter, setWeekdayFilter] = useState('ALL');
  const [groupByDay, setGroupByDay] = useState(false);
  const [keyword, setKeyword] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [feedback, setFeedback] = useState(null);

  // Modals
  const [approveTarget, setApproveTarget] = useState(null);
  const [rejectTarget, setRejectTarget] = useState(null);
  const [rejectReason, setRejectReason] = useState('');
  const [rejectError, setRejectError] = useState('');

  const [approveExtTarget, setApproveExtTarget] = useState(null);
  const [rejectExtTarget, setRejectExtTarget] = useState(null);
  const [rejectExtReason, setRejectExtReason] = useState('');
  const [rejectExtError, setRejectExtError] = useState('');

  const [handoverTarget, setHandoverTarget] = useState(null);
  const [handoverInputs, setHandoverInputs] = useState({}); // { [ctId]: { code, condition } }
  const [readyUnitsByMau, setReadyUnitsByMau] = useState({}); // { [mauTbId]: UnitSummary[] }
  const [handoverError, setHandoverError] = useState('');

  const [returnTarget, setReturnTarget] = useState(null);
  const [returnSelections, setReturnSelections] = useState({}); // { [ctId]: { checked, condition, note } }
  const [returnError, setReturnError] = useState('');

  // U13 — Violations & Payment Modal
  const [violationTarget, setViolationTarget] = useState(null);
  const [violationList, setViolationList] = useState([]);
  const [violationPreview, setViolationPreview] = useState(null);
  const [violationLoading, setViolationLoading] = useState(false);
  const [violationError, setViolationError] = useState('');
  const [vpForm, setVpForm] = useState({
    loaiViPham: 'HuHong',
    chiTietPmId: '',
    soNgayTre: '0',
    chiPhiDenBu: '0',
    moTa: '',
  });
  const [payingId, setPayingId] = useState(null);

  // U13 — Overdue Reminder Modal
  const [reminderTarget, setReminderTarget] = useState(null);
  const [reminderNote, setReminderNote] = useState('');
  const [reminderError, setReminderError] = useState('');

  const [submitting, setSubmitting] = useState(false);

  const loadLoans = async (kw = appliedKeyword) => {
    setLoading(true);
    try {
      const params = {};
      if (kw.trim()) params.keyword = kw.trim();
      const [loansRes, extRes] = await Promise.all([
        muonTraApi.listLoans(params),
        muonTraApi.listExtensions({ trangThai: 'ChoDuyet', ...params }),
      ]);
      setAllLoans(loansRes.data || []);
      setPendingExtensions(extRes.data || []);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không tải được danh sách phiếu mượn.',
      });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadLoans('');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleSearch = (e) => {
    e.preventDefault();
    const trimmed = keyword.trim();
    setAppliedKeyword(trimmed);
    loadLoans(trimmed);
  };

  const handleReset = () => {
    setKeyword('');
    setAppliedKeyword('');
    loadLoans('');
  };

  // U9 — Approve
  const confirmApprove = async () => {
    if (!approveTarget) return;
    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await muonTraApi.approveLoan(approveTarget.id);
      setApproveTarget(null);
      setFeedback({
        type: 'success',
        text: `Đã phê duyệt phiếu ${res.data.maPhieu} → chuyển sang tab "Đã duyệt - Chờ giao".`,
      });
      await loadLoans();
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Phê duyệt thất bại.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  // U9 — Reject
  const confirmReject = async (e) => {
    e.preventDefault();
    if (!rejectTarget) return;
    const trimmed = rejectReason.trim();
    if (!trimmed) {
      setRejectError('Vui lòng nhập lý do từ chối phiếu mượn.');
      return;
    }
    if (trimmed.length < 5) {
      setRejectError('Lý do từ chối phải có ít nhất 5 ký tự.');
      return;
    }
    setRejectError('');
    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await muonTraApi.rejectLoan(rejectTarget.id, { lyDoTuChoi: trimmed });
      setRejectTarget(null);
      setRejectReason('');
      setFeedback({
        type: 'success',
        text: `Đã từ chối phiếu ${res.data.maPhieu} và giải phóng giữ chỗ thiết bị.`,
      });
      await loadLoans();
    } catch (err) {
      setRejectError(err.response?.data?.message || 'Từ chối phiếu thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  // U11 — Handover QR (Xử lý 2 ACID)
  const openHandoverModal = async (loan) => {
    setHandoverTarget(loan);
    setHandoverError('');
    const initInputs = {};
    const mauIds = new Set();
    for (const ct of loan.chiTiets || []) {
      initInputs[ct.id] = { code: '', condition: 'Bình thường, đầy đủ phụ kiện' };
      mauIds.add(ct.mauTbId);
    }
    setHandoverInputs(initInputs);

    const unitsMap = {};
    await Promise.all(
      [...mauIds].map(async (mauId) => {
        try {
          const res = await thietBiApi.getAvailableUnits(mauId);
          unitsMap[mauId] = res.data || [];
        } catch {
          unitsMap[mauId] = [];
        }
      })
    );
    setReadyUnitsByMau(unitsMap);
  };

  const confirmHandover = async (e) => {
    e.preventDefault();
    if (!handoverTarget) return;
    setHandoverError('');

    const details = handoverTarget.chiTiets || [];
    const seenCodes = new Set();
    const items = [];

    for (const ct of details) {
      const entry = handoverInputs[ct.id] || {};
      const code = (entry.code || '').trim();
      if (!code) {
        setHandoverError(`Vui lòng nhập hoặc chọn mã QR/Serial cho "${ct.tenMauTb}".`);
        return;
      }
      const norm = code.toLowerCase();
      if (seenCodes.has(norm)) {
        setHandoverError(`Mã QR/Serial "${code}" bị nhập trùng cho 2 thiết bị trong cùng phiếu.`);
        return;
      }
      seenCodes.add(norm);
      items.push({
        chiTietPmId: ct.id,
        maQrOrSerial: code,
        tinhTrangKhiGiao: (entry.condition || '').trim() || 'Bình thường, đầy đủ phụ kiện',
      });
    }

    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await muonTraApi.handoverLoan(handoverTarget.id, { items });
      setHandoverTarget(null);
      setFeedback({
        type: 'success',
        text: `Đã xuất kho bàn giao phiếu ${res.data.maPhieu} → chuyển sang "Đang mượn" (ACID Transaction hoàn tất).`,
      });
      await loadLoans();
    } catch (err) {
      setHandoverError(err.response?.data?.message || 'Xuất kho bàn giao thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  // U12 — Return (Xử lý 3)
  const openReturnModal = (loan) => {
    setReturnTarget(loan);
    setReturnError('');
    const init = {};
    for (const ct of loan.chiTiets || []) {
      if (!ct.ngayTraThucTe) {
        init[ct.id] = { checked: true, condition: 'Tot', note: '' };
      }
    }
    setReturnSelections(init);
  };

  const confirmReturn = async (e) => {
    e.preventDefault();
    if (!returnTarget) return;
    setReturnError('');

    const items = [];
    for (const ct of returnTarget.chiTiets || []) {
      if (ct.ngayTraThucTe) continue;
      const sel = returnSelections[ct.id];
      if (sel?.checked) {
        items.push({
          chiTietPmId: ct.id,
          tinhTrangKhiTra: sel.condition || 'Tot',
          ghiChu: (sel.note || '').trim() || null,
        });
      }
    }

    if (items.length === 0) {
      setReturnError('Vui lòng tích chọn ít nhất 1 thiết bị để nhận trả.');
      return;
    }

    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await muonTraApi.returnLoan(returnTarget.id, { items });
      setReturnTarget(null);
      const updated = res.data;
      let msg = `Đã nhận trả ${items.length} thiết bị cho phiếu ${updated.maPhieu}. `;
      if (updated.trangThaiPhieu === 'DaHoanThanh') {
        msg += 'Phiếu đã được chốt "Đã hoàn thành".';
      } else if (updated.soViPhamChuaThanhToan > 0) {
        msg += `Phát sinh ${updated.soViPhamChuaThanhToan} biên bản phạt (${formatCurrencyVND(
          updated.tongTienPhatChuaThanhToan
        )}) — chưa đóng phiếu cho tới khi thu phạt xong.`;
      } else {
        msg += 'Phiếu vẫn giữ "Đang mượn" vì còn thiết bị chưa hoàn trả.';
      }
      setFeedback({ type: 'success', text: msg });
      await loadLoans();
    } catch (err) {
      setReturnError(err.response?.data?.message || 'Nhận trả thiết bị thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  // U10 — Approve Extension
  const confirmApproveExtension = async () => {
    if (!approveExtTarget) return;
    setSubmitting(true);
    setFeedback(null);
    try {
      await muonTraApi.reviewExtension(approveExtTarget.id, { chapNhan: true });
      const maPhieu = approveExtTarget.maPhieu;
      setApproveExtTarget(null);
      setFeedback({
        type: 'success',
        text: `Đã phê duyệt gia hạn cho phiếu ${maPhieu} và gửi thông báo tới người mượn.`,
      });
      await loadLoans();
    } catch (err) {
      setApproveExtTarget(null);
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Phê duyệt gia hạn thất bại.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  // U10 — Reject Extension
  const confirmRejectExtension = async (e) => {
    e.preventDefault();
    if (!rejectExtTarget) return;
    const trimmed = rejectExtReason.trim();
    if (!trimmed) {
      setRejectExtError('Vui lòng nhập lý do từ chối gia hạn.');
      return;
    }
    if (trimmed.length < 5) {
      setRejectExtError('Lý do từ chối gia hạn phải có ít nhất 5 ký tự.');
      return;
    }
    setRejectExtError('');
    setSubmitting(true);
    setFeedback(null);
    try {
      await muonTraApi.reviewExtension(rejectExtTarget.id, {
        chapNhan: false,
        lyDoTuChoi: trimmed,
      });
      const maPhieu = rejectExtTarget.maPhieu;
      setRejectExtTarget(null);
      setRejectExtReason('');
      setFeedback({
        type: 'success',
        text: `Đã từ chối yêu cầu gia hạn của phiếu ${maPhieu} và gửi thông báo tới người mượn.`,
      });
      await loadLoans();
    } catch (err) {
      setRejectExtError(err.response?.data?.message || 'Từ chối gia hạn thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  // U13 — Violations & Payment
  const loadViolationModalData = async (loan) => {
    setViolationLoading(true);
    setViolationError('');
    try {
      const [listRes, previewRes] = await Promise.all([
        viPhamApi.listViolations({ phieuMuonId: loan.id }),
        viPhamApi.getViolationPreview(loan.id),
      ]);
      setViolationList(listRes.data || []);
      const preview = previewRes.data || null;
      setViolationPreview(preview);
      setVpForm({
        loaiViPham: preview?.soNgayTreHienTai > 0 ? 'TreHan' : 'HuHong',
        chiTietPmId: '',
        soNgayTre: String(preview?.soNgayTreHienTai || 0),
        chiPhiDenBu: '0',
        moTa: '',
      });
    } catch (err) {
      setViolationError(err.response?.data?.message || 'Không tải được dữ liệu biên bản vi phạm.');
    } finally {
      setViolationLoading(false);
    }
  };

  const openViolationModal = async (loan) => {
    setViolationTarget(loan);
    setViolationList([]);
    setViolationPreview(null);
    await loadViolationModalData(loan);
  };

  const handleCreateViolation = async (e) => {
    e.preventDefault();
    if (!violationTarget) return;
    setViolationError('');

    const days = Number(vpForm.soNgayTre || 0);
    const comp = Number(vpForm.chiPhiDenBu || 0);
    const trimmedDesc = vpForm.moTa.trim();

    if (Number.isNaN(days) || days < 0 || !Number.isInteger(days)) {
      setViolationError('Số ngày trễ phải là số nguyên không âm.');
      return;
    }
    if (Number.isNaN(comp) || comp < 0) {
      setViolationError('Chi phí đền bù không được âm.');
      return;
    }
    if (vpForm.loaiViPham === 'TreHan' && days <= 0) {
      setViolationError('Vi phạm trễ hạn phải có số ngày trễ lớn hơn 0.');
      return;
    }
    if (trimmedDesc.length < 5) {
      setViolationError('Mô tả vi phạm phải có ít nhất 5 ký tự.');
      return;
    }
    const unitRate = Number(violationPreview?.donGiaPhatTre || 0);
    const estTotal = days * unitRate + comp;
    if (estTotal <= 0) {
      setViolationError('Tổng tiền phạt (phạt trễ + đền bù) phải lớn hơn 0đ.');
      return;
    }

    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await viPhamApi.createViolation({
        phieuMuonId: violationTarget.id,
        chiTietPmId: vpForm.chiTietPmId ? Number(vpForm.chiTietPmId) : null,
        loaiViPham: vpForm.loaiViPham,
        soNgayTre: days,
        chiPhiDenBu: comp,
        moTa: trimmedDesc,
      });
      setFeedback({
        type: 'success',
        text: `Đã lập biên bản vi phạm ${res.data.maViPham} (${formatCurrencyVND(
          res.data.tongTienPhat
        )}) cho phiếu ${violationTarget.maPhieu}.`,
      });
      await Promise.all([loadViolationModalData(violationTarget), loadLoans()]);
    } catch (err) {
      setViolationError(err.response?.data?.message || 'Lập biên bản vi phạm thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  const handlePayViolation = async (vp) => {
    if (!violationTarget) return;
    setPayingId(vp.id);
    setViolationError('');
    setFeedback(null);
    try {
      const res = await viPhamApi.payViolation(vp.id);
      const updated = res.data;
      setFeedback({
        type: 'success',
        text: updated.phieuDaHoanThanh
          ? `Đã thu phạt biên bản ${updated.maViPham}. Phiếu ${updated.maPhieu} đã tự động chốt "Đã hoàn thành".`
          : `Đã xác nhận thu phạt biên bản ${updated.maViPham} (${formatCurrencyVND(
              updated.tongTienPhat
            )}).`,
      });
      await Promise.all([loadViolationModalData(violationTarget), loadLoans()]);
      if (updated.phieuDaHoanThanh) {
        setViolationTarget((prev) =>
          prev ? { ...prev, trangThaiPhieu: 'DaHoanThanh' } : prev
        );
      }
    } catch (err) {
      setViolationError(err.response?.data?.message || 'Xác nhận thu phạt thất bại.');
    } finally {
      setPayingId(null);
    }
  };

  const applySuggestedCompensation = (percent) => {
    const selected = violationPreview?.chiTiets?.find(
      (ct) => String(ct.chiTietPmId) === String(vpForm.chiTietPmId)
    );
    if (!selected?.giaTriThietBi) return;
    const val = Math.round((Number(selected.giaTriThietBi) * percent) / 100);
    setVpForm((prev) => ({ ...prev, chiPhiDenBu: String(val) }));
  };

  // U13 — Overdue Reminder
  const confirmSendReminder = async (e) => {
    e.preventDefault();
    if (!reminderTarget) return;
    setReminderError('');
    setSubmitting(true);
    setFeedback(null);
    try {
      await viPhamApi.sendOverdueReminder(reminderTarget.id, {
        noiDungBoSung: reminderNote.trim() || undefined,
      });
      const maPhieu = reminderTarget.maPhieu;
      setReminderTarget(null);
      setReminderNote('');
      setFeedback({
        type: 'success',
        text: `Đã gửi thông báo đôn đốc quá hạn cho người mượn của phiếu ${maPhieu}.`,
      });
    } catch (err) {
      setReminderError(err.response?.data?.message || 'Gửi đôn đốc quá hạn thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  const weekMonday = getMondayOfWeek(weekOffset);
  const weekSunday = new Date(weekMonday);
  weekSunday.setDate(weekMonday.getDate() + 6);
  const weekSundayEnd = new Date(weekSunday);
  weekSundayEnd.setHours(23, 59, 59, 999);
  const weekNumber = getIsoWeekNumber(weekMonday);

  const visibleLoans = allLoans
    .filter((pm) => matchesTab(pm, activeTab))
    .filter((pm) => {
      if (scheduleMode !== 'WEEK') return true;
      const dt = new Date(pm.ngayMuonDuKien || pm.ngayTao);
      if (Number.isNaN(dt.getTime())) return false;
      if (dt < weekMonday || dt > weekSundayEnd) return false;
      if (weekdayFilter !== 'ALL' && getDayIndexMon0(dt) !== weekdayFilter) return false;
      return true;
    });

  const groupedLoanSections = (() => {
    if (!groupByDay) return null;
    const map = new Map();
    for (const loan of visibleLoans) {
      const key = getLoanDayKey(loan.ngayMuonDuKien || loan.ngayTao);
      if (!map.has(key)) map.set(key, []);
      map.get(key).push(loan);
    }
    return Array.from(map.entries()).sort((a, b) => a[0].localeCompare(b[0]));
  })();

  const renderLoanRow = (loan) => (
    <tr key={loan.id} className="hover:bg-[#F9FAFB]">
      <td className="px-3.5 py-2 align-top">
        <div className="font-mono font-bold text-[#1D2126]">{loan.maPhieu}</div>
        <div className="tabular-nums mt-0.5 text-[11px] text-neutral-400">
          {formatDateTimeVN(loan.ngayTao)}
        </div>
      </td>
      <td className="px-3.5 py-2 align-top">
        <div className="font-semibold text-[#1D2126]">{loan.tenNguoiMuon}</div>
        <div className="font-mono text-[11px] text-[#5C6370]">{loan.maNguoiMuon}</div>
      </td>
      <td className="px-3.5 py-2 align-top">
        {loan.chiTiets.some((ct) => ct.maQr) ? (
          <ul className="space-y-0.5">
            {loan.chiTiets.map((ct) => (
              <li key={ct.id} className="text-[#1D2126]">
                <span className="font-medium">{ct.tenMauTb}</span>{' '}
                <span className="font-mono text-[11px] text-[#5C6370]">
                  ({ct.maQr || 'chưa gán'})
                </span>
                {ct.ngayTraThucTe && (
                  <span className="ml-1.5 rounded-sm bg-emerald-100 px-1.5 py-0.5 text-[10.5px] text-emerald-800">
                    Đã trả: {RETURN_CONDITION_LABELS[ct.tinhTrangKhiTra] || ct.tinhTrangKhiTra}
                  </span>
                )}
              </li>
            ))}
          </ul>
        ) : (
          <ul className="space-y-0.5 text-[#1D2126]">
            {summarizeItems(loan.chiTiets).map((line) => (
              <li key={line} className="font-medium">
                {line}
              </li>
            ))}
          </ul>
        )}
        <div className="mt-0.5 text-[11.5px] text-[#5C6370]">{loan.mucDichSuDung}</div>
        {loan.lyDoTuChoiHuy && (
          <div className="mt-0.5 text-[11.5px] text-rose-700">
            <strong>Lý do:</strong> {loan.lyDoTuChoiHuy}
          </div>
        )}
        {loan.soViPhamChuaThanhToan > 0 && (
          <div className="tabular-nums mt-0.5 text-[11.5px] font-semibold text-rose-700">
            Nợ phạt: {formatCurrencyVND(loan.tongTienPhatChuaThanhToan)} (
            {loan.soViPhamChuaThanhToan} biên bản)
          </div>
        )}
      </td>
      <td className="tabular-nums whitespace-nowrap px-3.5 py-2 align-top text-[#1D2126]">
        <div>{formatDateTimeVN(loan.ngayMuonDuKien)}</div>
        <div className={loan.quaHan ? 'font-semibold text-rose-700' : 'text-[#5C6370]'}>
          → {formatDateTimeVN(loan.hanTra)}
        </div>
      </td>
      <td className="px-3.5 py-2 align-top">
        <div className="flex flex-col items-start gap-1">
          <StatusBadge status={loan.trangThaiPhieu} />
          {loan.quaHan && (
            <span className="whitespace-nowrap rounded-sm border border-rose-200 bg-rose-50 px-1.5 py-0.5 text-[10.5px] font-medium text-rose-800">
              Quá hạn
            </span>
          )}
          {!loan.quaHan && loan.sapDenHan24h && (
            <span className="whitespace-nowrap rounded-sm border border-amber-200 bg-amber-50 px-1.5 py-0.5 text-[10.5px] font-medium text-amber-800">
              Sắp đến hạn (&lt;24h)
            </span>
          )}
          {loan.coYeuCauGiaHanChoDuyet && (
            <span className="whitespace-nowrap rounded-sm border border-sky-200 bg-sky-50 px-1.5 py-0.5 text-[10.5px] font-medium text-sky-800">
              Chờ duyệt gia hạn
            </span>
          )}
        </div>
      </td>
      <td className="px-3.5 py-2 text-right align-top">
        {!canAct ? (
          <span className="text-neutral-300">Chỉ xem</span>
        ) : loan.trangThaiPhieu === 'ChoDuyet' ? (
          <div className="inline-flex items-center justify-end gap-1.5 whitespace-nowrap">
            <button
              type="button"
              onClick={() => {
                setRejectTarget(loan);
                setRejectReason('');
                setRejectError('');
              }}
              className="inline-flex items-center gap-1 rounded border border-rose-200 bg-rose-50 px-2 py-1 font-semibold text-[#C8102E] hover:bg-rose-100"
            >
              <XCircle className="h-3.5 w-3.5" />
              Từ chối
            </button>
            <button
              type="button"
              onClick={() => setApproveTarget(loan)}
              className="inline-flex items-center gap-1 rounded bg-[#C8102E] px-2 py-1 font-semibold text-white hover:bg-[#A30D25]"
            >
              <ClipboardCheck className="h-3.5 w-3.5" />
              Phê duyệt
            </button>
          </div>
        ) : loan.trangThaiPhieu === 'DaDuyet' ? (
          <button
            type="button"
            onClick={() => openHandoverModal(loan)}
            className="inline-flex items-center gap-1 whitespace-nowrap rounded bg-[#2E333A] px-2.5 py-1 font-semibold text-white hover:bg-[#1E2228]"
          >
            <PackageCheck className="h-3.5 w-3.5" />
            Xuất kho QR
          </button>
        ) : loan.trangThaiPhieu === 'DangMuon' ? (
          <div className="flex flex-wrap justify-end gap-1.5">
            {loan.chiTiets.some((ct) => !ct.ngayTraThucTe) && (
              <button
                type="button"
                onClick={() => openReturnModal(loan)}
                className="inline-flex items-center gap-1 whitespace-nowrap rounded bg-[#C8102E] px-2 py-1 font-semibold text-white hover:bg-[#A30D25]"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Nhận trả
              </button>
            )}
            {loan.quaHan && (
              <button
                type="button"
                onClick={() => {
                  setReminderTarget(loan);
                  setReminderNote('');
                  setReminderError('');
                }}
                className="inline-flex items-center gap-1 whitespace-nowrap rounded border border-amber-300 bg-amber-50 px-2 py-1 font-semibold text-amber-900 hover:bg-amber-100"
              >
                <BellRing className="h-3.5 w-3.5" />
                Đôn đốc
              </button>
            )}
            <button
              type="button"
              onClick={() => openViolationModal(loan)}
              className={`inline-flex items-center gap-1 whitespace-nowrap rounded border px-2 py-1 font-semibold ${
                loan.soViPhamChuaThanhToan > 0
                  ? 'border-rose-300 bg-rose-50 text-[#C8102E] hover:bg-rose-100'
                  : 'border-[#D8DCE3] bg-white text-[#1D2126] hover:bg-neutral-50'
              }`}
            >
              <AlertTriangle className="h-3.5 w-3.5" />
              Vi phạm
              {loan.soViPhamChuaThanhToan > 0 && ` (${loan.soViPhamChuaThanhToan})`}
            </button>
          </div>
        ) : loan.trangThaiPhieu === 'DaHoanThanh' ? (
          <button
            type="button"
            onClick={() => openViolationModal(loan)}
            className="inline-flex items-center gap-1 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-2 py-1 font-medium text-[#1D2126] hover:bg-neutral-50"
          >
            <AlertTriangle className="h-3.5 w-3.5" />
            Vi phạm
          </button>
        ) : (
          <span className="text-neutral-300">—</span>
        )}
      </td>
    </tr>
  );

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold tracking-tight text-[#1D2126]">
            Duyệt phiếu và giao nhận thiết bị
          </h1>
          <p className="mt-0.5 text-[13px] text-slate-500">
            Xét duyệt giữ chỗ, xử lý gia hạn, bàn giao bằng mã QR, nhận trả và quản lý vi phạm.
          </p>
        </div>
      </div>

      {!canAct && (
        <div className="rounded border border-amber-200 bg-amber-50 px-3.5 py-2 text-xs text-amber-900">
          Bạn đang xem ở chế độ tra cứu. Chỉ Nhân viên quản lý hoặc Quản trị viên mới thực hiện phê
          duyệt, xuất kho QR và nhận trả thiết bị.
        </div>
      )}

      {feedback && (
        <div
          className={`flex items-start gap-2 rounded border p-3 text-xs ${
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

      {/* Unified Notebook Tabs Ledger Sheet (Hình 3.21) */}
      <div className="overflow-hidden rounded border border-[#D8DCE3] bg-white">
        <form
          onSubmit={handleSearch}
          className="flex flex-col items-stretch gap-2.5 border-b border-[#E8EBF0] bg-[#F9FAFB] px-3.5 py-2 sm:flex-row sm:items-center"
        >
          <div className="flex shrink-0 items-center gap-2 text-xs font-semibold text-[#1D2126]">
            <QrCode className="h-4 w-4 text-[#C8102E]" />
            Tìm mã QR hoặc phiếu
          </div>
          <input
            type="text"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Nhập mã phiếu (PM...), mã QR (QR-TB-...), người mượn hoặc tên thiết bị"
            className="flex-1 rounded border border-[#D8DCE3] bg-white px-3 py-1.5 font-mono text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
          />
          <div className="flex gap-2">
            <button
              type="submit"
              className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25]"
            >
              <Search className="h-3.5 w-3.5" />
              Tìm
            </button>
            <button
              type="button"
              onClick={handleReset}
              className="inline-flex items-center gap-1.5 rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              Tải lại
            </button>
          </div>
        </form>

        <div className="flex flex-wrap border-b border-[#E8EBF0] px-2 text-xs">
          {NOTEBOOK_TABS.map((tab) => {
            const count =
              tab.key === 'CHO_GIA_HAN'
                ? pendingExtensions.length
                : allLoans.filter((pm) => matchesTab(pm, tab.key)).length;
            const active = activeTab === tab.key;
            return (
              <button
                key={tab.key}
                type="button"
                onClick={() => setActiveTab(tab.key)}
                className={`flex shrink-0 items-center gap-1.5 border-b-2 px-3 py-2.5 whitespace-nowrap transition ${
                  active
                    ? 'border-[#C8102E] font-semibold text-[#C8102E]'
                    : 'border-transparent text-slate-500 hover:text-[#1D2126]'
                }`}
              >
                <span>{tab.label}</span>
                <span
                  className={`tabular-nums rounded-sm px-1.5 py-0.5 text-[11px] font-medium ${
                    tab.danger && count > 0
                      ? 'bg-rose-100 text-rose-700'
                      : active
                      ? 'bg-[#FFF1F2] text-[#C8102E]'
                      : 'bg-[#F1F3F6] text-slate-600'
                  }`}
                >
                  {count}
                </span>
              </button>
            );
          })}
        </div>

        {/* MISA EMIS-style Schedule Filter & Day Grouping Bar */}
        {activeTab !== 'CHO_GIA_HAN' && (
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#E8EBF0] bg-[#F9FAFB] px-4 py-2 text-xs">
            <div className="flex flex-wrap items-center gap-2">
              <div className="inline-flex overflow-hidden rounded border border-[#D8DCE3] bg-white p-0.5">
                <button
                  type="button"
                  onClick={() => {
                    setScheduleMode('ALL');
                    setWeekdayFilter('ALL');
                  }}
                  className={`whitespace-nowrap rounded-sm px-2.5 py-1 text-[11px] font-medium transition ${
                    scheduleMode === 'ALL'
                      ? 'bg-[#262A30] text-white'
                      : 'text-[#5C6370] hover:text-[#1D2126]'
                  }`}
                >
                  Tất cả thời gian
                </button>
                <button
                  type="button"
                  onClick={() => setScheduleMode('WEEK')}
                  className={`inline-flex items-center gap-1 whitespace-nowrap rounded-sm px-2.5 py-1 text-[11px] font-medium transition ${
                    scheduleMode === 'WEEK'
                      ? 'bg-[#262A30] text-white'
                      : 'text-[#5C6370] hover:text-[#1D2126]'
                  }`}
                >
                  <CalendarDays className="h-3 w-3" />
                  Theo tuần
                </button>
              </div>

              {scheduleMode === 'WEEK' && (
                <>
                  <div className="inline-flex items-center rounded border border-[#D8DCE3] bg-white">
                    <button
                      type="button"
                      onClick={() => setWeekOffset((w) => w - 1)}
                      className="px-1.5 py-1 text-[#5C6370] hover:bg-neutral-100 hover:text-[#1D2126]"
                      aria-label="Tuần trước"
                    >
                      <ChevronLeft className="h-3.5 w-3.5" />
                    </button>
                    <span className="tabular-nums whitespace-nowrap px-2 py-1 text-[11px] font-semibold text-[#1D2126]">
                      Tuần {weekNumber}: {formatShortDate(weekMonday)} –{' '}
                      {formatShortDate(weekSunday)}
                    </span>
                    <button
                      type="button"
                      onClick={() => setWeekOffset((w) => w + 1)}
                      className="px-1.5 py-1 text-[#5C6370] hover:bg-neutral-100 hover:text-[#1D2126]"
                      aria-label="Tuần sau"
                    >
                      <ChevronRight className="h-3.5 w-3.5" />
                    </button>
                  </div>

                  <div className="flex flex-wrap items-center gap-1">
                    {WEEKDAY_FILTERS.map((wf) => (
                      <button
                        key={wf.key}
                        type="button"
                        onClick={() => setWeekdayFilter(wf.key)}
                        className={`whitespace-nowrap rounded-sm border px-2 py-0.5 text-[11px] font-medium transition ${
                          weekdayFilter === wf.key
                            ? 'border-[#C8102E] bg-[#C8102E] text-white'
                            : 'border-[#D8DCE3] bg-white text-[#5C6370] hover:bg-neutral-50 hover:text-[#1D2126]'
                        }`}
                      >
                        {wf.label}
                      </button>
                    ))}
                  </div>
                </>
              )}
            </div>

            <label className="flex cursor-pointer items-center gap-1.5 whitespace-nowrap text-[11.5px] font-medium text-[#1D2126]">
              <input
                type="checkbox"
                checked={groupByDay}
                onChange={(e) => setGroupByDay(e.target.checked)}
                className="rounded-sm border-[#D8DCE3] accent-[#C8102E]"
              />
              Nhóm theo ngày
            </label>
          </div>
        )}

        <div className="p-4">
          {loading ? (
            <div className="flex h-40 items-center justify-center text-sm text-slate-500">
              <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
              Đang tải danh sách phiếu mượn...
            </div>
          ) : activeTab === 'CHO_GIA_HAN' ? (
            pendingExtensions.length === 0 ? (
              <div className="rounded border border-dashed border-slate-300 p-8 text-center text-sm text-slate-400">
                Hiện không có yêu cầu gia hạn nào chờ duyệt.
              </div>
            ) : (
              <div className="overflow-x-auto rounded border border-slate-200">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
                    <tr>
                      <th className="px-3.5 py-2 font-semibold">Mã phiếu</th>
                      <th className="px-3.5 py-2 font-semibold">Người mượn</th>
                      <th className="px-3.5 py-2 font-semibold">Thiết bị</th>
                      <th className="px-3.5 py-2 font-semibold">Hạn trả cũ → Đề xuất</th>
                      <th className="px-3.5 py-2 font-semibold">Lý do gia hạn</th>
                      <th className="px-3.5 py-2 text-right font-semibold">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {pendingExtensions.map((yc) => (
                      <tr key={yc.id} className="hover:bg-slate-50">
                        <td className="px-3.5 py-2 align-top">
                          <div className="font-mono font-bold text-[#2E333A]">{yc.maPhieu}</div>
                          <div className="mt-0.5 text-slate-400">
                            Gửi: {formatDateTimeVN(yc.ngayYeuCau)}
                          </div>
                        </td>
                        <td className="px-3.5 py-2 align-top">
                          <div className="font-semibold text-slate-900">{yc.tenNguoiMuon}</div>
                          <div className="font-mono text-slate-500">{yc.maNguoiMuon}</div>
                        </td>
                        <td className="px-3.5 py-2 align-top text-slate-700">
                          <ul className="space-y-0.5">
                            {(yc.tomTatThietBi || []).map((line) => (
                              <li key={line} className="font-medium">
                                {line}
                              </li>
                            ))}
                          </ul>
                        </td>
                        <td className="px-3.5 py-2 align-top">
                          <div className="text-slate-500">
                            Cũ: {formatDateTimeVN(yc.hanTraCu)}
                          </div>
                          <div className="font-semibold text-sky-700">
                            Mới: {formatDateTimeVN(yc.hanTraDeXuat)}
                          </div>
                        </td>
                        <td className="max-w-xs px-3.5 py-2 align-top text-slate-700">
                          {yc.lyDoGiaHan}
                        </td>
                        <td className="px-3.5 py-2 text-right align-top">
                          {!canAct ? (
                            <span className="text-slate-300">Chỉ xem</span>
                          ) : (
                            <div className="flex flex-wrap justify-end gap-1.5">
                              <button
                                type="button"
                                onClick={() => {
                                  setRejectExtTarget(yc);
                                  setRejectExtReason('');
                                  setRejectExtError('');
                                }}
                                className="inline-flex items-center gap-1 rounded border border-rose-200 bg-rose-50 px-2.5 py-1.5 font-semibold text-[#C8102E] hover:bg-rose-100"
                              >
                                <XCircle className="h-3.5 w-3.5" />
                                Từ chối
                              </button>
                              <button
                                type="button"
                                onClick={() => setApproveExtTarget(yc)}
                                className="inline-flex items-center gap-1 rounded bg-[#C8102E] px-2.5 py-1.5 font-semibold text-white hover:bg-[#A50D26]"
                              >
                                <ClipboardCheck className="h-3.5 w-3.5" />
                                Phê duyệt
                              </button>
                            </div>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )
          ) : visibleLoans.length === 0 ? (
            <div className="rounded border border-dashed border-slate-300 p-8 text-center text-sm text-slate-400">
              Không có phiếu mượn nào trong mục này.
            </div>
          ) : (
            <div className="overflow-x-auto rounded border border-slate-200">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
                  <tr>
                    <th className="px-3.5 py-2 font-semibold">Mã phiếu</th>
                    <th className="px-3.5 py-2 font-semibold">Người mượn</th>
                    <th className="px-3.5 py-2 font-semibold">Thiết bị / Cá thể QR</th>
                    <th className="px-3.5 py-2 font-semibold">Khung giờ</th>
                    <th className="px-3.5 py-2 font-semibold">Trạng thái</th>
                    <th className="px-3.5 py-2 text-right font-semibold">Thao tác</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E8EBF0]">
                  {groupedLoanSections
                    ? groupedLoanSections.map(([dayKey, dayLoans]) => (
                        <Fragment key={`grp-${dayKey}`}>
                          <tr className="bg-[#F3F4F6]">
                            <td
                              colSpan={6}
                              className="tabular-nums border-l-[3px] border-l-[#262A30] px-3.5 py-1.5 text-[11.5px] font-semibold text-[#1D2126]"
                            >
                              {formatDayGroupHeader(dayKey)} — {dayLoans.length} phiếu
                            </td>
                          </tr>
                          {dayLoans.map(renderLoanRow)}
                        </Fragment>
                      ))
                    : visibleLoans.map(renderLoanRow)}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="border-t border-slate-100 bg-slate-50 px-5 py-2.5 text-xs text-slate-500">
          Tổng số mục trong tab:{' '}
          <strong className="text-slate-800">
            {activeTab === 'CHO_GIA_HAN' ? pendingExtensions.length : visibleLoans.length}
          </strong>
        </div>
      </div>

      {/* Modal 1: Approve Confirmation (U9) */}
      {approveTarget && (
        <ModalShell
          title="Xác nhận phê duyệt phiếu mượn"
          onClose={() => setApproveTarget(null)}
        >
          <div className="space-y-3 p-5 text-xs text-slate-600">
            <p>
              Phê duyệt giữ chỗ cho phiếu{' '}
              <strong className="font-mono text-[#2E333A]">{approveTarget.maPhieu}</strong> của{' '}
              <strong>{approveTarget.tenNguoiMuon}</strong>?
            </p>
            <ul className="list-disc space-y-1 rounded bg-slate-50 py-2 pr-3 pl-7 text-slate-700">
              {summarizeItems(approveTarget.chiTiets).map((line) => (
                <li key={line}>{line}</li>
              ))}
            </ul>
          </div>
          <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
            <button
              type="button"
              onClick={() => setApproveTarget(null)}
              className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Hủy bỏ
            </button>
            <button
              type="button"
              disabled={submitting}
              onClick={confirmApprove}
              className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
            >
              {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              Xác nhận
            </button>
          </div>
        </ModalShell>
      )}

      {/* Modal 2: Reject with Required Reason (U9) */}
      {rejectTarget && (
        <ModalShell title="Từ chối phiếu mượn" onClose={() => setRejectTarget(null)}>
          <form onSubmit={confirmReject}>
            <div className="space-y-3 p-5 text-xs text-slate-600">
              <p>
                Nhập lý do từ chối phiếu{' '}
                <strong className="font-mono text-[#2E333A]">{rejectTarget.maPhieu}</strong> (bắt
                buộc, tối thiểu 5 ký tự):
              </p>
              <div>
                <div className="mb-1 flex items-center justify-between">
                  <label className="font-semibold text-slate-700">Lý do từ chối *</label>
                  <span className="text-slate-400">{rejectReason.length}/255</span>
                </div>
                <textarea
                  rows={3}
                  maxLength={255}
                  value={rejectReason}
                  onChange={(e) => setRejectReason(e.target.value)}
                  placeholder="Ví dụ: Thiết bị cần bảo trì định kỳ trong khung giờ yêu cầu"
                  className="w-full rounded border border-slate-300 px-3 py-2 text-slate-900 focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/20"
                />
              </div>
              {rejectError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {rejectError}
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
              <button
                type="button"
                onClick={() => setRejectTarget(null)}
                className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Xác nhận
              </button>
            </div>
          </form>
        </ModalShell>
      )}

      {/* Modal 3: Handover QR (U11 — Xử lý 2 ACID) */}
      {handoverTarget && (
        <ModalShell
          title={`Xuất kho bàn giao QR — ${handoverTarget.maPhieu}`}
          onClose={() => setHandoverTarget(null)}
          wide
        >
          <form onSubmit={confirmHandover}>
            <div className="max-h-[65vh] space-y-3 overflow-y-auto p-5 text-xs">
              <p className="text-slate-600">
                Quét hoặc chọn đúng từng cá thể đang <strong>Sẵn sàng</strong> khớp với mẫu thiết bị
                đã duyệt. Nếu có bất kỳ thiết bị nào sai mẫu hoặc không khả dụng, toàn bộ phiếu sẽ
                được hủy thao tác để tránh xuất trùng.
              </p>

              {(handoverTarget.chiTiets || []).map((ct, idx) => {
                const entry = handoverInputs[ct.id] || { code: '', condition: '' };
                const suggestions = readyUnitsByMau[ct.mauTbId] || [];
                return (
                  <div
                    key={ct.id}
                    className="grid grid-cols-1 gap-3 rounded border border-slate-200 bg-slate-50 p-3 sm:grid-cols-12"
                  >
                    <div className="sm:col-span-4">
                      <div className="font-semibold text-[#2E333A]">
                        #{idx + 1} · {ct.tenMauTb}
                      </div>
                      <div className="font-mono text-slate-400">{ct.maMauTb}</div>
                    </div>
                    <div className="space-y-1.5 sm:col-span-4">
                      <label className="block font-semibold text-slate-700">
                        Mã QR / Serial *
                      </label>
                      <input
                        type="text"
                        value={entry.code}
                        onChange={(e) =>
                          setHandoverInputs((prev) => ({
                            ...prev,
                            [ct.id]: { ...entry, code: e.target.value },
                          }))
                        }
                        placeholder="Ví dụ: QR-TB-MC-001"
                        className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 font-mono text-slate-900 focus:border-[#C8102E] focus:outline-none"
                      />
                      {suggestions.length > 0 && (
                        <select
                          value=""
                          onChange={(e) => {
                            if (!e.target.value) return;
                            setHandoverInputs((prev) => ({
                              ...prev,
                              [ct.id]: { ...entry, code: e.target.value },
                            }));
                          }}
                          className="w-full rounded border border-slate-200 bg-white px-2 py-1 text-slate-600"
                        >
                          <option value="">Chọn nhanh cá thể Sẵn sàng...</option>
                          {suggestions.map((u) => (
                            <option key={u.id} value={u.maQr}>
                              {u.maQr} ({u.soSerial})
                            </option>
                          ))}
                        </select>
                      )}
                    </div>
                    <div className="sm:col-span-4">
                      <label className="mb-1 block font-semibold text-slate-700">
                        Tình trạng khi giao
                      </label>
                      <input
                        type="text"
                        maxLength={100}
                        value={entry.condition}
                        onChange={(e) =>
                          setHandoverInputs((prev) => ({
                            ...prev,
                            [ct.id]: { ...entry, condition: e.target.value },
                          }))
                        }
                        className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900 focus:border-[#C8102E] focus:outline-none"
                      />
                    </div>
                  </div>
                );
              })}

              {handoverError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-3 text-rose-800">
                  {handoverError}
                </div>
              )}
            </div>

            <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
              <button
                type="button"
                onClick={() => setHandoverTarget(null)}
                className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex items-center gap-1.5 rounded bg-[#2E333A] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#1E2228] disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Xác nhận
              </button>
            </div>
          </form>
        </ModalShell>
      )}

      {/* Modal 4: Return Equipment (U12 — Xử lý 3) */}
      {returnTarget && (
        <ModalShell
          title={`Nhận trả thiết bị — ${returnTarget.maPhieu}`}
          onClose={() => setReturnTarget(null)}
          wide
        >
          <form onSubmit={confirmReturn}>
            <div className="max-h-[65vh] space-y-3 overflow-y-auto p-5 text-xs">
              {returnTarget.quaHan && (
                <div className="rounded border border-rose-200 bg-rose-50 p-3 text-rose-800">
                  <strong>Cảnh báo quá hạn:</strong> Phiếu này đã vượt hạn trả (
                  {formatDateTimeVN(returnTarget.hanTra)}). Khi xác nhận trả, hệ thống sẽ tự lập
                  biên bản phạt trễ hạn Snapshot theo đơn giá hiện hành.
                </div>
              )}

              {(returnTarget.chiTiets || [])
                .filter((ct) => !ct.ngayTraThucTe)
                .map((ct) => {
                  const sel = returnSelections[ct.id] || {
                    checked: true,
                    condition: 'Tot',
                    note: '',
                  };
                  return (
                    <div
                      key={ct.id}
                      className="grid grid-cols-1 items-center gap-3 rounded border border-slate-200 bg-slate-50 p-3 sm:grid-cols-12"
                    >
                      <label className="flex cursor-pointer items-start gap-2 sm:col-span-4">
                        <input
                          type="checkbox"
                          checked={sel.checked}
                          onChange={(e) =>
                            setReturnSelections((prev) => ({
                              ...prev,
                              [ct.id]: { ...sel, checked: e.target.checked },
                            }))
                          }
                          className="mt-0.5 rounded border-slate-300 accent-[#C8102E]"
                        />
                        <div>
                          <div className="font-semibold text-[#2E333A]">{ct.tenMauTb}</div>
                          <div className="font-mono text-slate-500">
                            {ct.maThietBi} · {ct.maQr}
                          </div>
                        </div>
                      </label>
                      <div className="sm:col-span-4">
                        <select
                          disabled={!sel.checked}
                          value={sel.condition}
                          onChange={(e) =>
                            setReturnSelections((prev) => ({
                              ...prev,
                              [ct.id]: { ...sel, condition: e.target.value },
                            }))
                          }
                          className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900 disabled:opacity-50"
                        >
                          {RETURN_CONDITIONS.map((opt) => (
                            <option key={opt.value} value={opt.value}>
                              {opt.label}
                            </option>
                          ))}
                        </select>
                      </div>
                      <div className="sm:col-span-4">
                        <input
                          type="text"
                          disabled={!sel.checked}
                          maxLength={255}
                          value={sel.note}
                          onChange={(e) =>
                            setReturnSelections((prev) => ({
                              ...prev,
                              [ct.id]: { ...sel, note: e.target.value },
                            }))
                          }
                          placeholder="Ghi chú khi nhận trả..."
                          className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900 disabled:opacity-50"
                        />
                      </div>
                    </div>
                  );
                })}

              {returnError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-3 text-rose-800">
                  {returnError}
                </div>
              )}
            </div>

            <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
              <button
                type="button"
                onClick={() => setReturnTarget(null)}
                className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Xác nhận
              </button>
            </div>
          </form>
        </ModalShell>
      )}
      {/* Modal 5: Approve Extension (U10) */}
      {approveExtTarget && (
        <ModalShell
          title="Phê duyệt yêu cầu gia hạn"
          onClose={() => setApproveExtTarget(null)}
        >
          <div className="space-y-3 p-5 text-xs text-slate-600">
            <p>
              Phê duyệt gia hạn cho phiếu{' '}
              <strong className="font-mono text-[#2E333A]">{approveExtTarget.maPhieu}</strong> của{' '}
              <strong>{approveExtTarget.tenNguoiMuon}</strong>?
            </p>
            <div className="space-y-1 rounded bg-slate-50 p-3 text-slate-700">
              <div>
                Hạn trả cũ: <strong>{formatDateTimeVN(approveExtTarget.hanTraCu)}</strong>
              </div>
              <div>
                Hạn trả mới:{' '}
                <strong className="text-sky-700">
                  {formatDateTimeVN(approveExtTarget.hanTraDeXuat)}
                </strong>
              </div>
              <div>Lý do: {approveExtTarget.lyDoGiaHan}</div>
            </div>
          </div>
          <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
            <button
              type="button"
              onClick={() => setApproveExtTarget(null)}
              className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Hủy bỏ
            </button>
            <button
              type="button"
              disabled={submitting}
              onClick={confirmApproveExtension}
              className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
            >
              {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              Xác nhận
            </button>
          </div>
        </ModalShell>
      )}

      {/* Modal 6: Reject Extension with Required Reason (U10) */}
      {rejectExtTarget && (
        <ModalShell
          title="Từ chối yêu cầu gia hạn"
          onClose={() => setRejectExtTarget(null)}
        >
          <form onSubmit={confirmRejectExtension}>
            <div className="space-y-3 p-5 text-xs text-slate-600">
              <p>
                Nhập lý do từ chối gia hạn cho phiếu{' '}
                <strong className="font-mono text-[#2E333A]">{rejectExtTarget.maPhieu}</strong>{' '}
                (bắt buộc, tối thiểu 5 ký tự):
              </p>
              <div>
                <div className="mb-1 flex items-center justify-between">
                  <label className="font-semibold text-slate-700">Lý do từ chối *</label>
                  <span className="text-slate-400">{rejectExtReason.length}/255</span>
                </div>
                <textarea
                  rows={3}
                  maxLength={255}
                  value={rejectExtReason}
                  onChange={(e) => setRejectExtReason(e.target.value)}
                  placeholder="Ví dụ: Thiết bị đã có lớp khác đăng ký mượn ngay sau hạn trả cũ"
                  className="w-full rounded border border-slate-300 px-3 py-2 text-slate-900 focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/20"
                />
              </div>
              {rejectExtError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {rejectExtError}
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
              <button
                type="button"
                onClick={() => setRejectExtTarget(null)}
                className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Xác nhận
              </button>
            </div>
          </form>
        </ModalShell>
      )}

      {/* Modal 7: Violations & Fine Collection (U13) */}
      {violationTarget && (
        <ModalShell
          title={`Biên bản vi phạm & Thu phạt — ${violationTarget.maPhieu}`}
          onClose={() => setViolationTarget(null)}
          wide
        >
          <div className="max-h-[75vh] space-y-5 overflow-y-auto p-5 text-xs">
            {violationLoading ? (
              <div className="flex h-28 items-center justify-center text-slate-500">
                <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
                Đang tải danh sách biên bản vi phạm...
              </div>
            ) : (
              <>
                <div className="space-y-2">
                  <div className="flex items-center justify-between">
                    <h4 className="font-bold text-[#2E333A]">
                      Biên bản đã lập ({violationList.length})
                    </h4>
                    <span className="text-slate-500">
                      Người mượn: <strong className="text-slate-800">{violationTarget.tenNguoiMuon}</strong>
                    </span>
                  </div>
                  {violationList.length === 0 ? (
                    <div className="rounded border border-dashed border-slate-300 p-4 text-center text-slate-400">
                      Chưa có biên bản vi phạm nào cho phiếu này.
                    </div>
                  ) : (
                    <div className="space-y-2">
                      {violationList.map((vp) => (
                        <div
                          key={vp.id}
                          className={`flex flex-wrap items-start justify-between gap-3 rounded border p-3 ${
                            vp.daThanhToan
                              ? 'border-emerald-200 bg-emerald-50/50'
                              : 'border-rose-200 bg-rose-50/50'
                          }`}
                        >
                          <div className="min-w-0 flex-1 space-y-1">
                            <div className="flex flex-wrap items-center gap-1.5">
                              <span className="font-mono font-bold text-[#2E333A]">
                                {vp.maViPham}
                              </span>
                              <span className="rounded-sm bg-slate-200 px-2 py-0.5 text-[11px] font-semibold text-slate-700">
                                {VIOLATION_TYPE_LABELS[vp.loaiViPham] || vp.loaiViPham}
                              </span>
                              <span
                                className={`rounded-sm px-2 py-0.5 text-[11px] font-semibold ${
                                  vp.daThanhToan
                                    ? 'bg-emerald-100 text-emerald-800'
                                    : 'bg-rose-100 text-rose-800'
                                }`}
                              >
                                {vp.daThanhToan ? 'Đã đóng phạt' : 'Chưa thanh toán'}
                              </span>
                            </div>
                            <p className="text-slate-700">{vp.moTa}</p>
                            {vp.tenMauTb && (
                              <div className="text-slate-500">
                                Thiết bị: <strong>{vp.tenMauTb}</strong>{' '}
                                {vp.maQr && <span className="font-mono">({vp.maQr})</span>}
                              </div>
                            )}
                            <div className="text-slate-500">
                              Phạt trễ ({vp.soNgayTre} ngày):{' '}
                              <strong>{formatCurrencyVND(vp.tienPhatTre)}</strong> · Đền bù:{' '}
                              <strong>{formatCurrencyVND(vp.chiPhiDenBu)}</strong> · Tổng:{' '}
                              <strong className="text-[#C8102E]">
                                {formatCurrencyVND(vp.tongTienPhat)}
                              </strong>
                            </div>
                            {vp.daThanhToan && (
                              <div className="text-[11px] text-emerald-700">
                                Thu bởi: {vp.tenNvThu || '—'} ·{' '}
                                {formatDateTimeVN(vp.ngayThanhToan)}
                              </div>
                            )}
                          </div>
                          {!vp.daThanhToan && canAct && (
                            <button
                              type="button"
                              disabled={payingId === vp.id}
                              onClick={() => handlePayViolation(vp)}
                              className="inline-flex shrink-0 items-center gap-1 rounded bg-emerald-600 px-3 py-1.5 font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
                            >
                              {payingId === vp.id ? (
                                <Loader2 className="h-3.5 w-3.5 animate-spin" />
                              ) : (
                                <Wallet className="h-3.5 w-3.5" />
                              )}
                              Xác nhận thu phạt
                            </button>
                          )}
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                {canAct && (
                  <form
                    onSubmit={handleCreateViolation}
                    className="space-y-3 rounded border border-slate-200 bg-slate-50 p-4"
                  >
                    <h4 className="font-bold text-[#2E333A]">Lập biên bản vi phạm mới</h4>
                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                      <div>
                        <label className="mb-1 block font-semibold text-slate-700">
                          Loại vi phạm *
                        </label>
                        <select
                          value={vpForm.loaiViPham}
                          onChange={(e) => {
                            const nextType = e.target.value;
                            setVpForm((prev) => ({
                              ...prev,
                              loaiViPham: nextType,
                              soNgayTre:
                                nextType === 'TreHan'
                                  ? String(violationPreview?.soNgayTreHienTai || 1)
                                  : '0',
                            }));
                          }}
                          className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900 focus:border-[#C8102E] focus:outline-none"
                        >
                          <option value="TreHan">Trễ hạn</option>
                          <option value="HuHong">Hư hỏng</option>
                          <option value="MatThietBi">Mất thiết bị</option>
                        </select>
                      </div>
                      <div>
                        <label className="mb-1 block font-semibold text-slate-700">
                          Cá thể thiết bị (chỉ trong phiếu này)
                        </label>
                        <select
                          value={vpForm.chiTietPmId}
                          onChange={(e) =>
                            setVpForm((prev) => ({ ...prev, chiTietPmId: e.target.value }))
                          }
                          className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900 focus:border-[#C8102E] focus:outline-none"
                        >
                          <option value="">Áp dụng chung toàn phiếu</option>
                          {(violationPreview?.chiTiets || []).map((ct) => (
                            <option key={ct.chiTietPmId} value={ct.chiTietPmId}>
                              {ct.tenMauTb}
                              {ct.maQr ? ` (${ct.maQr})` : ' (chưa gán)'}
                            </option>
                          ))}
                        </select>
                      </div>
                      <div>
                        <label className="mb-1 block font-semibold text-slate-700">
                          Số ngày trễ (×{' '}
                          {formatCurrencyVND(violationPreview?.donGiaPhatTre || 0)}/ngày)
                        </label>
                        <input
                          type="number"
                          min={0}
                          step={1}
                          value={vpForm.soNgayTre}
                          onChange={(e) =>
                            setVpForm((prev) => ({ ...prev, soNgayTre: e.target.value }))
                          }
                          className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900 focus:border-[#C8102E] focus:outline-none"
                        />
                      </div>
                      <div>
                        <div className="mb-1 flex items-center justify-between gap-2">
                          <label className="font-semibold text-slate-700">
                            Chi phí đền bù (VNĐ)
                          </label>
                          {vpForm.chiTietPmId && (
                            <div className="flex gap-1">
                              <button
                                type="button"
                                onClick={() =>
                                  applySuggestedCompensation(
                                    violationPreview?.tyLeDenBuHongNang || 50
                                  )
                                }
                                className="rounded bg-amber-100 px-1.5 py-0.5 text-[10px] font-semibold text-amber-800 hover:bg-amber-200"
                              >
                                Gợi ý {violationPreview?.tyLeDenBuHongNang || 50}%
                              </button>
                              <button
                                type="button"
                                onClick={() => applySuggestedCompensation(100)}
                                className="rounded bg-rose-100 px-1.5 py-0.5 text-[10px] font-semibold text-rose-800 hover:bg-rose-200"
                              >
                                100%
                              </button>
                            </div>
                          )}
                        </div>
                        <input
                          type="number"
                          min={0}
                          step={1000}
                          value={vpForm.chiPhiDenBu}
                          onChange={(e) =>
                            setVpForm((prev) => ({ ...prev, chiPhiDenBu: e.target.value }))
                          }
                          className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900 focus:border-[#C8102E] focus:outline-none"
                        />
                      </div>
                    </div>

                    <div>
                      <div className="mb-1 flex items-center justify-between">
                        <label className="font-semibold text-slate-700">Mô tả vi phạm *</label>
                        <span className="text-slate-400">{vpForm.moTa.length}/500</span>
                      </div>
                      <textarea
                        rows={2}
                        maxLength={500}
                        value={vpForm.moTa}
                        onChange={(e) =>
                          setVpForm((prev) => ({ ...prev, moTa: e.target.value }))
                        }
                        placeholder="Ví dụ: Vỡ ống kính máy chiếu / Mất bộ sạc laptop đi kèm..."
                        className="w-full rounded border border-slate-300 bg-white px-3 py-2 text-slate-900 focus:border-[#C8102E] focus:outline-none"
                      />
                    </div>

                    <div className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-200 pt-2.5">
                      <div className="text-slate-600">
                        Dự kiến tổng phạt Snapshot:{' '}
                        <strong className="text-sm text-[#C8102E]">
                          {formatCurrencyVND(
                            Number(vpForm.soNgayTre || 0) *
                              Number(violationPreview?.donGiaPhatTre || 0) +
                              Number(vpForm.chiPhiDenBu || 0)
                          )}
                        </strong>
                      </div>
                      <button
                        type="submit"
                        disabled={submitting}
                        className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
                      >
                        {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                        Lập biên bản
                      </button>
                    </div>
                  </form>
                )}

                {violationError && (
                  <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                    {violationError}
                  </div>
                )}
              </>
            )}
          </div>
          <div className="flex justify-end border-t border-slate-100 px-5 py-3">
            <button
              type="button"
              onClick={() => setViolationTarget(null)}
              className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Đóng
            </button>
          </div>
        </ModalShell>
      )}

      {/* Modal 8: Overdue Reminder (U13) */}
      {reminderTarget && (
        <ModalShell
          title={`Đôn đốc quá hạn — ${reminderTarget.maPhieu}`}
          onClose={() => setReminderTarget(null)}
        >
          <form onSubmit={confirmSendReminder}>
            <div className="space-y-3 p-5 text-xs text-slate-600">
              <div className="rounded border border-amber-200 bg-amber-50 p-3 text-amber-900">
                Gửi thông báo đôn đốc tới <strong>{reminderTarget.tenNguoiMuon}</strong> (hạn trả:{' '}
                <strong>{formatDateTimeVN(reminderTarget.hanTra)}</strong>). Hệ thống áp dụng giãn
                cách tối thiểu giữa 2 lần gửi đôn đốc.
              </div>
              <div>
                <div className="mb-1 flex items-center justify-between">
                  <label className="font-semibold text-slate-700">
                    Nội dung nhắc nhở bổ sung (không bắt buộc)
                  </label>
                  <span className="text-slate-400">{reminderNote.length}/400</span>
                </div>
                <textarea
                  rows={3}
                  maxLength={400}
                  value={reminderNote}
                  onChange={(e) => setReminderNote(e.target.value)}
                  placeholder="Ví dụ: Vui lòng mang thiết bị đến Phòng Kho A1 trong giờ hành chính."
                  className="w-full rounded border border-slate-300 px-3 py-2 text-slate-900 focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/20"
                />
              </div>
              {reminderError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {reminderError}
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
              <button
                type="button"
                onClick={() => setReminderTarget(null)}
                className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Xác nhận
              </button>
            </div>
          </form>
        </ModalShell>
      )}
    </div>
  );
}
