import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  CheckCircle2,
  ClipboardList,
  Edit3,
  Loader2,
  Lock,
  Plus,
  Printer,
  QrCode,
  RefreshCw,
  ScanLine,
  Search,
  Trash2,
  Wrench,
} from 'lucide-react';
import { khoApi } from '../../api/khoApi';
import { thietBiApi } from '../../api/thietBiApi';
import { formatCurrencyVND, formatDateTimeVN } from '../../utils/formatters';
import { STATUS_LABELS } from '../../utils/constants';
import StatusBadge from '../../components/common/StatusBadge';
import ModalShell from '../../components/common/ModalShell';

const TABS = [
  { key: 'UNITS', label: 'Thiết bị & tem QR', icon: QrCode },
  { key: 'INVENTORY', label: 'Kiểm kê kho', icon: ClipboardList },
  { key: 'MAINTENANCE', label: 'Bảo trì & Nghiệm thu', icon: Wrench },
];

const MANUAL_UNIT_STATUSES = [
  { value: 'SanSang', label: 'Sẵn sàng' },
  { value: 'HongChoBaoTri', label: 'Hỏng chờ bảo trì' },
  { value: 'DaThanhLy', label: 'Đã thanh lý' },
  { value: 'DaMat', label: 'Đã mất' },
];

const MAINTENANCE_FILTERS = ['ALL', 'DangSua', 'HoanThanh', 'KhongSuaDuoc'];

function todayIsoDate() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

const VALID_TABS = new Set(TABS.map((t) => t.key));

