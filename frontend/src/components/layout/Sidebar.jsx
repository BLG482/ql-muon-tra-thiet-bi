import { useEffect, useMemo, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import {
  ArrowLeftRight,
  Boxes,
  ChevronDown,
  ChevronUp,
  ClipboardCheck,
  ClipboardList,
  FolderTree,
  History,
  Layers,
  LayoutDashboard,
  Package,
  QrCode,
  Search,
  Settings,
  UserCircle,
  Users,
  Wrench,
  X,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { ROLE_LABELS, ROLES } from '../../utils/constants';

const NAV_TREE = [
  {
    type: 'link',
    key: 'dashboard',
    to: '/admin/dashboard',
    label: 'Tổng quan',
    icon: LayoutDashboard,
    roles: [ROLES.ADMIN],
  },
  {
    type: 'group',
    key: 'borrow',
    label: 'Mượn, trả thiết bị',
    icon: ArrowLeftRight,
    roles: [ROLES.BORROWER, ROLES.STAFF, ROLES.ADMIN],
    children: [
      {
        to: '/staff/loans',
        label: 'Quản lý mượn, trả',
        icon: ClipboardCheck,
        roles: [ROLES.STAFF, ROLES.ADMIN],
      },
      {
        to: '/borrow/catalog',
        label: 'Tra cứu & đăng ký mượn',
        staffLabel: 'Tra cứu tồn kho khả dụng',
        icon: Search,
        roles: [ROLES.BORROWER, ROLES.STAFF, ROLES.ADMIN],
      },
      {
        to: '/borrow/history',
        label: 'Lịch sử mượn trả',
        staffLabel: 'Nhật ký lịch sử mượn trả',
        icon: History,
        roles: [ROLES.BORROWER, ROLES.STAFF, ROLES.ADMIN],
      },
    ],
  },
  {
    type: 'group',
    key: 'assets',
    label: 'Cơ sở vật chất',
    icon: Boxes,
    roles: [ROLES.STAFF, ROLES.ADMIN],
    children: [
      {
        to: '/staff/maintenance?tab=UNITS',
        label: 'Thiết bị & tem QR',
        icon: QrCode,
        roles: [ROLES.STAFF, ROLES.ADMIN],
      },
      {
        to: '/staff/maintenance?tab=INVENTORY',
        label: 'Kiểm kê kho',
        icon: ClipboardList,
        roles: [ROLES.STAFF, ROLES.ADMIN],
      },
      {
        to: '/staff/maintenance?tab=MAINTENANCE',
        label: 'Bảo trì & Sửa chữa',
        icon: Wrench,
        roles: [ROLES.STAFF, ROLES.ADMIN],
      },
    ],
  },
  {
    type: 'group',
    key: 'config',
    label: 'Quản lý khai báo',
    icon: FolderTree,
    roles: [ROLES.ADMIN],
    children: [
      {
        to: '/admin/system?tab=CATEGORIES_ROOMS',
        label: 'Danh mục & Phòng kho',
        icon: Layers,
        roles: [ROLES.ADMIN],
      },
      {
        to: '/admin/system?tab=MODELS',
        label: 'Mẫu thiết bị & Hình ảnh',
        icon: Package,
        roles: [ROLES.ADMIN],
      },
      {
        to: '/admin/system?tab=POLICIES_CONFIG',
        label: 'Chính sách & Cấu hình',
        icon: Settings,
        roles: [ROLES.ADMIN],
      },
    ],
  },
  {
    type: 'link',
    key: 'users',
    to: '/admin/accounts',
    label: 'Quản lý tài khoản',
    icon: Users,
    roles: [ROLES.ADMIN],
  },
  {
    type: 'link',
    key: 'profile',
    to: '/profile',
    label: 'Hồ sơ cá nhân',
    icon: UserCircle,
    roles: [ROLES.BORROWER, ROLES.STAFF, ROLES.ADMIN],
  },
];

function getDefaultTabForPath(pathname) {
  if (pathname === '/staff/maintenance') return 'UNITS';
  if (pathname === '/admin/system') return 'CATEGORIES_ROOMS';
  return null;
}

function isItemActive(to, location) {
  const [targetPath, targetQuery] = to.split('?');
  if (location.pathname !== targetPath) return false;
  if (!targetQuery) return true;
  const targetTab = new URLSearchParams(targetQuery).get('tab');
  const currentTab =
    new URLSearchParams(location.search).get('tab') || getDefaultTabForPath(location.pathname);
  return currentTab === targetTab;
}

function SidebarContent({
  user,
  collapsed = false,
  onExpand,
  onNavigate,
  showClose = false,
  onClose,
}) {
  const location = useLocation();

  const visibleTree = useMemo(() => {
    const role = user?.vaiTro;
    return NAV_TREE.filter((entry) => entry.roles.includes(role))
      .map((entry) => {
        if (entry.type !== 'group') return entry;
        return {
          ...entry,
          children: entry.children.filter((c) => c.roles.includes(role)),
        };
      })
      .filter((entry) => entry.type !== 'group' || entry.children.length > 0);
  }, [user?.vaiTro]);

  const activeGroupKey = useMemo(() => {
    const found = visibleTree.find(
      (entry) =>
        entry.type === 'group' && entry.children.some((child) => isItemActive(child.to, location))
    );
    return found ? found.key : null;
  }, [visibleTree, location]);

  const [openGroups, setOpenGroups] = useState(() => {
    const init = {};
    if (activeGroupKey) init[activeGroupKey] = true;
    return init;
  });

  useEffect(() => {
    if (activeGroupKey) {
      setOpenGroups((prev) => (prev[activeGroupKey] ? prev : { ...prev, [activeGroupKey]: true }));
    }
  }, [activeGroupKey]);

  const toggleGroup = (key) => {
    if (collapsed && onExpand) {
      onExpand();
      setOpenGroups((prev) => ({ ...prev, [key]: true }));
      return;
    }
    setOpenGroups((prev) => ({ ...prev, [key]: !prev[key] }));
  };

  return (
    <div className="flex h-full flex-col justify-between bg-white text-[#374151]">
      <div className="min-h-0 flex-1 overflow-y-auto">
        {showClose && (
          <div className="flex h-[54px] items-center justify-between border-b border-[#E5E7EB] px-3.5">
            <div className="flex min-w-0 items-center gap-2">
              <img src="/ptit-logo.png" alt="Logo PTIT" className="h-7 w-7 shrink-0 object-contain" />
              <span className="truncate text-xs font-bold text-[#C8102E]">
                PTIT — Quản lý thiết bị
              </span>
            </div>
            <button
              type="button"
              onClick={onClose}
              aria-label="Đóng thanh điều hướng"
              className="rounded p-1 text-[#6B7280] hover:bg-[#F3F4F6] hover:text-[#111827]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        )}

        <nav className="py-2" aria-label="Điều hướng chính">
          {visibleTree.map((entry) => {
            const Icon = entry.icon;

            if (entry.type === 'link') {
              const active = isItemActive(entry.to, location);
              return (
                <Link
                  key={entry.key}
                  to={entry.to}
                  onClick={onNavigate}
                  title={collapsed ? entry.label : undefined}
                  className={`flex items-center text-[13px] transition ${
                    collapsed ? 'justify-center px-0 py-2.5' : 'gap-2.5 px-3.5 py-2.5'
                  } ${
                    active
                      ? 'bg-[#C8102E] font-semibold text-white'
                      : 'text-[#374151] hover:bg-[#F3F4F6] hover:text-[#111827]'
                  }`}
                >
                  <Icon className={`h-4 w-4 shrink-0 ${active ? 'text-white' : 'text-[#6B7280]'}`} />
                  {!collapsed && <span className="truncate">{entry.label}</span>}
                </Link>
              );
            }

            const hasActiveChild = activeGroupKey === entry.key;
            const isExpanded = !collapsed && Boolean(openGroups[entry.key]);

            return (
              <div key={entry.key}>
                <button
                  type="button"
                  onClick={() => toggleGroup(entry.key)}
                  aria-expanded={isExpanded}
                  title={collapsed ? entry.label : undefined}
                  className={`flex w-full items-center text-left text-[13px] transition ${
                    collapsed ? 'justify-center px-0 py-2.5' : 'justify-between gap-2 px-3.5 py-2.5'
                  } ${
                    hasActiveChild
                      ? 'bg-[#C8102E] font-semibold text-white'
                      : 'bg-white text-[#374151] hover:bg-[#F3F4F6] hover:text-[#111827]'
                  }`}
                >
                  <span className={`flex min-w-0 items-center ${collapsed ? '' : 'gap-2.5'}`}>
                    <Icon
                      className={`h-4 w-4 shrink-0 ${
                        hasActiveChild ? 'text-white' : 'text-[#6B7280]'
                      }`}
                    />
                    {!collapsed && <span className="truncate">{entry.label}</span>}
                  </span>
                  {!collapsed &&
                    (isExpanded ? (
                      <ChevronUp
                        className={`h-3.5 w-3.5 shrink-0 ${
                          hasActiveChild ? 'text-white' : 'text-[#9CA3AF]'
                        }`}
                      />
                    ) : (
                      <ChevronDown
                        className={`h-3.5 w-3.5 shrink-0 ${
                          hasActiveChild ? 'text-white' : 'text-[#9CA3AF]'
                        }`}
                      />
                    ))}
                </button>

                {isExpanded && (
                  <div className="bg-white py-1">
                    {entry.children.map((child) => {
                      const ChildIcon = child.icon;
                      const childActive = isItemActive(child.to, location);
                      const childLabel =
                        user?.vaiTro !== ROLES.BORROWER && child.staffLabel
                          ? child.staffLabel
                          : child.label;
                      return (
                        <Link
                          key={child.to}
                          to={child.to}
                          onClick={onNavigate}
                          className={`flex items-center gap-2.5 border-l-[3px] py-2 pr-3 pl-8 text-[12.5px] transition ${
                            childActive
                              ? 'border-[#C8102E] bg-[#FFF1F2] font-semibold text-[#C8102E]'
                              : 'border-transparent text-[#4B5563] hover:bg-[#F9FAFB] hover:text-[#111827]'
                          }`}
                        >
                          <ChildIcon
                            className={`h-3.5 w-3.5 shrink-0 ${
                              childActive ? 'text-[#C8102E]' : 'text-[#9CA3AF]'
                            }`}
                          />
                          <span className="truncate">{childLabel}</span>
                        </Link>
                      );
                    })}
                  </div>
                )}
              </div>
            );
          })}
        </nav>
      </div>

      {!collapsed && (
        <div className="border-t border-[#E5E7EB] px-3.5 py-2.5 text-[11.5px]">
          <div className="truncate font-semibold text-[#111827]">
            {user?.hoTen || user?.tenDangNhap || '—'}
          </div>
          <div className="mt-0.5 truncate text-[11px] text-[#6B7280]">
            {ROLE_LABELS[user?.vaiTro] || '—'}
          </div>
        </div>
      )}
    </div>
  );
}

export default function Sidebar({
  collapsed = false,
  onExpand,
  mobileOpen = false,
  onClose,
}) {
  const { user } = useAuth();

  return (
    <>
      <aside
        className={`sticky top-[54px] hidden h-[calc(100vh-54px)] shrink-0 border-r border-[#E5E7EB] bg-white transition-[width] duration-150 lg:block ${
          collapsed ? 'w-[56px]' : 'w-[236px]'
        }`}
      >
        <SidebarContent user={user} collapsed={collapsed} onExpand={onExpand} />
      </aside>

      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-black/40 backdrop-blur-[1px]"
            onClick={onClose}
            aria-hidden="true"
          />
          <aside className="relative z-10 h-full w-[256px] max-w-[85vw] border-r border-[#E5E7EB] bg-white shadow-xl">
            <SidebarContent user={user} showClose onClose={onClose} onNavigate={onClose} />
          </aside>
        </div>
      )}
    </>
  );
}
