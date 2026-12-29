import { Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from './context/AuthContext';
import { DEFAULT_HOME_BY_ROLE, ROLES } from './utils/constants';
import MainLayout from './components/layout/MainLayout';
import ProtectedRoute from './components/common/ProtectedRoute';
import LoginPage from './pages/auth/LoginPage';
import ProfilePage from './pages/auth/ProfilePage';
import CatalogBorrowPage from './pages/borrower/CatalogBorrowPage';
import BorrowHistoryPage from './pages/borrower/BorrowHistoryPage';
import LoanManagementPage from './pages/staff/LoanManagementPage';
import MaintenanceInventoryPage from './pages/staff/MaintenanceInventoryPage';
import InventoryDashboardPage from './pages/admin/InventoryDashboardPage';
import SystemAdminPage from './pages/admin/SystemAdminPage';
import AccountManagementPage from './pages/admin/AccountManagementPage';

function HomeRedirect() {
  const { user, isAuthenticated } = useAuth();
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }
  return <Navigate to={DEFAULT_HOME_BY_ROLE[user?.vaiTro] || '/profile'} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<MainLayout />}>
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/borrow/catalog" element={<CatalogBorrowPage />} />
          <Route path="/borrow/history" element={<BorrowHistoryPage />} />

          <Route element={<ProtectedRoute allowedRoles={[ROLES.STAFF, ROLES.ADMIN]} />}>
            <Route path="/staff/loans" element={<LoanManagementPage />} />
            <Route path="/staff/maintenance" element={<MaintenanceInventoryPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={[ROLES.ADMIN]} />}>
            <Route path="/admin/dashboard" element={<InventoryDashboardPage />} />
            <Route path="/admin/system" element={<SystemAdminPage />} />
            <Route path="/admin/accounts" element={<AccountManagementPage />} />
          </Route>
        </Route>
      </Route>

      <Route path="*" element={<HomeRedirect />} />
    </Routes>
  );
}
