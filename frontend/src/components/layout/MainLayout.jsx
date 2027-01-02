import { Fragment, useMemo, useState } from 'react';
import { Link, Outlet, useLocation } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { DEFAULT_HOME_BY_ROLE, ROLES } from '../../utils/constants';
import Sidebar from './Sidebar';
import Navbar from './Navbar';

function getBreadcrumbs(pathname, search, role) {
  const tab = new URLSearchParams(search).get('tab');
  const isBorrower = role === ROLES.BORROWER;

  if (pathname === '/admin/dashboard') {
    return ['Tổng quan'];
  }
  if (pathname === '/admin/accounts') {
    return ['Quản lý tài khoản'];
  }
  if (pathname === '/staff/loans') {
    return ['Mượn, trả thiết bị', 'Quản lý mượn, trả'];
  }
  if (pathname === '/borrow/catalog') {
    return [
      'Mượn, trả thiết bị',
      isBorrower ? 'Tra cứu & đăng ký mượn' : 'Tra cứu tồn kho khả dụng',
    ];
  }
  if (pathname === '/borrow/history') {
    return [
      'Mượn, trả thiết bị',
      isBorrower ? 'Lịch sử mượn trả' : 'Nhật ký lịch sử mượn trả',
    ];
  }
  if (pathname === '/staff/maintenance') {
    if (tab === 'INVENTORY') return ['Cơ sở vật chất', 'Kiểm kê kho'];
    if (tab === 'MAINTENANCE') return ['Cơ sở vật chất', 'Bảo trì & Sửa chữa'];
    return ['Cơ sở vật chất', 'Thiết bị & tem QR'];
  }
  if (pathname === '/admin/system') {
    if (tab === 'MODELS') return ['Quản lý khai báo', 'Mẫu thiết bị & Hình ảnh'];
    if (tab === 'POLICIES_CONFIG') return ['Quản lý khai báo', 'Chính sách & Cấu hình'];
    return ['Quản lý khai báo', 'Danh mục & Phòng kho'];
  }
  if (pathname === '/profile') {
    return ['Hồ sơ cá nhân'];
  }
  return ['Hệ thống'];
}

export default function MainLayout() {
  const { user } = useAuth();
  const location = useLocation();
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const [sidebarCollapsed, setSidebarCollapsed] = useState(() => {
    try {
      return localStorage.getItem('ptit_sidebar_collapsed') === '1';
    } catch {
      return false;
    }
  });

  const saveCollapsed = (val) => {
    setSidebarCollapsed(val);
    try {
      localStorage.setItem('ptit_sidebar_collapsed', val ? '1' : '0');
    } catch {
      // Bỏ qua lỗi localStorage
    }
  };

  const handleToggleCollapse = () => {
    saveCollapsed(!sidebarCollapsed);
  };

  const homePath = DEFAULT_HOME_BY_ROLE[user?.vaiTro] || '/profile';
  const crumbs = useMemo(
    () => getBreadcrumbs(location.pathname, location.search, user?.vaiTro),
    [location.pathname, location.search, user?.vaiTro]
  );

  return (
    <div className="flex min-h-screen flex-col bg-white text-[#1D2126]">
      <Navbar
        onToggleSidebar={handleToggleCollapse}
        onOpenMobileMenu={() => setMobileNavOpen(true)}
      />
      <div className="flex min-w-0 flex-1">
        <Sidebar
          collapsed={sidebarCollapsed}
          onExpand={() => saveCollapsed(false)}
          mobileOpen={mobileNavOpen}
          onClose={() => setMobileNavOpen(false)}
        />
        <main className="min-w-0 flex-1 bg-white px-4 py-3.5 lg:px-6 lg:py-4">
          <div className="mx-auto max-w-[1480px]">
            <nav
              aria-label="Đường dẫn trang"
              className="mb-2 flex flex-wrap items-center gap-1.5 text-[12px] text-[#6B7280]"
            >
              <Link to={homePath} className="transition hover:text-[#C8102E]">
                Trang chủ
              </Link>
              {crumbs.map((label, idx) => (
                <Fragment key={`${label}-${idx}`}>
                  <ChevronRight className="h-3.5 w-3.5 shrink-0 text-[#9CA3AF]" />
                  <span
                    className={
                      idx === crumbs.length - 1
                        ? 'font-medium text-[#111827]'
                        : 'text-[#6B7280]'
                    }
                  >
                    {label}
                  </span>
                </Fragment>
              ))}
            </nav>
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  );
}