export default function MaintenanceInventoryPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialTab = VALID_TABS.has(searchParams.get('tab')) ? searchParams.get('tab') : 'UNITS';
  const [activeTab, setActiveTab] = useState(initialTab);
  const [feedback, setFeedback] = useState(null);

  // Common lookup data
  const [models, setModels] = useState([]);
  const [rooms, setRooms] = useState([]);

  // Tab 1: Units (U14)
  const [units, setUnits] = useState([]);
  const [unitsLoading, setUnitsLoading] = useState(true);
  const [unitKeyword, setUnitKeyword] = useState('');
  const [unitRoomFilter, setUnitRoomFilter] = useState('');
  const [unitStatusFilter, setUnitStatusFilter] = useState('');
  const [includeDeleted, setIncludeDeleted] = useState(false);

  const [unitModalMode, setUnitModalMode] = useState(null); // 'create' | 'edit' | null
  const [editingUnit, setEditingUnit] = useState(null);
  const [unitForm, setUnitForm] = useState({
    maThietBi: '',
    mauTbId: '',
    phongKhoId: '',
    soSerial: '',
    maQr: '',
    ngayNhap: todayIsoDate(),
    giaTri: '',
    trangThai: 'SanSang',
    ghiChu: '',
  });
  const [unitError, setUnitError] = useState('');

  const [qrTarget, setQrTarget] = useState(null);
  const [qrLoading, setQrLoading] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState(null);

  // Tab 2: Inventory (U15)
  const [inventories, setInventories] = useState([]);
  const [invLoading, setInvLoading] = useState(false);
  const [selectedInv, setSelectedInv] = useState(null);
  const [openInvRoomId, setOpenInvRoomId] = useState('');
  const [openInvNote, setOpenInvNote] = useState('');
  const [scanCode, setScanCode] = useState('');
  const [scanResultType, setScanResultType] = useState('Khop');
  const [scanNote, setScanNote] = useState('');
  const [closeInvConfirm, setCloseInvConfirm] = useState(false);

  // Tab 3: Maintenance (U16)
  const [maintenances, setMaintenances] = useState([]);
  const [mtLoading, setMtLoading] = useState(false);
  const [mtFilter, setMtFilter] = useState('ALL');
  const [mtKeyword, setMtKeyword] = useState('');
  const [showCreateMt, setShowCreateMt] = useState(false);
  const [mtForm, setMtForm] = useState({
    thietBiId: '',
    donViSuaChua: '',
    ngayBatDau: todayIsoDate(),
    noiDungSuaChua: '',
    chiPhi: '0',
  });
  const [mtError, setMtError] = useState('');

  const [completeTarget, setCompleteTarget] = useState(null);
  const [completeForm, setCompleteForm] = useState({
    ketQua: 'HoanThanh',
    ngayHoanThanh: todayIsoDate(),
    chiPhi: '0',
    ghiChuNghiemThu: '',
  });
  const [completeError, setCompleteError] = useState('');

  const [submitting, setSubmitting] = useState(false);

  const loadLookups = async () => {
    try {
      const [filtersRes, modelsRes] = await Promise.all([
        thietBiApi.getFilters(),
        thietBiApi.searchAvailable({}),
      ]);
      const roomList = filtersRes.data?.phongKhos || [];
      setRooms(roomList);
      setModels(modelsRes.data || []);
      if (roomList.length > 0 && !openInvRoomId) {
        setOpenInvRoomId(String(roomList[0].id));
      }
    } catch {
      // Giữ danh sách rỗng nếu lỗi mạng tạm
    }
  };

  const loadUnits = async (opts = {}) => {
    setUnitsLoading(true);
    try {
      const params = {
        includeDeleted: opts.includeDeleted ?? includeDeleted,
      };
      const kw = (opts.keyword ?? unitKeyword).trim();
      const rm = opts.phongKhoId ?? unitRoomFilter;
      const st = opts.trangThai ?? unitStatusFilter;
      if (kw) params.keyword = kw;
      if (rm) params.phongKhoId = rm;
      if (st) params.trangThai = st;
      const res = await thietBiApi.listUnits(params);
      setUnits(res.data || []);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không tải được danh sách thiết bị.',
      });
    } finally {
      setUnitsLoading(false);
    }
  };

  const loadInventories = async (keepSelectedId = null) => {
    setInvLoading(true);
    try {
      const res = await khoApi.listInventories();
      const list = res.data || [];
      setInventories(list);
      const targetId = keepSelectedId ?? selectedInv?.id ?? list[0]?.id;
      if (targetId) {
        const detailRes = await khoApi.getInventory(targetId);
        setSelectedInv(detailRes.data || null);
      } else {
        setSelectedInv(null);
      }
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không tải được danh sách phiên kiểm kê.',
      });
    } finally {
      setInvLoading(false);
    }
  };

  const loadMaintenances = async (st = mtFilter, kw = mtKeyword) => {
    setMtLoading(true);
    try {
      const params = {};
      if (st && st !== 'ALL') params.trangThai = st;
      if (kw.trim()) params.keyword = kw.trim();
      const res = await khoApi.listMaintenances(params);
      setMaintenances(res.data || []);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không tải được danh sách phiếu bảo trì.',
      });
    } finally {
      setMtLoading(false);
    }
  };

  useEffect(() => {
    loadLookups();
    loadUnits();
    loadInventories();
    loadMaintenances('ALL', '');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    const tabParam = searchParams.get('tab');
    const resolved = VALID_TABS.has(tabParam) ? tabParam : 'UNITS';
    if (resolved !== activeTab) {
      setActiveTab(resolved);
      setFeedback(null);
      if (resolved === 'INVENTORY') loadInventories();
      else if (resolved === 'MAINTENANCE') loadMaintenances(mtFilter, mtKeyword);
      else loadUnits();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchParams]);

  // ==================== U14 HANDLERS ====================

  const openCreateUnitModal = () => {
    setEditingUnit(null);
    setUnitError('');
    setUnitForm({
      maThietBi: '',
      mauTbId: models[0]?.id ? String(models[0].id) : '',
      phongKhoId: rooms[0]?.id ? String(rooms[0].id) : '',
      soSerial: '',
      maQr: '',
      ngayNhap: todayIsoDate(),
      giaTri: models[0]?.nguyenGiaMacDinh ? String(models[0].nguyenGiaMacDinh) : '0',
      trangThai: 'SanSang',
      ghiChu: '',
    });
    setUnitModalMode('create');
  };

  const openEditUnitModal = (unit) => {
    setEditingUnit(unit);
    setUnitError('');
    setUnitForm({
      maThietBi: unit.maThietBi,
      mauTbId: String(unit.mauTbId),
      phongKhoId: String(unit.phongKhoId),
      soSerial: unit.soSerial,
      maQr: unit.maQr,
      ngayNhap: unit.ngayNhap || todayIsoDate(),
      giaTri: String(unit.giaTri ?? 0),
      trangThai: unit.trangThai,
      ghiChu: unit.ghiChu || '',
    });
    setUnitModalMode('edit');
  };

  const handleSaveUnit = async (e) => {
    e.preventDefault();
    setUnitError('');

    const serial = unitForm.soSerial.trim();
    const giaTriNum = Number(unitForm.giaTri);
    if (serial.length < 3) {
      setUnitError('Số Serial phải có ít nhất 3 ký tự.');
      return;
    }
    if (Number.isNaN(giaTriNum) || giaTriNum < 0) {
      setUnitError('Giá trị thiết bị không được âm.');
      return;
    }
    if (!unitForm.phongKhoId) {
      setUnitError('Vui lòng chọn phòng kho.');
      return;
    }

    setSubmitting(true);
    setFeedback(null);
    try {
      if (unitModalMode === 'create') {
        const maTb = unitForm.maThietBi.trim().toUpperCase();
        if (!/^[A-Za-z0-9_-]{3,20}$/.test(maTb)) {
          setUnitError("Mã thiết bị chỉ gồm chữ, số, '_', '-' (3–20 ký tự).");
          setSubmitting(false);
          return;
        }
        const res = await thietBiApi.createUnit({
          maThietBi: maTb,
          mauTbId: Number(unitForm.mauTbId),
          phongKhoId: Number(unitForm.phongKhoId),
          soSerial: serial,
          maQr: unitForm.maQr.trim() || undefined,
          ngayNhap: unitForm.ngayNhap,
          giaTri: giaTriNum,
          ghiChu: unitForm.ghiChu.trim() || undefined,
        });
        setFeedback({
          type: 'success',
          text: `Đã thêm thiết bị ${res.data.maThietBi} (mã QR: ${res.data.maQr}).`,
        });
      } else if (editingUnit) {
        const maQr = unitForm.maQr.trim();
        if (maQr.length < 3) {
          setUnitError('Mã QR phải có ít nhất 3 ký tự.');
          setSubmitting(false);
          return;
        }
        const res = await thietBiApi.updateUnit(editingUnit.id, {
          phongKhoId: Number(unitForm.phongKhoId),
          soSerial: serial,
          maQr,
          ngayNhap: unitForm.ngayNhap,
          giaTri: giaTriNum,
          trangThai:
            editingUnit.trangThai === 'DangMuon' || editingUnit.trangThai === 'DangBaoTri'
              ? undefined
              : unitForm.trangThai,
          ghiChu: unitForm.ghiChu.trim() || undefined,
        });
        setFeedback({
          type: 'success',
          text: `Đã cập nhật thiết bị ${res.data.maThietBi}.`,
        });
      }
      setUnitModalMode(null);
      await loadUnits();
    } catch (err) {
      setUnitError(err.response?.data?.message || 'Lưu thiết bị thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleOpenQr = async (unit) => {
    setQrTarget({ ...unit, qrPngBase64: null });
    setQrLoading(true);
    try {
      const res = await thietBiApi.getQrSticker(unit.id);
      setQrTarget(res.data);
    } catch (err) {
      setQrTarget(null);
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không sinh được tem QR cho thiết bị.',
      });
    } finally {
      setQrLoading(false);
    }
  };

  const handlePrintQr = () => {
    if (!qrTarget?.qrPngBase64) return;
    const win = window.open('', '_blank', 'width=420,height=480');
    if (!win) return;
    win.document.write(`
      <html>
        <head><title>Tem QR - ${qrTarget.maThietBi}</title></head>
        <body style="font-family: Arial, sans-serif; text-align: center; padding: 24px;">
          <div style="border: 2px solid #2E333A; border-radius: 10px; padding: 16px; display: inline-block;">
            <div style="font-weight: bold; color: #C8102E; font-size: 13px;">PTIT — QUẢN LÝ THIẾT BỊ</div>
            <img src="${qrTarget.qrPngBase64}" style="width: 220px; height: 220px; margin: 12px 0;" />
            <div style="font-family: monospace; font-weight: bold; font-size: 15px;">${qrTarget.maQr}</div>
            <div style="font-size: 12px; color: #334155; margin-top: 4px;">${qrTarget.tenMauTb}</div>
            <div style="font-size: 11px; color: #64748b;">Serial: ${qrTarget.soSerial}</div>
          </div>
          <script>window.onload = function() { window.print(); }</script>
        </body>
      </html>
    `);
    win.document.close();
  };

  const handleConfirmSoftDelete = async () => {
    if (!deleteTarget) return;
    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await thietBiApi.softDeleteUnit(deleteTarget.id);
      setDeleteTarget(null);
      setFeedback({
        type: 'success',
        text: `Đã xóa thiết bị ${res.data.maThietBi}. Lịch sử giao dịch vẫn được lưu.`,
      });
      await loadUnits();
    } catch (err) {
      setDeleteTarget(null);
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không thể xóa thiết bị.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  // ==================== U15 HANDLERS ====================

  const handleOpenInventory = async (e) => {
    e.preventDefault();
    if (!openInvRoomId) return;
    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await khoApi.openInventory({
        phongKhoId: Number(openInvRoomId),
        ghiChu: openInvNote.trim() || undefined,
      });
      setOpenInvNote('');
      setFeedback({
        type: 'success',
        text: `Đã mở phiên kiểm kê ${res.data.maKiemKe} cho ${res.data.tenPhongKho} (${res.data.soLuongSoSach} thiết bị sổ sách).`,
      });
      await loadInventories(res.data.id);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không thể mở phiên kiểm kê.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const handleSelectInventory = async (kk) => {
    try {
      const res = await khoApi.getInventory(kk.id);
      setSelectedInv(res.data);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không tải được chi tiết phiên kiểm kê.',
      });
    }
  };

  const handleScanInventory = async (e) => {
    e.preventDefault();
    if (!selectedInv) return;
    const code = scanCode.trim();
    if (!code) {
      setFeedback({ type: 'error', text: 'Vui lòng nhập hoặc quét mã QR / Serial thiết bị.' });
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await khoApi.scanInventory(selectedInv.id, {
        maQrOrSerial: code,
        ketQuaDoiChieu: scanResultType,
        ghiChu: scanNote.trim() || undefined,
      });
      setSelectedInv(res.data);
      setScanCode('');
      setScanNote('');
      setScanResultType('Khop');
      const scanned = res.data.chiTiets.find((item) =>
        [item.maQr, item.soSerial, item.maThietBi].some((value) => value?.toLowerCase() === code.toLowerCase())
      );
      setFeedback({
        type: 'success',
        text: scanned?.ketQuaDoiChieu === 'SaiPhongKho'
          ? `Đã ghi nhận sai phòng kho. Thiết bị "${code}" thuộc ${scanned.tenPhongKhoHienTai}.`
          : `Đã ghi nhận quét mã "${code}" trong phiên ${res.data.maKiemKe}.`,
      });
      const listRes = await khoApi.listInventories();
      setInventories(listRes.data || []);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Quét kiểm kê thất bại.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const handleCloseInventory = async () => {
    if (!selectedInv) return;
    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await khoApi.closeInventory(selectedInv.id);
      setSelectedInv(res.data);
      setCloseInvConfirm(false);
      setFeedback({
        type: 'success',
        text: `Đã chốt sổ phiên kiểm kê ${res.data.maKiemKe}. Các thiết bị hỏng phát hiện đã được chuyển sang "Hỏng chờ bảo trì".`,
      });
      await Promise.all([loadInventories(res.data.id), loadUnits()]);
    } catch (err) {
      setCloseInvConfirm(false);
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Chốt phiên kiểm kê thất bại.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  // ==================== U16 HANDLERS ====================

  const eligibleMaintenanceUnits = units.filter(
    (u) => !u.daXoa && (u.trangThai === 'SanSang' || u.trangThai === 'HongChoBaoTri')
  );

  const openCreateMaintenanceModal = () => {
    setMtError('');
    setMtForm({
      thietBiId: eligibleMaintenanceUnits[0]?.id ? String(eligibleMaintenanceUnits[0].id) : '',
      donViSuaChua: '',
      ngayBatDau: todayIsoDate(),
      noiDungSuaChua: '',
      chiPhi: '0',
    });
    setShowCreateMt(true);
  };

  const handleCreateMaintenance = async (e) => {
    e.preventDefault();
    setMtError('');
    if (!mtForm.thietBiId) {
      setMtError('Vui lòng chọn thiết bị cần bảo trì.');
      return;
    }
    if (mtForm.noiDungSuaChua.trim().length < 5) {
      setMtError('Nội dung sửa chữa phải có ít nhất 5 ký tự.');
      return;
    }
    const cost = Number(mtForm.chiPhi || 0);
    if (Number.isNaN(cost) || cost < 0) {
      setMtError('Chi phí dự kiến không được âm.');
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await khoApi.createMaintenance({
        thietBiId: Number(mtForm.thietBiId),
        donViSuaChua: mtForm.donViSuaChua.trim() || undefined,
        ngayBatDau: mtForm.ngayBatDau,
        noiDungSuaChua: mtForm.noiDungSuaChua.trim(),
        chiPhi: cost,
      });
      setShowCreateMt(false);
      setFeedback({
        type: 'success',
        text: `Đã lập phiếu bảo trì ${res.data.maBaoTri}. Thiết bị ${res.data.maThietBi} đã chuyển sang "Đang bảo trì".`,
      });
      await Promise.all([loadMaintenances(), loadUnits()]);
    } catch (err) {
      setMtError(err.response?.data?.message || 'Lập phiếu bảo trì thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  const openCompleteModal = (bt) => {
    setCompleteTarget(bt);
    setCompleteError('');
    setCompleteForm({
      ketQua: 'HoanThanh',
      ngayHoanThanh: todayIsoDate(),
      chiPhi: String(bt.chiPhi ?? 0),
      ghiChuNghiemThu: '',
    });
  };

  const handleCompleteMaintenance = async (e) => {
    e.preventDefault();
    if (!completeTarget) return;
    setCompleteError('');
    const cost = Number(completeForm.chiPhi || 0);
    if (Number.isNaN(cost) || cost < 0) {
      setCompleteError('Chi phí sửa chữa không được âm.');
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      const res = await khoApi.completeMaintenance(completeTarget.id, {
        ketQua: completeForm.ketQua,
        ngayHoanThanh: completeForm.ngayHoanThanh,
        chiPhi: cost,
        ghiChuNghiemThu: completeForm.ghiChuNghiemThu.trim() || undefined,
      });
      setCompleteTarget(null);
      setFeedback({
        type: 'success',
        text: `Đã nghiệm thu phiếu ${res.data.maBaoTri} → Thiết bị ${res.data.maThietBi} chuyển sang "${
          STATUS_LABELS[res.data.trangThaiThietBi] || res.data.trangThaiThietBi
        }".`,
      });
      await Promise.all([loadMaintenances(), loadUnits()]);
    } catch (err) {
      setCompleteError(err.response?.data?.message || 'Nghiệm thu bảo trì thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-xl font-bold tracking-tight text-[#1D2126]">
          Thiết bị, kiểm kê và bảo trì
        </h1>
        <p className="mt-0.5 text-[13px] text-slate-500">
          Quản lý từng thiết bị vật lý, in tem mã QR, đối chiếu kiểm kê kho và nghiệm thu sửa chữa.
        </p>
      </div>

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

      {/* Main Underline Tabs Container */}
      <div className="bg-white">
        <div className="flex flex-wrap gap-5 border-b border-[#E5E7EB] text-[13px]">
          {TABS.map((t) => {
            const Icon = t.icon;
            const active = activeTab === t.key;
            return (
              <button
                key={t.key}
                type="button"
                onClick={() => {
                  setActiveTab(t.key);
                  setSearchParams({ tab: t.key }, { replace: true });
                  setFeedback(null);
                }}
                className={`-mb-px flex shrink-0 items-center gap-1.5 border-b-2 pb-2.5 pt-1 whitespace-nowrap transition ${
                  active
                    ? 'border-[#C8102E] font-semibold text-[#C8102E]'
                    : 'border-transparent text-[#6B7280] hover:text-[#111827]'
                }`}
              >
                <Icon className="h-3.5 w-3.5" />
                {t.label}
              </button>
            );
          })}
        </div>

        {/* TAB 1: UNITS & QR (U14) */}
        {activeTab === 'UNITS' && (
          <div className="space-y-4 py-4">
            <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  loadUnits();
                }}
                className="flex flex-1 flex-wrap items-center gap-2 text-xs"
              >
                <div className="relative min-w-[200px] flex-1">
                  <Search className="pointer-events-none absolute top-2 left-3 h-3.5 w-3.5 text-slate-400" />
                  <input
                    type="text"
                    value={unitKeyword}
                    onChange={(e) => setUnitKeyword(e.target.value)}
                    placeholder="Tìm mã TB, Serial, mã QR, tên mẫu..."
                    className="w-full rounded border border-slate-300 py-1.5 pr-3 pl-8 text-slate-900 focus:border-[#C8102E] focus:outline-none"
                  />
                </div>
                <select
                  value={unitRoomFilter}
                  onChange={(e) => {
                    setUnitRoomFilter(e.target.value);
                    loadUnits({ phongKhoId: e.target.value });
                  }}
                  className="rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-700"
                >
                  <option value="">Tất cả phòng kho</option>
                  {rooms.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.tenPhong}
                    </option>
                  ))}
                </select>
                <select
                  value={unitStatusFilter}
                  onChange={(e) => {
                    setUnitStatusFilter(e.target.value);
                    loadUnits({ trangThai: e.target.value });
                  }}
                  className="rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-700"
                >
                  <option value="">Tất cả trạng thái</option>
                  <option value="SanSang">Sẵn sàng</option>
                  <option value="DangMuon">Đang mượn</option>
                  <option value="HongChoBaoTri">Hỏng chờ bảo trì</option>
                  <option value="DangBaoTri">Đang bảo trì</option>
                  <option value="DaThanhLy">Đã thanh lý</option>
                  <option value="DaMat">Đã mất</option>
                </select>
                <label className="inline-flex cursor-pointer items-center gap-1.5 text-slate-600">
                  <input
                    type="checkbox"
                    checked={includeDeleted}
                    onChange={(e) => {
                      setIncludeDeleted(e.target.checked);
                      loadUnits({ includeDeleted: e.target.checked });
                    }}
                    className="rounded border-slate-300 accent-[#C8102E]"
                  />
                  Hiện thiết bị đã xóa
                </label>
                <button
                  type="submit"
                  className="rounded bg-[#C8102E] px-3 py-1.5 font-semibold text-white hover:bg-[#A50D26]"
                >
                  Lọc
                </button>
              </form>

              <div className="flex shrink-0 items-center gap-2 text-xs">
                <button
                  type="button"
                  onClick={() => loadUnits()}
                  className="inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-3 py-1.5 font-medium text-slate-700 hover:bg-slate-50"
                >
                  <RefreshCw className="h-3.5 w-3.5" />
                  Tải lại
                </button>
                <button
                  type="button"
                  onClick={openCreateUnitModal}
                  className="inline-flex items-center gap-1.5 rounded bg-[#2E333A] px-3.5 py-1.5 font-semibold text-white hover:bg-[#1E2228]"
                >
                  <Plus className="h-3.5 w-3.5" />
                  Thêm thiết bị
                </button>
              </div>
            </div>

            {unitsLoading ? (
              <div className="flex h-36 items-center justify-center text-sm text-slate-500">
                <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
                Đang tải danh sách thiết bị...
              </div>
            ) : units.length === 0 ? (
              <div className="rounded border border-dashed border-slate-300 p-8 text-center text-sm text-slate-400">
                Không có thiết bị nào phù hợp.
              </div>
            ) : (
              <div className="overflow-x-auto rounded border border-[#D8DCE3]">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-[#D8DCE3] bg-[#F6F7F8] text-[#5C6370]">
                    <tr>
                      <th className="whitespace-nowrap px-2.5 py-2 font-semibold">Mã TB / QR</th>
                      <th className="whitespace-nowrap px-2.5 py-2 font-semibold">
                        Mẫu thiết bị &amp; Serial
                      </th>
                      <th className="hidden whitespace-nowrap px-2.5 py-2 font-semibold xl:table-cell">
                        Phòng kho
                      </th>
                      <th className="hidden whitespace-nowrap px-2.5 py-2 font-semibold xl:table-cell">
                        Giá trị
                      </th>
                      <th className="whitespace-nowrap px-2.5 py-2 font-semibold">Trạng thái</th>
                      <th className="whitespace-nowrap px-2.5 py-2 text-right font-semibold">
                        Thao tác
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#E8EBF0]">
                    {units.map((u) => (
                      <tr
                        key={u.id}
                        className={u.daXoa ? 'bg-neutral-50 opacity-75' : 'hover:bg-[#F9FAFB]'}
                      >
                        <td className="whitespace-nowrap px-2.5 py-2 align-top">
                          <div className="font-mono font-bold text-[#1D2126]">{u.maThietBi}</div>
                          <div className="font-mono text-[12px] text-[#5C6370]">{u.maQr}</div>
                        </td>
                        <td className="px-2.5 py-2 align-top">
                          <div className="font-semibold text-[#1D2126]">{u.tenMauTb}</div>
                          <div className="font-mono text-[12px] text-[#5C6370]">
                            Serial: {u.soSerial}
                          </div>
                          <div className="tabular-nums mt-0.5 text-[12px] text-[#5C6370] xl:hidden">
                            {u.tenPhongKho} · {formatCurrencyVND(u.giaTri)}
                          </div>
                          {u.ghiChu && (
                            <div className="mt-0.5 text-[12px] text-neutral-400">{u.ghiChu}</div>
                          )}
                        </td>
                        <td className="hidden px-2.5 py-2 align-top text-[#1D2126] xl:table-cell">
                          {u.tenPhongKho}
                        </td>
                        <td className="tabular-nums hidden whitespace-nowrap px-2.5 py-2 align-top font-medium text-[#1D2126] xl:table-cell">
                          {formatCurrencyVND(u.giaTri)}
                        </td>
                        <td className="px-2.5 py-2 align-top">
                          <div className="flex flex-col items-start gap-1">
                            <StatusBadge status={u.trangThai} />
                            {u.daXoa && (
                              <span className="whitespace-nowrap rounded-sm bg-[#262A30] px-1.5 py-0.5 text-[10px] font-semibold text-white">
                                Đã xóa
                              </span>
                            )}
                          </div>
                        </td>
                        <td className="whitespace-nowrap px-2.5 py-2 text-right align-top">
                          <div className="inline-flex items-center justify-end gap-1 whitespace-nowrap">
                            <button
                              type="button"
                              onClick={() => handleOpenQr(u)}
                              title="Xem & in tem QR"
                              className="inline-flex items-center gap-1 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[12px] font-medium text-[#1D2126] hover:bg-neutral-50"
                            >
                              <QrCode className="h-3.5 w-3.5 text-[#C8102E]" />
                              Tem QR
                            </button>
                            {!u.daXoa && (
                              <>
                                <button
                                  type="button"
                                  onClick={() => openEditUnitModal(u)}
                                  title="Sửa thông tin thiết bị"
                                  className="inline-flex items-center gap-1 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[12px] font-medium text-[#1D2126] hover:bg-neutral-50"
                                >
                                  <Edit3 className="h-3.5 w-3.5" />
                                  Sửa
                                </button>
                                <button
                                  type="button"
                                  disabled={
                                    u.trangThai === 'DangMuon' || u.trangThai === 'DangBaoTri'
                                  }
                                  onClick={() => setDeleteTarget(u)}
                                  title="Xóa thiết bị"
                                  className="inline-flex items-center gap-1 whitespace-nowrap rounded border border-rose-200 bg-rose-50 px-2 py-1 text-[12px] font-semibold text-[#C8102E] hover:bg-rose-100 disabled:opacity-40"
                                >
                                  <Trash2 className="h-3.5 w-3.5" />
                                  Xóa
                                </button>
                              </>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}

        {/* TAB 2: INVENTORY (U15) */}
        {activeTab === 'INVENTORY' && (
          <div className="space-y-4 p-5">
            <form
              onSubmit={handleOpenInventory}
              className="flex flex-col gap-3 rounded border border-slate-200 bg-slate-50 p-4 text-xs lg:flex-row lg:items-end"
            >
              <div className="min-w-[200px] flex-1">
                <label className="mb-1 block font-semibold text-slate-700">
                  Mở phiên kiểm kê mới — Phòng kho *
                </label>
                <select
                  value={openInvRoomId}
                  onChange={(e) => setOpenInvRoomId(e.target.value)}
                  className="w-full rounded border border-slate-300 bg-white px-3 py-1.5 text-slate-900"
                >
                  {rooms.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.tenPhong} ({r.maPhong})
                    </option>
                  ))}
                </select>
              </div>
              <div className="min-w-[220px] flex-1">
                <label className="mb-1 block font-semibold text-slate-700">Ghi chú đợt kiểm kê</label>
                <input
                  type="text"
                  maxLength={500}
                  value={openInvNote}
                  onChange={(e) => setOpenInvNote(e.target.value)}
                  placeholder="Ví dụ: Kiểm kê định kỳ cuối học kỳ I"
                  className="w-full rounded border border-slate-300 bg-white px-3 py-1.5 text-slate-900"
                />
              </div>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex shrink-0 items-center justify-center gap-1.5 rounded bg-[#2E333A] px-4 py-1.5 font-semibold text-white hover:bg-[#1E2228] disabled:opacity-60"
              >
                <Plus className="h-3.5 w-3.5" />
                Mở phiên kiểm kê
              </button>
            </form>

            <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
              {/* Session list */}
              <div className="space-y-2 lg:col-span-4">
                <div className="flex items-center justify-between text-xs font-bold text-[#2E333A]">
                  <span>Danh sách phiên ({inventories.length})</span>
                  <button
                    type="button"
                    onClick={() => loadInventories(selectedInv?.id)}
                    className="inline-flex items-center gap-1 font-medium text-slate-500 hover:text-[#C8102E]"
                  >
                    <RefreshCw className="h-3 w-3" />
                    Tải lại
                  </button>
                </div>
                {invLoading ? (
                  <div className="p-4 text-xs text-slate-500">Đang tải...</div>
                ) : inventories.length === 0 ? (
                  <div className="rounded border border-dashed border-slate-300 p-6 text-center text-xs text-slate-400">
                    Chưa có phiên kiểm kê nào.
                  </div>
                ) : (
                  <div className="space-y-2">
                    {inventories.map((kk) => {
                      const active = selectedInv?.id === kk.id;
                      return (
                        <button
                          key={kk.id}
                          type="button"
                          onClick={() => handleSelectInventory(kk)}
                          className={`w-full rounded border p-3 text-left text-xs transition ${
                            active
                              ? 'border-[#C8102E] bg-[#FFF1F2]/50'
                              : 'border-slate-200 bg-white hover:bg-slate-50'
                          }`}
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="font-mono font-bold text-[#2E333A]">
                              {kk.maKiemKe}
                            </span>
                            <StatusBadge status={kk.trangThai} />
                          </div>
                          <div className="mt-1 font-medium text-slate-800">{kk.tenPhongKho}</div>
                          <div className="mt-1 text-slate-500">
                            Sổ sách: <strong>{kk.soLuongSoSach}</strong> · Thực tế:{' '}
                            <strong>{kk.soLuongThucTe}</strong> · Lệch:{' '}
                            <strong
                              className={kk.chenhLech < 0 ? 'text-rose-700' : 'text-emerald-700'}
                            >
                              {kk.chenhLech}
                            </strong>
                          </div>
                        </button>
                      );
                    })}
                  </div>
                )}
              </div>

              {/* Active session workspace */}
              <div className="space-y-4 lg:col-span-8">
                {!selectedInv ? (
                  <div className="rounded border border-dashed border-slate-300 p-10 text-center text-sm text-slate-400">
                    Chọn hoặc mở một phiên kiểm kê để bắt đầu quét đối chiếu.
                  </div>
                ) : (
                  <div className="space-y-4 rounded border border-slate-200 p-4">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <div className="flex items-center gap-2">
                          <h3 className="font-mono text-sm font-bold text-[#2E333A]">
                            {selectedInv.maKiemKe}
                          </h3>
                          <StatusBadge status={selectedInv.trangThai} />
                        </div>
                        <p className="text-xs text-slate-500">
                          {selectedInv.tenPhongKho} · Người lập: {selectedInv.tenNvThucHien} ·{' '}
                          {formatDateTimeVN(selectedInv.ngayKiemKe)}
                        </p>
                      </div>
                      {selectedInv.trangThai === 'DangKiemKe' && (
                        <button
                          type="button"
                          onClick={() => setCloseInvConfirm(true)}
                          className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26]"
                        >
                          <Lock className="h-3.5 w-3.5" />
                          Chốt phiên kiểm kê
                        </button>
                      )}
                    </div>

                    {/* vw_thong_ke_kiem_ke Metrics */}
                    <div className="grid grid-cols-3 gap-3 text-center text-xs">
                      <div className="rounded border border-slate-200 bg-slate-50 p-3">
                        <div className="text-slate-500">Sổ sách</div>
                        <div className="mt-1 text-xl font-bold text-[#2E333A]">
                          {selectedInv.soLuongSoSach}
                        </div>
                      </div>
                      <div className="rounded border border-emerald-200 bg-emerald-50 p-3">
                        <div className="text-emerald-700">Thực tế đã quét</div>
                        <div className="mt-1 text-xl font-bold text-emerald-800">
                          {selectedInv.soLuongThucTe}
                        </div>
                      </div>
                      <div className="rounded border border-rose-200 bg-rose-50 p-3">
                        <div className="text-rose-700">Chênh lệch</div>
                        <div className="mt-1 text-xl font-bold text-[#C8102E]">
                          {selectedInv.chenhLech}
                        </div>
                      </div>
                    </div>

                    {selectedInv.trangThai === 'DaChot' ? (
                      <div className="flex items-center gap-2 rounded border border-slate-300 bg-slate-100 p-3 text-xs text-slate-700">
                        <Lock className="h-4 w-4 shrink-0 text-slate-500" />
                        <span>
                          Phiên kiểm kê đã chốt sổ lúc{' '}
                          <strong>{formatDateTimeVN(selectedInv.ngayChot)}</strong>. Bạn chỉ có thể xem kết quả.
                        </span>
                      </div>
                    ) : (
                      <form
                        onSubmit={handleScanInventory}
                        className="flex flex-wrap items-end gap-2 rounded border border-slate-200 bg-slate-50 p-3 text-xs"
                      >
                        <div className="min-w-[180px] flex-1">
                          <label className="mb-1 block font-semibold text-slate-700">
                            Quét mã QR / Serial *
                          </label>
                          <input
                            type="text"
                            value={scanCode}
                            onChange={(e) => setScanCode(e.target.value)}
                            placeholder="Ví dụ: QR-TB-MC-001"
                            className="w-full rounded border border-slate-300 bg-white px-3 py-1.5 font-mono text-slate-900 focus:border-[#C8102E] focus:outline-none"
                          />
                        </div>
                        <div className="w-40">
                          <label className="mb-1 block font-semibold text-slate-700">
                            Tình trạng đối chiếu
                          </label>
                          <select
                            value={scanResultType}
                            onChange={(e) => setScanResultType(e.target.value)}
                            className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900"
                          >
                            <option value="Khop">Khớp thực tế</option>
                            <option value="HongPhatHien">Hỏng phát hiện</option>
                          </select>
                        </div>
                        <div className="min-w-[140px] flex-1">
                          <label className="mb-1 block font-semibold text-slate-700">Ghi chú</label>
                          <input
                            type="text"
                            maxLength={255}
                            value={scanNote}
                            onChange={(e) => setScanNote(e.target.value)}
                            placeholder="Ghi chú nếu có..."
                            className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900"
                          />
                        </div>
                        <button
                          type="submit"
                          disabled={submitting}
                          className="inline-flex items-center gap-1.5 rounded bg-[#2E333A] px-3.5 py-1.5 font-semibold text-white hover:bg-[#1E2228] disabled:opacity-60"
                        >
                          <ScanLine className="h-3.5 w-3.5" />
                          Quét đối chiếu
                        </button>
                      </form>
                    )}

                    <div className="overflow-x-auto rounded border border-slate-200">
                      <table className="w-full text-left text-xs">
                        <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
                          <tr>
                            <th className="px-3 py-2 font-semibold">Thiết bị / QR</th>
                            <th className="px-3 py-2 font-semibold">Sổ sách</th>
                            <th className="px-3 py-2 font-semibold">Đối chiếu</th>
                            <th className="px-3 py-2 font-semibold">Giờ quét / Ghi chú</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                          {(selectedInv.chiTiets || []).map((ct) => (
                            <tr key={ct.id} className="hover:bg-slate-50">
                              <td className="px-3 py-2">
                                <div className="font-semibold text-slate-900">{ct.tenMauTb}</div>
                                <div className="font-mono text-slate-500">
                                  {ct.maQr} · {ct.tenPhongKhoHienTai}
                                </div>
                              </td>
                              <td className="px-3 py-2">
                                <StatusBadge status={ct.trangThaiSoSach} />
                              </td>
                              <td className="px-3 py-2">
                                <StatusBadge status={ct.ketQuaDoiChieu} />
                              </td>
                              <td className="px-3 py-2 text-slate-500">
                                <div>
                                  {ct.thoiGianQuet ? formatDateTimeVN(ct.thoiGianQuet) : 'Chưa quét'}
                                </div>
                                {ct.ghiChu && <div className="text-slate-600">{ct.ghiChu}</div>}
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </div>
                )}
              </div>
            </div>
          </div>
        )}

        {/* TAB 3: MAINTENANCE (U16) */}
        {activeTab === 'MAINTENANCE' && (
          <div className="space-y-4 p-5">
            <div className="space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                <div className="flex flex-wrap items-center gap-1.5">
                  {MAINTENANCE_FILTERS.map((st) => (
                    <button
                      key={st}
                      type="button"
                      onClick={() => {
                        setMtFilter(st);
                        loadMaintenances(st, mtKeyword);
                      }}
                      className={`whitespace-nowrap rounded-sm px-3 py-1 font-medium transition ${
                        mtFilter === st
                          ? 'bg-[#C8102E] text-white'
                          : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                      }`}
                    >
                      {st === 'ALL' ? 'Tất cả' : STATUS_LABELS[st]}
                    </button>
                  ))}
                </div>
                <button
                  type="button"
                  onClick={openCreateMaintenanceModal}
                  className="inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded bg-[#2E333A] px-3.5 py-1.5 font-semibold text-white transition hover:bg-[#1E2228]"
                >
                  <Plus className="h-3.5 w-3.5" />
                  Lập phiếu bảo trì
                </button>
              </div>
              <div className="flex flex-wrap items-center gap-2 text-xs">
                <input
                  type="text"
                  value={mtKeyword}
                  onChange={(e) => setMtKeyword(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') loadMaintenances(mtFilter, mtKeyword);
                  }}
                  placeholder="Tìm mã bảo trì, mã QR hoặc nội dung..."
                  className="min-w-[240px] flex-1 rounded border border-[#D8DCE3] px-3 py-1.5 text-slate-900 focus:border-[#C8102E] focus:outline-none sm:max-w-sm"
                />
                <button
                  type="button"
                  onClick={() => loadMaintenances(mtFilter, mtKeyword)}
                  className="inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-3 py-1.5 font-medium text-slate-700 hover:bg-slate-50"
                >
                  <RefreshCw className="h-3.5 w-3.5" />
                  Tải lại
                </button>
              </div>
            </div>

            {mtLoading ? (
              <div className="flex h-36 items-center justify-center text-sm text-slate-500">
                <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
                Đang tải danh sách phiếu bảo trì...
              </div>
            ) : maintenances.length === 0 ? (
              <div className="rounded border border-dashed border-slate-300 p-8 text-center text-sm text-slate-400">
                Chưa có phiếu bảo trì nào.
              </div>
            ) : (
              <div className="overflow-x-auto rounded border border-slate-200">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
                    <tr>
                      <th className="px-3.5 py-2 font-semibold">Mã phiếu</th>
                      <th className="px-3.5 py-2 font-semibold">Thiết bị / QR</th>
                      <th className="px-3.5 py-2 font-semibold">Nội dung & Đơn vị sửa</th>
                      <th className="px-3.5 py-2 font-semibold">Chi phí</th>
                      <th className="px-3.5 py-2 font-semibold">Trạng thái</th>
                      <th className="px-3.5 py-2 text-right font-semibold">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {maintenances.map((bt) => (
                      <tr key={bt.id} className="hover:bg-slate-50">
                        <td className="px-3.5 py-2 align-top">
                          <div className="font-mono font-bold text-[#2E333A]">{bt.maBaoTri}</div>
                          <div className="text-slate-400">BĐ: {bt.ngayBatDau}</div>
                          {bt.ngayHoanThanh && (
                            <div className="text-slate-400">HT: {bt.ngayHoanThanh}</div>
                          )}
                        </td>
                        <td className="px-3.5 py-2 align-top">
                          <div className="font-semibold text-slate-900">{bt.tenMauTb}</div>
                          <div className="font-mono text-slate-500">
                            {bt.maThietBi} · {bt.maQr}
                          </div>
                          <div className="mt-1">
                            <StatusBadge status={bt.trangThaiThietBi} />
                          </div>
                        </td>
                        <td className="max-w-xs px-3.5 py-2 align-top text-slate-700">
                          <div>{bt.noiDungSuaChua}</div>
                          {bt.donViSuaChua && (
                            <div className="mt-0.5 text-slate-500">Đơn vị: {bt.donViSuaChua}</div>
                          )}
                        </td>
                        <td className="px-3.5 py-2 align-top font-semibold text-slate-800 whitespace-nowrap">
                          {formatCurrencyVND(bt.chiPhi)}
                        </td>
                        <td className="px-3.5 py-2 align-top">
                          <StatusBadge status={bt.trangThaiBaoTri} />
                        </td>
                        <td className="px-3.5 py-2 text-right align-top">
                          {bt.trangThaiBaoTri === 'DangSua' ? (
                            <button
                              type="button"
                              onClick={() => openCompleteModal(bt)}
                              className="inline-flex items-center gap-1 rounded bg-[#C8102E] px-3 py-1.5 font-semibold text-white hover:bg-[#A50D26]"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" />
                              Nghiệm thu
                            </button>
                          ) : (
                            <span className="text-slate-400">
                              {bt.tenNvNghiemThu || 'Đã hoàn tất'}
                            </span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Modal: Create / Edit Unit (U14) */}
      {unitModalMode && (
        <ModalShell
          title={
            unitModalMode === 'create'
              ? 'Thêm thiết bị mới'
              : `Cập nhật thiết bị ${editingUnit?.maThietBi}`
          }
          onClose={() => setUnitModalMode(null)}
          wide
        >
          <form onSubmit={handleSaveUnit}>
            <div className="grid grid-cols-1 gap-3 p-5 text-xs sm:grid-cols-2">
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Mã thiết bị *</label>
                <input
                  type="text"
                  disabled={unitModalMode === 'edit'}
                  value={unitForm.maThietBi}
                  onChange={(e) => setUnitForm((p) => ({ ...p, maThietBi: e.target.value }))}
                  placeholder="Ví dụ: TB_MC_003"
                  className="w-full rounded border border-slate-300 px-3 py-1.5 font-mono text-slate-900 disabled:bg-slate-100"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Mẫu thiết bị *</label>
                <select
                  disabled={unitModalMode === 'edit'}
                  value={unitForm.mauTbId}
                  onChange={(e) => {
                    const m = models.find((x) => String(x.id) === e.target.value);
                    setUnitForm((p) => ({
                      ...p,
                      mauTbId: e.target.value,
                      giaTri: m?.nguyenGiaMacDinh ? String(m.nguyenGiaMacDinh) : p.giaTri,
                    }));
                  }}
                  className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900 disabled:bg-slate-100"
                >
                  {models.map((m) => (
                    <option key={m.id} value={m.id}>
                      {m.tenMauTb}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Phòng kho *</label>
                <select
                  value={unitForm.phongKhoId}
                  onChange={(e) => setUnitForm((p) => ({ ...p, phongKhoId: e.target.value }))}
                  className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900"
                >
                  {rooms.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.tenPhong}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Số Serial *</label>
                <input
                  type="text"
                  value={unitForm.soSerial}
                  onChange={(e) => setUnitForm((p) => ({ ...p, soSerial: e.target.value }))}
                  placeholder="Ví dụ: SN-EPS-2026-0099"
                  className="w-full rounded border border-slate-300 px-3 py-1.5 font-mono text-slate-900"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Mã QR {unitModalMode === 'create' ? '(để trống tự sinh)' : '*'}
                </label>
                <input
                  type="text"
                  value={unitForm.maQr}
                  onChange={(e) => setUnitForm((p) => ({ ...p, maQr: e.target.value }))}
                  placeholder="QR-TB-MC-003"
                  className="w-full rounded border border-slate-300 px-3 py-1.5 font-mono text-slate-900"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Ngày nhập *</label>
                <input
                  type="date"
                  value={unitForm.ngayNhap}
                  onChange={(e) => setUnitForm((p) => ({ ...p, ngayNhap: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-1.5 text-slate-900"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Giá trị (VNĐ) *</label>
                <input
                  type="number"
                  min={0}
                  step={1000}
                  value={unitForm.giaTri}
                  onChange={(e) => setUnitForm((p) => ({ ...p, giaTri: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-1.5 text-slate-900"
                />
              </div>
              {unitModalMode === 'edit' &&
                editingUnit?.trangThai !== 'DangMuon' &&
                editingUnit?.trangThai !== 'DangBaoTri' && (
                  <div>
                    <label className="mb-1 block font-semibold text-slate-700">
                      Trạng thái nghiệp vụ
                    </label>
                    <select
                      value={unitForm.trangThai}
                      onChange={(e) => setUnitForm((p) => ({ ...p, trangThai: e.target.value }))}
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900"
                    >
                      {MANUAL_UNIT_STATUSES.map((s) => (
                        <option key={s.value} value={s.value}>
                          {s.label}
                        </option>
                      ))}
                    </select>
                  </div>
                )}
              <div className="sm:col-span-2">
                <label className="mb-1 block font-semibold text-slate-700">Ghi chú</label>
                <textarea
                  rows={2}
                  maxLength={255}
                  value={unitForm.ghiChu}
                  onChange={(e) => setUnitForm((p) => ({ ...p, ghiChu: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-2 text-slate-900"
                />
              </div>
              {unitError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800 sm:col-span-2">
                  {unitError}
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
              <button
                type="button"
                onClick={() => setUnitModalMode(null)}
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

      {/* Modal: Print QR Sticker (U14) */}
      {qrTarget && (
        <ModalShell title={`Tem mã QR — ${qrTarget.maThietBi}`} onClose={() => setQrTarget(null)}>
          <div className="flex flex-col items-center gap-3 p-6 text-center text-xs">
            {qrLoading ? (
              <div className="flex h-48 items-center justify-center text-slate-500">
                <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
                Đang sinh mã QR...
              </div>
            ) : (
              <div className="rounded border-2 border-[#2E333A] bg-white p-4">
                <div className="font-bold text-[#C8102E]">PTIT — QUẢN LÝ THIẾT BỊ</div>
                <img
                  src={qrTarget.qrPngBase64}
                  alt={`QR ${qrTarget.maQr}`}
                  className="mx-auto my-3 h-48 w-48"
                />
                <div className="font-mono text-sm font-bold text-[#2E333A]">{qrTarget.maQr}</div>
                <div className="mt-1 font-medium text-slate-700">{qrTarget.tenMauTb}</div>
                <div className="text-slate-400">Serial: {qrTarget.soSerial}</div>
              </div>
            )}
          </div>
          <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
            <button
              type="button"
              onClick={() => setQrTarget(null)}
              className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Đóng
            </button>
            <button
              type="button"
              disabled={!qrTarget.qrPngBase64}
              onClick={handlePrintQr}
              className="inline-flex items-center gap-1.5 rounded bg-[#2E333A] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#1E2228] disabled:opacity-60"
            >
              <Printer className="h-3.5 w-3.5" />
              In tem QR
            </button>
          </div>
        </ModalShell>
      )}

      {/* Modal: Soft Delete Unit */}
      {deleteTarget && (
        <ModalShell title="Xác nhận xóa thiết bị" onClose={() => setDeleteTarget(null)}>
          <div className="space-y-2 p-5 text-xs text-slate-600">
            <p>
              Xóa thiết bị{' '}
              <strong className="font-mono text-[#2E333A]">{deleteTarget.maThietBi}</strong> (
              {deleteTarget.maQr})?
            </p>
            <p className="rounded border border-amber-200 bg-amber-50 p-3 text-amber-900">
              Thiết bị sẽ được ẩn khỏi danh sách tra cứu và cho mượn. Lịch sử giao dịch vẫn được lưu.
            </p>
          </div>
          <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
            <button
              type="button"
              onClick={() => setDeleteTarget(null)}
              className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Hủy bỏ
            </button>
            <button
              type="button"
              disabled={submitting}
              onClick={handleConfirmSoftDelete}
              className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
            >
              {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              Xác nhận
            </button>
          </div>
        </ModalShell>
      )}

      {/* Modal: Close Inventory Confirm (U15) */}
      {closeInvConfirm && selectedInv && (
        <ModalShell title="Xác nhận chốt phiên kiểm kê" onClose={() => setCloseInvConfirm(false)}>
          <div className="space-y-2 p-5 text-xs text-slate-600">
            <p>
              Sau khi chốt sổ phiên{' '}
              <strong className="font-mono text-[#1D2126]">{selectedInv.maKiemKe}</strong>, toàn bộ
              kết quả đối chiếu sẽ bị khóa chỉ đọc và không thể quét hay chỉnh sửa thêm.
            </p>
            <div className="rounded bg-slate-50 p-3 text-slate-700">
              Sổ sách: <strong>{selectedInv.soLuongSoSach}</strong> · Thực tế:{' '}
              <strong>{selectedInv.soLuongThucTe}</strong> · Chênh lệch:{' '}
              <strong>{selectedInv.chenhLech}</strong>
            </div>
          </div>
          <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
            <button
              type="button"
              onClick={() => setCloseInvConfirm(false)}
              className="rounded border border-slate-300 bg-white px-4 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Hủy bỏ
            </button>
            <button
              type="button"
              disabled={submitting}
              onClick={handleCloseInventory}
              className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
            >
              {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              Xác nhận
            </button>
          </div>
        </ModalShell>
      )}

      {/* Modal: Create Maintenance (U16) */}
      {showCreateMt && (
        <ModalShell title="Lập phiếu bảo trì thiết bị" onClose={() => setShowCreateMt(false)}>
          <form onSubmit={handleCreateMaintenance}>
            <div className="space-y-3 p-5 text-xs">
              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Thiết bị (Sẵn sàng / Hỏng chờ bảo trì) *
                </label>
                <select
                  value={mtForm.thietBiId}
                  onChange={(e) => setMtForm((p) => ({ ...p, thietBiId: e.target.value }))}
                  className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900"
                >
                  <option value="">Chọn thiết bị...</option>
                  {eligibleMaintenanceUnits.map((u) => (
                    <option key={u.id} value={u.id}>
                      {u.maThietBi} ({u.maQr}) — {u.tenMauTb} [{STATUS_LABELS[u.trangThai]}]
                    </option>
                  ))}
                </select>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">Ngày bắt đầu *</label>
                  <input
                    type="date"
                    value={mtForm.ngayBatDau}
                    onChange={(e) => setMtForm((p) => ({ ...p, ngayBatDau: e.target.value }))}
                    className="w-full rounded border border-slate-300 px-2.5 py-1.5 text-slate-900"
                  />
                </div>
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">
                    Chi phí dự kiến (VNĐ)
                  </label>
                  <input
                    type="number"
                    min={0}
                    step={1000}
                    value={mtForm.chiPhi}
                    onChange={(e) => setMtForm((p) => ({ ...p, chiPhi: e.target.value }))}
                    className="w-full rounded border border-slate-300 px-2.5 py-1.5 text-slate-900"
                  />
                </div>
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Đơn vị sửa chữa</label>
                <input
                  type="text"
                  maxLength={150}
                  value={mtForm.donViSuaChua}
                  onChange={(e) => setMtForm((p) => ({ ...p, donViSuaChua: e.target.value }))}
                  placeholder="Ví dụ: Trung tâm bảo hành Epson Hà Nội"
                  className="w-full rounded border border-slate-300 px-3 py-1.5 text-slate-900"
                />
              </div>
              <div>
                <div className="mb-1 flex items-center justify-between">
                  <label className="font-semibold text-slate-700">Nội dung sửa chữa *</label>
                  <span className="text-slate-400">{mtForm.noiDungSuaChua.length}/500</span>
                </div>
                <textarea
                  rows={3}
                  maxLength={500}
                  value={mtForm.noiDungSuaChua}
                  onChange={(e) => setMtForm((p) => ({ ...p, noiDungSuaChua: e.target.value }))}
                  placeholder="Ví dụ: Thay bóng đèn máy chiếu và vệ sinh ống kính"
                  className="w-full rounded border border-slate-300 px-3 py-2 text-slate-900"
                />
              </div>
              {mtError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {mtError}
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
              <button
                type="button"
                onClick={() => setShowCreateMt(false)}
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

      {/* Modal: Complete / Accept Maintenance (U16) */}
      {completeTarget && (
        <ModalShell
          title={`Nghiệm thu bảo trì — ${completeTarget.maBaoTri}`}
          onClose={() => setCompleteTarget(null)}
        >
          <form onSubmit={handleCompleteMaintenance}>
            <div className="space-y-3 p-5 text-xs">
              <div className="rounded bg-slate-50 p-3 text-slate-700">
                Thiết bị: <strong>{completeTarget.tenMauTb}</strong> ({completeTarget.maQr})
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Kết quả nghiệm thu *</label>
                <select
                  value={completeForm.ketQua}
                  onChange={(e) => setCompleteForm((p) => ({ ...p, ketQua: e.target.value }))}
                  className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-slate-900"
                >
                  <option value="HoanThanh">Hoàn thành (về Sẵn sàng)</option>
                  <option value="KhongSuaDuoc">Không sửa được (chuyển Đã thanh lý)</option>
                </select>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">
                    Ngày hoàn thành *
                  </label>
                  <input
                    type="date"
                    value={completeForm.ngayHoanThanh}
                    onChange={(e) =>
                      setCompleteForm((p) => ({ ...p, ngayHoanThanh: e.target.value }))
                    }
                    className="w-full rounded border border-slate-300 px-2.5 py-1.5 text-slate-900"
                  />
                </div>
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">
                    Chi phí thực tế (VNĐ)
                  </label>
                  <input
                    type="number"
                    min={0}
                    step={1000}
                    value={completeForm.chiPhi}
                    onChange={(e) => setCompleteForm((p) => ({ ...p, chiPhi: e.target.value }))}
                    className="w-full rounded border border-slate-300 px-2.5 py-1.5 text-slate-900"
                  />
                </div>
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Ghi chú nghiệm thu</label>
                <textarea
                  rows={2}
                  maxLength={255}
                  value={completeForm.ghiChuNghiemThu}
                  onChange={(e) =>
                    setCompleteForm((p) => ({ ...p, ghiChuNghiemThu: e.target.value }))
                  }
                  placeholder="Kết quả kiểm tra sau sửa chữa..."
                  className="w-full rounded border border-slate-300 px-3 py-2 text-slate-900"
                />
              </div>
              {completeError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {completeError}
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
              <button
                type="button"
                onClick={() => setCompleteTarget(null)}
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
