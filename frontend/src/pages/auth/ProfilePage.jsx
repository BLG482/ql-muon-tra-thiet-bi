import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Eye, EyeOff, KeyRound, Loader2, User } from 'lucide-react';
import { authApi } from '../../api/authApi';
import { useAuth } from '../../context/AuthContext';
import {
  BORROWER_TYPE_LABELS,
  ROLE_BADGE_STYLES,
  ROLE_LABELS,
} from '../../utils/constants';
import { formatDateTimeVN } from '../../utils/formatters';

export default function ProfilePage() {
  const { updateUser } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();
  const initialTab = searchParams.get('tab') === 'password' ? 'password' : 'info';

  const [activeTab, setActiveTab] = useState(initialTab);
  const [profile, setProfile] = useState(null);
  const [loadingProfile, setLoadingProfile] = useState(true);

  const [email, setEmail] = useState('');
  const [soDienThoai, setSoDienThoai] = useState('');
  const [savingProfile, setSavingProfile] = useState(false);
  const [infoFeedback, setInfoFeedback] = useState(null);

  const [matKhauHienTai, setMatKhauHienTai] = useState('');
  const [matKhauMoi, setMatKhauMoi] = useState('');
  const [xacNhanMatKhauMoi, setXacNhanMatKhauMoi] = useState('');
  const [showPwd, setShowPwd] = useState({ cur: false, next: false, confirm: false });
  const [savingPwd, setSavingPwd] = useState(false);
  const [pwdFeedback, setPwdFeedback] = useState(null);

  useEffect(() => {
    let active = true;
    const loadProfile = async () => {
      try {
        const res = await authApi.getProfile();
        if (!active) return;
        setProfile(res.data);
        setEmail(res.data.email || '');
        setSoDienThoai(res.data.soDienThoai || '');
      } catch (err) {
        if (!active) return;
        setInfoFeedback({
          type: 'error',
          text: err.response?.data?.message || 'Không tải được thông tin hồ sơ cá nhân.',
        });
      } finally {
        if (active) setLoadingProfile(false);
      }
    };
    loadProfile();
    return () => {
      active = false;
    };
  }, []);

  const switchTab = (tab) => {
    setActiveTab(tab);
    setInfoFeedback(null);
    setPwdFeedback(null);
    setSearchParams(tab === 'password' ? { tab: 'password' } : {}, { replace: true });
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setInfoFeedback(null);

    const trimmedEmail = email.trim();
    const trimmedPhone = soDienThoai.trim();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedEmail)) {
      setInfoFeedback({ type: 'error', text: 'Email không đúng định dạng.' });
      return;
    }
    if (!/^0\d{9}$/.test(trimmedPhone)) {
      setInfoFeedback({
        type: 'error',
        text: 'Số điện thoại phải gồm đúng 10 chữ số bắt đầu bằng 0.',
      });
      return;
    }

    setSavingProfile(true);
    try {
      const res = await authApi.updateProfile({
        email: trimmedEmail,
        soDienThoai: trimmedPhone,
      });
      setProfile(res.data);
      setEmail(res.data.email);
      setSoDienThoai(res.data.soDienThoai);
      updateUser({ email: res.data.email });
      setInfoFeedback({ type: 'success', text: 'Đã lưu thông tin liên hệ.' });
    } catch (err) {
      setInfoFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Cập nhật thông tin thất bại.',
      });
    } finally {
      setSavingProfile(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    setPwdFeedback(null);

    if (!matKhauHienTai || !matKhauMoi || !xacNhanMatKhauMoi) {
      setPwdFeedback({ type: 'error', text: 'Vui lòng điền đầy đủ cả 3 trường mật khẩu.' });
      return;
    }
    if (matKhauMoi.length < 8) {
      setPwdFeedback({ type: 'error', text: 'Mật khẩu mới phải có ít nhất 8 ký tự.' });
      return;
    }
    if (!/[A-Za-z]/.test(matKhauMoi) || !/\d/.test(matKhauMoi)) {
      setPwdFeedback({
        type: 'error',
        text: 'Mật khẩu mới phải chứa ít nhất 1 chữ cái và 1 chữ số.',
      });
      return;
    }
    if (matKhauMoi !== xacNhanMatKhauMoi) {
      setPwdFeedback({ type: 'error', text: 'Xác nhận mật khẩu mới không khớp.' });
      return;
    }
    if (matKhauMoi === matKhauHienTai) {
      setPwdFeedback({
        type: 'error',
        text: 'Mật khẩu mới không được trùng với mật khẩu hiện tại.',
      });
      return;
    }

    setSavingPwd(true);
    try {
      await authApi.changePassword({
        matKhauHienTai,
        matKhauMoi,
        xacNhanMatKhauMoi,
      });
      setMatKhauHienTai('');
      setMatKhauMoi('');
      setXacNhanMatKhauMoi('');
      setProfile((prev) => (prev ? { ...prev, batBuocDoiMatKhau: false } : prev));
      updateUser({ batBuocDoiMatKhau: false });
      setPwdFeedback({
        type: 'success',
        text: 'Đổi mật khẩu thành công.',
      });
    } catch (err) {
      setPwdFeedback({
        type: 'error',
        text: err.response?.data?.message || 'Đổi mật khẩu thất bại.',
      });
    } finally {
      setSavingPwd(false);
    }
  };

  if (loadingProfile) {
    return (
      <div className="flex h-48 items-center justify-center rounded border border-[#D8DCE3] bg-white text-sm text-[#5C6370]">
        <Loader2 className="mr-2 h-4 w-4 animate-spin text-[#C8102E]" />
        Đang tải thông tin hồ sơ...
      </div>
    );
  }

  const initials = (profile?.hoTen || 'U')
    .trim()
    .split(/\s+/)
    .slice(-2)
    .map((part) => part[0])
    .join('')
    .toUpperCase();

  return (
    <div className="mx-auto max-w-3xl space-y-4">
      <div>
        <h1 className="text-lg font-bold tracking-tight text-[#1D2126]">Hồ sơ cá nhân</h1>
        <p className="mt-0.5 text-xs text-[#5C6370]">
          Quản lý thông tin liên hệ, hạn mức mượn và mật khẩu đăng nhập.
        </p>
      </div>

      {profile?.batBuocDoiMatKhau && (
        <div className="flex items-start gap-2.5 rounded border border-amber-200 bg-amber-50 p-3.5 text-xs text-amber-900">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
          <div>
            <strong>Yêu cầu bảo mật:</strong> Vui lòng đổi mật khẩu mặc định trước khi tiếp tục sử
            dụng đầy đủ hệ thống.
          </div>
        </div>
      )}

      {/* Unified Identity + Tabs Sheet */}
      <div className="overflow-hidden rounded border border-[#D8DCE3] bg-white">
        <div className="flex flex-col justify-between gap-4 border-b border-[#E8EBF0] bg-[#F9FAFB] px-5 py-4 sm:flex-row sm:items-center">
          <div className="flex items-center gap-3.5">
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded bg-[#262A30] text-sm font-bold text-white">
              {initials}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h2 className="text-[15px] font-semibold text-[#1D2126]">{profile?.hoTen}</h2>
                <span
                  className={`rounded-sm px-2 py-0.5 text-[11px] font-medium ${
                    ROLE_BADGE_STYLES[profile?.vaiTro] || 'bg-neutral-100 text-neutral-700'
                  }`}
                >
                  {ROLE_LABELS[profile?.vaiTro] || profile?.vaiTro}
                </span>
              </div>
              <p className="mt-0.5 text-xs text-[#5C6370]">
                Mã định danh:{' '}
                <strong className="font-mono text-[#1D2126]">{profile?.maNguoiDung}</strong>
                {'  '}Tên đăng nhập:{' '}
                <strong className="font-mono text-[#1D2126]">{profile?.tenDangNhap}</strong>
              </p>
              <p className="tabular-nums mt-0.5 text-[11px] text-neutral-500">
                Đăng nhập gần nhất: {formatDateTimeVN(profile?.lanDangNhapCuoi)}
              </p>
            </div>
          </div>

          {profile?.loaiNguoiMuon && (
            <div className="rounded border border-[#D8DCE3] bg-white px-3 py-2 text-xs">
              <div className="font-semibold text-[#1D2126]">
                Hạn mức {BORROWER_TYPE_LABELS[profile.loaiNguoiMuon] || profile.loaiNguoiMuon}
              </div>
              <div className="tabular-nums mt-0.5 text-[#5C6370]">
                Tối đa <strong>{profile.soTbToiDa ?? '—'}</strong> thiết bị,{' '}
                <strong>{profile.soNgayMuonToiDa ?? '—'}</strong> ngày mỗi lượt
              </div>
            </div>
          )}
        </div>

        <div className="flex gap-5 border-b border-[#E8EBF0] px-5 text-xs">
          <button
            type="button"
            onClick={() => switchTab('info')}
            className={`flex items-center gap-1.5 border-b-2 py-2.5 transition ${
              activeTab === 'info'
                ? 'border-[#C8102E] font-semibold text-[#C8102E]'
                : 'border-transparent text-[#5C6370] hover:text-[#1D2126]'
            }`}
          >
            <User className="h-3.5 w-3.5" />
            Thông tin cá nhân
          </button>
          <button
            type="button"
            onClick={() => switchTab('password')}
            className={`flex items-center gap-1.5 border-b-2 py-2.5 transition ${
              activeTab === 'password'
                ? 'border-[#C8102E] font-semibold text-[#C8102E]'
                : 'border-transparent text-[#5C6370] hover:text-[#1D2126]'
            }`}
          >
            <KeyRound className="h-3.5 w-3.5" />
            Đổi mật khẩu
          </button>
        </div>

        {activeTab === 'info' ? (
          <form onSubmit={handleSaveProfile} className="space-y-4 p-5">
            <div className="grid grid-cols-1 gap-3.5 text-xs sm:grid-cols-2">
              <ReadOnlyField label="Mã định danh" value={profile?.maNguoiDung} mono />
              <ReadOnlyField label="Họ và tên" value={profile?.hoTen} />
              <ReadOnlyField label="Đơn vị công tác / Khoa" value={profile?.donViKhoa || '—'} />
              <ReadOnlyField
                label="Vai trò"
                value={
                  profile?.loaiNguoiMuon
                    ? `${ROLE_LABELS[profile.vaiTro]} (${BORROWER_TYPE_LABELS[profile.loaiNguoiMuon]})`
                    : ROLE_LABELS[profile?.vaiTro] || '—'
                }
              />

              <div>
                <label htmlFor="profileEmail" className="mb-1 block font-semibold text-[#1D2126]">
                  Email liên hệ
                </label>
                <input
                  id="profileEmail"
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="w-full rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-sm text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
                />
              </div>

              <div>
                <label htmlFor="profilePhone" className="mb-1 block font-semibold text-[#1D2126]">
                  Số điện thoại (10 chữ số)
                </label>
                <input
                  id="profilePhone"
                  type="tel"
                  value={soDienThoai}
                  onChange={(e) => setSoDienThoai(e.target.value)}
                  placeholder="09xxxxxxxx"
                  className="tabular-nums w-full rounded border border-[#D8DCE3] bg-white px-3 py-1.5 text-sm text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
                />
              </div>
            </div>

            {infoFeedback && <FeedbackBanner feedback={infoFeedback} />}

            <div className="flex justify-end border-t border-[#E8EBF0] pt-3.5">
              <button
                type="submit"
                disabled={savingProfile}
                className="inline-flex items-center gap-2 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white transition hover:bg-[#A30D25] disabled:opacity-60"
              >
                {savingProfile && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Lưu thông tin
              </button>
            </div>
          </form>
        ) : (
          <form onSubmit={handleChangePassword} className="max-w-md space-y-3.5 p-5">
            <PasswordInput
              id="curPwd"
              label="Mật khẩu hiện tại"
              value={matKhauHienTai}
              onChange={setMatKhauHienTai}
              visible={showPwd.cur}
              onToggle={() => setShowPwd((p) => ({ ...p, cur: !p.cur }))}
              placeholder="Nhập mật khẩu đang dùng"
            />
            <PasswordInput
              id="newPwd"
              label="Mật khẩu mới (tối thiểu 8 ký tự)"
              value={matKhauMoi}
              onChange={setMatKhauMoi}
              visible={showPwd.next}
              onToggle={() => setShowPwd((p) => ({ ...p, next: !p.next }))}
              placeholder="Gồm ít nhất 1 chữ cái và 1 chữ số"
            />
            <PasswordInput
              id="confirmPwd"
              label="Xác nhận mật khẩu mới"
              value={xacNhanMatKhauMoi}
              onChange={setXacNhanMatKhauMoi}
              visible={showPwd.confirm}
              onToggle={() => setShowPwd((p) => ({ ...p, confirm: !p.confirm }))}
              placeholder="Nhập lại mật khẩu mới"
            />

            {pwdFeedback && <FeedbackBanner feedback={pwdFeedback} />}

            <div className="flex items-center gap-2 border-t border-[#E8EBF0] pt-3.5">
              <button
                type="button"
                onClick={() => {
                  setMatKhauHienTai('');
                  setMatKhauMoi('');
                  setXacNhanMatKhauMoi('');
                  setPwdFeedback(null);
                  switchTab('info');
                }}
                className="rounded border border-[#D8DCE3] bg-white px-3.5 py-1.5 text-xs font-medium text-[#1D2126] hover:bg-neutral-50"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={savingPwd}
                className="inline-flex items-center gap-2 rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white transition hover:bg-[#A30D25] disabled:opacity-60"
              >
                {savingPwd && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                Cập nhật mật khẩu
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}

function ReadOnlyField({ label, value, mono = false }) {
  return (
    <div>
      <label className="mb-1 block font-medium text-[#5C6370]">{label}</label>
      <input
        type="text"
        readOnly
        value={value || ''}
        className={`w-full rounded border border-[#E8EBF0] bg-[#F3F4F6] px-3 py-1.5 text-sm text-[#1D2126] ${
          mono ? 'font-mono text-xs' : ''
        }`}
      />
    </div>
  );
}

function PasswordInput({ id, label, value, onChange, visible, onToggle, placeholder }) {
  return (
    <div className="text-xs">
      <label htmlFor={id} className="mb-1 block font-semibold text-[#1D2126]">
        {label}
      </label>
      <div className="relative">
        <input
          id={id}
          type={visible ? 'text' : 'password'}
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder}
          className="w-full rounded border border-[#D8DCE3] bg-white px-3 py-1.5 pr-10 text-sm text-[#1D2126] focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
        />
        <button
          type="button"
          onClick={onToggle}
          className="absolute top-2 right-2 rounded p-0.5 text-neutral-400 hover:text-[#1D2126]"
          aria-label={visible ? 'Ẩn ký tự mật khẩu' : 'Hiển thị ký tự mật khẩu'}
        >
          {visible ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
        </button>
      </div>
    </div>
  );
}

function FeedbackBanner({ feedback }) {
  const isSuccess = feedback.type === 'success';
  return (
    <div
      className={`flex items-start gap-2 rounded border p-3 text-xs ${
        isSuccess
          ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
          : 'border-rose-200 bg-[#FFF1F2] text-rose-900'
      }`}
    >
      {isSuccess ? (
        <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
      ) : (
        <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C8102E]" />
      )}
      <span>{feedback.text}</span>
    </div>
  );
}
