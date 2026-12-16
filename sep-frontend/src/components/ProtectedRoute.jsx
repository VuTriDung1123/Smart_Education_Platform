import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/authContext';

const homePathForRole = (role) => {
    if (role === 'ADMIN') return '/admin';
    if (role === 'LECTURER') return '/lecturer';
    if (role === 'STUDENT') return '/student';
    return '/login';
};

export default function ProtectedRoute({ allowedRoles, children }) {
    const { user } = useAuth();

    if (!user || !user.token) {
        return <Navigate to="/login" replace />;
    }

    if (allowedRoles && allowedRoles.length > 0 && !allowedRoles.includes(user.role)) {
        return <Navigate to={homePathForRole(user.role)} replace />;
    }

    return children;
}
