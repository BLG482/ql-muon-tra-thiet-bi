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
  Download,
  Eye,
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

const VIEW_TABS = [
  { key: 'LIST', label: 'Danh sách phiếu mượn' },
  { key: 'EXTENSIONS', label: 'Yêu cầu gia hạn' },
  { key: 'SCHEDULE', label: 'Quản lý lịch mượn trả thiết bị' },
];

const STATUS_OPTIONS = [
  { key: 'ALL', label: '-- Chọn tình trạng --' },
  { key: 'CHO_DUYET', label: 'Chờ duyệt' },
  { key: 'DA_DUYET', label: 'Đã duyệt - Chờ giao' },
  { key: 'DANG_MUON', label: 'Đang mượn' },
  { key: 'QUA_HAN', label: 'Quá hạn' },
  { key: 'DA_HOAN_THANH', label: 'Đã hoàn thành' },
  { key: 'DA_HUY_TU_CHOI', label: 'Đã hủy / Từ chối' },
];

const QUICK_STATUS_CHIPS = [
  { key: 'ALL', label: 'Tất cả' },
  { key: 'CHO_DUYET', label: 'Chờ duyệt', tone: 'amber' },
  { key: 'DA_DUYET', label: 'Đã duyệt' },
  { key: 'DANG_MUON', label: 'Đang mượn' },
  { key: 'QUA_HAN', label: 'Quá hạn', tone: 'red' },
  { key: 'DA_HOAN_THANH', label: 'Đã hoàn thành' },
  { key: 'DA_HUY_TU_CHOI', label: 'Hủy / Từ chối' },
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

function matchesTab(pm, statusKey) {
  switch (statusKey) {
    case 'ALL':
      return true;
    case 'CHO_DUYET':
      return pm.trangThaiPhieu === 'ChoDuyet';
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
  const [viewTab, setViewTab] = useState('LIST'); // 'LIST' | 'EXTENSIONS' | 'SCHEDULE'
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [filterFromDate, setFilterFromDate] = useState('');
  const [filterToDate, setFilterToDate] = useState('');
  const [weekOffset, setWeekOffset] = useState(0);
  const [weekdayFilter, setWeekdayFilter] = useState('ALL');
  const [groupByDay, setGroupByDay] = useState(false);
  const [keyword, setKeyword] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [feedback, setFeedback] = useState(null);

  // Modals
  const [detailTarget, setDetailTarget] = useState(null);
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
    setStatusFilter('ALL');
    setFilterFromDate('');
    setFilterToDate('');
    setWeekdayFilter('ALL');
    loadLoans('');
  };

  const csvCell = (val) => {
    const s = String(val ?? '').replace(/\r?\n/g, ' ').replace(/"/g, '""');
    return `"${s}"`;
  };

  const handleExportExcel = () => {
    const headers = [
      'STT',
      'Mã phiếu mượn',
      'Người mượn',
      'Mã người mượn',
      'Số lượng thiết bị',
      'Chi tiết thiết bị',
      'Ngày mượn',
      'Ngày trả',
      'Tình trạng',
      'Mục đích / Ghi chú',
    ];
    const statusText = (pm) => {
      const base =
        pm.trangThaiPhieu === 'ChoDuyet'
          ? 'Chờ duyệt'
          : pm.trangThaiPhieu === 'DaDuyet'
          ? 'Đã duyệt'
          : pm.trangThaiPhieu === 'DangMuon'
          ? 'Đang mượn'
          : pm.trangThaiPhieu === 'DaHoanThanh'
          ? 'Đã hoàn thành'
          : pm.trangThaiPhieu === 'TuChoi'
          ? 'Từ chối'
          : pm.trangThaiPhieu === 'DaHuy'
          ? 'Đã hủy'
          : pm.trangThaiPhieu;
      return pm.quaHan ? `${base} (Quá hạn)` : base;
    };
    const rows = visibleLoans.map((pm, idx) => [
      idx + 1,
      pm.maPhieu,
      pm.tenNguoiMuon,
      pm.maNguoiMuon,
      pm.chiTiets?.length || 0,
      summarizeItems(pm.chiTiets).join('; '),
      formatDateTimeVN(pm.ngayMuonDuKien),
      formatDateTimeVN(pm.hanTra),
      statusText(pm),
      pm.lyDoTuChoiHuy ? `${pm.mucDichSuDung} | Lý do: ${pm.lyDoTuChoiHuy}` : pm.mucDichSuDung,
    ]);
    const csvContent =
      '\uFEFF' + [headers, ...rows].map((row) => row.map(csvCell).join(',')).join('\r\n');
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    const today = new Date().toISOString().slice(0, 10);
    link.href = url;
    link.download = `danh_sach_phieu_muon_${today}.csv`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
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
    .filter((pm) => matchesTab(pm, statusFilter))
    .filter((pm) => {
      if (filterFromDate) {
        const startBound = new Date(`${filterFromDate}T00:00:00`);
        const dt = new Date(pm.ngayMuonDuKien || pm.ngayTao);
        if (!Number.isNaN(dt.getTime()) && dt < startBound) return false;
      }
      if (filterToDate) {
        const endBound = new Date(`${filterToDate}T23:59:59.999`);
        const dt = new Date(pm.hanTra || pm.ngayMuonDuKien || pm.ngayTao);
        if (!Number.isNaN(dt.getTime()) && dt > endBound) return false;
      }
      if (viewTab === 'SCHEDULE') {
        const dt = new Date(pm.ngayMuonDuKien || pm.ngayTao);
        if (Number.isNaN(dt.getTime())) return false;
        if (dt < weekMonday || dt > weekSundayEnd) return false;
        if (weekdayFilter !== 'ALL' && getDayIndexMon0(dt) !== weekdayFilter) return false;
      }
      return true;
    });

  const groupedLoanSections = (() => {
    if (viewTab !== 'SCHEDULE' || !groupByDay) return null;
    const map = new Map();
    for (const loan of visibleLoans) {
      const key = getLoanDayKey(loan.ngayMuonDuKien || loan.ngayTao);
      if (!map.has(key)) map.set(key, []);
      map.get(key).push(loan);
    }
    return Array.from(map.entries()).sort((a, b) => a[0].localeCompare(b[0]));
  })();

  const renderLoanRow = (loan, idx) => (
    <tr key={loan.id} className="transition hover:bg-[#F9FAFB]">
      <td className="tabular-nums border border-[#E5E7EB] px-2 py-2.5 text-center align-top text-[#4B5563]">
        {idx + 1}
      </td>
      <td className="border border-[#E5E7EB] px-2.5 py-2.5 text-center align-top whitespace-nowrap">
        <div className="inline-flex items-center justify-center gap-1">
          <button
            type="button"
            onClick={() => setDetailTarget(loan)}
            title="Xem chi tiết phiếu"
            aria-label={`Xem chi tiết ${loan.maPhieu}`}
            className="inline-flex h-6 w-6 items-center justify-center rounded text-[#4B5563] transition hover:bg-[#F3F4F6] hover:text-[#111827]"
          >
            <Eye className="h-3.5 w-3.5" />
          </button>

          {canAct && loan.trangThaiPhieu === 'ChoDuyet' && (
            <>
              <button
                type="button"
                onClick={() => setApproveTarget(loan)}
                title="Phê duyệt phiếu mượn"
                aria-label={`Phê duyệt ${loan.maPhieu}`}
                className="inline-flex h-6 w-6 items-center justify-center rounded text-[#15803D] transition hover:bg-[#DCFCE7]"
              >
                <CheckCircle2 className="h-3.5 w-3.5" />
              </button>
              <button
                type="button"
                onClick={() => {
                  setRejectTarget(loan);
                  setRejectReason('');
                  setRejectError('');
                }}
                title="Từ chối phiếu mượn"
                aria-label={`Từ chối ${loan.maPhieu}`}
                className="inline-flex h-6 w-6 items-center justify-center rounded text-[#DC2626] transition hover:bg-[#FEE2E2]"
              >
                <XCircle className="h-3.5 w-3.5" />
              </button>
            </>
          )}

          {canAct && loan.trangThaiPhieu === 'DaDuyet' && (
            <button
              type="button"
              onClick={() => openHandoverModal(loan)}
              title="Xuất kho bàn giao QR"
              aria-label={`Xuất kho QR ${loan.maPhieu}`}
              className="inline-flex h-6 w-6 items-center justify-center rounded text-[#1D2126] transition hover:bg-[#E5E7EB]"
            >
              <QrCode className="h-3.5 w-3.5" />
            </button>
          )}

          {canAct && loan.trangThaiPhieu === 'DangMuon' && (
            <>
              {loan.chiTiets.some((ct) => !ct.ngayTraThucTe) && (
                <button
                  type="button"
                  onClick={() => openReturnModal(loan)}
                  title="Nhận trả thiết bị"
                  aria-label={`Nhận trả ${loan.maPhieu}`}
                  className="inline-flex h-6 w-6 items-center justify-center rounded text-[#C8102E] transition hover:bg-[#FFF1F2]"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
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
                  title="Gửi đôn đốc quá hạn"
                  aria-label={`Đôn đốc ${loan.maPhieu}`}
                  className="inline-flex h-6 w-6 items-center justify-center rounded text-[#B45309] transition hover:bg-[#FEF3C7]"
                >
                  <BellRing className="h-3.5 w-3.5" />
                </button>
              )}
            </>
          )}

          {canAct &&
            (loan.trangThaiPhieu === 'DangMuon' || loan.trangThaiPhieu === 'DaHoanThanh') && (
              <button
                type="button"
                onClick={() => openViolationModal(loan)}
                title={
                  loan.soViPhamChuaThanhToan > 0
                    ? `Biên bản vi phạm (${loan.soViPhamChuaThanhToan} chưa thanh toán)`
                    : 'Biên bản vi phạm'
                }
                aria-label={`Vi phạm ${loan.maPhieu}`}
                className={`inline-flex h-6 w-6 items-center justify-center rounded transition ${
                  loan.soViPhamChuaThanhToan > 0
                    ? 'text-[#DC2626] hover:bg-[#FEE2E2]'
                    : 'text-[#6B7280] hover:bg-[#F3F4F6] hover:text-[#111827]'
                }`}
              >
                <AlertTriangle className="h-3.5 w-3.5" />
              </button>
            )}
        </div>
      </td>
      <td className="border border-[#E5E7EB] px-3 py-2.5 align-top whitespace-nowrap">
        <div className="font-mono font-semibold text-[#111827]">{loan.maPhieu}</div>
        <div className="tabular-nums mt-0.5 text-[11px] text-[#9CA3AF]">
          {formatDateTimeVN(loan.ngayTao)}
        </div>
      </td>
      <td className="border border-[#E5E7EB] px-3 py-2.5 align-top">
        <div className="font-medium text-[#111827]">{loan.tenNguoiMuon}</div>
        <div className="font-mono text-[11px] text-[#6B7280]">{loan.maNguoiMuon}</div>
      </td>
      <td className="border border-[#E5E7EB] px-3 py-2.5 align-top">
        <div className="tabular-nums font-medium text-[#111827]">
          Thiết bị: {loan.chiTiets?.length || 0}
        </div>
        {loan.chiTiets.some((ct) => ct.maQr) ? (
          <ul className="mt-0.5 space-y-0.5 text-[11.5px] text-[#4B5563]">
            {loan.chiTiets.map((ct) => (
              <li key={ct.id}>
                <span>{ct.tenMauTb}</span>{' '}
                <span className="font-mono text-[10.5px] text-[#6B7280]">
                  ({ct.maQr || 'chưa gán'})
                </span>
                {ct.ngayTraThucTe && (
                  <span className="ml-1 rounded-full bg-[#DCFCE7] px-1.5 py-0.5 text-[10px] font-medium text-[#15803D]">
                    Đã trả
                  </span>
                )}
              </li>
            ))}
          </ul>
        ) : (
          <ul className="mt-0.5 space-y-0.5 text-[11.5px] text-[#4B5563]">
            {summarizeItems(loan.chiTiets).map((line) => (
              <li key={line}>{line}</li>
            ))}
          </ul>
        )}
      </td>
      <td className="tabular-nums border border-[#E5E7EB] px-3 py-2.5 align-top whitespace-nowrap text-[#374151]">
        {formatDateTimeVN(loan.ngayMuonDuKien)}
      </td>
      <td
        className={`tabular-nums border border-[#E5E7EB] px-3 py-2.5 align-top whitespace-nowrap ${
          loan.quaHan ? 'font-semibold text-[#DC2626]' : 'text-[#374151]'
        }`}
      >
        {formatDateTimeVN(loan.hanTra)}
      </td>
      <td className="border border-[#E5E7EB] px-2.5 py-2.5 text-center align-top">
        <div className="inline-flex flex-col items-center gap-1">
          <StatusBadge status={loan.trangThaiPhieu} />
          {loan.quaHan && (
            <span className="inline-flex items-center whitespace-nowrap rounded-full bg-[#FEE2E2] px-2 py-0.5 text-[11px] font-medium text-[#DC2626]">
              Quá hạn
            </span>
          )}
          {!loan.quaHan && loan.sapDenHan24h && (
            <span className="inline-flex items-center whitespace-nowrap rounded-full bg-[#FEF3C7] px-2 py-0.5 text-[10.5px] font-medium text-[#B45309]">
              Sắp đến hạn
            </span>
          )}
          {loan.coYeuCauGiaHanChoDuyet && (
            <span className="inline-flex items-center whitespace-nowrap rounded-full bg-[#E0F2FE] px-2 py-0.5 text-[10.5px] font-medium text-[#0369A1]">
              Chờ gia hạn
            </span>
          )}
        </div>
      </td>
      <td className="max-w-[240px] border border-[#E5E7EB] px-3 py-2.5 align-top text-[#4B5563]">
        <div className="line-clamp-2">{loan.mucDichSuDung || '—'}</div>
        {loan.lyDoTuChoiHuy && (
          <div className="mt-0.5 text-[11px] text-[#DC2626]">
            <strong>Lý do:</strong> {loan.lyDoTuChoiHuy}
          </div>
        )}
        {loan.soViPhamChuaThanhToan > 0 && (
          <div className="tabular-nums mt-0.5 text-[11px] font-semibold text-[#DC2626]">
            Nợ phạt: {formatCurrencyVND(loan.tongTienPhatChuaThanhToan)} (
            {loan.soViPhamChuaThanhToan} BB)
          </div>
        )}
      </td>
    </tr>
  );

  return (
    <div className="space-y-3.5">
      {/* Page Heading */}
      <div>
        <h1 className="text-[19px] font-bold tracking-tight text-[#111827]">
          Quản lý mượn, trả
        </h1>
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

      {/* Horizontal Underline Tabs */}
      <div className="flex flex-wrap gap-6 border-b border-[#E5E7EB] text-[13.5px]">
        {VIEW_TABS.map((tab) => {
          const active = viewTab === tab.key;
          const showBadge = tab.key === 'EXTENSIONS' && pendingExtensions.length > 0;
          return (
            <button
              key={tab.key}
              type="button"
              onClick={() => setViewTab(tab.key)}
              className={`-mb-px inline-flex items-center gap-1.5 border-b-2 pt-1 pb-2.5 whitespace-nowrap transition ${
                active
                  ? 'border-[#C8102E] font-semibold text-[#C8102E]'
                  : 'border-transparent font-medium text-[#6B7280] hover:text-[#111827]'
              }`}
            >
              <span>{tab.label}</span>
              {showBadge && (
                <span className="tabular-nums rounded-full bg-[#FEE2E2] px-1.5 py-0.5 text-[11px] font-semibold text-[#DC2626]">
                  {pendingExtensions.length}
                </span>
              )}
            </button>
          );
        })}
      </div>

      {/* 1-Click Quick Status Counter Bar */}
      {viewTab !== 'EXTENSIONS' && (
        <div className="flex flex-wrap items-center gap-1.5 text-xs">
          {QUICK_STATUS_CHIPS.map((chip) => {
            const count =
              chip.key === 'ALL'
                ? allLoans.length
                : allLoans.filter((pm) => matchesTab(pm, chip.key)).length;
            const active = statusFilter === chip.key;
            const badgeStyle =
              chip.tone === 'red' && count > 0
                ? 'bg-[#FEE2E2] text-[#DC2626]'
                : chip.tone === 'amber' && count > 0
                ? 'bg-[#FEF3C7] text-[#B45309]'
                : active
                ? 'bg-[#C8102E] text-white'
                : 'bg-[#F3F4F6] text-[#4B5563]';
            return (
              <button
                key={chip.key}
                type="button"
                onClick={() => setStatusFilter(chip.key)}
                className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 transition ${
                  active
                    ? 'border-[#C8102E] bg-[#FFF1F2] font-semibold text-[#C8102E]'
                    : 'border-[#E5E7EB] bg-white font-medium text-[#374151] hover:bg-[#F9FAFB]'
                }`}
              >
                <span className="whitespace-nowrap">{chip.label}</span>
                <span
                  className={`tabular-nums rounded-full px-1.5 py-0.25 text-[10.5px] font-semibold ${badgeStyle}`}
                >
                  {count}
                </span>
              </button>
            );
          })}
        </div>
      )}

      {/* Single-Row Inline Filter & Action Toolbar */}
      <div className="flex flex-wrap items-center justify-between gap-2.5">
        <form onSubmit={handleSearch} className="flex flex-1 flex-wrap items-center gap-2 text-xs">
          {viewTab !== 'EXTENSIONS' && (
            <>
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                aria-label="Lọc theo tình trạng phiếu"
                className="h-8 rounded border border-[#D1D5DB] bg-white px-2.5 text-xs text-[#374151] focus:border-[#C8102E] focus:outline-none"
              >
                {STATUS_OPTIONS.map((opt) => {
                  const count =
                    opt.key === 'ALL'
                      ? allLoans.length
                      : allLoans.filter((pm) => matchesTab(pm, opt.key)).length;
                  return (
                    <option key={opt.key} value={opt.key}>
                      {opt.key === 'ALL' ? opt.label : `${opt.label} (${count})`}
                    </option>
                  );
                })}
              </select>

              <input
                type="date"
                value={filterFromDate}
                onChange={(e) => setFilterFromDate(e.target.value)}
                aria-label="Từ ngày mượn"
                title="Từ ngày mượn"
                className="h-8 rounded border border-[#D1D5DB] bg-white px-2.5 text-xs text-[#374151] focus:border-[#C8102E] focus:outline-none"
              />

              <input
                type="date"
                value={filterToDate}
                onChange={(e) => setFilterToDate(e.target.value)}
                aria-label="Đến ngày trả"
                title="Đến ngày trả"
                className="h-8 rounded border border-[#D1D5DB] bg-white px-2.5 text-xs text-[#374151] focus:border-[#C8102E] focus:outline-none"
              />
            </>
          )}

          <input
            type="text"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Mã phiếu mượn, mã QR, người mượn..."
            className="h-8 min-w-[200px] flex-1 rounded border border-[#D1D5DB] bg-white px-3 text-xs text-[#111827] focus:border-[#C8102E] focus:outline-none sm:max-w-[260px]"
          />

          <button
            type="submit"
            className="inline-flex h-8 shrink-0 items-center gap-1.5 rounded bg-[#C8102E] px-3.5 text-xs font-semibold text-white transition hover:bg-[#A30D25]"
          >
            <Search className="h-3.5 w-3.5" />
            Tìm kiếm
          </button>
        </form>

        <div className="flex shrink-0 items-center gap-2">
          <button
            type="button"
            onClick={handleReset}
            className="inline-flex h-8 items-center gap-1.5 rounded border border-[#D1D5DB] bg-white px-3 text-xs font-medium text-[#374151] transition hover:bg-[#F9FAFB]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Tải lại
          </button>
          {viewTab !== 'EXTENSIONS' && (
            <button
              type="button"
              onClick={handleExportExcel}
              disabled={visibleLoans.length === 0}
              className="inline-flex h-8 items-center gap-1.5 rounded bg-[#C8102E] px-3 text-xs font-semibold text-white transition hover:bg-[#A30D25] disabled:opacity-50"
            >
              <Download className="h-3.5 w-3.5" />
              Xuất excel
            </button>
          )}
        </div>
      </div>

      {/* Weekly Calendar Filter Bar (shown on Schedule tab) */}
      {viewTab === 'SCHEDULE' && (
        <div className="flex flex-wrap items-center justify-between gap-2 rounded border border-[#E5E7EB] bg-[#F8FAFC] px-3.5 py-2 text-xs">
          <div className="flex flex-wrap items-center gap-2">
            <div className="inline-flex items-center rounded border border-[#D1D5DB] bg-white">
              <button
                type="button"
                onClick={() => setWeekOffset((w) => w - 1)}
                className="px-2 py-1 text-[#4B5563] hover:bg-[#F3F4F6] hover:text-[#111827]"
                aria-label="Tuần trước"
              >
                <ChevronLeft className="h-3.5 w-3.5" />
              </button>
              <span className="tabular-nums inline-flex items-center gap-1.5 whitespace-nowrap px-2.5 py-1 text-[11.5px] font-semibold text-[#111827]">
                <CalendarDays className="h-3.5 w-3.5 text-[#C8102E]" />
                Tuần {weekNumber}: {formatShortDate(weekMonday)} – {formatShortDate(weekSunday)}
              </span>
              <button
                type="button"
                onClick={() => setWeekOffset((w) => w + 1)}
                className="px-2 py-1 text-[#4B5563] hover:bg-[#F3F4F6] hover:text-[#111827]"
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
                  className={`whitespace-nowrap rounded border px-2 py-0.5 text-[11px] font-medium transition ${
                    weekdayFilter === wf.key
                      ? 'border-[#C8102E] bg-[#C8102E] text-white'
                      : 'border-[#D1D5DB] bg-white text-[#4B5563] hover:bg-[#F3F4F6] hover:text-[#111827]'
                  }`}
                >
                  {wf.label}
                </button>
              ))}
            </div>
          </div>

          <label className="flex cursor-pointer items-center gap-1.5 whitespace-nowrap text-[11.5px] font-medium text-[#374151]">
            <input
              type="checkbox"
              checked={groupByDay}
              onChange={(e) => setGroupByDay(e.target.checked)}
              className="rounded-sm border-[#D1D5DB] accent-[#C8102E]"
            />
            Nhóm theo ngày
          </label>
        </div>
      )}

      {/* Main Content Table */}
      <div>
        {loading ? (
          <div className="flex h-44 items-center justify-center rounded border border-[#E5E7EB] text-sm text-[#6B7280]">
            <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
            Đang tải danh sách phiếu mượn...
          </div>
        ) : viewTab === 'EXTENSIONS' ? (
          pendingExtensions.length === 0 ? (
            <div className="rounded border border-dashed border-[#D1D5DB] p-8 text-center text-sm text-[#9CA3AF]">
              Hiện không có yêu cầu gia hạn nào chờ duyệt.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full border-collapse border border-[#E5E7EB] text-left text-xs">
                <thead className="bg-[#F8FAFC] text-[#374151]">
                  <tr>
                    <th className="w-11 border border-[#E5E7EB] px-2 py-2.5 text-center font-semibold">
                      STT
                    </th>
                    <th className="border border-[#E5E7EB] px-3 py-2.5 text-center font-semibold">
                      Hành động
                    </th>
                    <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold">
                      Mã phiếu
                    </th>
                    <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold">
                      Người mượn
                    </th>
                    <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold">
                      Thiết bị
                    </th>
                    <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold">
                      Hạn trả cũ → Đề xuất
                    </th>
                    <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold">
                      Lý do gia hạn
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {pendingExtensions.map((yc, idx) => (
                    <tr key={yc.id} className="transition hover:bg-[#F9FAFB]">
                      <td className="tabular-nums border border-[#E5E7EB] px-2 py-2.5 text-center align-top text-[#4B5563]">
                        {idx + 1}
                      </td>
                      <td className="border border-[#E5E7EB] px-2.5 py-2.5 text-center align-top whitespace-nowrap">
                        {!canAct ? (
                          <span className="text-[#9CA3AF]">Chỉ xem</span>
                        ) : (
                          <div className="inline-flex items-center gap-1">
                            <button
                              type="button"
                              onClick={() => setApproveExtTarget(yc)}
                              title="Phê duyệt gia hạn"
                              aria-label={`Phê duyệt gia hạn ${yc.maPhieu}`}
                              className="inline-flex h-6 w-6 items-center justify-center rounded text-[#15803D] transition hover:bg-[#DCFCE7]"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" />
                            </button>
                            <button
                              type="button"
                              onClick={() => {
                                setRejectExtTarget(yc);
                                setRejectExtReason('');
                                setRejectExtError('');
                              }}
                              title="Từ chối gia hạn"
                              aria-label={`Từ chối gia hạn ${yc.maPhieu}`}
                              className="inline-flex h-6 w-6 items-center justify-center rounded text-[#DC2626] transition hover:bg-[#FEE2E2]"
                            >
                              <XCircle className="h-3.5 w-3.5" />
                            </button>
                          </div>
                        )}
                      </td>
                      <td className="border border-[#E5E7EB] px-3 py-2.5 align-top whitespace-nowrap">
                        <div className="font-mono font-semibold text-[#111827]">{yc.maPhieu}</div>
                        <div className="mt-0.5 text-[11px] text-[#9CA3AF]">
                          Gửi: {formatDateTimeVN(yc.ngayYeuCau)}
                        </div>
                      </td>
                      <td className="border border-[#E5E7EB] px-3 py-2.5 align-top">
                        <div className="font-medium text-[#111827]">{yc.tenNguoiMuon}</div>
                        <div className="font-mono text-[11px] text-[#6B7280]">{yc.maNguoiMuon}</div>
                      </td>
                      <td className="border border-[#E5E7EB] px-3 py-2.5 align-top text-[#374151]">
                        <ul className="space-y-0.5">
                          {(yc.tomTatThietBi || []).map((line) => (
                            <li key={line}>{line}</li>
                          ))}
                        </ul>
                      </td>
                      <td className="tabular-nums border border-[#E5E7EB] px-3 py-2.5 align-top whitespace-nowrap">
                        <div className="text-[#6B7280]">Cũ: {formatDateTimeVN(yc.hanTraCu)}</div>
                        <div className="font-semibold text-[#0369A1]">
                          Mới: {formatDateTimeVN(yc.hanTraDeXuat)}
                        </div>
                      </td>
                      <td className="max-w-xs border border-[#E5E7EB] px-3 py-2.5 align-top text-[#374151]">
                        {yc.lyDoGiaHan}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        ) : visibleLoans.length === 0 ? (
          <div className="rounded border border-dashed border-[#D1D5DB] p-8 text-center text-sm text-[#9CA3AF]">
            Không tìm thấy phiếu mượn nào phù hợp với điều kiện lọc.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full border-collapse border border-[#E5E7EB] text-left text-xs">
              <thead className="bg-[#F8FAFC] text-[#374151]">
                <tr>
                  <th className="w-11 border border-[#E5E7EB] px-2 py-2.5 text-center font-semibold">
                    STT
                  </th>
                  <th className="border border-[#E5E7EB] px-2.5 py-2.5 text-center font-semibold whitespace-nowrap">
                    Hành động
                  </th>
                  <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold whitespace-nowrap">
                    Mã phiếu mượn
                  </th>
                  <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold whitespace-nowrap">
                    Người mượn
                  </th>
                  <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold whitespace-nowrap">
                    Số lượng &amp; Thiết bị
                  </th>
                  <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold whitespace-nowrap">
                    Ngày mượn
                  </th>
                  <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold whitespace-nowrap">
                    Ngày trả
                  </th>
                  <th className="border border-[#E5E7EB] px-2.5 py-2.5 text-center font-semibold whitespace-nowrap">
                    Tình trạng
                  </th>
                  <th className="border border-[#E5E7EB] px-3 py-2.5 font-semibold whitespace-nowrap">
                    Ghi chú / Mục đích
                  </th>
                </tr>
              </thead>
              <tbody>
                {groupedLoanSections
                  ? (() => {
                      let runningIdx = 0;
                      return groupedLoanSections.map(([dayKey, dayLoans]) => (
                        <Fragment key={`grp-${dayKey}`}>
                          <tr className="bg-[#F3F4F6]">
                            <td
                              colSpan={9}
                              className="tabular-nums border border-[#E5E7EB] border-l-[3px] border-l-[#C8102E] px-3 py-1.5 text-[11.5px] font-semibold text-[#111827]"
                            >
                              {formatDayGroupHeader(dayKey)} — {dayLoans.length} phiếu
                            </td>
                          </tr>
                          {dayLoans.map((loan) => {
                            const rowIdx = runningIdx;
                            runningIdx += 1;
                            return renderLoanRow(loan, rowIdx);
                          })}
                        </Fragment>
                      ));
                    })()
                  : visibleLoans.map((loan, idx) => renderLoanRow(loan, idx))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="flex items-center justify-between border-t border-[#E5E7EB] pt-2 text-xs text-[#6B7280]">
        <span>
          Tổng số bản ghi:{' '}
          <strong className="tabular-nums text-[#111827]">
            {viewTab === 'EXTENSIONS' ? pendingExtensions.length : visibleLoans.length}
          </strong>
        </span>
        {viewTab !== 'EXTENSIONS' && statusFilter !== 'ALL' && (
          <button
            type="button"
            onClick={() => setStatusFilter('ALL')}
            className="text-[#C8102E] hover:underline"
          >
            Xem tất cả tình trạng
          </button>
        )}
      </div>

      {/* Modal 0: Loan Detail Modal */}
      {detailTarget && (
        <ModalShell
          title={`Chi tiết phiếu mượn ${detailTarget.maPhieu}`}
          onClose={() => setDetailTarget(null)}
          maxWidth="max-w-2xl"
        >
          <div className="space-y-4 p-5 text-xs text-[#374151]">
            <div className="grid grid-cols-1 gap-3 rounded border border-[#E5E7EB] bg-[#F8FAFC] p-3.5 sm:grid-cols-2">
              <div>
                <div className="text-[11px] text-[#6B7280]">Người mượn</div>
                <div className="mt-0.5 font-semibold text-[#111827]">
                  {detailTarget.tenNguoiMuon}{' '}
                  <span className="font-mono font-normal text-[#6B7280]">
                    ({detailTarget.maNguoiMuon})
                  </span>
                </div>
              </div>
              <div>
                <div className="text-[11px] text-[#6B7280]">Tình trạng</div>
                <div className="mt-1 flex flex-wrap items-center gap-1.5">
                  <StatusBadge status={detailTarget.trangThaiPhieu} />
                  {detailTarget.quaHan && (
                    <span className="inline-flex items-center rounded-full bg-[#FEE2E2] px-2 py-0.5 text-[11px] font-medium text-[#DC2626]">
                      Quá hạn
                    </span>
                  )}
                </div>
              </div>
              <div>
                <div className="text-[11px] text-[#6B7280]">Ngày mượn dự kiến</div>
                <div className="tabular-nums mt-0.5 font-medium text-[#111827]">
                  {formatDateTimeVN(detailTarget.ngayMuonDuKien)}
                </div>
              </div>
              <div>
                <div className="text-[11px] text-[#6B7280]">Hạn trả</div>
                <div
                  className={`tabular-nums mt-0.5 font-medium ${
                    detailTarget.quaHan ? 'text-[#DC2626]' : 'text-[#111827]'
                  }`}
                >
                  {formatDateTimeVN(detailTarget.hanTra)}
                </div>
              </div>
              <div className="sm:col-span-2">
                <div className="text-[11px] text-[#6B7280]">Mục đích sử dụng</div>
                <div className="mt-0.5 text-[#111827]">{detailTarget.mucDichSuDung || '—'}</div>
              </div>
              {detailTarget.lyDoTuChoiHuy && (
                <div className="sm:col-span-2">
                  <div className="text-[11px] text-[#DC2626]">Lý do từ chối / hủy</div>
                  <div className="mt-0.5 font-medium text-[#DC2626]">
                    {detailTarget.lyDoTuChoiHuy}
                  </div>
                </div>
              )}
            </div>

            <div>
              <h4 className="mb-2 text-xs font-semibold text-[#111827]">
                Danh sách thiết bị ({detailTarget.chiTiets?.length || 0})
              </h4>
              <div className="overflow-x-auto">
                <table className="w-full border-collapse border border-[#E5E7EB] text-left text-xs">
                  <thead className="bg-[#F8FAFC] text-[#374151]">
                    <tr>
                      <th className="w-10 border border-[#E5E7EB] px-2 py-2 text-center font-semibold">
                        #
                      </th>
                      <th className="border border-[#E5E7EB] px-3 py-2 font-semibold">
                        Mẫu thiết bị
                      </th>
                      <th className="border border-[#E5E7EB] px-3 py-2 font-semibold">
                        Mã QR / Cá thể
                      </th>
                      <th className="border border-[#E5E7EB] px-3 py-2 font-semibold">
                        Tình trạng trả
                      </th>
                    </tr>
                  </thead>
                  <tbody>
                    {(detailTarget.chiTiets || []).map((ct, i) => (
                      <tr key={ct.id}>
                        <td className="tabular-nums border border-[#E5E7EB] px-2 py-2 text-center text-[#6B7280]">
                          {i + 1}
                        </td>
                        <td className="border border-[#E5E7EB] px-3 py-2 font-medium text-[#111827]">
                          {ct.tenMauTb}
                        </td>
                        <td className="border border-[#E5E7EB] px-3 py-2 font-mono text-[#4B5563]">
                          {ct.maQr || 'Chưa gán cá thể'}
                        </td>
                        <td className="border border-[#E5E7EB] px-3 py-2">
                          {ct.ngayTraThucTe
                            ? RETURN_CONDITION_LABELS[ct.tinhTrangKhiTra] || ct.tinhTrangKhiTra
                            : 'Chưa trả'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-end gap-2 border-t border-[#E5E7EB] px-5 py-3">
            {canAct && detailTarget.trangThaiPhieu === 'ChoDuyet' && (
              <>
                <button
                  type="button"
                  onClick={() => {
                    const target = detailTarget;
                    setDetailTarget(null);
                    setRejectTarget(target);
                    setRejectReason('');
                    setRejectError('');
                  }}
                  className="inline-flex items-center gap-1 rounded border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-[#C8102E] hover:bg-rose-100"
                >
                  <XCircle className="h-3.5 w-3.5" />
                  Từ chối
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const target = detailTarget;
                    setDetailTarget(null);
                    setApproveTarget(target);
                  }}
                  className="inline-flex items-center gap-1 rounded bg-[#C8102E] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25]"
                >
                  <ClipboardCheck className="h-3.5 w-3.5" />
                  Phê duyệt
                </button>
              </>
            )}
            {canAct && detailTarget.trangThaiPhieu === 'DaDuyet' && (
              <button
                type="button"
                onClick={() => {
                  const target = detailTarget;
                  setDetailTarget(null);
                  openHandoverModal(target);
                }}
                className="inline-flex items-center gap-1 rounded bg-[#262A30] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#1E2228]"
              >
                <PackageCheck className="h-3.5 w-3.5" />
                Xuất kho QR
              </button>
            )}
            {canAct &&
              detailTarget.trangThaiPhieu === 'DangMuon' &&
              detailTarget.chiTiets.some((ct) => !ct.ngayTraThucTe) && (
                <button
                  type="button"
                  onClick={() => {
                    const target = detailTarget;
                    setDetailTarget(null);
                    openReturnModal(target);
                  }}
                  className="inline-flex items-center gap-1 rounded bg-[#C8102E] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25]"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  Nhận trả
                </button>
              )}
            {canAct &&
              (detailTarget.trangThaiPhieu === 'DangMuon' ||
                detailTarget.trangThaiPhieu === 'DaHoanThanh') && (
                <button
                  type="button"
                  onClick={() => {
                    const target = detailTarget;
                    setDetailTarget(null);
                    openViolationModal(target);
                  }}
                  className="inline-flex items-center gap-1 rounded border border-[#D1D5DB] bg-white px-3 py-1.5 text-xs font-medium text-[#374151] hover:bg-[#F9FAFB]"
                >
                  <AlertTriangle className="h-3.5 w-3.5" />
                  Vi phạm
                </button>
              )}
            <button
              type="button"
              onClick={() => setDetailTarget(null)}
              className="rounded border border-[#D1D5DB] bg-white px-3.5 py-1.5 text-xs font-medium text-[#374151] hover:bg-[#F9FAFB]"
            >
              Đóng
            </button>
          </div>
        </ModalShell>
      )}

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
