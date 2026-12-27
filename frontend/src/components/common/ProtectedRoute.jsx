import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { DEFAULT_HOME_BY_ROLE } from '../../utils/constants';

export default function ProtectedRoute({ allowedRoles }) {
  const { user, isAuthenticated } = useAuth();
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }
  if (allowedRoles && !allowedRoles.includes(user?.vaiTro)) {
    const fallback = DEFAULT_HOME_BY_ROLE[user?.vaiTro] || '/login';
    return <Navigate to={fallback} replace />;
  }
  return <Outlet />;
}
