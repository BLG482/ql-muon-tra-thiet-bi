import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Bell, ChevronRight, LogOut, Menu } from 'lucide-react';
import { muonTraApi } from '../../api/muonTraApi';
import { useAuth } from '../../context/AuthContext';
import { ROLE_BADGE_STYLES, ROLE_LABELS, ROLES } from '../../utils/constants';

const ROUTE_TITLES = {
  '/borrow/catalog': ['Mượn và trả', 'Tra cứu và đăng ký mượn'],
  '/borrow/history': ['Mượn và trả', 'Lịch sử mượn trả'],
  '/staff/loans': ['Vận hành kho', 'Duyệt phiếu và giao nhận'],
  '/staff/maintenance': ['Vận hành kho', 'Cá thể, kiểm kê và bảo trì'],
  '/admin/dashboard': ['Quản trị', 'Tổng quan kho và KPI'],
  '/admin/system': ['Quản trị', 'Quản trị hệ thống'],
  '/profile': ['Tài khoản', 'Hồ sơ cá nhân'],
};

export default function Navbar({ onOpenMenu }) {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);

  const isBorrower = user?.vaiTro === ROLES.BORROWER;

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

  const crumbs = ROUTE_TITLES[location.pathname] || ['Trang chủ'];

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <header className="sticky top-0 z-30 flex h-12 min-w-0 shrink-0 items-center justify-between gap-3 border-b border-[#D8DCE3] bg-white px-4 lg:px-5">
      <div className="flex min-w-0 items-center gap-2 overflow-hidden text-[13px] whitespace-nowrap">
        <button
          type="button"
          onClick={onOpenMenu}
          aria-label="Mở menu điều hướng"
          className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded border border-[#D8DCE3] text-[#5C6370] hover:bg-neutral-50 lg:hidden"
        >
          <Menu className="h-4 w-4" />
        </button>

        {crumbs.map((label, idx) => (
          <span key={label} className="flex min-w-0 items-center gap-1.5">
            {idx > 0 && (
              <ChevronRight className="hidden h-3.5 w-3.5 shrink-0 text-neutral-300 sm:inline" />
            )}
            <span
              className={
                idx === crumbs.length - 1
                  ? 'truncate font-semibold text-[#1D2126]'
                  : 'hidden font-normal text-[#5C6370] sm:inline'
              }
            >
              {label}
            </span>
          </span>
        ))}
      </div>

      <div className="flex shrink-0 items-center gap-2 text-xs whitespace-nowrap sm:gap-2.5">
        {user && (
          <>
            {isBorrower && (
              <Link
                to="/borrow/history?panel=notifications"
                className="relative inline-flex h-7 w-7 shrink-0 items-center justify-center rounded border border-[#D8DCE3] bg-white text-[#5C6370] transition hover:border-[#FECDD3] hover:bg-[#FFF1F2] hover:text-[#C8102E]"
                title="Thông báo và nhắc hạn trả"
                aria-label="Thông báo"
              >
                <Bell className="h-3.5 w-3.5" />
                {unreadCount > 0 && (
                  <span className="tabular-nums absolute -top-1.5 -right-1.5 inline-flex min-w-[16px] items-center justify-center rounded-sm bg-[#C8102E] px-1 text-[10px] font-semibold leading-4 text-white">
                    {unreadCount > 99 ? '99+' : unreadCount}
                  </span>
                )}
              </Link>
            )}
            <span
              className={`hidden rounded-sm px-2 py-0.5 text-[11px] font-medium md:inline-block ${
                ROLE_BADGE_STYLES[user.vaiTro] || 'bg-neutral-100 text-neutral-700'
              }`}
            >
              {ROLE_LABELS[user.vaiTro] || user.vaiTro}
            </span>
            <Link
              to="/profile"
              className="hidden max-w-[160px] truncate text-[12.5px] font-medium text-[#1D2126] hover:text-[#C8102E] sm:inline"
              title="Xem hồ sơ cá nhân"
            >
              {user.hoTen || user.tenDangNhap}
            </Link>
            <button
              type="button"
              onClick={handleLogout}
              className="inline-flex shrink-0 items-center gap-1.5 rounded border border-[#D8DCE3] bg-white px-2.5 py-1 text-xs font-medium text-[#1D2126] transition hover:border-[#FECDD3] hover:bg-[#FFF1F2] hover:text-[#C8102E]"
            >
              <LogOut className="h-3.5 w-3.5" />
              <span>Đăng xuất</span>
            </button>
          </>
        )}
      </div>
    </header>
  );
}
