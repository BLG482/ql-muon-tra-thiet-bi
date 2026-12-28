import { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Bell, ChevronDown, Home, LogOut, Menu, UserCircle } from 'lucide-react';
import { muonTraApi } from '../../api/muonTraApi';
import { useAuth } from '../../context/AuthContext';
import {
  DEFAULT_HOME_BY_ROLE,
  ROLE_BADGE_STYLES,
  ROLE_LABELS,
  ROLES,
} from '../../utils/constants';

function getInitials(name = '') {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'PT';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export default function Navbar({ onToggleSidebar, onOpenMobileMenu }) {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);
  const [menuOpen, setMenuOpen] = useState(false);
  const dropdownRef = useRef(null);

  const isBorrower = user?.vaiTro === ROLES.BORROWER;
  const homePath = DEFAULT_HOME_BY_ROLE[user?.vaiTro] || '/profile';
  const bellTarget = isBorrower ? '/borrow/history?panel=notifications' : '/staff/loans';

  useEffect(() => {
    if (!isBorrower) {
      setUnreadCount(0);
      return;
    }
    let active = true;
    muonTraApi
      .getMyOverview()
      .then((res) => {
        if (active) setUnreadCount(res.data?.soThongBaoChuaDoc || 0);
      })
      .catch(() => {
        // Bỏ qua lỗi mạng tạm thời trên header
      });
    const handler = (e) => {
      if (typeof e.detail === 'number') setUnreadCount(e.detail);
    };
    window.addEventListener('ptit:unread-updated', handler);
    return () => {
      active = false;
      window.removeEventListener('ptit:unread-updated', handler);
    };
  }, [isBorrower, location.pathname]);

  useEffect(() => {
    setMenuOpen(false);
  }, [location.pathname, location.search]);

  useEffect(() => {
    if (!menuOpen) return;
    const handleOutside = (e) => {
      if (dropdownRef.current && !dropdownRef.current.contains(e.target)) {
        setMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutside);
    return () => document.removeEventListener('mousedown', handleOutside);
  }, [menuOpen]);

  const handleLogout = async () => {
    setMenuOpen(false);
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <header className="sticky top-0 z-40 flex h-[54px] w-full shrink-0 items-center justify-between gap-3 border-b border-[#E5E7EB] bg-white px-3.5 lg:px-4">
      {/* Left cluster: Hamburger + PTIT Brand */}
      <div className="flex min-w-0 items-center gap-2.5">
        <button
          type="button"
          onClick={onToggleSidebar}
          aria-label="Thu gọn hoặc mở rộng thanh điều hướng"
          title="Thu gọn / mở rộng menu"
          className="hidden h-8 w-8 shrink-0 items-center justify-center rounded border border-transparent text-[#374151] transition hover:bg-[#F3F4F6] hover:text-[#111827] lg:inline-flex"
        >
          <Menu className="h-[18px] w-[18px]" />
        </button>

        <button
          type="button"
          onClick={onOpenMobileMenu}
          aria-label="Mở menu điều hướng"
          className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded border border-[#E5E7EB] text-[#374151] transition hover:bg-[#F3F4F6] lg:hidden"
        >
          <Menu className="h-[18px] w-[18px]" />
        </button>

        <Link to={homePath} className="flex min-w-0 items-center gap-2.5">
          <img
            src="/ptit-logo.png"
            alt="Logo PTIT"
            className="h-8 w-8 shrink-0 object-contain"
          />
          <div className="min-w-0">
            <div className="hidden truncate text-[11px] leading-tight text-[#6B7280] sm:block">
              Hệ thống quản lý mượn trả thiết bị
            </div>
            <div className="max-w-[200px] truncate text-[13.5px] font-bold leading-tight text-[#C8102E] sm:max-w-none">
              Học viện Công nghệ Bưu chính Viễn thông
            </div>
          </div>
        </Link>
      </div>

      {/* Right cluster: Term pills + Utilities + Account Dropdown */}
      <div className="flex shrink-0 items-center gap-2 text-xs whitespace-nowrap sm:gap-2.5">
        <span className="hidden items-center rounded border border-[#D8DCE3] bg-white px-2.5 py-1 text-xs text-[#374151] xl:inline-flex">
          Năm học 2025-2026
        </span>
        <span className="hidden items-center rounded border border-[#D8DCE3] bg-white px-2.5 py-1 text-xs text-[#374151] xl:inline-flex">
          Học kỳ II
        </span>

        {user && (
          <>
            <span
              className={`hidden rounded-full px-2.5 py-0.5 text-[11px] font-medium md:inline-flex ${
                ROLE_BADGE_STYLES[user.vaiTro] || 'bg-[#F3F4F6] text-[#374151]'
              }`}
            >
              {ROLE_LABELS[user.vaiTro] || user.vaiTro}
            </span>

            <Link
              to={homePath}
              title="Trang chủ"
              aria-label="Trang chủ"
              className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded text-[#4B5563] transition hover:bg-[#F3F4F6] hover:text-[#111827]"
            >
              <Home className="h-[17px] w-[17px]" />
            </Link>

            <Link
              to={bellTarget}
              title={isBorrower ? 'Thông báo và nhắc hạn trả' : 'Danh sách phiếu mượn cần xử lý'}
              aria-label="Thông báo"
              className="relative inline-flex h-8 w-8 shrink-0 items-center justify-center rounded text-[#4B5563] transition hover:bg-[#FFF1F2] hover:text-[#C8102E]"
            >
              <Bell className="h-[17px] w-[17px]" />
              {unreadCount > 0 && (
                <span className="tabular-nums absolute top-0.5 right-0.5 inline-flex min-w-[16px] items-center justify-center rounded-full bg-[#C8102E] px-1 text-[10px] font-semibold leading-4 text-white">
                  {unreadCount > 99 ? '99+' : unreadCount}
                </span>
              )}
            </Link>

            <div className="relative" ref={dropdownRef}>
              <button
                type="button"
                onClick={() => setMenuOpen((prev) => !prev)}
                aria-expanded={menuOpen}
                aria-haspopup="menu"
                className="inline-flex items-center gap-1.5 rounded-full py-0.5 pr-1 pl-0.5 transition hover:bg-[#F3F4F6]"
                title={user.hoTen || user.tenDangNhap}
              >
                <span className="inline-flex h-8 w-8 items-center justify-center rounded-full border border-[#FECDD3] bg-[#FFF1F2] text-xs font-bold text-[#C8102E]">
                  {getInitials(user.hoTen || user.tenDangNhap)}
                </span>
                <ChevronDown className="h-3.5 w-3.5 text-[#6B7280]" />
              </button>

              {menuOpen && (
                <div
                  role="menu"
                  className="absolute right-0 mt-1.5 w-56 overflow-hidden rounded border border-[#E5E7EB] bg-white shadow-lg"
                >
                  <div className="border-b border-[#E5E7EB] bg-[#F9FAFB] px-3.5 py-2.5">
                    <div className="truncate text-[13px] font-semibold text-[#111827]">
                      {user.hoTen || user.tenDangNhap}
                    </div>
                    <div className="mt-0.5 truncate text-[11px] text-[#6B7280]">
                      {ROLE_LABELS[user.vaiTro] || user.vaiTro}
                    </div>
                  </div>
                  <div className="py-1">
                    <Link
                      to="/profile"
                      role="menuitem"
                      className="flex items-center gap-2 px-3.5 py-2 text-xs text-[#374151] transition hover:bg-[#F3F4F6] hover:text-[#111827]"
                    >
                      <UserCircle className="h-4 w-4 text-[#6B7280]" />
                      <span>Hồ sơ cá nhân</span>
                    </Link>
                    <button
                      type="button"
                      role="menuitem"
                      onClick={handleLogout}
                      className="flex w-full items-center gap-2 px-3.5 py-2 text-left text-xs text-[#C8102E] transition hover:bg-[#FFF1F2]"
                    >
                      <LogOut className="h-4 w-4" />
                      <span>Đăng xuất</span>
                    </button>
                  </div>
                </div>
              )}
            </div>
          </>
        )}
      </div>
    </header>
  );
}
