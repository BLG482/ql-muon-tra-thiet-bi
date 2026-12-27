import { NavLink } from 'react-router-dom';
import {
  ChevronLeft,
  ChevronRight,
  ClipboardCheck,
  History,
  LayoutDashboard,
  Search,
  Settings,
  UserCircle,
  Wrench,
  X,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { ROLE_LABELS, ROLES } from '../../utils/constants';

const MENU_GROUPS = [
  {
    key: 'borrow',
    label: 'Mượn và trả',
    items: [
      {
        to: '/borrow/catalog',
        label: 'Tra cứu và đăng ký mượn',
        icon: Search,
        roles: [ROLES.BORROWER, ROLES.STAFF, ROLES.ADMIN],
      },
      {
        to: '/borrow/history',
        label: 'Lịch sử mượn trả',
        icon: History,
        roles: [ROLES.BORROWER, ROLES.STAFF, ROLES.ADMIN],
      },
    ],
  },
  {
    key: 'operations',
    label: 'Vận hành kho',
    items: [
      {
        to: '/staff/loans',
        label: 'Duyệt phiếu và giao nhận',
        icon: ClipboardCheck,
        roles: [ROLES.STAFF, ROLES.ADMIN],
      },
      {
        to: '/staff/maintenance',
        label: 'Cá thể, kiểm kê và bảo trì',
        icon: Wrench,
        roles: [ROLES.STAFF, ROLES.ADMIN],
      },
    ],
  },
  {
    key: 'admin',
    label: 'Quản trị',
    items: [
      {
        to: '/admin/dashboard',
        label: 'Tổng quan kho và KPI',
        icon: LayoutDashboard,
        roles: [ROLES.ADMIN],
      },
      {
        to: '/admin/system',
        label: 'Quản trị hệ thống',
        icon: Settings,
        roles: [ROLES.ADMIN],
      },
    ],
  },
  {
    key: 'account',
    label: 'Tài khoản',
    items: [
      {
        to: '/profile',
        label: 'Hồ sơ cá nhân',
        icon: UserCircle,
        roles: [ROLES.BORROWER, ROLES.STAFF, ROLES.ADMIN],
      },
    ],
  },
];

function SidebarContent({
  user,
  collapsed = false,
  onToggleCollapse,
  onNavigate,
  showClose = false,
  onClose,
}) {
  const groups = MENU_GROUPS.map((g) => ({
    ...g,
    items: g.items.filter((item) => item.roles.includes(user?.vaiTro)),
  })).filter((g) => g.items.length > 0);

  return (
    <div className="flex h-full flex-col justify-between border-r border-[#353A42] bg-[#262A30] text-neutral-200">
      <div className="min-h-0 flex-1 overflow-y-auto">
        <div
          className={`flex items-center border-b border-white/10 ${
            collapsed ? 'justify-center px-2 py-3' : 'justify-between gap-2 px-3.5 py-3'
          }`}
        >
          <div className={`flex min-w-0 items-center ${collapsed ? 'justify-center' : 'gap-2.5'}`}>
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded bg-white p-1">
              <img src="/ptit-logo.png" alt="Logo PTIT" className="h-full w-full object-contain" />
            </div>
            {!collapsed && (
              <div className="min-w-0">
                <div className="truncate text-[13px] font-semibold tracking-tight text-white">
                  Quản lý Thiết bị
                </div>
                <div className="truncate text-[11px] text-neutral-400">PTIT — E23CQCE01-N</div>
              </div>
            )}
          </div>
          {showClose && (
            <button
              type="button"
              onClick={onClose}
              aria-label="Đóng thanh điều hướng"
              className="rounded p-1 text-neutral-300 hover:bg-white/10 hover:text-white"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>

        <nav className={`py-3 ${collapsed ? 'space-y-2 px-1.5' : 'space-y-3.5 px-2'}`} aria-label="Điều hướng chính">
          {groups.map((group, gIdx) => (
            <div key={group.key} className="space-y-0.5">
              {collapsed ? (
                gIdx > 0 && <div className="mx-2 my-1.5 border-t border-white/10" />
              ) : (
                <div className="px-2.5 pb-1 text-[11px] font-medium text-neutral-400">
                  {group.label}
                </div>
              )}
              {group.items.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    onClick={onNavigate}
                    title={collapsed ? item.label : undefined}
                    className={({ isActive }) =>
                      `flex items-center rounded-sm border-l-[3px] text-[12.5px] transition ${
                        collapsed ? 'justify-center px-0 py-2' : 'gap-2.5 px-2.5 py-2'
                      } ${
                        isActive
                          ? 'border-[#C8102E] bg-[#333840] font-semibold text-white'
                          : 'border-transparent font-normal text-neutral-300 hover:bg-white/8 hover:text-white'
                      }`
                    }
                  >
                    <Icon className="h-4 w-4 shrink-0 opacity-90" />
                    {!collapsed && <span className="truncate">{item.label}</span>}
                  </NavLink>
                );
              })}
            </div>
          ))}
        </nav>
      </div>

      <div className="border-t border-white/10">
        {!collapsed && (
          <div className="border-b border-white/10 px-3.5 py-2.5 text-xs">
            <div className="text-[11px] text-neutral-400">Phiên đăng nhập</div>
            <div className="mt-0.5 truncate font-semibold text-white">
              {user?.hoTen || user?.tenDangNhap || '—'}
            </div>
            <div className="mt-0.5 text-[11px] text-neutral-300">
              {ROLE_LABELS[user?.vaiTro] || '—'}
            </div>
          </div>
        )}
        {onToggleCollapse && (
          <button
            type="button"
            onClick={onToggleCollapse}
            title={collapsed ? 'Mở rộng thanh điều hướng' : 'Thu gọn thanh điều hướng'}
            aria-label={collapsed ? 'Mở rộng thanh điều hướng' : 'Thu gọn thanh điều hướng'}
            className={`flex w-full items-center py-2.5 text-xs text-neutral-300 transition hover:bg-white/8 hover:text-white ${
              collapsed ? 'justify-center px-2' : 'gap-2 px-3.5'
            }`}
          >
            {collapsed ? (
              <ChevronRight className="h-4 w-4 shrink-0" />
            ) : (
              <>
                <ChevronLeft className="h-4 w-4 shrink-0" />
                <span>Thu gọn</span>
              </>
            )}
          </button>
        )}
      </div>
    </div>
  );
}

export default function Sidebar({
  collapsed = false,
  onToggleCollapse,
  mobileOpen = false,
  onClose,
}) {
  const { user } = useAuth();

  return (
    <>
      <aside
        className={`sticky top-0 hidden h-screen shrink-0 transition-[width] duration-150 lg:block ${
          collapsed ? 'w-16' : 'w-60'
        }`}
      >
        <SidebarContent
          user={user}
          collapsed={collapsed}
          onToggleCollapse={onToggleCollapse}
        />
      </aside>

      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-black/50 backdrop-blur-[1px]"
            onClick={onClose}
            aria-hidden="true"
          />
          <aside className="relative z-10 h-full w-60 max-w-[85vw] shadow-xl">
            <SidebarContent user={user} showClose onClose={onClose} onNavigate={onClose} />
          </aside>
        </div>
      )}
    </>
  );
}
