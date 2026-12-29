import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  CalendarDays,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Cpu,
  Eye,
  Laptop,
  LayoutGrid,
  List,
  Loader2,
  Minus,
  Plus,
  Projector,
  RefreshCw,
  Search,
  ShoppingBag,
  Trash2,
} from 'lucide-react';
import { thietBiApi } from '../../api/thietBiApi';
import { muonTraApi } from '../../api/muonTraApi';
import { authApi } from '../../api/authApi';
import { useAuth } from '../../context/AuthContext';
import { ROLES, BORROWER_TYPE_LABELS } from '../../utils/constants';
import { formatCurrencyVND } from '../../utils/formatters';
import StatusBadge from '../../components/common/StatusBadge';
import ModalShell from '../../components/common/ModalShell';
import AiBorrowAssistant from '../../components/ai/AiBorrowAssistant';

const WEEKDAYS = [
  { offset: 0, short: 'T2', label: 'Thứ 2' },
  { offset: 1, short: 'T3', label: 'Thứ 3' },
  { offset: 2, short: 'T4', label: 'Thứ 4' },
  { offset: 3, short: 'T5', label: 'Thứ 5' },
  { offset: 4, short: 'T6', label: 'Thứ 6' },
  { offset: 5, short: 'T7', label: 'Thứ 7' },
];

const SESSIONS = [
  { key: 'SANG', label: 'Sáng (07:00–11:30)', start: [7, 0], end: [11, 30] },
  { key: 'CHIEU', label: 'Chiều (13:00–17:30)', start: [13, 0], end: [17, 30] },
  { key: 'CA_NGAY', label: 'Cả ngày (07:00–17:30)', start: [7, 0], end: [17, 30] },
];

function toLocalDateTimeInput(date) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(
    date.getHours()
  )}:${pad(date.getMinutes())}`;
}

function getDefaultTimeRange() {
  const start = new Date();
  start.setMinutes(0, 0, 0);
  start.setHours(start.getHours() + 1);
  const end = new Date(start);
  end.setDate(end.getDate() + 2);
  return {
    tuNgay: toLocalDateTimeInput(start),
    denNgay: toLocalDateTimeInput(end),
  };
}

function getMondayOfWeek(weekOffset = 0) {
  const d = new Date();
  d.setHours(0, 0, 0, 0);
  const day = d.getDay(); // 0 = Sun, 1 = Mon...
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

function computeSessionRange(weekOffset, dayOffset, sessionKey) {
  const session = SESSIONS.find((s) => s.key === sessionKey) || SESSIONS[0];
  const mon = getMondayOfWeek(weekOffset);
  const start = new Date(mon);
  start.setDate(mon.getDate() + dayOffset);
  start.setHours(session.start[0], session.start[1], 0, 0);
  const end = new Date(mon);
  end.setDate(mon.getDate() + dayOffset);
  end.setHours(session.end[0], session.end[1], 0, 0);
  return {
    tuNgay: toLocalDateTimeInput(start),
    denNgay: toLocalDateTimeInput(end),
  };
}

function EquipmentThumbnail({ tenDanhMuc = '', hinhAnhUrl, compact = false }) {
  const [imgError, setImgError] = useState(false);

  const boxClass = compact
    ? 'flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-sm border border-[#E8EBF0] bg-[#F6F7F8] p-0.5'
    : 'flex h-24 w-full items-center justify-center overflow-hidden rounded-sm border border-[#E8EBF0] bg-[#F6F7F8] p-2';
  const iconClass = compact ? 'h-5 w-5' : 'h-9 w-9';

  if (hinhAnhUrl && !imgError) {
    return (
      <div className={boxClass}>
        <img
          src={hinhAnhUrl}
          alt={tenDanhMuc}
          loading="lazy"
          onError={() => setImgError(true)}
          className="h-full w-full object-contain"
        />
      </div>
    );
  }
  const lower = tenDanhMuc.toLowerCase();
  if (lower.includes('chiếu')) {
    return (
      <div className={boxClass}>
        <Projector className={`${iconClass} text-[#262A30]`} strokeWidth={1.5} />
      </div>
    );
  }
  if (lower.includes('laptop')) {
    return (
      <div className={boxClass}>
        <Laptop className={`${iconClass} text-[#5C6370]`} strokeWidth={1.5} />
      </div>
    );
  }
  return (
    <div className={boxClass}>
      <Cpu className={`${iconClass} text-emerald-700`} strokeWidth={1.5} />
    </div>
  );
}

