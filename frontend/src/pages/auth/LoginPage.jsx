import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { AlertCircle, Eye, EyeOff, Loader2 } from 'lucide-react';
import { authApi } from '../../api/authApi';
import { useAuth } from '../../context/AuthContext';
import { DEFAULT_HOME_BY_ROLE } from '../../utils/constants';
import ModalShell from '../../components/common/ModalShell';

export default function LoginPage() {
  const { user, isAuthenticated, login } = useAuth();
  const navigate = useNavigate();

  const [tenDangNhap, setTenDangNhap] = useState('');
  const [matKhau, setMatKhau] = useState('');
  const [rememberMe, setRememberMe] = useState(true);
  const [showPassword, setShowPassword] = useState(false);
  const [showForgotModal, setShowForgotModal] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  if (isAuthenticated) {
    if (user?.batBuocDoiMatKhau) {
      return <Navigate to="/profile?tab=password" replace />;
    }
    return <Navigate to={DEFAULT_HOME_BY_ROLE[user?.vaiTro] || '/profile'} replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!tenDangNhap.trim() || !matKhau) {
      setError('Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.');
      return;
    }

    setLoading(true);
    try {
      const res = await authApi.login({
        tenDangNhap: tenDangNhap.trim(),
        matKhau,
      });
      const payload = res.data;
      login(payload, rememberMe);

      if (payload.batBuocDoiMatKhau) {
        navigate('/profile?tab=password', { replace: true });
      } else {
        navigate(DEFAULT_HOME_BY_ROLE[payload.vaiTro] || '/profile', { replace: true });
      }
    } catch (err) {
      setError(
        err.response?.data?.message ||
          'Không thể kết nối đến máy chủ. Vui lòng kiểm tra lại và thử lại.'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="flex min-h-screen items-center justify-center bg-[#F7F7F8] px-4 py-10">
      <div className="w-full max-w-[380px] rounded border border-t-[3px] border-[#D8DCE3] border-t-[#C8102E] bg-white px-7 py-7">
        {/* Compact Header */}
        <div className="mb-6 flex flex-col items-center text-center">
          <div className="mb-3 flex h-12 w-12 items-center justify-center rounded border border-[#E8EBF0] bg-white p-1.5">
            <img src="/ptit-logo.png" alt="Logo PTIT" className="h-full w-full object-contain" />
          </div>
          <h1 className="text-xl font-bold tracking-tight text-[#1D2126]">Đăng nhập</h1>
          <p className="mt-1 text-xs text-[#5C6370]">Hệ thống Quản lý Thiết bị — PTIT</p>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-1">
            <label htmlFor="tenDangNhap" className="block text-xs font-semibold text-[#1D2126]">
              Tên đăng nhập hoặc email
            </label>
            <input
              id="tenDangNhap"
              type="text"
              autoComplete="username"
              value={tenDangNhap}
              onChange={(e) => setTenDangNhap(e.target.value)}
              placeholder="sv001 hoặc sv001@ptit.edu.vn"
              className="w-full rounded border border-[#D8DCE3] bg-white px-3 py-2 text-sm text-[#1D2126] placeholder:text-neutral-400 transition focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
            />
          </div>

          <div className="space-y-1">
            <label htmlFor="matKhau" className="block text-xs font-semibold text-[#1D2126]">
              Mật khẩu
            </label>
            <div className="relative">
              <input
                id="matKhau"
                type={showPassword ? 'text' : 'password'}
                autoComplete="current-password"
                value={matKhau}
                onChange={(e) => setMatKhau(e.target.value)}
                placeholder="Nhập mật khẩu của bạn"
                className="w-full rounded border border-[#D8DCE3] bg-white px-3 py-2 pr-10 text-sm text-[#1D2126] placeholder:text-neutral-400 transition focus:border-[#C8102E] focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
              />
              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                className="absolute top-2 right-2 rounded p-0.5 text-neutral-400 hover:text-[#1D2126]"
                aria-label={showPassword ? 'Ẩn ký tự mật khẩu' : 'Hiển thị ký tự mật khẩu'}
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </div>

          <div className="flex items-center justify-between text-xs">
            <label className="flex cursor-pointer items-center gap-2 text-[#5C6370]">
              <input
                type="checkbox"
                checked={rememberMe}
                onChange={(e) => setRememberMe(e.target.checked)}
                className="rounded-sm border-[#D8DCE3] accent-[#C8102E]"
              />
              Ghi nhớ phiên đăng nhập
            </label>
            <button
              type="button"
              onClick={() => setShowForgotModal(true)}
              className="font-medium text-[#C8102E] hover:underline"
            >
              Quên mật khẩu?
            </button>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="flex w-full items-center justify-center gap-2 rounded bg-[#C8102E] py-2.5 text-sm font-semibold text-white transition hover:bg-[#A30D25] disabled:cursor-not-allowed disabled:opacity-60"
          >
            {loading && <Loader2 className="h-4 w-4 animate-spin" />}
            Đăng nhập
          </button>
        </form>

        {error && (
          <div
            role="alert"
            className="mt-4 flex items-start gap-2.5 rounded border border-rose-200 bg-[#FFF1F2] p-3"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C8102E]" />
            <p className="text-xs leading-relaxed text-rose-900">{error}</p>
          </div>
        )}

        <div className="mt-5 border-t border-[#E8EBF0] pt-4 text-xs text-[#5C6370]">
          <div className="font-medium text-[#1D2126]">Tài khoản thử nghiệm</div>
          <div className="mt-1.5 flex flex-wrap gap-2 font-mono text-[11px] text-[#1D2126]">
            <span className="rounded-sm border border-[#D8DCE3] bg-[#F7F7F8] px-2 py-0.5">
              admin
            </span>
            <span className="rounded-sm border border-[#D8DCE3] bg-[#F7F7F8] px-2 py-0.5">
              staff01
            </span>
            <span className="rounded-sm border border-[#D8DCE3] bg-[#F7F7F8] px-2 py-0.5">
              sv001
            </span>
          </div>
        </div>
      </div>

      {showForgotModal && (
        <ModalShell title="Hỗ trợ đặt lại mật khẩu" onClose={() => setShowForgotModal(false)}>
          <div className="space-y-3 p-5 text-[13px] leading-relaxed text-[#5C6370]">
            <p>Tài khoản trong hệ thống được cấp và quản lý tập trung bởi Trung tâm CNTT.</p>
            <p>
              Liên hệ qua email{' '}
              <code className="rounded-sm bg-[#F3F4F6] px-1.5 py-0.5 font-mono text-xs text-[#1D2126]">
                admin@ptit.edu.vn
              </code>{' '}
              hoặc trực tiếp tại Phòng Quản trị Thiết bị để được cấp lại mật khẩu mới.
            </p>
          </div>
          <div className="flex justify-end border-t border-[#E8EBF0] px-5 py-3">
            <button
              type="button"
              onClick={() => setShowForgotModal(false)}
              className="rounded bg-[#C8102E] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#A30D25]"
            >
              Đã hiểu
            </button>
          </div>
        </ModalShell>
      )}
    </main>
  );
}
