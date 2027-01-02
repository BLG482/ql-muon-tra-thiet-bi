import { useEffect, useMemo, useRef, useState } from 'react';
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

function warehouseSessions(value) {
  const [open, close] = value.split(/\s*-\s*/);
  return [
    ['SANG', 'Sáng', open, close < '11:30' ? close : '11:30'],
    ['CHIEU', 'Chiều', open > '13:00' ? open : '13:00', close],
    ['CA_NGAY', 'Cả ngày', open, close],
  ].filter(([, , from, to]) => from < to)
    .map(([key, label, from, to]) => ({
      key, label: `${label} (${from}–${to})`,
      start: from.split(':').map(Number), end: to.split(':').map(Number),
    }));
}

function toLocalDateTimeInput(date) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(
    date.getHours()
  )}:${pad(date.getMinutes())}`;
}

function getDefaultTimeRange(opening = '07:30-17:00') {
  const start = new Date();
  start.setMinutes(0, 0, 0);
  const oldDay = start.getDate();
  start.setHours(start.getHours() + 1);
  const [open, close] = opening.split(/\s*-\s*/);
  const hour = toLocalDateTimeInput(start).slice(11, 16);
  if (hour >= close && oldDay === start.getDate()) start.setDate(start.getDate() + 1);
  if (hour < open || hour >= close) start.setHours(...open.split(':').map(Number), 0, 0);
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

function computeSessionRange(weekOffset, dayOffset, session) {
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
    ? 'flex h-12 w-12 shrink-0 items-center justify-center overflow-hidden rounded-sm border border-[#E8EBF0] bg-[#F6F7F8] p-0.5'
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

function formatLoanTime(value) {
  if (!value) return '—';
  const [date, time] = value.split('T');
  return `${time.slice(0, 5)} ${date.split('-').reverse().join('/')}`;
}

function LoanCartPanel({ open, onClose, children }) {
  if (open) {
    return (
      <ModalShell title="Phiếu đăng ký mượn" onClose={onClose}>
        {children}
      </ModalShell>
    );
  }

  return (
    <div className="hidden w-full rounded border border-t-[3px] border-[#D8DCE3] border-t-[#C8102E] bg-white lg:sticky lg:top-16 lg:block">
      {children}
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
  const searchId = useRef(0);
  const [availableById, setAvailableById] = useState(new Map());
  const [loading, setLoading] = useState(true);
  const [searchError, setSearchError] = useState('');

  const [profile, setProfile] = useState(null);
  const [overview, setOverview] = useState(null);
  const [opening, setOpening] = useState('07:30-17:00');
  const sessions = useMemo(() => warehouseSessions(opening), [opening]);
  const [preview, setPreview] = useState(null);
  const [previewError, setPreviewError] = useState('');
  const [applying, setApplying] = useState(false);
  const [cart, setCart] = useState({});
  const [mobileCartOpen, setMobileCartOpen] = useState(false);

  useEffect(() => {
    const desktop = window.matchMedia('(min-width: 64rem)');
    const closeOnDesktop = () => {
      if (desktop.matches) setMobileCartOpen(false);
    };
    desktop.addEventListener('change', closeOnDesktop);
    return () => desktop.removeEventListener('change', closeOnDesktop);
  }, []);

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
    const id = ++searchId.current;
    const startVal = overrides.tuNgay ?? tuNgay;
    const endVal = overrides.denNgay ?? denNgay;
    const kwVal = overrides.keyword ?? keyword;
    const dmVal = overrides.danhMucId ?? danhMucId;
    const pkVal = overrides.phongKhoId ?? phongKhoId;

    if (!startVal || !endVal || new Date(endVal) <= new Date(startVal)) {
      setLoading(false);
      setCatalog([]);
      setAvailableById(new Map());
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
      if (id !== searchId.current) return null;
      const list = res.data || [];
      const available = new Map(list.map((item) => [item.id, item.soLuongKhaDung]));
      // Bộ lọc có thể ẩn một số mẫu đã chọn. Kiểm tra cùng khung giờ cho cả các mẫu đó.
      if (Object.values(cart).some(({ item }) => !available.has(item.id))) {
        const all = await thietBiApi.searchAvailable({ tuNgay: params.tuNgay, denNgay: params.denNgay });
        if (id !== searchId.current) return null;
        for (const item of all.data || []) {
          if (!available.has(item.id)) available.set(item.id, item.soLuongKhaDung);
        }
      }
      setAvailableById(available);
      setCatalog(list);
      return list;
    } catch (err) {
      if (id !== searchId.current) return null;
      setCatalog([]);
      setAvailableById(new Map());
      setSearchError(err.response?.data?.message || 'Không tải được danh sách thiết bị.');
      return null;
    } finally {
      if (id === searchId.current) setLoading(false);
    }
  };

  const refreshOverview = async () => {
    if (!isBorrower) return;
    const response = await muonTraApi.getMyOverview();
    setOverview(response.data);
    return response.data;
  };

  const openPreview = (result) => {
    const merged = { ...cart };
    for (const suggestion of result.goiYThietBi) {
      const id = suggestion.mauTbId;
      merged[id] = {
        item: { id, tenMauTb: suggestion.tenMauTb },
        qty: Math.max(merged[id]?.qty ?? 0, suggestion.soLuongDeXuat),
      };
    }
    setPreview({
      entries: Object.values(merged),
      from: result.tuNgayDeXuat.slice(0, 16),
      to: result.denNgayDeXuat.slice(0, 16),
      purpose: mucDich.trim() ? mucDich : (result.mucDichDeXuat || '').slice(0, 255),
    });
    setPreviewError('');
  };

  const applyPreview = async () => {
    if (!preview || applying) return;
    setApplying(true);
    setPreviewError('');
    try {
      const [current, response] = await Promise.all([
        refreshOverview(),
        thietBiApi.searchAvailable({ tuNgay: preview.from + ':00', denNgay: preview.to + ':00' }),
      ]);
      const total = preview.entries.reduce((n, entry) => n + entry.qty, 0);
      if (current.soPhieuQuaHan || current.soViPhamChuaThanhToan) {
        setPreviewError('Bạn cần trả thiết bị quá hạn và thanh toán các khoản phạt trước khi mượn.');
        return;
      }
      if (total > current.soThietBiConDuocMuon) {
        setPreviewError(`Bạn còn được mượn ${current.soThietBiConDuocMuon} thiết bị. Hãy giảm số lượng trong phiếu hoặc đổi gợi ý.`);
        return;
      }
      const catalogById = new Map(response.data.map((item) => [item.id, item]));
      const nextCart = {};
      for (const { item, qty } of preview.entries) {
        const fresh = catalogById.get(item.id);
        if (!fresh || qty > fresh.soLuongKhaDung) {
          setPreviewError(`Không đủ ${item.tenMauTb} trong khung giờ mới. Phiếu cũ được giữ nguyên.`);
          return;
        }
        nextCart[item.id] = { item: fresh, qty };
      }
      ++searchId.current;
      setLoading(false);
      setSearchError('');
      setKeyword('');
      setDanhMucId('');
      setPhongKhoId('');
      setScheduleMode('LONG_TERM');
      setTuNgay(preview.from);
      setDenNgay(preview.to);
      setCatalog(response.data);
      setAvailableById(new Map(response.data.map((item) => [item.id, item.soLuongKhaDung])));
      setCart(nextCart);
      setMucDich(preview.purpose);
      setSubmitFeedback(null);
      setPreview(null);
      if (window.matchMedia('(max-width: 63.999rem)').matches) setMobileCartOpen(true);
    } catch (err) {
      setPreviewError(err.response?.data?.message || 'Chưa kiểm tra được tồn kho và hạn mức. Phiếu cũ được giữ nguyên.');
    } finally {
      setApplying(false);
    }
  };

  useEffect(() => {
    const init = async () => {
      try {
        const [fRes, pRes, config] = await Promise.all([
          thietBiApi.getFilters(),
          authApi.getProfile().catch(() => null),
          authApi.getPublicConfig().catch(() => null),
          refreshOverview().catch(() => null),
        ]);
        setFilters(fRes.data || { danhMucs: [], phongKhos: [] });
        if (pRes?.data) setProfile(pRes.data);
        const value = config?.data?.gioMoCuaKho;
        if (value && /^\d\d:\d\d\s*-\s*\d\d:\d\d$/.test(value)) {
          const fresh = getDefaultTimeRange(value);
          setOpening(value);
          setTuNgay(fresh.tuNgay);
          setDenNgay(fresh.denNgay);
          await loadCatalog(fresh);
          return;
        }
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
    const session = sessions.find((s) => s.key === nextSessionKey) || sessions[0];
    setSelectedSession(session.key);
    const range = computeSessionRange(nextWeekOffset, nextDayOffset, session);
    setTuNgay(range.tuNgay);
    setDenNgay(range.denNgay);
    loadCatalog({ tuNgay: range.tuNgay, denNgay: range.denNgay });
  };

  const handleReset = () => {
    const fresh = getDefaultTimeRange(opening);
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

  const cartEntries = Object.values(cart).map(({ item, qty }) => ({
    item, qty, available: availableById.get(item.id) ?? 0,
  }));
  const insufficient = cartEntries.some(({ qty, available }) => qty > available);
  const totalSelected = cartEntries.reduce((sum, entry) => sum + entry.qty, 0);
  const maxQuota = overview?.soThietBiConDuocMuon ?? profile?.soTbToiDa ?? null;
  const [openTime, closeTime] = opening.split(/\s*-\s*/);
  const outsideHours = [tuNgay, denNgay].some((v) => v && (v.slice(11, 16) < openTime || v.slice(11, 16) > closeTime));
  const blocked = !!(overview?.soPhieuQuaHan || overview?.soViPhamChuaThanhToan);
  const overQuota = maxQuota !== null && totalSelected > maxQuota;
  const cannotAdd = blocked || submitting || (maxQuota !== null && totalSelected >= maxQuota);
  const remaining = Math.max(0, (maxQuota ?? 0) - totalSelected);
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
      if (delta > 0 && next > item.soLuongKhaDung) {
        setSubmitFeedback({
          type: 'error',
          text: `Chỉ còn ${item.soLuongKhaDung} máy "${item.tenMauTb}" khả dụng trong khung giờ này.`,
        });
        return prev;
      }
      if (delta > 0 && maxQuota !== null && totalSelected + delta > maxQuota) {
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
    setSubmitFeedback(null);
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
    if (loading || searchError || insufficient || overQuota || blocked || outsideHours || submitting) return;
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
    if (!tuNgay || !denNgay || endDate <= startDate || endDate <= new Date()) {
      setSubmitFeedback({
        type: 'error',
        text: 'Hạn trả phải sau thời điểm hiện tại và sau giờ nhận dự kiến.',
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
      await refreshOverview().catch(() => null);
      setSubmitting(false);
    }
  };

  return (
    <div className={isBorrower ? 'space-y-4 pb-24 lg:pb-0' : 'space-y-4'}>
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
        <div className="flex flex-wrap items-center gap-2">
          <Link
            to={isBorrower ? '/borrow/history' : '/staff/loans'}
            className="whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-xs font-medium text-[#1D2126] transition hover:bg-neutral-50"
          >
            {isBorrower ? 'Xem lịch sử phiếu mượn' : 'Mở Quản lý mượn, trả'}
          </Link>
          <div className={isBorrower ? 'max-lg:fixed max-lg:inset-x-0 max-lg:bottom-0 max-lg:z-30 max-lg:border-t max-lg:border-[#D8DCE3] max-lg:bg-white max-lg:px-4 max-lg:pt-3 max-lg:pb-[calc(0.75rem+env(safe-area-inset-bottom))]' : ''}>
            {isBorrower && !mobileCartOpen && submitFeedback?.type === 'error' && (
              <p role="alert" className="mb-2 text-xs text-rose-700 lg:hidden">{submitFeedback.text}</p>
            )}
            <div className="flex items-center gap-2">
              <AiBorrowAssistant
                isBorrower={isBorrower}
                tuNgay={tuNgay}
                denNgay={denNgay}
                onPreview={openPreview}
              />
              {isBorrower && (
                <button
                  id="mobile-cart-button"
                  type="button"
                  aria-haspopup="dialog"
                  onClick={() => setMobileCartOpen(true)}
                  className="flex min-h-10 flex-1 items-center justify-center gap-2 rounded bg-[#C8102E] px-2 text-sm font-semibold text-white hover:bg-[#A30D25] lg:hidden"
                >
                  <ShoppingBag className="h-4 w-4" />
                  <span aria-live="polite">Xem phiếu ({totalSelected})</span>
                </button>
              )}
            </div>
          </div>
        </div>
      </div>

      {isBorrower && blocked && (
        <div role="alert" className="rounded border border-rose-200 bg-[#FFF1F2] px-3 py-2 text-xs text-rose-900">
          {overview.soPhieuQuaHan > 0 && <span>Bạn có {overview.soPhieuQuaHan} phiếu quá hạn. </span>}
          {overview.soViPhamChuaThanhToan > 0 && <span>Tiền phạt chưa thanh toán {formatCurrencyVND(overview.tongNoPhat)}. </span>}
          Hãy xử lý trước khi mượn thêm. <Link to="/borrow/history" className="font-semibold underline">Xem chi tiết</Link>
        </div>
      )}

      {/* Filter & MISA-Style Schedule Bar */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          loadCatalog();
        }}
        className="space-y-2.5 rounded border border-[#D8DCE3] bg-white p-3 text-xs"
      >
        {/* Row 1: Schedule Mode + Keyword / Category / Room */}
        <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-12">
          <div className="col-span-2 sm:col-span-6">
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
                  let week = weekOffset;
                  let day = selectedDayOffset;
                  const session = sessions.find((s) => s.key === selectedSession) || sessions[0];
                  while (new Date(computeSessionRange(week, day, session).tuNgay) < new Date()) {
                    day += 1;
                    if (day > 5) { day = 0; week += 1; }
                  }
                  applyWeekPreset(week, day, session.key);
                }}
                className={`inline-flex items-center gap-1 whitespace-nowrap rounded-sm px-2.5 py-1 text-xs font-medium transition ${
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
                className={`whitespace-nowrap rounded-sm px-2.5 py-1 text-xs font-medium transition ${
                  scheduleMode === 'LONG_TERM'
                    ? 'bg-[#262A30] text-white'
                    : 'text-[#5C6370] hover:text-[#1D2126]'
                }`}
              >
                Dài hạn
              </button>
            </div>
          </div>

          <div className="grid min-w-0 flex-1 basis-full grid-cols-1 gap-2 sm:min-w-[410px] sm:basis-auto sm:grid-cols-2">
            <div>
              <label className="mb-1 block whitespace-nowrap font-semibold text-[#5C6370]">
                Từ ngày giờ
              </label>
              <input
                type="datetime-local"
                value={tuNgay}
                onChange={(e) => {
                  setTuNgay(e.target.value);
                  loadCatalog({ tuNgay: e.target.value });
                }}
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
                onChange={(e) => {
                  setDenNgay(e.target.value);
                  loadCatalog({ denNgay: e.target.value });
                }}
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
              <span className="tabular-nums whitespace-nowrap px-2.5 py-1 text-xs font-semibold text-[#1D2126]">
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
                    className={`whitespace-nowrap rounded-sm border px-2 py-1 text-[12px] font-medium transition ${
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
              {sessions.map((s) => {
                const active = selectedSession === s.key;
                return (
                  <button
                    key={s.key}
                    type="button"
                    onClick={() => applyWeekPreset(weekOffset, selectedDayOffset, s.key)}
                    className={`whitespace-nowrap rounded-sm border px-2.5 py-1 text-[12px] font-medium transition ${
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

      {isBorrower && outsideHours && (
        <p role="alert" className="text-xs text-rose-700">Chọn giờ nhận và trả trong giờ mở kho {opening}.</p>
      )}
      {isBorrower && overview && (
        <div className="text-xs text-[#5C6370] lg:hidden">
          Đang giữ hoặc đặt trước {overview.soThietBiDangGiu} máy · {blocked ? 'Tạm dừng mượn' : `Còn chọn được ${remaining} máy`}
        </div>
      )}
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
                className={`inline-flex items-center gap-1 whitespace-nowrap rounded-sm px-2.5 py-1 text-[12px] font-medium transition ${
                  viewMode === 'LIST'
                    ? 'bg-[#262A30] text-white'
                    : 'text-[#5C6370] hover:text-[#1D2126]'
                }`}
              >
                <List className="h-3.5 w-3.5" />
                Danh sách
              </button>
              <button
                type="button"
                onClick={() => setViewMode('GRID')}
                className={`inline-flex items-center gap-1 whitespace-nowrap rounded-sm px-2.5 py-1 text-[12px] font-medium transition ${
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
              <table className="catalog-table w-full text-left text-xs">
                <thead className="border-b border-[#D8DCE3] bg-[#F6F7F8] text-[#5C6370]">
                  <tr>
                    <th className="whitespace-nowrap px-3 py-2 font-semibold">Thiết bị</th>
                    <th
                      className={`whitespace-nowrap px-2.5 py-2 font-semibold ${
                        isBorrower ? 'hidden xl:table-cell' : 'hidden sm:table-cell'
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
                              <div className="flex flex-wrap items-center gap-x-1.5 font-mono text-[12px] text-[#5C6370]">
                                <span>{item.maMauTb}</span>
                                <span className="font-sans text-neutral-400 xl:hidden">
                                  · {item.tenDanhMuc}
                                </span>
                              </div>
                              <div className="line-clamp-1 max-w-[240px] text-[12px] text-neutral-500">
                                {item.thongSoKyThuat || `${item.hangSanXuat} ${item.model}`}
                              </div>
                            </div>
                          </div>
                        </td>
                        <td
                          className={`px-2.5 py-2 align-middle ${
                            isBorrower ? 'hidden xl:table-cell' : 'hidden sm:table-cell'
                          }`}
                        >
                          <div className="font-medium text-[#1D2126]">{item.tenDanhMuc}</div>
                          <div className="text-[12px] text-[#5C6370]">
                            {item.phongKhos?.length ? item.phongKhos.join(', ') : '—'}
                          </div>
                        </td>
                        <td className="whitespace-nowrap px-2.5 py-2 text-center align-middle">
                          <span
                            className={`tabular-nums inline-flex rounded-sm border px-2 py-0.5 text-[12px] font-medium ${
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
                              title="Xem thông số và thiết bị trong kho"
                              aria-label={`Chi tiết ${item.tenMauTb}`}
                              className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[12px] font-medium text-[#1D2126] hover:bg-neutral-50"
                            >
                              <Eye className="h-3.5 w-3.5 text-[#5C6370]" />
                              <span className={isBorrower ? 'lg:hidden xl:inline' : 'inline'}>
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
                                  <span className="tabular-nums min-w-[20px] text-center text-[12px] font-semibold text-[#C8102E]">
                                    {selectedQty}
                                  </span>
                                  <button
                                    type="button"
                                    onClick={() => updateCartQty(item, 1)}
                                    disabled={cannotAdd || selectedQty >= available}
                                    aria-label="Tăng số lượng"
                                    className="px-1.5 py-1 text-[#C8102E] hover:bg-rose-100 disabled:opacity-40"
                                  >
                                    <Plus className="h-3 w-3" />
                                  </button>
                                </div>
                              ) : (
                                <button
                                  type="button"
                                  disabled={cannotAdd || available <= 0}
                                  onClick={() => updateCartQty(item, 1)}
                                  className="inline-flex items-center gap-1 rounded bg-[#C8102E] px-2.5 py-1 text-[12px] font-semibold text-white transition hover:bg-[#A30D25] disabled:cursor-not-allowed disabled:bg-neutral-200 disabled:text-neutral-500"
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
                          <div className="text-[12px] text-[#5C6370]">{item.tenDanhMuc}</div>
                          <h3 className="text-[13px] font-semibold leading-snug text-[#1D2126]">
                            {item.tenMauTb}
                          </h3>
                          <div className="font-mono text-[12px] text-neutral-500">
                            {item.maMauTb}
                          </div>
                        </div>
                        <span
                          className={`tabular-nums shrink-0 rounded-sm border px-1.5 py-0.5 text-[12px] font-medium ${
                            available > 0
                              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                              : 'border-rose-200 bg-rose-50 text-rose-800'
                          }`}
                        >
                          {available > 0 ? `Còn ${available}/${item.tongSoLuong}` : 'Hết'}
                        </span>
                      </div>

                      <p className="line-clamp-2 text-xs leading-relaxed text-[#5C6370]">
                        {item.thongSoKyThuat || `${item.hangSanXuat} ${item.model}`}
                      </p>

                      <div className="border-t border-[#E8EBF0] pt-1.5 text-[12px] text-[#5C6370]">
                        Kho: {item.phongKhos?.length ? item.phongKhos.join(', ') : '—'}
                      </div>
                    </div>

                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => openDetail(item.id)}
                        className={`inline-flex items-center justify-center gap-1 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 text-xs font-medium text-[#1D2126] transition hover:bg-neutral-50 ${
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
                              disabled={cannotAdd || selectedQty >= available}
                              aria-label="Tăng số lượng"
                              className="rounded-sm p-1 text-[#C8102E] hover:bg-rose-100 disabled:opacity-40"
                            >
                              <Plus className="h-3.5 w-3.5" />
                            </button>
                          </div>
                        ) : (
                          <button
                            type="button"
                            disabled={cannotAdd || available <= 0}
                            onClick={() => updateCartQty(item, 1)}
                            className="inline-flex flex-1 items-center justify-center gap-1 whitespace-nowrap rounded bg-[#C8102E] px-2.5 py-1.5 text-xs font-semibold text-white transition hover:bg-[#A30D25] disabled:cursor-not-allowed disabled:bg-neutral-200 disabled:text-neutral-500"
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
          <LoanCartPanel open={mobileCartOpen} onClose={() => setMobileCartOpen(false)}>
            <form onSubmit={handleSubmitLoan} className="w-full space-y-3 p-4">
              <div className="hidden flex-wrap items-center justify-between gap-2 border-b lg:flex border-[#E8EBF0] pb-2.5">
                <h2 className="flex min-w-0 items-center gap-1.5 whitespace-nowrap text-[13px] font-semibold text-[#1D2126]">
                  <ShoppingBag className="h-4 w-4 shrink-0 text-[#C8102E]" />
                  Phiếu đăng ký mượn
                </h2>
                <span className="tabular-nums shrink-0 whitespace-nowrap rounded-sm border border-[#FECDD3] bg-[#FFF1F2] px-2 py-0.5 text-[12px] font-semibold text-[#C8102E]">
                  {maxQuota !== null ? `${totalSelected}/${maxQuota} máy` : `${totalSelected} máy`}
                </span>
              </div>

              {profile?.loaiNguoiMuon && (
                <div className="space-y-1.5 rounded border border-[#E8EBF0] bg-[#F6F7F8] px-3 py-2 text-xs text-[#5C6370]">
                  <div className="flex flex-wrap items-center justify-between gap-x-2 gap-y-0.5">
                    <span className="whitespace-nowrap">
                      Hạn mức <strong className="text-[#1D2126]">{BORROWER_TYPE_LABELS[profile.loaiNguoiMuon]}</strong>
                    </span>
                    <span className="tabular-nums whitespace-nowrap font-medium text-[#1D2126]">
                      {profile.soTbToiDa} máy · {profile.soNgayMuonToiDa} ngày
                    </span>
                  </div>
                  {overview && (
                    <div>Đã giữ chỗ hoặc mượn {overview.soThietBiDangGiu} máy · <strong>{blocked ? 'Tạm dừng mượn' : `Còn chọn được ${remaining} máy`}</strong></div>
                  )}
                  <div className="h-1.5 w-full overflow-hidden rounded-sm bg-neutral-200">
                    <div
                      className="h-full rounded-sm bg-[#C8102E] transition-all"
                      style={{ width: `${quotaPct}%` }}
                    />
                  </div>
                </div>
              )}

              {cartEntries.length === 0 ? (
                <div className="rounded border border-dashed border-[#D8DCE3] p-4 text-center text-xs text-[#5C6370]">
                  {blocked ? 'Vui lòng xử lý phiếu quá hạn hoặc tiền phạt trước khi mượn.' :
                    maxQuota === 0 ? 'Bạn đã dùng hết hạn mức. Hãy trả máy hoặc hủy phiếu chưa nhận.' :
                    <>Nhấn <strong>+ Chọn</strong> trong danh sách để thêm thiết bị vào phiếu.</>}
                </div>
              ) : (
                <div className="divide-y divide-[#E8EBF0] rounded border border-[#D8DCE3]">
                  {cartEntries.map(({ item, qty, available }) => (
                    <div key={item.id} className="flex items-center justify-between gap-2 px-3 py-2 text-xs">
                      <div className="min-w-0">
                        <div className="break-words font-semibold text-[#1D2126]">{item.tenMauTb}</div>
                        <div className="tabular-nums text-[12px] text-[#5C6370]">
                          {loading ? 'Đang kiểm tra…' : !searchError && (
                            <span className={qty > available ? 'font-semibold text-rose-700' : ''}>
                              Còn {available} máy
                            </span>
                          )}
                        </div>
                      </div>
                      <div className="inline-flex shrink-0 items-center rounded border border-[#FECDD3] bg-[#FFF1F2] text-[#C8102E]">
                        <button
                          type="button"
                          aria-label={`Giảm số lượng ${item.tenMauTb}`}
                          disabled={qty <= 1 || submitting}
                          onClick={() => updateCartQty(item, -1)}
                          className="p-2.5 hover:bg-rose-100 disabled:opacity-40"
                        >
                          <Minus className="h-3.5 w-3.5" />
                        </button>
                        <span className="tabular-nums min-w-4 text-center font-semibold">{qty}</span>
                        <button
                          type="button"
                          aria-label={`Tăng số lượng ${item.tenMauTb}`}
                          disabled={cannotAdd || loading || !!searchError || qty >= available}
                          onClick={() => updateCartQty({ ...item, soLuongKhaDung: available }, 1)}
                          className="p-2.5 hover:bg-rose-100 disabled:opacity-40"
                        >
                          <Plus className="h-3.5 w-3.5" />
                        </button>
                      </div>
                      <button
                        type="button"
                        disabled={submitting}
                        onClick={() => removeFromCart(item.id)}
                        className="min-h-9 min-w-9 rounded-sm px-1 py-2 text-[#C8102E] hover:bg-[#FFF1F2]"
                        aria-label={`Bỏ chọn ${item.tenMauTb}`}
                      >
                        Bỏ
                      </button>
                    </div>
                  ))}
                </div>
              )}

              <div className="space-y-2.5 border-t border-[#E8EBF0] pt-2.5 text-xs">
                <div className="grid grid-cols-[repeat(auto-fit,minmax(135px,1fr))] gap-2">
                  <div className="rounded border border-[#E8EBF0] bg-[#F9FAFB] px-2.5 py-1.5">
                    <div className="text-[12px] text-[#5C6370]">Nhận dự kiến</div>
                    <div className="tabular-nums mt-0.5 font-semibold text-[#1D2126]">
                      {formatLoanTime(tuNgay)}
                    </div>
                  </div>
                  <div className="rounded border border-[#E8EBF0] bg-[#F9FAFB] px-2.5 py-1.5">
                    <div className="text-[12px] text-[#5C6370]">Hạn trả</div>
                    <div className="tabular-nums mt-0.5 font-semibold text-[#1D2126]">
                      {formatLoanTime(denNgay)}
                    </div>
                  </div>
                </div>

                <div>
                  <div className="mb-1 flex items-center justify-between">
                    <label htmlFor="mucDich" className="font-semibold text-[#1D2126]">
                      Mục đích sử dụng / Phòng học
                    </label>
                    <span className="tabular-nums text-[12px] text-neutral-400">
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

                {(outsideHours || blocked || overQuota || searchError) && (
                  <p role="alert" className="text-rose-700">
                    {blocked ? 'Hãy trả thiết bị quá hạn hoặc thanh toán tiền phạt trước khi mượn.'
                      : outsideHours ? `Chọn giờ nhận và trả trong giờ mở kho ${opening}.`
                      : overQuota ? `Bạn còn được mượn ${maxQuota} máy. Hãy giảm số lượng.` : searchError}
                  </p>
                )}
                {!loading && !searchError && insufficient && (
                  <p role="alert" className="text-rose-700">
                    Không đủ thiết bị trong khung giờ này. Hãy giảm số lượng hoặc đổi giờ mượn.
                  </p>
                )}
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
                  disabled={outsideHours || blocked || overQuota || !totalSelected || submitting || !isBorrower || loading || !!searchError || insufficient}
                  className="flex w-full items-center justify-center gap-2 rounded bg-[#C8102E] py-2 text-xs font-semibold text-white transition hover:bg-[#A30D25] disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
                  Gửi yêu cầu mượn
                </button>

                <button
                  type="button"
                  onClick={() => setMobileCartOpen(false)}
                  className="w-full rounded border border-[#D8DCE3] py-2 font-medium text-[#1D2126] lg:hidden"
                >
                  Quay lại danh sách thiết bị
                </button>

                <p className="text-[12px] leading-relaxed text-[#5C6370]">
                  Hệ thống tự động kiểm tra lịch trùng, hạn mức và công nợ trước khi tạo phiếu giữ chỗ.
                  Nhân viên sẽ quét mã QR của từng thiết bị khi giao tại kho.
                </p>
              </div>
            </form>
          </LoanCartPanel>
        )}
      </div>

      {preview && (
        <ModalShell title="Xem trước phiếu mượn" onClose={() => !applying && setPreview(null)}>
          <div className="space-y-3 p-4 text-xs">
            <p>Nhận <strong>{formatLoanTime(preview.from)}</strong> · Trả <strong>{formatLoanTime(preview.to)}</strong></p>
            <ul className="divide-y divide-[#E8EBF0] rounded border border-[#D8DCE3]">
              {preview.entries.map(({ item, qty }) => (
                <li key={item.id} className="flex justify-between gap-3 px-3 py-2">
                  <span>{item.tenMauTb}</span><strong>×{qty}</strong>
                </li>
              ))}
            </ul>
            {preview.purpose && <p>{preview.purpose}</p>}
            <p className="text-[#5C6370]">Giữ các máy đã chọn và dùng khung giờ trên cho cả phiếu. Nếu trùng mẫu, lấy số lượng lớn hơn. Bạn vẫn cần bấm Gửi yêu cầu mượn để đăng ký.</p>
            {previewError && <p role="alert" className="text-rose-700">{previewError}</p>}
            <div className="flex justify-end gap-2">
              <button type="button" disabled={applying} onClick={() => setPreview(null)} className="rounded border border-[#D8DCE3] px-3 py-2">Hủy</button>
              <button type="button" disabled={applying} onClick={applyPreview} className="rounded bg-[#C8102E] px-3 py-2 font-semibold text-white disabled:opacity-50">
                {applying ? 'Đang kiểm tra…' : 'Áp dụng vào phiếu'}
              </button>
            </div>
          </div>
        </ModalShell>
      )}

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
                  Thiết bị trong kho ({detailData.thietBis?.length || 0})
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

    </div>
  );
}