export default function CatalogBorrowPage() {
  const { user } = useAuth();
  const isBorrower = user?.vaiTro === ROLES.BORROWER;

  const defaultRange = useMemo(() => getDefaultTimeRange(), []);
  const [filters, setFilters] = useState({ danhMucs: [], phongKhos: [] });
  const [keyword, setKeyword] = useState('');
  const [danhMucId, setDanhMucId] = useState('');
  const [phongKhoId, setPhongKhoId] = useState('');
  const [tuNgay, setTuNgay] = useState(defaultRange.tuNgay);
  const [denNgay, setDenNgay] = useState(defaultRange.denNgay);

  // MISA EMIS-style controls
  const [scheduleMode, setScheduleMode] = useState('LONG_TERM'); // 'WEEK' | 'LONG_TERM'
  const [weekOffset, setWeekOffset] = useState(0);
  const [selectedDayOffset, setSelectedDayOffset] = useState(() => {
    const day = new Date().getDay();
    return day === 0 ? 5 : Math.min(5, day - 1);
  });
  const [selectedSession, setSelectedSession] = useState('SANG');
  const [viewMode, setViewMode] = useState('LIST'); // 'LIST' (compact default) | 'GRID'

  const [catalog, setCatalog] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchError, setSearchError] = useState('');

  const [profile, setProfile] = useState(null);
  const [cart, setCart] = useState({});
  const [mucDich, setMucDich] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submitFeedback, setSubmitFeedback] = useState(null);

  const [detailData, setDetailData] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const weekMonday = useMemo(() => getMondayOfWeek(weekOffset), [weekOffset]);
  const weekSaturday = useMemo(() => {
    const d = new Date(weekMonday);
    d.setDate(weekMonday.getDate() + 5);
    return d;
  }, [weekMonday]);
  const weekNumber = useMemo(() => getIsoWeekNumber(weekMonday), [weekMonday]);

  const loadCatalog = async (overrides = {}) => {
    const startVal = overrides.tuNgay ?? tuNgay;
    const endVal = overrides.denNgay ?? denNgay;
    const kwVal = overrides.keyword ?? keyword;
    const dmVal = overrides.danhMucId ?? danhMucId;
    const pkVal = overrides.phongKhoId ?? phongKhoId;

    if (!startVal || !endVal || new Date(endVal) <= new Date(startVal)) {
      setSearchError('Thời gian trả phải lớn hơn thời gian mượn dự kiến.');
      return;
    }

    setSearchError('');
    setLoading(true);
    try {
      const params = {
        tuNgay: startVal.length === 16 ? `${startVal}:00` : startVal,
        denNgay: endVal.length === 16 ? `${endVal}:00` : endVal,
      };
      if (kwVal.trim()) params.keyword = kwVal.trim();
      if (dmVal) params.danhMucId = dmVal;
      if (pkVal) params.phongKhoId = pkVal;

      const res = await thietBiApi.searchAvailable(params);
      const list = res.data || [];
      setCatalog(list);
      return list;
    } catch (err) {
      setSearchError(err.response?.data?.message || 'Không tải được danh sách thiết bị.');
      return null;
    } finally {
      setLoading(false);
    }
  };

  const handleApplyAiSuggestion = async (aiResult) => {
    const startVal = aiResult.tuNgayDeXuat ? aiResult.tuNgayDeXuat.slice(0, 16) : tuNgay;
    const endVal = aiResult.denNgayDeXuat ? aiResult.denNgayDeXuat.slice(0, 16) : denNgay;

    setScheduleMode('LONG_TERM');
    setTuNgay(startVal);
    setDenNgay(endVal);
    setKeyword('');
    setDanhMucId('');
    setPhongKhoId('');
    setSubmitFeedback(null);

    const freshCatalog = await loadCatalog({
      tuNgay: startVal,
      denNgay: endVal,
      keyword: '',
      danhMucId: '',
      phongKhoId: '',
    });
    const sourceList = freshCatalog || catalog;
    const byId = new Map(sourceList.map((m) => [m.id, m]));

    const limit = profile?.soTbToiDa || 99;
    let used = 0;
    const nextCart = {};
    let addedCount = 0;

    for (const s of aiResult.goiYThietBi || []) {
      if (used >= limit) break;
      const real = byId.get(s.mauTbId);
      if (!real || real.soLuongKhaDung <= 0) continue;
      const qty = Math.min(s.soLuongDeXuat || 1, real.soLuongKhaDung, limit - used);
      if (qty <= 0) continue;
      nextCart[real.id] = { item: real, qty };
      used += qty;
      addedCount += qty;
    }

    setCart(nextCart);
    if (aiResult.mucDichDeXuat) {
      setMucDich(aiResult.mucDichDeXuat);
    }
    if (addedCount > 0) {
      return `Đã tự điền ${addedCount} thiết bị, khung giờ và mục đích sử dụng vào Phiếu đăng ký mượn.`;
    }
    return 'Các mẫu gợi ý hiện không còn trống trong khung giờ mới.';
  };

  useEffect(() => {
    const init = async () => {
      try {
        const [fRes, pRes] = await Promise.all([
          thietBiApi.getFilters(),
          authApi.getProfile().catch(() => null),
        ]);
        setFilters(fRes.data || { danhMucs: [], phongKhos: [] });
        if (pRes?.data) setProfile(pRes.data);
      } catch {
        // Vẫn tiếp tục tải danh sách thiết bị khả dụng
      }
      await loadCatalog();
    };
    init();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const applyWeekPreset = (nextWeekOffset, nextDayOffset, nextSessionKey) => {
    setWeekOffset(nextWeekOffset);
    setSelectedDayOffset(nextDayOffset);
    setSelectedSession(nextSessionKey);
    const range = computeSessionRange(nextWeekOffset, nextDayOffset, nextSessionKey);
    setTuNgay(range.tuNgay);
    setDenNgay(range.denNgay);
    loadCatalog({ tuNgay: range.tuNgay, denNgay: range.denNgay });
  };

  const handleReset = () => {
    const fresh = getDefaultTimeRange();
    setScheduleMode('LONG_TERM');
    setKeyword('');
    setDanhMucId('');
    setPhongKhoId('');
    setTuNgay(fresh.tuNgay);
    setDenNgay(fresh.denNgay);
    loadCatalog({
      keyword: '',
      danhMucId: '',
      phongKhoId: '',
      tuNgay: fresh.tuNgay,
      denNgay: fresh.denNgay,
    });
  };

  const cartEntries = Object.values(cart);
  const totalSelected = cartEntries.reduce((sum, entry) => sum + entry.qty, 0);
  const maxQuota = profile?.soTbToiDa ?? null;
  const quotaPct = maxQuota ? Math.min(100, Math.round((totalSelected / maxQuota) * 100)) : 0;

  const updateCartQty = (item, delta) => {
    setSubmitFeedback(null);
    setCart((prev) => {
      const current = prev[item.id]?.qty || 0;
      const next = current + delta;
      if (next <= 0) {
        const copy = { ...prev };
        delete copy[item.id];
        return copy;
      }
      if (next > item.soLuongKhaDung) {
        setSubmitFeedback({
          type: 'error',
          text: `Chỉ còn ${item.soLuongKhaDung} máy "${item.tenMauTb}" khả dụng trong khung giờ này.`,
        });
        return prev;
      }
      if (delta > 0 && maxQuota && totalSelected + delta > maxQuota) {
        setSubmitFeedback({
          type: 'error',
          text: `Hạn mức hiện tại cho phép chọn tối đa ${maxQuota} thiết bị.`,
        });
        return prev;
      }
      return { ...prev, [item.id]: { item, qty: next } };
    });
  };

  const removeFromCart = (id) => {
    setCart((prev) => {
      const copy = { ...prev };
      delete copy[id];
      return copy;
    });
  };

  const openDetail = async (id) => {
    setDetailLoading(true);
    setDetailData({ loading: true });
    try {
      const res = await thietBiApi.getDetail(id);
      setDetailData(res.data);
    } catch {
      setDetailData(null);
    } finally {
      setDetailLoading(false);
    }
  };

  const handleSubmitLoan = async (e) => {
    e.preventDefault();
    setSubmitFeedback(null);

    if (!isBorrower) {
      setSubmitFeedback({
        type: 'error',
        text: 'Chỉ tài khoản Người mượn mới được gửi phiếu đăng ký mượn.',
      });
      return;
    }
    if (cartEntries.length === 0) {
      setSubmitFeedback({ type: 'error', text: 'Chọn ít nhất 1 thiết bị ở danh sách bên trái.' });
      return;
    }
    if (!mucDich.trim()) {
      setSubmitFeedback({ type: 'error', text: 'Nhập mục đích sử dụng hoặc phòng học.' });
      return;
    }
    const startDate = new Date(tuNgay);
    const endDate = new Date(denNgay);
    const nowMinus5 = new Date(Date.now() - 5 * 60 * 1000);
    if (startDate < nowMinus5) {
      setSubmitFeedback({
        type: 'error',
        text: 'Thời gian mượn dự kiến không được nằm trong quá khứ.',
      });
      return;
    }
    if (!tuNgay || !denNgay || endDate <= startDate) {
      setSubmitFeedback({
        type: 'error',
        text: 'Hạn trả phải lớn hơn thời gian mượn dự kiến.',
      });
      return;
    }
    if (profile?.soNgayMuonToiDa) {
      const maxMs = profile.soNgayMuonToiDa * 24 * 60 * 60 * 1000;
      if (endDate - startDate > maxMs) {
        setSubmitFeedback({
          type: 'error',
          text: `Thời gian mượn vượt quá hạn mức tối đa (${profile.soNgayMuonToiDa} ngày).`,
        });
        return;
      }
    }

    setSubmitting(true);
    try {
      const payload = {
        ngayMuonDuKien: tuNgay.length === 16 ? `${tuNgay}:00` : tuNgay,
        hanTra: denNgay.length === 16 ? `${denNgay}:00` : denNgay,
        mucDichSuDung: mucDich.trim(),
        items: cartEntries.map(({ item, qty }) => ({ mauTbId: item.id, soLuong: qty })),
      };
      const res = await muonTraApi.createLoan(payload);
      setCart({});
      setMucDich('');
      setSubmitFeedback({
        type: 'success',
        text: `Đã tạo phiếu ${res.data.maPhieu} đang chờ duyệt.`,
        showHistoryLink: true,
      });
      await loadCatalog();
    } catch (err) {
      setSubmitFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Gửi yêu cầu mượn thất bại.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-4">
      {/* Page Header */}
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-lg font-bold tracking-tight text-[#1D2126]">
            {isBorrower ? 'Tra cứu và đăng ký mượn thiết bị' : 'Tra cứu tồn kho khả dụng'}
          </h1>
          <p className="mt-0.5 text-xs text-[#5C6370]">
            {isBorrower
              ? 'Chọn khung giờ theo buổi/tuần hoặc dài hạn để kiểm tra số lượng máy khả dụng.'
              : 'Kiểm tra số lượng thiết bị khả dụng theo khung giờ phục vụ điều phối kho.'}
          </p>
        </div>
        <Link
          to={isBorrower ? '/borrow/history' : '/staff/loans'}
          className="whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-xs font-medium text-[#1D2126] transition hover:bg-neutral-50"
        >
          {isBorrower ? 'Xem lịch sử phiếu mượn' : 'Mở Quản lý mượn, trả'}
        </Link>
      </div>

      {/* Filter & MISA-Style Schedule Bar */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          loadCatalog();
        }}
        className="space-y-2.5 rounded border border-[#D8DCE3] bg-white p-3 text-xs"
      >
        {/* Row 1: Schedule Mode + Keyword / Category / Room */}
        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-12">
          <div className="sm:col-span-6">
            <label className="mb-1 block whitespace-nowrap font-semibold text-[#5C6370]">
              Từ khóa
            </label>
            <input
              type="text"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Tên, mã mẫu hoặc hãng sản xuất"
              className="w-full rounded border border-[#D8DCE3] px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
            />
          </div>
          <div className="sm:col-span-3">
            <label className="mb-1 block whitespace-nowrap font-semibold text-[#5C6370]">
              Danh mục
            </label>
            <select
              value={danhMucId}
              onChange={(e) => setDanhMucId(e.target.value)}
              className="w-full rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
            >
              <option value="">Tất cả danh mục</option>
              {filters.danhMucs.map((dm) => (
                <option key={dm.id} value={dm.id}>
                  {dm.tenDanhMuc}
                </option>
              ))}
            </select>
          </div>
          <div className="sm:col-span-3">
            <label className="mb-1 block whitespace-nowrap font-semibold text-[#5C6370]">
              Phòng kho
            </label>
            <select
              value={phongKhoId}
              onChange={(e) => setPhongKhoId(e.target.value)}
              className="w-full rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
            >
              <option value="">Tất cả kho</option>
              {filters.phongKhos.map((pk) => (
                <option key={pk.id} value={pk.id}>
                  {pk.tenPhong}
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* Row 2: Plan Mode Switch + Time Range + Search */}
        <div className="flex flex-wrap items-end gap-2.5 border-t border-[#E8EBF0] pt-2.5">
          <div>
            <span className="mb-1 block font-semibold text-[#5C6370]">Kế hoạch</span>
            <div className="inline-flex overflow-hidden rounded border border-[#D8DCE3] bg-[#F3F4F6] p-0.5">
              <button
                type="button"
                onClick={() => {
                  setScheduleMode('WEEK');
                  applyWeekPreset(weekOffset, selectedDayOffset, selectedSession);
                }}
                className={`inline-flex items-center gap-1 whitespace-nowrap rounded-sm px-2.5 py-1 text-[11.5px] font-medium transition ${
                  scheduleMode === 'WEEK'
                    ? 'bg-[#262A30] text-white'
                    : 'text-[#5C6370] hover:text-[#1D2126]'
                }`}
              >
                <CalendarDays className="h-3 w-3" />
                Theo buổi / tuần
              </button>
              <button
                type="button"
                onClick={() => setScheduleMode('LONG_TERM')}
                className={`whitespace-nowrap rounded-sm px-2.5 py-1 text-[11.5px] font-medium transition ${
                  scheduleMode === 'LONG_TERM'
                    ? 'bg-[#262A30] text-white'
                    : 'text-[#5C6370] hover:text-[#1D2126]'
                }`}
              >
                Dài hạn
              </button>
            </div>
          </div>

          <div className="grid min-w-[320px] flex-1 grid-cols-1 gap-2 sm:grid-cols-2">
            <div>
              <label className="mb-1 block whitespace-nowrap font-semibold text-[#5C6370]">
                Từ ngày giờ
              </label>
              <input
                type="datetime-local"
                value={tuNgay}
                onChange={(e) => setTuNgay(e.target.value)}
                className="tabular-nums w-full rounded border border-[#D8DCE3] px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1 block whitespace-nowrap font-semibold text-[#5C6370]">
                Đến ngày giờ
              </label>
              <input
                type="datetime-local"
                value={denNgay}
                onChange={(e) => setDenNgay(e.target.value)}
                className="tabular-nums w-full rounded border border-[#D8DCE3] px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
              />
            </div>
          </div>

          <div className="flex shrink-0 gap-1.5">
            <button
              type="submit"
              className="inline-flex items-center justify-center gap-1.5 whitespace-nowrap rounded bg-[#C8102E] px-4 py-1.5 font-semibold text-white transition hover:bg-[#A30D25]"
            >
              <Search className="h-3.5 w-3.5 shrink-0" />
              Tìm kiếm
            </button>
            <button
              type="button"
              onClick={handleReset}
              title="Đặt lại bộ lọc mặc định"
              aria-label="Đặt lại bộ lọc"
              className="inline-flex shrink-0 items-center justify-center rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 text-[#5C6370] hover:bg-neutral-50 hover:text-[#1D2126]"
            >
              <RefreshCw className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        {/* Row 3 (Optional): MISA Week Stepper + Weekday + Session Presets */}
        {scheduleMode === 'WEEK' && (
          <div className="flex flex-wrap items-center gap-2 border-t border-[#E8EBF0] pt-2.5">
            <div className="inline-flex items-center rounded border border-[#D8DCE3] bg-[#F9FAFB]">
              <button
                type="button"
                onClick={() => applyWeekPreset(weekOffset - 1, selectedDayOffset, selectedSession)}
                className="px-2 py-1 text-[#5C6370] hover:bg-neutral-100 hover:text-[#1D2126]"
                aria-label="Tuần trước"
              >
                <ChevronLeft className="h-3.5 w-3.5" />
              </button>
              <span className="tabular-nums whitespace-nowrap px-2.5 py-1 text-[11.5px] font-semibold text-[#1D2126]">
                Tuần {weekNumber}: {formatShortDate(weekMonday)} – {formatShortDate(weekSaturday)}
              </span>
              <button
                type="button"
                onClick={() => applyWeekPreset(weekOffset + 1, selectedDayOffset, selectedSession)}
                className="px-2 py-1 text-[#5C6370] hover:bg-neutral-100 hover:text-[#1D2126]"
                aria-label="Tuần sau"
              >
                <ChevronRight className="h-3.5 w-3.5" />
              </button>
            </div>

            <div className="flex flex-wrap items-center gap-1">
              {WEEKDAYS.map((wd) => {
                const active = selectedDayOffset === wd.offset;
                return (
                  <button
                    key={wd.offset}
                    type="button"
                    onClick={() => applyWeekPreset(weekOffset, wd.offset, selectedSession)}
                    className={`whitespace-nowrap rounded-sm border px-2 py-1 text-[11px] font-medium transition ${
                      active
                        ? 'border-[#C8102E] bg-[#C8102E] text-white'
                        : 'border-[#D8DCE3] bg-white text-[#1D2126] hover:bg-neutral-50'
                    }`}
                  >
                    {wd.short}
                  </button>
                );
              })}
            </div>

            <div className="flex flex-wrap items-center gap-1">
              {SESSIONS.map((s) => {
                const active = selectedSession === s.key;
                return (
                  <button
                    key={s.key}
                    type="button"
                    onClick={() => applyWeekPreset(weekOffset, selectedDayOffset, s.key)}
                    className={`whitespace-nowrap rounded-sm border px-2.5 py-1 text-[11px] font-medium transition ${
                      active
                        ? 'border-[#262A30] bg-[#262A30] text-white'
                        : 'border-[#D8DCE3] bg-white text-[#5C6370] hover:bg-neutral-50 hover:text-[#1D2126]'
                    }`}
                  >
                    {s.label}
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </form>

      {searchError && (
        <div className="flex items-center gap-2 rounded border border-rose-200 bg-[#FFF1F2] px-3.5 py-2 text-xs text-rose-900">
          <AlertCircle className="h-4 w-4 shrink-0 text-[#C8102E]" />
          {searchError}
        </div>
      )}

      {/* 65% / 35% Split Layout (or full-width lookup for Staff/Admin) */}
      <div
        className={
          isBorrower
            ? 'flex flex-col items-start gap-4 lg:grid lg:grid-cols-[minmax(0,1fr)_292px] xl:grid-cols-[minmax(0,66fr)_minmax(0,34fr)]'
            : 'w-full'
        }
      >
        {/* Left — Compact Catalog List / Grid */}
        <div className="w-full min-w-0 space-y-2">
          <div className="flex items-center justify-between gap-2 text-xs">
            <span className="tabular-nums text-[#5C6370]">
              Tìm thấy <strong className="text-[#1D2126]">{catalog.length}</strong> mẫu thiết bị
            </span>
            <div className="inline-flex overflow-hidden rounded border border-[#D8DCE3] bg-white p-0.5">
              <button
                type="button"
                onClick={() => setViewMode('LIST')}
                className={`inline-flex items-center gap-1 whitespace-nowrap rounded-sm px-2.5 py-1 text-[11px] font-medium transition ${
                  viewMode === 'LIST'
                    ? 'bg-[#262A30] text-white'
                    : 'text-[#5C6370] hover:text-[#1D2126]'
                }`}
              >
                <List className="h-3.5 w-3.5" />
                Danh sách gọn
              </button>
              <button
                type="button"
                onClick={() => setViewMode('GRID')}
                className={`inline-flex items-center gap-1 whitespace-nowrap rounded-sm px-2.5 py-1 text-[11px] font-medium transition ${
                  viewMode === 'GRID'
                    ? 'bg-[#262A30] text-white'
                    : 'text-[#5C6370] hover:text-[#1D2126]'
                }`}
              >
                <LayoutGrid className="h-3.5 w-3.5" />
                Dạng thẻ
              </button>
            </div>
          </div>

          {loading ? (
            <div className="flex h-48 items-center justify-center rounded border border-[#D8DCE3] bg-white text-xs text-[#5C6370]">
              <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
              Đang kiểm tra thiết bị khả dụng...
            </div>
          ) : catalog.length === 0 ? (
            <div className="rounded border border-dashed border-[#D8DCE3] bg-white p-8 text-center text-xs text-[#5C6370]">
              Không tìm thấy mẫu thiết bị phù hợp với bộ lọc hiện tại.
            </div>
          ) : viewMode === 'LIST' ? (
            <div className="overflow-x-auto rounded border border-[#D8DCE3] bg-white">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-[#D8DCE3] bg-[#F6F7F8] text-[#5C6370]">
                  <tr>
                    <th className="whitespace-nowrap px-3 py-2 font-semibold">Thiết bị</th>
                    <th
                      className={`whitespace-nowrap px-2.5 py-2 font-semibold ${
                        isBorrower ? 'hidden xl:table-cell' : ''
                      }`}
                    >
                      Danh mục / Kho
                    </th>
                    <th className="whitespace-nowrap px-2.5 py-2 text-center font-semibold">
                      Còn
                    </th>
                    <th className="whitespace-nowrap px-3 py-2 text-right font-semibold">
                      Thao tác
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E8EBF0]">
                  {catalog.map((item) => {
                    const selectedQty = cart[item.id]?.qty || 0;
                    const available = item.soLuongKhaDung;
                    return (
                      <tr
                        key={item.id}
                        className={`transition hover:bg-[#F9FAFB] ${
                          selectedQty > 0 ? 'bg-[#FFF8F8]' : ''
                        }`}
                      >
                        <td className="px-3 py-2">
                          <div className="flex items-center gap-2.5">
                            <EquipmentThumbnail
                              tenDanhMuc={item.tenDanhMuc}
                              hinhAnhUrl={item.hinhAnhUrl}
                              compact
                            />
                            <div className="min-w-0">
                              <div className="leading-snug font-semibold text-[#1D2126]">
                                {item.tenMauTb}
                              </div>
                              <div className="flex flex-wrap items-center gap-x-1.5 font-mono text-[10.5px] text-[#5C6370]">
                                <span>{item.maMauTb}</span>
                                <span className="font-sans text-neutral-400 xl:hidden">
                                  · {item.tenDanhMuc}
                                </span>
                              </div>
                              <div className="line-clamp-1 max-w-[240px] text-[11px] text-neutral-500">
                                {item.thongSoKyThuat || `${item.hangSanXuat} ${item.model}`}
                              </div>
                            </div>
                          </div>
                        </td>
                        <td
                          className={`px-2.5 py-2 align-middle ${
                            isBorrower ? 'hidden xl:table-cell' : ''
                          }`}
                        >
                          <div className="font-medium text-[#1D2126]">{item.tenDanhMuc}</div>
                          <div className="text-[11px] text-[#5C6370]">
                            {item.phongKhos?.length ? item.phongKhos.join(', ') : '—'}
                          </div>
                        </td>
                        <td className="whitespace-nowrap px-2.5 py-2 text-center align-middle">
                          <span
                            className={`tabular-nums inline-flex rounded-sm border px-2 py-0.5 text-[11px] font-medium ${
                              available > 0
                                ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                                : 'border-rose-200 bg-rose-50 text-rose-800'
                            }`}
                          >
                            {available > 0 ? `${available}/${item.tongSoLuong}` : 'Hết'}
                          </span>
                        </td>
                        <td className="whitespace-nowrap px-3 py-2 text-right align-middle">
                          <div className="inline-flex items-center justify-end gap-1.5">
                            <button
                              type="button"
                              onClick={() => openDetail(item.id)}
                              title="Xem chi tiết thông số & cá thể"
                              aria-label={`Chi tiết ${item.tenMauTb}`}
                              className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[11px] font-medium text-[#1D2126] hover:bg-neutral-50"
                            >
                              <Eye className="h-3.5 w-3.5 text-[#5C6370]" />
                              <span className={isBorrower ? 'hidden xl:inline' : 'inline'}>
                                Chi tiết
                              </span>
                            </button>

                            {isBorrower &&
                              (selectedQty > 0 ? (
                                <div className="inline-flex items-center rounded border border-[#FECDD3] bg-[#FFF1F2]">
                                  <button
                                    type="button"
                                    onClick={() => updateCartQty(item, -1)}
                                    aria-label="Giảm số lượng"
                                    className="px-1.5 py-1 text-[#C8102E] hover:bg-rose-100"
                                  >
                                    <Minus className="h-3 w-3" />
                                  </button>
                                  <span className="tabular-nums min-w-[20px] text-center text-[11px] font-semibold text-[#C8102E]">
                                    {selectedQty}
                                  </span>
                                  <button
                                    type="button"
                                    onClick={() => updateCartQty(item, 1)}
                                    disabled={selectedQty >= available}
                                    aria-label="Tăng số lượng"
                                    className="px-1.5 py-1 text-[#C8102E] hover:bg-rose-100 disabled:opacity-40"
                                  >
                                    <Plus className="h-3 w-3" />
                                  </button>
                                </div>
                              ) : (
                                <button
                                  type="button"
                                  disabled={available <= 0}
                                  onClick={() => updateCartQty(item, 1)}
                                  className="inline-flex items-center gap-1 rounded bg-[#C8102E] px-2.5 py-1 text-[11px] font-semibold text-white transition hover:bg-[#A30D25] disabled:cursor-not-allowed disabled:bg-neutral-200 disabled:text-neutral-500"
                                >
                                  <Plus className="h-3 w-3" />
                                  {available > 0 ? 'Chọn' : 'Hết'}
                                </button>
                              ))}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          ) : (
            <div
              className={`grid grid-cols-1 gap-3 sm:grid-cols-2 ${
                isBorrower ? '' : 'lg:grid-cols-3'
              }`}
            >
              {catalog.map((item) => {
                const selectedQty = cart[item.id]?.qty || 0;
                const available = item.soLuongKhaDung;
                return (
                  <article
                    key={item.id}
                    className={`flex flex-col justify-between gap-2.5 rounded border bg-white p-3 ${
                      selectedQty > 0 ? 'border-[#C8102E]/60' : 'border-[#D8DCE3]'
                    }`}
                  >
                    <div className="space-y-2">
                      <EquipmentThumbnail
                        tenDanhMuc={item.tenDanhMuc}
                        hinhAnhUrl={item.hinhAnhUrl}
                      />

                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <div className="text-[11px] text-[#5C6370]">{item.tenDanhMuc}</div>
                          <h3 className="text-[13px] font-semibold leading-snug text-[#1D2126]">
                            {item.tenMauTb}
                          </h3>
                          <div className="font-mono text-[10.5px] text-neutral-500">
                            {item.maMauTb}
                          </div>
                        </div>
                        <span
                          className={`tabular-nums shrink-0 rounded-sm border px-1.5 py-0.5 text-[11px] font-medium ${
                            available > 0
                              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                              : 'border-rose-200 bg-rose-50 text-rose-800'
                          }`}
                        >
                          {available > 0 ? `Còn ${available}/${item.tongSoLuong}` : 'Hết'}
                        </span>
                      </div>

                      <p className="line-clamp-2 text-[11.5px] leading-relaxed text-[#5C6370]">
                        {item.thongSoKyThuat || `${item.hangSanXuat} ${item.model}`}
                      </p>

                      <div className="border-t border-[#E8EBF0] pt-1.5 text-[11px] text-[#5C6370]">
                        Kho: {item.phongKhos?.length ? item.phongKhos.join(', ') : '—'}
                      </div>
                    </div>

                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => openDetail(item.id)}
                        className={`inline-flex items-center justify-center gap-1 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 text-[11.5px] font-medium text-[#1D2126] transition hover:bg-neutral-50 ${
                          isBorrower ? 'shrink-0' : 'flex-1'
                        }`}
                      >
                        <Eye className="h-3.5 w-3.5 text-[#5C6370]" />
                        Chi tiết
                      </button>

                      {isBorrower &&
                        (selectedQty > 0 ? (
                          <div className="flex flex-1 items-center justify-between rounded border border-[#FECDD3] bg-[#FFF1F2] px-2 py-0.5 text-xs">
                            <button
                              type="button"
                              onClick={() => updateCartQty(item, -1)}
                              aria-label="Giảm số lượng"
                              className="rounded-sm p-1 text-[#C8102E] hover:bg-rose-100"
                            >
                              <Minus className="h-3.5 w-3.5" />
                            </button>
                            <span className="tabular-nums font-semibold text-[#C8102E]">
                              {selectedQty}
                            </span>
                            <button
                              type="button"
                              onClick={() => updateCartQty(item, 1)}
                              disabled={selectedQty >= available}
                              aria-label="Tăng số lượng"
                              className="rounded-sm p-1 text-[#C8102E] hover:bg-rose-100 disabled:opacity-40"
                            >
                              <Plus className="h-3.5 w-3.5" />
                            </button>
                          </div>
                        ) : (
                          <button
                            type="button"
                            disabled={available <= 0}
                            onClick={() => updateCartQty(item, 1)}
                            className="inline-flex flex-1 items-center justify-center gap-1 whitespace-nowrap rounded bg-[#C8102E] px-2.5 py-1.5 text-[11.5px] font-semibold text-white transition hover:bg-[#A30D25] disabled:cursor-not-allowed disabled:bg-neutral-200 disabled:text-neutral-500"
                          >
                            <Plus className="h-3.5 w-3.5" />
                            {available > 0 ? 'Chọn' : 'Hết'}
                          </button>
                        ))}
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </div>

        {/* Right — Borrow Requisition Slip (only for Borrower) */}
        {isBorrower && (
        <form
          onSubmit={handleSubmitLoan}
          className="w-full space-y-3 rounded border border-t-[3px] border-[#D8DCE3] border-t-[#C8102E] bg-white p-4 lg:sticky lg:top-16"
        >
          <div className="flex items-center justify-between gap-2 border-b border-[#E8EBF0] pb-2.5">
            <h2 className="flex min-w-0 items-center gap-1.5 whitespace-nowrap text-[13px] font-semibold text-[#1D2126]">
              <ShoppingBag className="h-4 w-4 shrink-0 text-[#C8102E]" />
              Phiếu đăng ký mượn
            </h2>
            <span className="tabular-nums shrink-0 whitespace-nowrap rounded-sm border border-[#FECDD3] bg-[#FFF1F2] px-2 py-0.5 text-[11px] font-semibold text-[#C8102E]">
              {maxQuota ? `${totalSelected}/${maxQuota} máy` : `${totalSelected} máy`}
            </span>
          </div>

          {!isBorrower && (
            <div className="rounded border border-amber-200 bg-amber-50 p-2.5 text-xs text-amber-900">
              Bạn đang xem ở chế độ tra cứu. Chỉ tài khoản Người mượn mới tạo được phiếu đăng ký
              mượn mới.
            </div>
          )}

          {profile?.loaiNguoiMuon && (
            <div className="space-y-1.5 rounded border border-[#E8EBF0] bg-[#F6F7F8] px-3 py-2 text-[11px] text-[#5C6370]">
              <div className="flex flex-wrap items-center justify-between gap-x-2 gap-y-0.5">
                <span className="whitespace-nowrap">
                  Hạn mức <strong className="text-[#1D2126]">{BORROWER_TYPE_LABELS[profile.loaiNguoiMuon]}</strong>
                </span>
                <span className="tabular-nums whitespace-nowrap font-medium text-[#1D2126]">
                  {profile.soTbToiDa} máy · {profile.soNgayMuonToiDa} ngày
                </span>
              </div>
              <div className="h-1.5 w-full overflow-hidden rounded-sm bg-neutral-200">
                <div
                  className="h-full rounded-sm bg-[#C8102E] transition-all"
                  style={{ width: `${quotaPct}%` }}
                />
              </div>
            </div>
          )}

          {cartEntries.length === 0 ? (
            <div className="rounded border border-dashed border-[#D8DCE3] p-4 text-center text-xs text-neutral-400">
              Chưa chọn thiết bị nào. Nhấn <strong>+ Chọn</strong> ở danh sách bên trái để thêm vào
              phiếu.
            </div>
          ) : (
            <div className="divide-y divide-[#E8EBF0] rounded border border-[#D8DCE3]">
              {cartEntries.map(({ item, qty }) => (
                <div key={item.id} className="flex items-center justify-between gap-2 px-3 py-2 text-xs">
                  <div className="min-w-0">
                    <div className="truncate font-semibold text-[#1D2126]">{item.tenMauTb}</div>
                    <div className="tabular-nums text-[11px] text-[#5C6370]">
                      SL: <strong>{qty}</strong> (còn {item.soLuongKhaDung})
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => removeFromCart(item.id)}
                    className="rounded-sm p-1 text-neutral-400 hover:bg-[#FFF1F2] hover:text-[#C8102E]"
                    aria-label={`Bỏ chọn ${item.tenMauTb}`}
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}

          <div className="space-y-2.5 border-t border-[#E8EBF0] pt-2.5 text-xs">
            <div className="grid grid-cols-1 gap-2 xl:grid-cols-2">
              <div className="rounded border border-[#E8EBF0] bg-[#F9FAFB] px-2.5 py-1.5">
                <div className="text-[11px] text-[#5C6370]">Nhận dự kiến</div>
                <div className="tabular-nums mt-0.5 whitespace-nowrap font-semibold text-[#1D2126]">
                  {tuNgay ? tuNgay.replace('T', ' ') : '—'}
                </div>
              </div>
              <div className="rounded border border-[#E8EBF0] bg-[#F9FAFB] px-2.5 py-1.5">
                <div className="text-[11px] text-[#5C6370]">Hạn trả cam kết</div>
                <div className="tabular-nums mt-0.5 whitespace-nowrap font-semibold text-[#1D2126]">
                  {denNgay ? denNgay.replace('T', ' ') : '—'}
                </div>
              </div>
            </div>

            <div>
              <div className="mb-1 flex items-center justify-between">
                <label htmlFor="mucDich" className="font-semibold text-[#1D2126]">
                  Mục đích sử dụng / Phòng học
                </label>
                <span className="tabular-nums text-[11px] text-neutral-400">
                  {mucDich.length}/255
                </span>
              </div>
              <textarea
                id="mucDich"
                rows={2}
                maxLength={255}
                value={mucDich}
                onChange={(e) => setMucDich(e.target.value)}
                placeholder="Ví dụ: Thuyết trình môn PTTKHTTT tại phòng A2-304"
                className="w-full rounded border border-[#D8DCE3] px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
              />
            </div>

            {submitFeedback && (
              <div
                className={`flex items-start gap-2 rounded border p-2.5 ${
                  submitFeedback.type === 'success'
                    ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                    : 'border-rose-200 bg-[#FFF1F2] text-rose-900'
                }`}
              >
                {submitFeedback.type === 'success' ? (
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                ) : (
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C8102E]" />
                )}
                <div className="space-y-1">
                  <div>{submitFeedback.text}</div>
                  {submitFeedback.showHistoryLink && (
                    <Link
                      to="/borrow/history"
                      className="inline-block font-semibold text-emerald-900 underline"
                    >
                      Mở lịch sử mượn trả
                    </Link>
                  )}
                </div>
              </div>
            )}

            <button
              type="submit"
              disabled={submitting || !isBorrower}
              className="flex w-full items-center justify-center gap-2 rounded bg-[#C8102E] py-2 text-xs font-semibold text-white transition hover:bg-[#A30D25] disabled:cursor-not-allowed disabled:opacity-50"
            >
              {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
              Gửi yêu cầu mượn
            </button>

            <p className="text-[11px] leading-relaxed text-[#5C6370]">
              Hệ thống tự động kiểm tra lịch trùng, hạn mức và công nợ trước khi tạo phiếu giữ chỗ.
              Mã cá thể QR sẽ được nhân viên gán khi bàn giao tại kho.
            </p>
          </div>
        </form>
        )}
      </div>

      {/* Equipment Detail Modal */}
      {detailData && (
        <ModalShell
          title={detailLoading ? 'Đang tải thông tin thiết bị...' : detailData.tenMauTb}
          subtitle={detailLoading ? undefined : detailData.maMauTb}
          onClose={() => setDetailData(null)}
          wide
        >
          {detailLoading ? (
            <div className="flex h-40 items-center justify-center text-sm text-[#5C6370]">
              <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
              Đang tải dữ liệu...
            </div>
          ) : (
            <div className="max-h-[72vh] space-y-4 overflow-y-auto p-5 text-xs">
              {detailData.hinhAnhUrl && (
                <div className="flex h-48 w-full items-center justify-center overflow-hidden rounded border border-[#E8EBF0] bg-[#F6F7F8] p-3">
                  <img
                    src={detailData.hinhAnhUrl}
                    alt={detailData.tenMauTb}
                    className="h-full w-full object-contain"
                  />
                </div>
              )}
              <div className="grid grid-cols-1 gap-2.5 rounded border border-[#E8EBF0] bg-[#F9FAFB] p-3 sm:grid-cols-2">
                <div>
                  <span className="text-[#5C6370]">Danh mục:</span>{' '}
                  <strong className="text-[#1D2126]">{detailData.tenDanhMuc}</strong>
                </div>
                <div>
                  <span className="text-[#5C6370]">Hãng và dòng máy:</span>{' '}
                  <strong className="text-[#1D2126]">
                    {detailData.hangSanXuat} {detailData.model}
                  </strong>
                </div>
                <div>
                  <span className="text-[#5C6370]">Nguyên giá tham chiếu:</span>{' '}
                  <strong className="tabular-nums text-[#1D2126]">
                    {formatCurrencyVND(detailData.nguyenGiaMacDinh)}
                  </strong>
                </div>
                <div>
                  <span className="text-[#5C6370]">Phụ kiện:</span>{' '}
                  <span className="text-[#1D2126]">{detailData.phuKienKemTheo || '—'}</span>
                </div>
                <div className="sm:col-span-2">
                  <span className="text-[#5C6370]">Thông số kỹ thuật:</span>{' '}
                  <span className="text-[#1D2126]">{detailData.thongSoKyThuat || '—'}</span>
                </div>
              </div>

              <div>
                <h4 className="mb-2 font-semibold text-[#1D2126]">
                  Danh sách cá thể vật lý ({detailData.thietBis?.length || 0})
                </h4>
                <div className="overflow-x-auto rounded border border-[#D8DCE3]">
                  <table className="w-full text-left">
                    <thead className="border-b border-[#D8DCE3] bg-[#F6F7F8] text-[#5C6370]">
                      <tr>
                        <th className="px-3 py-2 font-semibold">Mã máy</th>
                        <th className="px-3 py-2 font-semibold">Số Serial</th>
                        <th className="px-3 py-2 font-semibold">Mã QR</th>
                        <th className="px-3 py-2 font-semibold">Phòng kho</th>
                        <th className="px-3 py-2 font-semibold">Trạng thái</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#E8EBF0]">
                      {(detailData.thietBis || []).map((u) => (
                        <tr key={u.id}>
                          <td className="px-3 py-2 font-mono font-medium text-[#1D2126]">
                            {u.maThietBi}
                          </td>
                          <td className="px-3 py-2 font-mono text-[#5C6370]">{u.soSerial}</td>
                          <td className="px-3 py-2 font-mono text-[#5C6370]">{u.maQr}</td>
                          <td className="px-3 py-2 text-[#1D2126]">{u.tenPhongKho}</td>
                          <td className="px-3 py-2">
                            <StatusBadge status={u.trangThai} />
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}
          <div className="flex justify-end border-t border-[#E8EBF0] px-5 py-3">
            <button
              type="button"
              onClick={() => setDetailData(null)}
              className="rounded border border-[#D8DCE3] bg-white px-4 py-1.5 text-xs font-medium text-[#1D2126] hover:bg-neutral-50"
            >
              Đóng
            </button>
          </div>
        </ModalShell>
      )}

      {/* Floating Bottom-Right AI Chat Widget */}
      <AiBorrowAssistant
        isBorrower={isBorrower}
        tuNgay={tuNgay}
        denNgay={denNgay}
        onApplySuggestion={handleApplyAiSuggestion}
      />
    </div>
  );
}
