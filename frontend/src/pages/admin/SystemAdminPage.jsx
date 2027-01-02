import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  Building2,
  CheckCircle2,
  Edit3,
  FolderTree,
  Image as ImageIcon,
  Info,
  Loader2,
  Package,
  Plus,
  RefreshCw,
  Settings,
  Trash2,
  Upload,
} from 'lucide-react';
import { quanTriApi } from '../../api/quanTriApi';
import { BORROWER_TYPE_LABELS } from '../../utils/constants';
import { formatCurrencyVND, formatDateTimeVN } from '../../utils/formatters';
import ModalShell from '../../components/common/ModalShell';

const TABS = [
  { key: 'CATEGORIES_ROOMS', label: 'Danh mục & Phòng kho', icon: FolderTree },
  { key: 'MODELS', label: 'Mẫu thiết bị & Hình ảnh', icon: Package },
  { key: 'POLICIES_CONFIG', label: 'Chính sách & Cấu hình', icon: Settings },
];

const VALID_TABS = new Set(TABS.map((t) => t.key));

export default function SystemAdminPage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const initialTab = VALID_TABS.has(searchParams.get('tab'))
    ? searchParams.get('tab')
    : 'CATEGORIES_ROOMS';
  const [activeTab, setActiveTab] = useState(initialTab);
  const [feedback, setFeedback] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const [categories, setCategories] = useState([]);
  const [rooms, setRooms] = useState([]);
  const [staffOptions, setStaffOptions] = useState([]);
  const [models, setModels] = useState([]);
  const [policies, setPolicies] = useState([]);
  const [configs, setConfigs] = useState([]);

  // Category modal
  const [catModal, setCatModal] = useState(null); // { mode: 'create'|'edit', item }
  const [catForm, setCatForm] = useState({ maDanhMuc: '', tenDanhMuc: '', moTa: '' });
  const [catError, setCatError] = useState('');

  // Room modal
  const [roomModal, setRoomModal] = useState(null);
  const [roomForm, setRoomForm] = useState({
    maPhong: '',
    tenPhong: '',
    viTri: '',
    nvPhuTrachId: '',
    moTa: '',
  });
  const [roomError, setRoomError] = useState('');

  // Model modal + image upload
  const [modelModal, setModelModal] = useState(null);
  const [modelForm, setModelForm] = useState({
    maMauTb: '',
    danhMucId: '',
    tenMauTb: '',
    hangSanXuat: '',
    model: '',
    thongSoKyThuat: '',
    phuKienKemTheo: '',
    nguyenGiaMacDinh: '0',
    hinhAnhUrl: '',
  });
  const [uploadingImg, setUploadingImg] = useState(false);
  const [modelError, setModelError] = useState('');

  // Policy modal
  const [policyTarget, setPolicyTarget] = useState(null);
  const [policyForm, setPolicyForm] = useState({
    soTbToiDa: '3',
    soNgayMuonToiDa: '7',
    soLanGiaHanToiDa: '1',
    soNgayGiaHanToiDa: '3',
    donGiaPhatTre: '20000',
    gioTuDongHuy: '24',
  });
  const [policyError, setPolicyError] = useState('');

  // Config modal
  const [configTarget, setConfigTarget] = useState(null);
  const [configForm, setConfigForm] = useState({ giaTri: '', moTa: '' });
  const [configError, setConfigError] = useState('');

  // Delete confirmation modal
  const [deleteTarget, setDeleteTarget] = useState(null); // { type, id, name }

  const loadAll = async () => {
    setLoading(true);
    try {
      const [catRes, roomRes, staffRes, modRes, polRes, cfgRes] = await Promise.all([
        quanTriApi.listCategories(),
        quanTriApi.listRooms(),
        quanTriApi.listStaffOptions(),
        quanTriApi.listModels(),
        quanTriApi.getPolicies(),
        quanTriApi.getConfigs(),
      ]);
      setCategories(catRes.data || []);
      setRooms(roomRes.data || []);
      setStaffOptions(staffRes.data || []);
      setModels(modRes.data || []);
      setPolicies(polRes.data || []);
      setConfigs(cfgRes.data || []);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không tải được dữ liệu quản trị hệ thống.',
      });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  useEffect(() => {
    const tabParam = searchParams.get('tab');
    if (tabParam === 'USERS') {
      navigate('/admin/accounts', { replace: true });
      return;
    }
    const resolved = VALID_TABS.has(tabParam) ? tabParam : 'CATEGORIES_ROOMS';
    if (resolved !== activeTab) {
      setActiveTab(resolved);
      setFeedback(null);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchParams, navigate]);

  // ==================== CATEGORY ====================

  const openCategoryModal = (mode, item = null) => {
    setCatError('');
    setCatForm({
      maDanhMuc: item?.maDanhMuc || '',
      tenDanhMuc: item?.tenDanhMuc || '',
      moTa: item?.moTa || '',
    });
    setCatModal({ mode, item });
  };

  const handleSaveCategory = async (e) => {
    e.preventDefault();
    setCatError('');
    const code = catForm.maDanhMuc.trim().toUpperCase();
    const name = catForm.tenDanhMuc.trim();
    if (code.length < 2) {
      setCatError('Mã danh mục phải có ít nhất 2 ký tự.');
      return;
    }
    if (name.length < 2) {
      setCatError('Tên danh mục phải có ít nhất 2 ký tự.');
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      const payload = { maDanhMuc: code, tenDanhMuc: name, moTa: catForm.moTa.trim() || null };
      if (catModal.mode === 'create') {
        await quanTriApi.createCategory(payload);
        setFeedback({ type: 'success', text: `Đã thêm danh mục "${name}".` });
      } else {
        await quanTriApi.updateCategory(catModal.item.id, payload);
        setFeedback({ type: 'success', text: `Đã cập nhật danh mục "${name}".` });
      }
      setCatModal(null);
      await loadAll();
    } catch (err) {
      setCatError(err.response?.data?.message || 'Lưu danh mục thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  // ==================== ROOM ====================

  const openRoomModal = (mode, item = null) => {
    setRoomError('');
    setRoomForm({
      maPhong: item?.maPhong || '',
      tenPhong: item?.tenPhong || '',
      viTri: item?.viTri || '',
      nvPhuTrachId: item?.nvPhuTrachId ? String(item.nvPhuTrachId) : '',
      moTa: item?.moTa || '',
    });
    setRoomModal({ mode, item });
  };

  const handleSaveRoom = async (e) => {
    e.preventDefault();
    setRoomError('');
    const code = roomForm.maPhong.trim().toUpperCase();
    const name = roomForm.tenPhong.trim();
    const viTri = roomForm.viTri.trim();
    if (code.length < 2 || name.length < 2 || viTri.length < 2) {
      setRoomError('Mã phòng, tên phòng và vị trí phải có ít nhất 2 ký tự.');
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      const payload = {
        maPhong: code,
        tenPhong: name,
        viTri,
        nvPhuTrachId: roomForm.nvPhuTrachId ? Number(roomForm.nvPhuTrachId) : null,
        moTa: roomForm.moTa.trim() || null,
      };
      if (roomModal.mode === 'create') {
        await quanTriApi.createRoom(payload);
        setFeedback({ type: 'success', text: `Đã thêm phòng kho "${name}".` });
      } else {
        await quanTriApi.updateRoom(roomModal.item.id, payload);
        setFeedback({ type: 'success', text: `Đã cập nhật phòng kho "${name}".` });
      }
      setRoomModal(null);
      await loadAll();
    } catch (err) {
      setRoomError(err.response?.data?.message || 'Lưu phòng kho thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  // ==================== MODEL + IMAGE UPLOAD ====================

  const openModelModal = (mode, item = null) => {
    setModelError('');
    setModelForm({
      maMauTb: item?.maMauTb || '',
      danhMucId: item?.danhMucId
        ? String(item.danhMucId)
        : categories[0]?.id
        ? String(categories[0].id)
        : '',
      tenMauTb: item?.tenMauTb || '',
      hangSanXuat: item?.hangSanXuat || '',
      model: item?.model || '',
      thongSoKyThuat: item?.thongSoKyThuat || '',
      phuKienKemTheo: item?.phuKienKemTheo || '',
      nguyenGiaMacDinh: String(item?.nguyenGiaMacDinh ?? 0),
      hinhAnhUrl: item?.hinhAnhUrl || '',
    });
    setModelModal({ mode, item });
  };

  const handleUploadImageFile = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setModelError('');
    setUploadingImg(true);
    try {
      const res = await quanTriApi.uploadModelImage(file);
      const uploadedUrl = res.data?.url || '';
      setModelForm((prev) => ({ ...prev, hinhAnhUrl: uploadedUrl }));
    } catch (err) {
      setModelError(err.response?.data?.message || 'Tải ảnh mẫu thiết bị thất bại.');
    } finally {
      setUploadingImg(false);
    }
  };

  const handleSaveModel = async (e) => {
    e.preventDefault();
    setModelError('');
    const code = modelForm.maMauTb.trim().toUpperCase();
    const name = modelForm.tenMauTb.trim();
    const price = Number(modelForm.nguyenGiaMacDinh);
    if (code.length < 3) {
      setModelError('Mã mẫu thiết bị phải có ít nhất 3 ký tự.');
      return;
    }
    if (!modelForm.danhMucId) {
      setModelError('Vui lòng chọn danh mục thiết bị.');
      return;
    }
    if (name.length < 2 || !modelForm.hangSanXuat.trim() || !modelForm.model.trim()) {
      setModelError('Vui lòng nhập đầy đủ Tên mẫu, Hãng sản xuất và Model.');
      return;
    }
    if (Number.isNaN(price) || price < 0) {
      setModelError('Nguyên giá mặc định không được âm.');
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      const payload = {
        maMauTb: code,
        danhMucId: Number(modelForm.danhMucId),
        tenMauTb: name,
        hangSanXuat: modelForm.hangSanXuat.trim(),
        model: modelForm.model.trim(),
        thongSoKyThuat: modelForm.thongSoKyThuat.trim() || null,
        phuKienKemTheo: modelForm.phuKienKemTheo.trim() || null,
        nguyenGiaMacDinh: price,
        hinhAnhUrl: modelForm.hinhAnhUrl.trim() || null,
      };
      if (modelModal.mode === 'create') {
        await quanTriApi.createModel(payload);
        setFeedback({ type: 'success', text: `Đã thêm mẫu thiết bị "${name}".` });
      } else {
        await quanTriApi.updateModel(modelModal.item.id, payload);
        setFeedback({ type: 'success', text: `Đã cập nhật mẫu thiết bị "${name}".` });
      }
      setModelModal(null);
      await loadAll();
    } catch (err) {
      setModelError(err.response?.data?.message || 'Lưu mẫu thiết bị thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  // ==================== DELETE CONFIRM ====================

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setSubmitting(true);
    setFeedback(null);
    try {
      if (deleteTarget.type === 'category') {
        await quanTriApi.deleteCategory(deleteTarget.id);
      } else if (deleteTarget.type === 'room') {
        await quanTriApi.deleteRoom(deleteTarget.id);
      } else if (deleteTarget.type === 'model') {
        await quanTriApi.deleteModel(deleteTarget.id);
      }
      const deletedName = deleteTarget.name;
      setDeleteTarget(null);
      setFeedback({ type: 'success', text: `Đã xóa "${deletedName}".` });
      await loadAll();
    } catch (err) {
      setDeleteTarget(null);
      setFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Không thể xóa mục này do đang có dữ liệu ràng buộc.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  // ==================== POLICIES & CONFIGS ====================

  const openPolicyModal = (cs) => {
    setPolicyError('');
    setPolicyForm({
      soTbToiDa: String(cs.soTbToiDa),
      soNgayMuonToiDa: String(cs.soNgayMuonToiDa),
      soLanGiaHanToiDa: String(cs.soLanGiaHanToiDa),
      soNgayGiaHanToiDa: String(cs.soNgayGiaHanToiDa),
      donGiaPhatTre: String(cs.donGiaPhatTre),
      gioTuDongHuy: String(cs.gioTuDongHuy),
    });
    setPolicyTarget(cs);
  };

  const handleSavePolicy = async (e) => {
    e.preventDefault();
    if (!policyTarget) return;
    setPolicyError('');
    const fine = Number(policyForm.donGiaPhatTre);
    if (Number.isNaN(fine) || fine < 0) {
      setPolicyError('Đơn giá phạt trễ không được âm.');
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      await quanTriApi.updatePolicy(policyTarget.id, {
        soTbToiDa: Number(policyForm.soTbToiDa),
        soNgayMuonToiDa: Number(policyForm.soNgayMuonToiDa),
        soLanGiaHanToiDa: Number(policyForm.soLanGiaHanToiDa),
        soNgayGiaHanToiDa: Number(policyForm.soNgayGiaHanToiDa),
        donGiaPhatTre: fine,
        gioTuDongHuy: Number(policyForm.gioTuDongHuy),
      });
      setPolicyTarget(null);
      setFeedback({
        type: 'success',
        text: `Đã cập nhật chính sách mượn cho đối tượng "${
          BORROWER_TYPE_LABELS[policyTarget.loaiNguoiMuon] || policyTarget.loaiNguoiMuon
        }" (không hồi tố biên bản vi phạm cũ).`,
      });
      await loadAll();
    } catch (err) {
      setPolicyError(err.response?.data?.message || 'Cập nhật chính sách thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  const openConfigModal = (cfg) => {
    setConfigError('');
    setConfigForm({ giaTri: cfg.giaTri, moTa: cfg.moTa || '' });
    setConfigTarget(cfg);
  };

  const handleSaveConfig = async (e) => {
    e.preventDefault();
    if (!configTarget) return;
    setConfigError('');
    if (!configForm.giaTri.trim()) {
      setConfigError('Giá trị tham số không được để trống.');
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      await quanTriApi.updateConfig(configTarget.id, {
        giaTri: configForm.giaTri.trim(),
        moTa: configForm.moTa.trim() || null,
      });
      const code = configTarget.maThamSo;
      setConfigTarget(null);
      setFeedback({ type: 'success', text: `Đã cập nhật tham số hệ thống ${code}.` });
      await loadAll();
      window.dispatchEvent(new CustomEvent('ptit:config-updated'));
    } catch (err) {
      setConfigError(err.response?.data?.message || 'Cập nhật tham số thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-[19px] font-bold tracking-tight text-[#111827]">
            Quản lý khai báo &amp; cấu hình
          </h1>
          <p className="mt-0.5 text-[13px] text-[#6B7280]">
            Quản lý danh mục, mẫu thiết bị, hình ảnh, phòng kho, chính sách mượn và tham số vận hành.
          </p>
        </div>
        <button
          type="button"
          onClick={loadAll}
          className="inline-flex shrink-0 items-center gap-1.5 self-start whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-xs font-medium text-slate-700 transition hover:bg-slate-50 sm:self-auto"
        >
          <RefreshCw className="h-3.5 w-3.5" />
          Tải lại dữ liệu
        </button>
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

        {loading ? (
          <div className="flex h-48 items-center justify-center text-sm text-slate-500">
            <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
            Đang tải dữ liệu quản trị...
          </div>
        ) : activeTab === 'CATEGORIES_ROOMS' ? (
          <div className="grid grid-cols-1 gap-5 py-4 xl:grid-cols-2">
            {/* Categories Card */}
            <div className="overflow-hidden rounded border border-slate-200">
              <div className="flex items-center justify-between border-b border-slate-200 bg-slate-50 px-4 py-3">
                <h3 className="flex items-center gap-2 text-xs font-bold text-[#2E333A]">
                  <FolderTree className="h-4 w-4 text-[#C8102E]" />
                  Danh mục thiết bị ({categories.length})
                </h3>
                <button
                  type="button"
                  onClick={() => openCategoryModal('create')}
                  className="inline-flex items-center gap-1 rounded bg-[#2E333A] px-3 py-1 text-xs font-semibold text-white hover:bg-[#1E2228]"
                >
                  <Plus className="h-3.5 w-3.5" />
                  Thêm danh mục
                </button>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-slate-100 bg-white text-slate-500">
                    <tr>
                      <th className="px-4 py-2 font-semibold">Mã / Tên</th>
                      <th className="px-4 py-2 text-center font-semibold">Mẫu TB</th>
                      <th className="px-4 py-2 text-right font-semibold">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {categories.map((dm) => (
                      <tr key={dm.id} className="hover:bg-slate-50">
                        <td className="px-4 py-2.5">
                          <div className="font-semibold text-slate-900">{dm.tenDanhMuc}</div>
                          <div className="font-mono text-slate-400">{dm.maDanhMuc}</div>
                          {dm.moTa && <div className="text-[11px] text-slate-500">{dm.moTa}</div>}
                        </td>
                        <td className="px-3.5 py-2 text-center font-semibold text-[#2E333A]">
                          {dm.soMauThietBi}
                        </td>
                        <td className="px-3.5 py-2 text-right whitespace-nowrap">
                          <button
                            type="button"
                            onClick={() => openCategoryModal('edit', dm)}
                            className="mr-1.5 inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-2 py-1 text-slate-700 hover:bg-slate-50"
                          >
                            <Edit3 className="h-3 w-3" />
                            Sửa
                          </button>
                          <button
                            type="button"
                            onClick={() =>
                              setDeleteTarget({
                                type: 'category',
                                id: dm.id,
                                name: dm.tenDanhMuc,
                              })
                            }
                            className="inline-flex items-center gap-1 rounded border border-rose-200 bg-rose-50 px-2 py-1 font-semibold text-[#C8102E] hover:bg-rose-100"
                          >
                            <Trash2 className="h-3 w-3" />
                            Xóa
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            {/* Rooms Card */}
            <div className="overflow-hidden rounded border border-slate-200">
              <div className="flex items-center justify-between border-b border-slate-200 bg-slate-50 px-4 py-3">
                <h3 className="flex items-center gap-2 text-xs font-bold text-[#2E333A]">
                  <Building2 className="h-4 w-4 text-[#C8102E]" />
                  Phòng kho lưu trữ ({rooms.length})
                </h3>
                <button
                  type="button"
                  onClick={() => openRoomModal('create')}
                  className="inline-flex items-center gap-1 rounded bg-[#2E333A] px-3 py-1 text-xs font-semibold text-white hover:bg-[#1E2228]"
                >
                  <Plus className="h-3.5 w-3.5" />
                  Thêm phòng kho
                </button>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="border-b border-slate-100 bg-white text-slate-500">
                    <tr>
                      <th className="px-4 py-2 font-semibold">Phòng kho / Vị trí</th>
                      <th className="px-4 py-2 text-center font-semibold">Thiết bị</th>
                      <th className="px-4 py-2 text-right font-semibold">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {rooms.map((pk) => (
                      <tr key={pk.id} className="hover:bg-slate-50">
                        <td className="px-4 py-2.5">
                          <div className="font-semibold text-slate-900">
                            {pk.tenPhong}{' '}
                            <span className="font-mono font-normal text-slate-400">
                              ({pk.maPhong})
                            </span>
                          </div>
                          <div className="text-[11px] text-slate-500">{pk.viTri}</div>
                          {pk.tenNvPhuTrach && (
                            <div className="text-[11px] text-slate-400">
                              Phụ trách: {pk.tenNvPhuTrach}
                            </div>
                          )}
                        </td>
                        <td className="px-3.5 py-2 text-center font-semibold text-[#2E333A]">
                          {pk.soThietBi}
                        </td>
                        <td className="px-3.5 py-2 text-right whitespace-nowrap">
                          <button
                            type="button"
                            onClick={() => openRoomModal('edit', pk)}
                            className="mr-1.5 inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-2 py-1 text-slate-700 hover:bg-slate-50"
                          >
                            <Edit3 className="h-3 w-3" />
                            Sửa
                          </button>
                          <button
                            type="button"
                            onClick={() =>
                              setDeleteTarget({
                                type: 'room',
                                id: pk.id,
                                name: pk.tenPhong,
                              })
                            }
                            className="inline-flex items-center gap-1 rounded border border-rose-200 bg-rose-50 px-2 py-1 font-semibold text-[#C8102E] hover:bg-rose-100"
                          >
                            <Trash2 className="h-3 w-3" />
                            Xóa
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        ) : activeTab === 'MODELS' ? (
          <div className="space-y-4 p-5">
            <div className="flex flex-col gap-3 text-xs sm:flex-row sm:items-center sm:justify-between">
              <p className="max-w-xl text-slate-500">
                Hình ảnh và thông số khai báo ở <strong>Mẫu thiết bị</strong> được tự động dùng
                chung cho tất cả thiết bị thuộc mẫu đó trên trang Tra cứu &amp; Mượn.
              </p>
              <button
                type="button"
                onClick={() => openModelModal('create')}
                className="inline-flex shrink-0 items-center gap-1.5 self-start whitespace-nowrap rounded bg-[#2E333A] px-3.5 py-2 font-semibold text-white transition hover:bg-[#1E2228] sm:self-auto"
              >
                <Plus className="h-3.5 w-3.5" />
                Thêm mẫu thiết bị
              </button>
            </div>
            <div className="overflow-x-auto rounded border border-[#D8DCE3]">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-[#D8DCE3] bg-slate-50 text-slate-600">
                  <tr>
                    <th className="whitespace-nowrap px-3.5 py-2 font-semibold">Ảnh</th>
                    <th className="whitespace-nowrap px-3.5 py-2 font-semibold">Mã / Tên mẫu</th>
                    <th className="whitespace-nowrap px-3.5 py-2 font-semibold">
                      Danh mục &amp; Hãng
                    </th>
                    <th className="whitespace-nowrap px-3.5 py-2 font-semibold">Nguyên giá</th>
                    <th className="whitespace-nowrap px-3.5 py-2 text-center font-semibold">
                      Số thiết bị
                    </th>
                    <th className="whitespace-nowrap px-3.5 py-2 text-center font-semibold">
                      Thao tác
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {models.map((m) => (
                    <tr key={m.id} className="hover:bg-slate-50">
                      <td className="px-4 py-2.5">
                        {m.hinhAnhUrl ? (
                          <img
                            src={m.hinhAnhUrl}
                            alt={m.tenMauTb}
                            className="h-12 w-16 rounded border border-slate-200 bg-white object-contain p-0.5"
                          />
                        ) : (
                          <div className="flex h-12 w-16 items-center justify-center rounded border border-dashed border-slate-300 bg-slate-50 text-slate-400">
                            <ImageIcon className="h-4 w-4" />
                          </div>
                        )}
                      </td>
                      <td className="px-4 py-2.5">
                        <div className="font-semibold text-slate-900">{m.tenMauTb}</div>
                        <div className="font-mono text-slate-500">{m.maMauTb}</div>
                      </td>
                      <td className="px-3.5 py-2 text-slate-700">
                        <div>{m.tenDanhMuc}</div>
                        <div className="text-[11px] text-slate-500">
                          {m.hangSanXuat} · {m.model}
                        </div>
                      </td>
                      <td className="px-3.5 py-2 font-semibold text-slate-800 whitespace-nowrap">
                        {formatCurrencyVND(m.nguyenGiaMacDinh)}
                      </td>
                      <td className="px-3.5 py-2 text-center font-semibold text-[#2E333A]">
                        {m.soCaThe}
                      </td>
                      <td className="px-3.5 py-2 text-right whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => openModelModal('edit', m)}
                          className="mr-1.5 inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-2.5 py-1 text-slate-700 hover:bg-slate-50"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                          Sửa
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            setDeleteTarget({ type: 'model', id: m.id, name: m.tenMauTb })
                          }
                          className="inline-flex items-center gap-1 rounded border border-rose-200 bg-rose-50 px-2.5 py-1 font-semibold text-[#C8102E] hover:bg-rose-100"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          Xóa
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        ) : activeTab === 'POLICIES_CONFIG' ? (
          <div className="space-y-6 p-5 text-xs">
            <div className="flex items-start gap-2 rounded border border-sky-200 bg-sky-50 p-3 text-sky-900">
              <Info className="mt-0.5 h-4 w-4 shrink-0 text-sky-700" />
              <span>
                Chỉ tài khoản Quản trị viên mới được phép thay đổi chính sách mượn. Đơn giá phạt
                mới chỉ áp dụng cho các biên bản phát sinh sau thời điểm cập nhật.
              </span>
            </div>

            {/* Policies */}
            <div className="space-y-2.5">
              <h3 className="text-sm font-semibold text-[#1D2126]">
                Chính sách mượn theo đối tượng
              </h3>
              <div className="overflow-x-auto rounded border border-slate-200">
                <table className="w-full text-left">
                  <thead className="border-b border-[#D8DCE3] bg-slate-50 text-slate-600">
                    <tr>
                      <th className="whitespace-nowrap px-3.5 py-2.5 font-semibold">Đối tượng</th>
                      <th className="whitespace-nowrap px-3.5 py-2.5 font-semibold">SL tối đa</th>
                      <th className="whitespace-nowrap px-3.5 py-2.5 font-semibold">Ngày mượn</th>
                      <th className="whitespace-nowrap px-3.5 py-2.5 font-semibold">Gia hạn</th>
                      <th className="whitespace-nowrap px-3.5 py-2.5 font-semibold">
                        Phạt trễ / ngày
                      </th>
                      <th className="whitespace-nowrap px-3.5 py-2.5 font-semibold">Tự hủy</th>
                      <th className="whitespace-nowrap px-3.5 py-2.5 text-right font-semibold">
                        Thao tác
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {policies.map((cs) => (
                      <tr key={cs.id} className="hover:bg-slate-50">
                        <td className="whitespace-nowrap px-3.5 py-3 font-semibold text-[#1D2126]">
                          {BORROWER_TYPE_LABELS[cs.loaiNguoiMuon] || cs.loaiNguoiMuon}
                        </td>
                        <td className="tabular-nums whitespace-nowrap px-3.5 py-3">
                          {cs.soTbToiDa} máy
                        </td>
                        <td className="tabular-nums whitespace-nowrap px-3.5 py-3">
                          {cs.soNgayMuonToiDa} ngày
                        </td>
                        <td className="tabular-nums whitespace-nowrap px-3.5 py-3">
                          {cs.soLanGiaHanToiDa} lần · {cs.soNgayGiaHanToiDa} ngày
                        </td>
                        <td className="tabular-nums whitespace-nowrap px-3.5 py-3 font-semibold text-[#C8102E]">
                          {formatCurrencyVND(cs.donGiaPhatTre)}
                        </td>
                        <td className="tabular-nums whitespace-nowrap px-3.5 py-3">
                          {cs.gioTuDongHuy} giờ
                        </td>
                        <td className="whitespace-nowrap px-3.5 py-3 text-right">
                          <button
                            type="button"
                            onClick={() => openPolicyModal(cs)}
                            className="inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-2.5 py-1 font-medium text-slate-700 hover:bg-slate-50"
                          >
                            <Edit3 className="h-3.5 w-3.5" />
                            Sửa
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            {/* Configs */}
            <div className="space-y-2.5">
              <h3 className="text-sm font-semibold text-[#1D2126]">Tham số vận hành hệ thống</h3>
              <div className="overflow-x-auto rounded border border-slate-200">
                <table className="w-full text-left">
                  <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
                    <tr>
                      <th className="px-3.5 py-2 font-semibold">Mã tham số</th>
                      <th className="px-3.5 py-2 font-semibold">Tên &amp; Mô tả</th>
                      <th className="px-3.5 py-2 font-semibold">Giá trị</th>
                      <th className="px-3.5 py-2 font-semibold">Cập nhật</th>
                      <th className="px-3.5 py-2 text-right font-semibold">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {configs.map((c) => (
                      <tr key={c.id} className="hover:bg-slate-50">
                        <td className="px-3.5 py-2 font-mono font-semibold text-[#2E333A]">
                          {c.maThamSo}
                        </td>
                        <td className="px-4 py-3">
                          <div className="font-medium text-slate-900">{c.tenThamSo}</div>
                          {c.moTa && <div className="text-[11px] text-slate-500">{c.moTa}</div>}
                        </td>
                        <td className="px-3.5 py-2 font-semibold text-[#C8102E] whitespace-nowrap">
                          {c.giaTri} {c.donViTinh ? `(${c.donViTinh})` : ''}
                        </td>
                        <td className="px-3.5 py-2 text-[11px] text-slate-500">
                          <div>{formatDateTimeVN(c.ngayCapNhat)}</div>
                          <div>{c.tenNvCapNhat || '—'}</div>
                        </td>
                        <td className="px-3.5 py-2 text-right">
                          <button
                            type="button"
                            onClick={() => openConfigModal(c)}
                            className="inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-2.5 py-1 font-medium text-slate-700 hover:bg-slate-50"
                          >
                            <Edit3 className="h-3.5 w-3.5" />
                            Sửa
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        ) : null}
      </div>

      {/* Category Modal */}
      {catModal && (
        <ModalShell
          title={catModal.mode === 'create' ? 'Thêm danh mục thiết bị' : 'Cập nhật danh mục'}
          onClose={() => setCatModal(null)}
        >
          <form onSubmit={handleSaveCategory}>
            <div className="space-y-3 p-5 text-xs">
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Mã danh mục *</label>
                <input
                  type="text"
                  maxLength={20}
                  value={catForm.maDanhMuc}
                  onChange={(e) => setCatForm((p) => ({ ...p, maDanhMuc: e.target.value }))}
                  placeholder="Ví dụ: DM_CAM"
                  className="w-full rounded border border-slate-300 px-3 py-1.5 font-mono"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Tên danh mục *</label>
                <input
                  type="text"
                  maxLength={100}
                  value={catForm.tenDanhMuc}
                  onChange={(e) => setCatForm((p) => ({ ...p, tenDanhMuc: e.target.value }))}
                  placeholder="Ví dụ: Máy ảnh & Quay phim"
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Mô tả</label>
                <textarea
                  rows={2}
                  maxLength={500}
                  value={catForm.moTa}
                  onChange={(e) => setCatForm((p) => ({ ...p, moTa: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-2"
                />
              </div>
              {catError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {catError}
                </div>
              )}
            </div>
            <ModalFooter onCancel={() => setCatModal(null)} submitting={submitting} />
          </form>
        </ModalShell>
      )}

      {/* Room Modal */}
      {roomModal && (
        <ModalShell
          title={roomModal.mode === 'create' ? 'Thêm phòng kho lưu trữ' : 'Cập nhật phòng kho'}
          onClose={() => setRoomModal(null)}
        >
          <form onSubmit={handleSaveRoom}>
            <div className="space-y-3 p-5 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">Mã phòng *</label>
                  <input
                    type="text"
                    maxLength={20}
                    value={roomForm.maPhong}
                    onChange={(e) => setRoomForm((p) => ({ ...p, maPhong: e.target.value }))}
                    placeholder="Ví dụ: KHO_C3"
                    className="w-full rounded border border-slate-300 px-3 py-1.5 font-mono"
                  />
                </div>
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">
                    Nhân viên phụ trách
                  </label>
                  <select
                    value={roomForm.nvPhuTrachId}
                    onChange={(e) => setRoomForm((p) => ({ ...p, nvPhuTrachId: e.target.value }))}
                    className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5"
                  >
                    <option value="">-- Chưa phân công --</option>
                    {staffOptions.map((st) => (
                      <option key={st.nguoiDungId} value={st.nguoiDungId}>
                        {st.hoTen} ({st.maNguoiDung})
                      </option>
                    ))}
                  </select>
                </div>
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Tên phòng kho *</label>
                <input
                  type="text"
                  maxLength={100}
                  value={roomForm.tenPhong}
                  onChange={(e) => setRoomForm((p) => ({ ...p, tenPhong: e.target.value }))}
                  placeholder="Ví dụ: Kho Truyền thông C3"
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Vị trí *</label>
                <input
                  type="text"
                  maxLength={150}
                  value={roomForm.viTri}
                  onChange={(e) => setRoomForm((p) => ({ ...p, viTri: e.target.value }))}
                  placeholder="Ví dụ: Tầng 3 - Tòa C"
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Mô tả</label>
                <textarea
                  rows={2}
                  maxLength={255}
                  value={roomForm.moTa}
                  onChange={(e) => setRoomForm((p) => ({ ...p, moTa: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-2"
                />
              </div>
              {roomError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {roomError}
                </div>
              )}
            </div>
            <ModalFooter onCancel={() => setRoomModal(null)} submitting={submitting} />
          </form>
        </ModalShell>
      )}

      {/* Model Modal + Image Upload */}
      {modelModal && (
        <ModalShell
          title={
            modelModal.mode === 'create'
              ? 'Thêm mẫu thiết bị & Hình ảnh'
              : `Cập nhật mẫu ${modelModal.item?.maMauTb}`
          }
          onClose={() => setModelModal(null)}
          wide
        >
          <form onSubmit={handleSaveModel}>
            <div className="max-h-[72vh] space-y-3 overflow-y-auto p-5 text-xs">
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">Mã mẫu TB *</label>
                  <input
                    type="text"
                    maxLength={20}
                    value={modelForm.maMauTb}
                    onChange={(e) => setModelForm((p) => ({ ...p, maMauTb: e.target.value }))}
                    placeholder="Ví dụ: MTB_SONY_A6400"
                    className="w-full rounded border border-slate-300 px-3 py-1.5 font-mono"
                  />
                </div>
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">Danh mục *</label>
                  <select
                    value={modelForm.danhMucId}
                    onChange={(e) => setModelForm((p) => ({ ...p, danhMucId: e.target.value }))}
                    className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5"
                  >
                    {categories.map((dm) => (
                      <option key={dm.id} value={dm.id}>
                        {dm.tenDanhMuc}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="sm:col-span-2">
                  <label className="mb-1 block font-semibold text-slate-700">
                    Tên mẫu thiết bị *
                  </label>
                  <input
                    type="text"
                    maxLength={150}
                    value={modelForm.tenMauTb}
                    onChange={(e) => setModelForm((p) => ({ ...p, tenMauTb: e.target.value }))}
                    placeholder="Ví dụ: Máy ảnh Sony Alpha A6400"
                    className="w-full rounded border border-slate-300 px-3 py-1.5"
                  />
                </div>
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">Hãng sản xuất *</label>
                  <input
                    type="text"
                    maxLength={100}
                    value={modelForm.hangSanXuat}
                    onChange={(e) => setModelForm((p) => ({ ...p, hangSanXuat: e.target.value }))}
                    placeholder="Ví dụ: Sony"
                    className="w-full rounded border border-slate-300 px-3 py-1.5"
                  />
                </div>
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">Model *</label>
                  <input
                    type="text"
                    maxLength={100}
                    value={modelForm.model}
                    onChange={(e) => setModelForm((p) => ({ ...p, model: e.target.value }))}
                    placeholder="Ví dụ: ILCE-6400"
                    className="w-full rounded border border-slate-300 px-3 py-1.5"
                  />
                </div>
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">
                    Nguyên giá mặc định (VNĐ) *
                  </label>
                  <input
                    type="number"
                    min={0}
                    step={1000}
                    value={modelForm.nguyenGiaMacDinh}
                    onChange={(e) =>
                      setModelForm((p) => ({ ...p, nguyenGiaMacDinh: e.target.value }))
                    }
                    className="w-full rounded border border-slate-300 px-3 py-1.5"
                  />
                </div>
                <div>
                  <label className="mb-1 block font-semibold text-slate-700">
                    Phụ kiện kèm theo
                  </label>
                  <input
                    type="text"
                    maxLength={500}
                    value={modelForm.phuKienKemTheo}
                    onChange={(e) =>
                      setModelForm((p) => ({ ...p, phuKienKemTheo: e.target.value }))
                    }
                    placeholder="Pin, Sạc, Dây đeo..."
                    className="w-full rounded border border-slate-300 px-3 py-1.5"
                  />
                </div>
                <div className="sm:col-span-2">
                  <label className="mb-1 block font-semibold text-slate-700">
                    Thông số kỹ thuật
                  </label>
                  <textarea
                    rows={2}
                    maxLength={1000}
                    value={modelForm.thongSoKyThuat}
                    onChange={(e) =>
                      setModelForm((p) => ({ ...p, thongSoKyThuat: e.target.value }))
                    }
                    className="w-full rounded border border-slate-300 px-3 py-2"
                  />
                </div>

                {/* Image Upload & Preview */}
                <div className="space-y-2 rounded border border-slate-200 bg-slate-50 p-3 sm:col-span-2">
                  <div className="font-semibold text-[#2E333A]">Hình ảnh mẫu thiết bị</div>
                  <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
                    {modelForm.hinhAnhUrl ? (
                      <img
                        src={modelForm.hinhAnhUrl}
                        alt="Xem trước mẫu thiết bị"
                        className="h-24 w-32 shrink-0 rounded border border-slate-200 bg-white object-contain p-1"
                      />
                    ) : (
                      <div className="flex h-24 w-32 shrink-0 items-center justify-center rounded border border-dashed border-slate-300 bg-white text-slate-400">
                        <ImageIcon className="h-6 w-6" />
                      </div>
                    )}
                    <div className="flex-1 space-y-2">
                      <label className="inline-flex cursor-pointer items-center gap-1.5 rounded border border-[#2E333A] bg-white px-3 py-1.5 font-semibold text-[#2E333A] hover:bg-slate-100">
                        {uploadingImg ? (
                          <Loader2 className="h-3.5 w-3.5 animate-spin" />
                        ) : (
                          <Upload className="h-3.5 w-3.5" />
                        )}
                        {uploadingImg ? 'Đang tải ảnh lên...' : 'Chọn ảnh từ máy tính (PNG/JPG/WebP)'}
                        <input
                          type="file"
                          accept="image/png,image/jpeg,image/webp"
                          onChange={handleUploadImageFile}
                          className="hidden"
                        />
                      </label>
                      <input
                        type="text"
                        maxLength={255}
                        value={modelForm.hinhAnhUrl}
                        onChange={(e) =>
                          setModelForm((p) => ({ ...p, hinhAnhUrl: e.target.value }))
                        }
                        placeholder="Hoặc dán đường dẫn ảnh (/images/... hoặc https://...)"
                        className="w-full rounded border border-slate-300 bg-white px-3 py-1.5 font-mono text-[11px]"
                      />
                    </div>
                  </div>
                </div>
              </div>

              {modelError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {modelError}
                </div>
              )}
            </div>
            <ModalFooter onCancel={() => setModelModal(null)} submitting={submitting || uploadingImg} />
          </form>
        </ModalShell>
      )}

      {/* Policy Modal */}
      {policyTarget && (
        <ModalShell
          title={`Cập nhật chính sách — ${
            BORROWER_TYPE_LABELS[policyTarget.loaiNguoiMuon] || policyTarget.loaiNguoiMuon
          }`}
          onClose={() => setPolicyTarget(null)}
        >
          <form onSubmit={handleSavePolicy}>
            <div className="grid grid-cols-2 gap-3 p-5 text-xs">
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Số TB tối đa *</label>
                <input
                  type="number"
                  min={1}
                  value={policyForm.soTbToiDa}
                  onChange={(e) => setPolicyForm((p) => ({ ...p, soTbToiDa: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Số ngày mượn tối đa *
                </label>
                <input
                  type="number"
                  min={1}
                  value={policyForm.soNgayMuonToiDa}
                  onChange={(e) =>
                    setPolicyForm((p) => ({ ...p, soNgayMuonToiDa: e.target.value }))
                  }
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Số lần gia hạn tối đa *
                </label>
                <input
                  type="number"
                  min={0}
                  value={policyForm.soLanGiaHanToiDa}
                  onChange={(e) =>
                    setPolicyForm((p) => ({ ...p, soLanGiaHanToiDa: e.target.value }))
                  }
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Ngày gia hạn tối đa / lần *
                </label>
                <input
                  type="number"
                  min={0}
                  value={policyForm.soNgayGiaHanToiDa}
                  onChange={(e) =>
                    setPolicyForm((p) => ({ ...p, soNgayGiaHanToiDa: e.target.value }))
                  }
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Đơn giá phạt trễ (VNĐ/ngày) *
                </label>
                <input
                  type="number"
                  min={0}
                  step={1000}
                  value={policyForm.donGiaPhatTre}
                  onChange={(e) => setPolicyForm((p) => ({ ...p, donGiaPhatTre: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">
                  Số giờ giữ chỗ từ lúc hẹn nhận *
                </label>
                <input
                  type="number"
                  min={1}
                  value={policyForm.gioTuDongHuy}
                  onChange={(e) => setPolicyForm((p) => ({ ...p, gioTuDongHuy: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-1.5"
                />
              </div>
              {policyError && (
                <div className="col-span-2 rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {policyError}
                </div>
              )}
            </div>
            <ModalFooter onCancel={() => setPolicyTarget(null)} submitting={submitting} />
          </form>
        </ModalShell>
      )}

      {/* Config Modal */}
      {configTarget && (
        <ModalShell
          title={`Cập nhật tham số ${configTarget.maThamSo}`}
          onClose={() => setConfigTarget(null)}
        >
          <form onSubmit={handleSaveConfig}>
            <div className="space-y-3 p-5 text-xs">
              <div className="font-medium text-slate-700">
                {configTarget.tenThamSo}{' '}
                {configTarget.donViTinh ? `(${configTarget.donViTinh})` : ''}
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Giá trị *</label>
                <input
                  type="text"
                  maxLength={100}
                  value={configForm.giaTri}
                  onChange={(e) => setConfigForm((p) => ({ ...p, giaTri: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-1.5 font-mono"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-slate-700">Mô tả</label>
                <textarea
                  rows={2}
                  maxLength={255}
                  value={configForm.moTa}
                  onChange={(e) => setConfigForm((p) => ({ ...p, moTa: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-2"
                />
              </div>
              {configError && (
                <div className="rounded border border-rose-200 bg-rose-50 p-2.5 text-rose-800">
                  {configError}
                </div>
              )}
            </div>
            <ModalFooter onCancel={() => setConfigTarget(null)} submitting={submitting} />
          </form>
        </ModalShell>
      )}

      {/* Delete Confirm Modal */}
      {deleteTarget && (
        <ModalShell title="Xác nhận xóa dữ liệu" onClose={() => setDeleteTarget(null)}>
          <div className="p-5 text-xs text-slate-600">
            Bạn có chắc chắn muốn xóa <strong>{deleteTarget.name}</strong>? Hệ thống sẽ tự động chặn
            nếu vẫn còn dữ liệu liên kết ràng buộc khóa ngoại.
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
              onClick={handleConfirmDelete}
              className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A50D26] disabled:opacity-60"
            >
              {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              Xác nhận
            </button>
          </div>
        </ModalShell>
      )}
    </div>
  );
}

function ModalFooter({ onCancel, submitting }) {
  return (
    <div className="flex justify-end gap-2 border-t border-slate-100 px-5 py-3">
      <button
        type="button"
        onClick={onCancel}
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
  );
}
