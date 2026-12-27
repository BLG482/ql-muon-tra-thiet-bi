import { useEffect, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  Download,
  Edit3,
  FileSpreadsheet,
  KeyRound,
  Loader2,
  Lock,
  Plus,
  RotateCcw,
  Search,
  Trash2,
  Unlock,
  Upload,
} from 'lucide-react';
import { quanTriApi } from '../../api/quanTriApi';
import { useAuth } from '../../context/AuthContext';
import {
  BORROWER_TYPE_LABELS,
  ROLE_BADGE_STYLES,
  ROLE_LABELS,
  ROLES,
} from '../../utils/constants';
import { formatDateTimeVN } from '../../utils/formatters';
import ModalShell from '../../components/common/ModalShell';

const INITIAL_USER_FORM = {
  maNguoiDung: '',
  tenDangNhap: '',
  hoTen: '',
  email: '',
  soDienThoai: '',
  donViKhoa: '',
  vaiTro: ROLES.BORROWER,
  loaiNguoiMuon: 'SinhVien',
  matKhau: '',
  batBuocDoiMatKhau: true,
};

export default function AccountManagementTab({ onGlobalFeedback }) {
  const { user: currentUser } = useAuth();

  const [accounts, setAccounts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const [keyword, setKeyword] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [includeDeleted, setIncludeDeleted] = useState(false);

  // Create / Edit modal
  const [userModal, setUserModal] = useState(null); // { mode: 'create'|'edit', item }
  const [userForm, setUserForm] = useState(INITIAL_USER_FORM);
  const [userError, setUserError] = useState('');

  // Reset Password modal
  const [resetTarget, setResetTarget] = useState(null);
  const [resetForm, setResetForm] = useState({ matKhauMoi: '', batBuocDoiMatKhau: true });
  const [resetError, setResetError] = useState('');

  // Confirm Lock/Unlock/SoftDelete/Restore modal
  const [confirmAction, setConfirmAction] = useState(null); // { type, item }

  // Import Excel modal
  const [importOpen, setImportOpen] = useState(false);
  const [importFile, setImportFile] = useState(null);
  const [importing, setImporting] = useState(false);
  const [importError, setImportError] = useState('');
  const [importResult, setImportResult] = useState(null);

  const loadAccounts = async (overrides = {}) => {
    setLoading(true);
    try {
      const kw = overrides.keyword ?? appliedKeyword;
      const vt = overrides.vaiTro ?? roleFilter;
      const st = overrides.trangThai ?? statusFilter;
      const del = overrides.includeDeleted ?? includeDeleted;

      const params = { includeDeleted: del };
      if (kw.trim()) params.keyword = kw.trim();
      if (vt) params.vaiTro = vt;
      if (st === 'ACTIVE') params.trangThai = true;
      if (st === 'LOCKED') params.trangThai = false;

      const res = await quanTriApi.getUsers(params);
      setAccounts(res.data || []);
    } catch (err) {
      onGlobalFeedback?.({
        type: 'error',
        text: err.response?.data?.message || 'Không tải được danh sách tài khoản.',
      });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAccounts();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleFilterSubmit = (e) => {
    e.preventDefault();
    setAppliedKeyword(keyword);
    loadAccounts({ keyword });
  };

  const openCreateModal = () => {
    setUserForm(INITIAL_USER_FORM);
    setUserError('');
    setUserModal({ mode: 'create', item: null });
  };

  const openEditModal = (item) => {
    setUserForm({
      maNguoiDung: item.maNguoiDung || '',
      tenDangNhap: item.tenDangNhap || '',
      hoTen: item.hoTen || '',
      email: item.email || '',
      soDienThoai: item.soDienThoai || '',
      donViKhoa: item.donViKhoa || '',
      vaiTro: item.vaiTro || ROLES.BORROWER,
      loaiNguoiMuon: item.loaiNguoiMuon || 'SinhVien',
      matKhau: '',
      batBuocDoiMatKhau: false,
    });
    setUserError('');
    setUserModal({ mode: 'edit', item });
  };

  const validateUserForm = (isCreate) => {
    const code = userForm.maNguoiDung.trim();
    const username = userForm.tenDangNhap.trim();
    const name = userForm.hoTen.trim();
    const email = userForm.email.trim();
    const phone = userForm.soDienThoai.trim();

    if (!/^[A-Za-z0-9_-]{2,20}$/.test(code)) {
      return 'Mã người dùng gồm 2–20 ký tự chữ, số, dấu _ hoặc -.';
    }
    if (isCreate && !/^[A-Za-z0-9._-]{3,50}$/.test(username)) {
      return 'Tên đăng nhập gồm 3–50 ký tự chữ, số, dấu ., _ hoặc -.';
    }
    if (name.length < 2 || name.length > 100) {
      return 'Họ và tên phải từ 2 đến 100 ký tự.';
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return 'Email không đúng định dạng.';
    }
    if (!/^0\d{9}$/.test(phone)) {
      return 'Số điện thoại phải gồm đúng 10 chữ số bắt đầu bằng 0.';
    }
    if (userForm.vaiTro === ROLES.BORROWER && !userForm.loaiNguoiMuon) {
      return 'Vui lòng chọn đối tượng người mượn.';
    }
    if (isCreate && userForm.matKhau.trim()) {
      const pwd = userForm.matKhau.trim();
      if (pwd.length < 8 || !/[A-Za-z]/.test(pwd) || !/\d/.test(pwd)) {
        return 'Mật khẩu khởi tạo tối thiểu 8 ký tự, gồm ít nhất 1 chữ cái và 1 chữ số.';
      }
    }
    return '';
  };

  const handleSaveUser = async (e) => {
    e.preventDefault();
    const isCreate = userModal?.mode === 'create';
    const errMsg = validateUserForm(isCreate);
    if (errMsg) {
      setUserError(errMsg);
      return;
    }

    setSubmitting(true);
    setUserError('');
    try {
      if (isCreate) {
        await quanTriApi.createUser({
          maNguoiDung: userForm.maNguoiDung.trim(),
          tenDangNhap: userForm.tenDangNhap.trim(),
          hoTen: userForm.hoTen.trim(),
          email: userForm.email.trim(),
          soDienThoai: userForm.soDienThoai.trim(),
          donViKhoa: userForm.donViKhoa.trim() || null,
          vaiTro: userForm.vaiTro,
          loaiNguoiMuon: userForm.vaiTro === ROLES.BORROWER ? userForm.loaiNguoiMuon : null,
          matKhau: userForm.matKhau.trim() || null,
          batBuocDoiMatKhau: Boolean(userForm.batBuocDoiMatKhau),
        });
        onGlobalFeedback?.({
          type: 'success',
          text: `Đã tạo tài khoản "${userForm.tenDangNhap.trim()}" thành công.`,
        });
      } else {
        await quanTriApi.updateUser(userModal.item.id, {
          maNguoiDung: userForm.maNguoiDung.trim(),
          hoTen: userForm.hoTen.trim(),
          email: userForm.email.trim(),
          soDienThoai: userForm.soDienThoai.trim(),
          donViKhoa: userForm.donViKhoa.trim() || null,
          vaiTro: userForm.vaiTro,
          loaiNguoiMuon: userForm.vaiTro === ROLES.BORROWER ? userForm.loaiNguoiMuon : null,
        });
        onGlobalFeedback?.({
          type: 'success',
          text: `Đã cập nhật tài khoản "${userModal.item.tenDangNhap}".`,
        });
      }
      setUserModal(null);
      await loadAccounts();
    } catch (err) {
      setUserError(err.response?.data?.message || 'Lưu thông tin tài khoản thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    if (!resetTarget) return;
    const pwd = resetForm.matKhauMoi.trim();
    if (pwd && (pwd.length < 8 || !/[A-Za-z]/.test(pwd) || !/\d/.test(pwd))) {
      setResetError('Mật khẩu mới tối thiểu 8 ký tự, gồm ít nhất 1 chữ cái và 1 chữ số.');
      return;
    }

    setSubmitting(true);
    setResetError('');
    try {
      await quanTriApi.resetUserPassword(resetTarget.id, {
        matKhauMoi: pwd || null,
        batBuocDoiMatKhau: Boolean(resetForm.batBuocDoiMatKhau),
      });
      onGlobalFeedback?.({
        type: 'success',
        text: `Đã đặt lại mật khẩu cho "${resetTarget.tenDangNhap}"${
          pwd ? '.' : ' (mặc định: Password@123).'
        }`,
      });
      setResetTarget(null);
      await loadAccounts();
    } catch (err) {
      setResetError(err.response?.data?.message || 'Đặt lại mật khẩu thất bại.');
    } finally {
      setSubmitting(false);
    }
  };

  const executeConfirmAction = async () => {
    if (!confirmAction) return;
    const { type, item } = confirmAction;
    setSubmitting(true);
    try {
      if (type === 'lock') {
        await quanTriApi.toggleUserStatus(item.id, false);
        onGlobalFeedback?.({ type: 'success', text: `Đã khóa tài khoản "${item.tenDangNhap}".` });
      } else if (type === 'unlock') {
        await quanTriApi.toggleUserStatus(item.id, true);
        onGlobalFeedback?.({
          type: 'success',
          text: `Đã mở khóa tài khoản "${item.tenDangNhap}".`,
        });
      } else if (type === 'delete') {
        await quanTriApi.deleteUser(item.id);
        onGlobalFeedback?.({
          type: 'success',
          text: `Đã xóa mềm tài khoản "${item.tenDangNhap}".`,
        });
      } else if (type === 'restore') {
        await quanTriApi.restoreUser(item.id);
        onGlobalFeedback?.({
          type: 'success',
          text: `Đã khôi phục tài khoản "${item.tenDangNhap}".`,
        });
      }
      setConfirmAction(null);
      await loadAccounts();
    } catch (err) {
      setConfirmAction(null);
      onGlobalFeedback?.({
        type: 'error',
        text: err.response?.data?.message || 'Thao tác tài khoản thất bại.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const handleDownloadTemplate = async () => {
    try {
      const blob = await quanTriApi.downloadUserTemplate();
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'mau_import_nguoi_muon_ptit.xlsx';
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
    } catch {
      onGlobalFeedback?.({ type: 'error', text: 'Không tải được file mẫu Excel.' });
    }
  };

  const handleImportSubmit = async (e) => {
    e.preventDefault();
    if (!importFile) {
      setImportError('Vui lòng chọn file Excel (.xlsx).');
      return;
    }
    setImporting(true);
    setImportError('');
    try {
      const res = await quanTriApi.importUsersExcel(importFile);
      setImportResult(res.data);
      onGlobalFeedback?.({
        type: res.data?.thanhCong > 0 ? 'success' : 'error',
        text: res.message || 'Đã xử lý import Excel.',
      });
      await loadAccounts();
    } catch (err) {
      setImportError(err.response?.data?.message || 'Import Excel thất bại.');
    } finally {
      setImporting(false);
    }
  };

  return (
    <div className="space-y-4 p-4 text-xs">
      {/* Toolbar & Actions */}
      <div className="flex flex-col gap-2.5 lg:flex-row lg:items-center lg:justify-between">
        <form onSubmit={handleFilterSubmit} className="flex flex-wrap items-center gap-2">
          <div className="relative min-w-[200px] flex-1 sm:w-56 sm:flex-none">
            <Search className="pointer-events-none absolute top-2 left-2.5 h-3.5 w-3.5 text-neutral-400" />
            <input
              type="text"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Tìm mã, tên, email, SĐT..."
              className="w-full rounded border border-[#D8DCE3] bg-white py-1.5 pr-2.5 pl-8 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
            />
          </div>
          <select
            value={roleFilter}
            onChange={(e) => {
              const v = e.target.value;
              setRoleFilter(v);
              loadAccounts({ vaiTro: v });
            }}
            className="rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
          >
            <option value="">Mọi vai trò</option>
            <option value={ROLES.ADMIN}>Quản trị viên</option>
            <option value={ROLES.STAFF}>Nhân viên QL</option>
            <option value={ROLES.BORROWER}>Người mượn</option>
          </select>
          <select
            value={statusFilter}
            onChange={(e) => {
              const v = e.target.value;
              setStatusFilter(v);
              loadAccounts({ trangThai: v });
            }}
            className="rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 text-xs text-[#1D2126] focus:border-[#C8102E] focus:outline-none"
          >
            <option value="">Mọi trạng thái</option>
            <option value="ACTIVE">Đang hoạt động</option>
            <option value="LOCKED">Đang khóa</option>
          </select>
          <label className="flex cursor-pointer items-center gap-1.5 whitespace-nowrap text-[#5C6370]">
            <input
              type="checkbox"
              checked={includeDeleted}
              onChange={(e) => {
                const checked = e.target.checked;
                setIncludeDeleted(checked);
                loadAccounts({ includeDeleted: checked });
              }}
              className="rounded-sm border-[#D8DCE3] accent-[#C8102E]"
            />
            Hiện đã xóa mềm
          </label>
          <button
            type="submit"
            className="rounded border border-[#D8DCE3] bg-white px-3 py-1.5 font-medium text-[#1D2126] hover:bg-neutral-50"
          >
            Lọc
          </button>
        </form>

        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={handleDownloadTemplate}
            className="inline-flex items-center gap-1 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 font-medium text-[#1D2126] hover:bg-neutral-50"
          >
            <Download className="h-3.5 w-3.5 text-[#5C6370]" />
            Tải mẫu Excel
          </button>
          <button
            type="button"
            onClick={() => {
              setImportFile(null);
              setImportError('');
              setImportResult(null);
              setImportOpen(true);
            }}
            className="inline-flex items-center gap-1 whitespace-nowrap rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 font-medium text-[#1D2126] hover:bg-neutral-50"
          >
            <FileSpreadsheet className="h-3.5 w-3.5 text-emerald-700" />
            Import Excel
          </button>
          <button
            type="button"
            onClick={openCreateModal}
            className="inline-flex items-center gap-1.5 whitespace-nowrap rounded bg-[#2E333A] px-3 py-1.5 font-semibold text-white hover:bg-[#1E2228]"
          >
            <Plus className="h-3.5 w-3.5" />
            Thêm tài khoản
          </button>
        </div>
      </div>

      {/* Table */}
      {loading ? (
        <div className="flex h-36 items-center justify-center rounded border border-[#D8DCE3] text-[#5C6370]">
          <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
          Đang tải danh sách tài khoản...
        </div>
      ) : accounts.length === 0 ? (
        <div className="rounded border border-dashed border-[#D8DCE3] p-8 text-center text-[#5C6370]">
          Không có tài khoản nào phù hợp với điều kiện lọc.
        </div>
      ) : (
        <div className="overflow-x-auto rounded border border-[#D8DCE3]">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-[#D8DCE3] bg-[#F6F7F8] text-[#5C6370]">
              <tr>
                <th className="whitespace-nowrap px-3 py-2 font-semibold">Người dùng</th>
                <th className="hidden whitespace-nowrap px-3 py-2 font-semibold xl:table-cell">
                  Liên hệ &amp; Đơn vị
                </th>
                <th className="whitespace-nowrap px-3 py-2 font-semibold">Vai trò</th>
                <th className="whitespace-nowrap px-3 py-2 font-semibold">Trạng thái</th>
                <th className="whitespace-nowrap px-3 py-2 text-right font-semibold">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E8EBF0]">
              {accounts.map((acc) => {
                const isSelf =
                  currentUser?.tenDangNhap &&
                  acc.tenDangNhap?.toLowerCase() === currentUser.tenDangNhap.toLowerCase();
                const isTempLocked =
                  acc.thoiGianKhoaDen && new Date(acc.thoiGianKhoaDen) > new Date();

                return (
                  <tr
                    key={acc.id}
                    className={acc.daXoa ? 'bg-neutral-50 opacity-75' : 'hover:bg-[#F9FAFB]'}
                  >
                    <td className="px-3 py-2 align-top">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="font-semibold text-[#1D2126]">{acc.hoTen}</span>
                        {isSelf && (
                          <span className="rounded-sm border border-[#FECDD3] bg-[#FFF1F2] px-1.5 py-0.5 text-[10px] font-semibold text-[#A30D25]">
                            Bạn
                          </span>
                        )}
                      </div>
                      <div className="mt-0.5 font-mono text-[11px] text-[#5C6370]">
                        {acc.maNguoiDung} · @{acc.tenDangNhap}
                      </div>
                      <div className="mt-0.5 text-[11px] text-neutral-500 xl:hidden">
                        {acc.email} · {acc.soDienThoai}
                      </div>
                    </td>
                    <td className="hidden px-3 py-2 align-top xl:table-cell">
                      <div className="text-[#1D2126]">{acc.email}</div>
                      <div className="tabular-nums text-[11px] text-[#5C6370]">
                        {acc.soDienThoai}
                        {acc.donViKhoa ? ` · ${acc.donViKhoa}` : ''}
                      </div>
                    </td>
                    <td className="whitespace-nowrap px-3 py-2 align-top">
                      <span
                        className={`inline-flex rounded-sm px-2 py-0.5 text-[11px] font-medium ${
                          ROLE_BADGE_STYLES[acc.vaiTro] || 'bg-neutral-100 text-neutral-700'
                        }`}
                      >
                        {ROLE_LABELS[acc.vaiTro] || acc.vaiTro}
                      </span>
                      {acc.loaiNguoiMuon && (
                        <div className="mt-1 text-[11px] text-[#5C6370]">
                          {BORROWER_TYPE_LABELS[acc.loaiNguoiMuon] || acc.loaiNguoiMuon}
                        </div>
                      )}
                    </td>
                    <td className="px-3 py-2 align-top">
                      <div className="flex flex-col items-start gap-1">
                        {acc.daXoa ? (
                          <span className="whitespace-nowrap rounded-sm bg-[#262A30] px-2 py-0.5 text-[10.5px] font-medium text-white">
                            Đã xóa mềm
                          </span>
                        ) : acc.trangThai ? (
                          <span className="whitespace-nowrap rounded-sm border border-emerald-200 bg-emerald-50 px-2 py-0.5 text-[10.5px] font-medium text-emerald-800">
                            Hoạt động
                          </span>
                        ) : (
                          <span className="whitespace-nowrap rounded-sm border border-rose-200 bg-rose-50 px-2 py-0.5 text-[10.5px] font-medium text-rose-800">
                            Đã khóa
                          </span>
                        )}
                        {!acc.daXoa && isTempLocked && (
                          <span className="whitespace-nowrap rounded-sm border border-amber-200 bg-amber-50 px-1.5 py-0.5 text-[10px] font-medium text-amber-800">
                            Khóa tạm sai MK
                          </span>
                        )}
                        {!acc.daXoa && acc.batBuocDoiMatKhau && (
                          <span className="whitespace-nowrap text-[10.5px] text-amber-700">
                            Cần đổi MK
                          </span>
                        )}
                        {acc.lanDangNhapCuoi && (
                          <span className="tabular-nums hidden text-[10.5px] text-neutral-400 xl:inline">
                            {formatDateTimeVN(acc.lanDangNhapCuoi)}
                          </span>
                        )}
                      </div>
                    </td>
                    <td className="whitespace-nowrap px-3 py-2 text-right align-top">
                      <div className="inline-flex items-center justify-end gap-1 whitespace-nowrap">
                        {acc.daXoa ? (
                          <button
                            type="button"
                            onClick={() => setConfirmAction({ type: 'restore', item: acc })}
                            className="inline-flex items-center gap-1 rounded border border-emerald-200 bg-emerald-50 px-2 py-1 text-[11px] font-semibold text-emerald-800 hover:bg-emerald-100"
                          >
                            <RotateCcw className="h-3.5 w-3.5" />
                            Khôi phục
                          </button>
                        ) : (
                          <>
                            <button
                              type="button"
                              onClick={() => openEditModal(acc)}
                              title="Chỉnh sửa hồ sơ & vai trò"
                              className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[11px] font-medium text-[#1D2126] hover:bg-neutral-50"
                            >
                              <Edit3 className="h-3.5 w-3.5" />
                              Sửa
                            </button>
                            <button
                              type="button"
                              disabled={isSelf && acc.trangThai}
                              onClick={() =>
                                setConfirmAction({
                                  type: acc.trangThai ? 'lock' : 'unlock',
                                  item: acc,
                                })
                              }
                              title={
                                isSelf && acc.trangThai
                                  ? 'Không thể tự khóa tài khoản đang đăng nhập'
                                  : acc.trangThai
                                  ? 'Khóa tài khoản'
                                  : 'Mở khóa tài khoản'
                              }
                              className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[11px] font-medium text-[#1D2126] hover:bg-neutral-50 disabled:cursor-not-allowed disabled:opacity-40"
                            >
                              {acc.trangThai ? (
                                <>
                                  <Lock className="h-3.5 w-3.5 text-amber-700" />
                                  Khóa
                                </>
                              ) : (
                                <>
                                  <Unlock className="h-3.5 w-3.5 text-emerald-700" />
                                  Mở
                                </>
                              )}
                            </button>
                            <button
                              type="button"
                              onClick={() => {
                                setResetTarget(acc);
                                setResetForm({ matKhauMoi: '', batBuocDoiMatKhau: true });
                                setResetError('');
                              }}
                              title="Đặt lại mật khẩu"
                              aria-label={`Đặt lại mật khẩu ${acc.tenDangNhap}`}
                              className="inline-flex items-center justify-center rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[#1D2126] hover:bg-neutral-50"
                            >
                              <KeyRound className="h-3.5 w-3.5 text-[#5C6370]" />
                            </button>
                            <button
                              type="button"
                              disabled={isSelf}
                              onClick={() => setConfirmAction({ type: 'delete', item: acc })}
                              title={
                                isSelf
                                  ? 'Không thể tự xóa tài khoản đang đăng nhập'
                                  : 'Xóa mềm tài khoản'
                              }
                              aria-label={`Xóa ${acc.tenDangNhap}`}
                              className="inline-flex items-center justify-center rounded border border-rose-200 bg-rose-50 px-2 py-1 text-[#C8102E] hover:bg-rose-100 disabled:cursor-not-allowed disabled:opacity-40"
                            >
                              <Trash2 className="h-3.5 w-3.5" />
                            </button>
                          </>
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

      <div className="tabular-nums text-[11px] text-[#5C6370]">
        Tổng số tài khoản hiển thị: <strong className="text-[#1D2126]">{accounts.length}</strong>
      </div>

      {/* Create / Edit Account Modal */}
      {userModal && (
        <ModalShell
          title={
            userModal.mode === 'create'
              ? 'Thêm tài khoản mới'
              : `Cập nhật tài khoản @${userModal.item.tenDangNhap}`
          }
          onClose={() => setUserModal(null)}
          wide
        >
          <form onSubmit={handleSaveUser}>
            <div className="grid grid-cols-1 gap-3 p-5 text-xs sm:grid-cols-2">
              <div>
                <label className="mb-1 block font-semibold text-[#1D2126]">Mã người dùng *</label>
                <input
                  type="text"
                  maxLength={20}
                  value={userForm.maNguoiDung}
                  onChange={(e) => setUserForm((p) => ({ ...p, maNguoiDung: e.target.value }))}
                  placeholder="Ví dụ: SV002, GV001"
                  className="w-full rounded border border-[#D8DCE3] px-3 py-1.5 font-mono"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-[#1D2126]">Tên đăng nhập *</label>
                <input
                  type="text"
                  maxLength={50}
                  disabled={userModal.mode === 'edit'}
                  value={userForm.tenDangNhap}
                  onChange={(e) => setUserForm((p) => ({ ...p, tenDangNhap: e.target.value }))}
                  placeholder="Ví dụ: sv002"
                  className="w-full rounded border border-[#D8DCE3] px-3 py-1.5 font-mono disabled:bg-[#F3F4F6] disabled:text-[#5C6370]"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-[#1D2126]">Họ và tên *</label>
                <input
                  type="text"
                  maxLength={100}
                  value={userForm.hoTen}
                  onChange={(e) => setUserForm((p) => ({ ...p, hoTen: e.target.value }))}
                  placeholder="Nguyễn Văn A"
                  className="w-full rounded border border-[#D8DCE3] px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-[#1D2126]">Email *</label>
                <input
                  type="email"
                  maxLength={100}
                  value={userForm.email}
                  onChange={(e) => setUserForm((p) => ({ ...p, email: e.target.value }))}
                  placeholder="ten@ptit.edu.vn"
                  className="w-full rounded border border-[#D8DCE3] px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-[#1D2126]">
                  Số điện thoại (10 số) *
                </label>
                <input
                  type="tel"
                  maxLength={15}
                  value={userForm.soDienThoai}
                  onChange={(e) => setUserForm((p) => ({ ...p, soDienThoai: e.target.value }))}
                  placeholder="09xxxxxxxx"
                  className="tabular-nums w-full rounded border border-[#D8DCE3] px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-[#1D2126]">Đơn vị / Khoa</label>
                <input
                  type="text"
                  maxLength={100}
                  value={userForm.donViKhoa}
                  onChange={(e) => setUserForm((p) => ({ ...p, donViKhoa: e.target.value }))}
                  placeholder="Khoa CNTT"
                  className="w-full rounded border border-[#D8DCE3] px-3 py-1.5"
                />
              </div>
              <div>
                <label className="mb-1 block font-semibold text-[#1D2126]">Vai trò RBAC *</label>
                <select
                  value={userForm.vaiTro}
                  onChange={(e) => setUserForm((p) => ({ ...p, vaiTro: e.target.value }))}
                  className="w-full rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5"
                >
                  <option value={ROLES.BORROWER}>Người mượn</option>
                  <option value={ROLES.STAFF}>Nhân viên quản lý</option>
                  <option value={ROLES.ADMIN}>Quản trị viên</option>
                </select>
              </div>
              {userForm.vaiTro === ROLES.BORROWER && (
                <div>
                  <label className="mb-1 block font-semibold text-[#1D2126]">
                    Đối tượng người mượn *
                  </label>
                  <select
                    value={userForm.loaiNguoiMuon}
                    onChange={(e) => setUserForm((p) => ({ ...p, loaiNguoiMuon: e.target.value }))}
                    className="w-full rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5"
                  >
                    <option value="SinhVien">Sinh viên</option>
                    <option value="GiangVien">Giảng viên</option>
                    <option value="CanBo">Cán bộ</option>
                  </select>
                </div>
              )}
              {userModal.mode === 'create' && (
                <>
                  <div className="sm:col-span-2">
                    <label className="mb-1 block font-semibold text-[#1D2126]">
                      Mật khẩu khởi tạo (để trống dùng mặc định: <code>Password@123</code>)
                    </label>
                    <input
                      type="text"
                      value={userForm.matKhau}
                      onChange={(e) => setUserForm((p) => ({ ...p, matKhau: e.target.value }))}
                      placeholder="Tối thiểu 8 ký tự, gồm chữ và số"
                      className="w-full rounded border border-[#D8DCE3] px-3 py-1.5 font-mono"
                    />
                  </div>
                  <label className="flex cursor-pointer items-center gap-2 text-[#5C6370] sm:col-span-2">
                    <input
                      type="checkbox"
                      checked={userForm.batBuocDoiMatKhau}
                      onChange={(e) =>
                        setUserForm((p) => ({ ...p, batBuocDoiMatKhau: e.target.checked }))
                      }
                      className="rounded-sm border-[#D8DCE3] accent-[#C8102E]"
                    />
                    Bắt buộc đổi mật khẩu ở lần đăng nhập đầu tiên
                  </label>
                </>
              )}
              {userError && (
                <div className="flex items-start gap-2 rounded border border-rose-200 bg-[#FFF1F2] p-2.5 text-rose-900 sm:col-span-2">
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C8102E]" />
                  <span>{userError}</span>
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-[#E8EBF0] px-5 py-3">
              <button
                type="button"
                onClick={() => setUserModal(null)}
                className="rounded border border-[#D8DCE3] bg-white px-4 py-1.5 text-xs font-medium text-[#1D2126] hover:bg-neutral-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25] disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Lưu tài khoản
              </button>
            </div>
          </form>
        </ModalShell>
      )}

      {/* Reset Password Modal */}
      {resetTarget && (
        <ModalShell
          title={`Đặt lại mật khẩu @${resetTarget.tenDangNhap}`}
          subtitle={resetTarget.hoTen}
          onClose={() => setResetTarget(null)}
        >
          <form onSubmit={handleResetPassword}>
            <div className="space-y-3 p-5 text-xs">
              <div>
                <label className="mb-1 block font-semibold text-[#1D2126]">
                  Mật khẩu mới (để trống dùng mặc định: <code>Password@123</code>)
                </label>
                <input
                  type="text"
                  value={resetForm.matKhauMoi}
                  onChange={(e) => setResetForm((p) => ({ ...p, matKhauMoi: e.target.value }))}
                  placeholder="Password@123"
                  className="w-full rounded border border-[#D8DCE3] px-3 py-1.5 font-mono"
                />
              </div>
              <label className="flex cursor-pointer items-center gap-2 text-[#5C6370]">
                <input
                  type="checkbox"
                  checked={resetForm.batBuocDoiMatKhau}
                  onChange={(e) =>
                    setResetForm((p) => ({ ...p, batBuocDoiMatKhau: e.target.checked }))
                  }
                  className="rounded-sm border-[#D8DCE3] accent-[#C8102E]"
                />
                Bắt buộc người dùng đổi mật khẩu sau khi đăng nhập
              </label>
              {resetError && (
                <div className="rounded border border-rose-200 bg-[#FFF1F2] p-2.5 text-rose-900">
                  {resetError}
                </div>
              )}
            </div>
            <div className="flex justify-end gap-2 border-t border-[#E8EBF0] px-5 py-3">
              <button
                type="button"
                onClick={() => setResetTarget(null)}
                className="rounded border border-[#D8DCE3] bg-white px-4 py-1.5 text-xs font-medium text-[#1D2126] hover:bg-neutral-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="inline-flex items-center gap-1.5 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25] disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Đặt lại mật khẩu
              </button>
            </div>
          </form>
        </ModalShell>
      )}

      {/* Lock / Unlock / Soft-Delete / Restore Confirmation Modal */}
      {confirmAction && (
        <ModalShell
          title={
            confirmAction.type === 'lock'
              ? 'Xác nhận khóa tài khoản'
              : confirmAction.type === 'unlock'
              ? 'Xác nhận mở khóa tài khoản'
              : confirmAction.type === 'delete'
              ? 'Xác nhận xóa mềm tài khoản'
              : 'Xác nhận khôi phục tài khoản'
          }
          onClose={() => setConfirmAction(null)}
        >
          <div className="space-y-2 p-5 text-xs text-[#5C6370]">
            <p>
              {confirmAction.type === 'lock' && 'Khóa đăng nhập đối với tài khoản '}
              {confirmAction.type === 'unlock' && 'Mở khóa và xóa bộ đếm sai mật khẩu cho '}
              {confirmAction.type === 'delete' && 'Xóa mềm (ẩn khỏi danh sách hoạt động) tài khoản '}
              {confirmAction.type === 'restore' && 'Khôi phục hoạt động cho tài khoản '}
              <strong className="font-mono text-[#1D2126]">
                @{confirmAction.item.tenDangNhap}
              </strong>{' '}
              ({confirmAction.item.hoTen})?
            </p>
            {confirmAction.type === 'delete' && (
              <p className="text-[11px]">
                Lịch sử mượn trả vẫn được giữ nguyên để truy vết. Hệ thống tự động chặn xóa nếu còn
                phiếu mượn đang mở hoặc công nợ vi phạm chưa thanh toán.
              </p>
            )}
          </div>
          <div className="flex justify-end gap-2 border-t border-[#E8EBF0] px-5 py-3">
            <button
              type="button"
              onClick={() => setConfirmAction(null)}
              className="rounded border border-[#D8DCE3] bg-white px-4 py-1.5 text-xs font-medium text-[#1D2126] hover:bg-neutral-50"
            >
              Hủy bỏ
            </button>
            <button
              type="button"
              disabled={submitting}
              onClick={executeConfirmAction}
              className={`inline-flex items-center gap-1.5 rounded px-4 py-1.5 text-xs font-semibold text-white disabled:opacity-60 ${
                confirmAction.type === 'unlock' || confirmAction.type === 'restore'
                  ? 'bg-emerald-700 hover:bg-emerald-800'
                  : 'bg-[#C8102E] hover:bg-[#A30D25]'
              }`}
            >
              {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              Xác nhận
            </button>
          </div>
        </ModalShell>
      )}

      {/* Import Excel Modal */}
      {importOpen && (
        <ModalShell
          title="Import danh sách người mượn từ Excel (.xlsx)"
          subtitle="Mỗi dòng hợp lệ tạo tài khoản Người mượn với mật khẩu mặc định Password@123 (bắt buộc đổi khi đăng nhập)."
          onClose={() => setImportOpen(false)}
          wide
        >
          <div className="max-h-[75vh] space-y-4 overflow-y-auto p-5 text-xs">
            <form onSubmit={handleImportSubmit} className="space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2 rounded border border-[#E8EBF0] bg-[#F6F7F8] p-3">
                <div className="text-[#5C6370]">
                  Tải file mẫu chuẩn gồm 7 cột: Mã, Họ tên, Email, SĐT (10 số), Đơn vị, Đối tượng,
                  Tên đăng nhập.
                </div>
                <button
                  type="button"
                  onClick={handleDownloadTemplate}
                  className="inline-flex shrink-0 items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2.5 py-1 font-medium text-[#1D2126] hover:bg-neutral-50"
                >
                  <Download className="h-3.5 w-3.5 text-[#5C6370]" />
                  Tải file mẫu (.xlsx)
                </button>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <input
                  type="file"
                  accept=".xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                  onChange={(e) => {
                    setImportFile(e.target.files?.[0] || null);
                    setImportError('');
                  }}
                  className="flex-1 rounded border border-[#D8DCE3] bg-white px-2.5 py-1.5 text-xs file:mr-3 file:rounded-sm file:border-0 file:bg-[#2E333A] file:px-2.5 file:py-1 file:text-[11px] file:font-semibold file:text-white"
                />
                <button
                  type="submit"
                  disabled={importing || !importFile}
                  className="inline-flex shrink-0 items-center gap-1.5 rounded bg-[#C8102E] px-4 py-2 font-semibold text-white hover:bg-[#A30D25] disabled:opacity-50"
                >
                  {importing ? (
                    <Loader2 className="h-3.5 w-3.5 animate-spin" />
                  ) : (
                    <Upload className="h-3.5 w-3.5" />
                  )}
                  Bắt đầu import
                </button>
              </div>

              {importError && (
                <div className="flex items-start gap-2 rounded border border-rose-200 bg-[#FFF1F2] p-2.5 text-rose-900">
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C8102E]" />
                  <span>{importError}</span>
                </div>
              )}
            </form>

            {importResult && (
              <div className="space-y-3 border-t border-[#E8EBF0] pt-4">
                <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
                  <div className="rounded border border-[#D8DCE3] bg-[#F9FAFB] p-2.5">
                    <div className="text-[11px] text-[#5C6370]">Tổng số dòng</div>
                    <div className="tabular-nums mt-0.5 text-base font-bold text-[#1D2126]">
                      {importResult.tongSoDong}
                    </div>
                  </div>
                  <div className="rounded border border-emerald-200 bg-emerald-50 p-2.5">
                    <div className="text-[11px] text-emerald-700">Thành công</div>
                    <div className="tabular-nums mt-0.5 text-base font-bold text-emerald-800">
                      {importResult.thanhCong}
                    </div>
                  </div>
                  <div className="rounded border border-rose-200 bg-rose-50 p-2.5">
                    <div className="text-[11px] text-rose-700">Thất bại</div>
                    <div className="tabular-nums mt-0.5 text-base font-bold text-rose-800">
                      {importResult.thatBai}
                    </div>
                  </div>
                  <div className="rounded border border-[#D8DCE3] bg-[#F9FAFB] p-2.5">
                    <div className="text-[11px] text-[#5C6370]">Mật khẩu mặc định</div>
                    <div className="mt-0.5 font-mono text-xs font-semibold text-[#1D2126]">
                      {importResult.matKhauMacDinh}
                    </div>
                  </div>
                </div>

                <div className="max-h-60 overflow-auto rounded border border-[#D8DCE3]">
                  <table className="w-full text-left text-xs">
                    <thead className="sticky top-0 border-b border-[#D8DCE3] bg-[#F6F7F8] text-[#5C6370]">
                      <tr>
                        <th className="px-2.5 py-2 font-semibold">Dòng</th>
                        <th className="px-2.5 py-2 font-semibold">Mã / Tài khoản</th>
                        <th className="px-2.5 py-2 font-semibold">Email</th>
                        <th className="px-2.5 py-2 font-semibold">Kết quả</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#E8EBF0]">
                      {(importResult.ketQuaChiTiet || []).map((row) => (
                        <tr key={`${row.dong}-${row.maNguoiDung}-${row.email}`}>
                          <td className="tabular-nums px-2.5 py-1.5 font-medium text-[#5C6370]">
                            {row.dong}
                          </td>
                          <td className="px-2.5 py-1.5 font-mono text-[#1D2126]">
                            {row.maNguoiDung || '—'} / {row.tenDangNhap || '—'}
                          </td>
                          <td className="px-2.5 py-1.5 text-[#5C6370]">{row.email || '—'}</td>
                          <td className="px-2.5 py-1.5">
                            {row.thanhCong ? (
                              <span className="inline-flex items-center gap-1 font-medium text-emerald-700">
                                <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
                                {row.lyDo}
                              </span>
                            ) : (
                              <span className="inline-flex items-center gap-1 font-medium text-[#C8102E]">
                                <AlertCircle className="h-3.5 w-3.5 shrink-0" />
                                {row.lyDo}
                              </span>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </div>
          <div className="flex justify-end border-t border-[#E8EBF0] px-5 py-3">
            <button
              type="button"
              onClick={() => setImportOpen(false)}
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
