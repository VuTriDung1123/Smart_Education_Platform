import { useCallback, useState } from 'react';
import authService from '../services/authService';
import { AuthContext } from './authContext';

const readStoredUser = () => {
    const token = localStorage.getItem('token');
    if (!token) return null;
    const role = localStorage.getItem('role');
    return {
        token,
        userId: localStorage.getItem('userId'),
        username: localStorage.getItem('username') || '',
        fullName: localStorage.getItem('fullName') || localStorage.getItem('username') || '',
        role: role || '',
        avatarUrl: localStorage.getItem('avatarUrl') || '',
    };
};

export default function AuthProvider({ children }) {
    const [user, setUser] = useState(readStoredUser);

    const login = useCallback(async (username, password) => {
        const data = await authService.login(username, password);
        setUser(readStoredUser());
        return data;
    }, []);

    const logout = useCallback(async () => {
        await authService.logout();
        setUser(null);
    }, []);

    const refreshUser = useCallback(async () => {
        try {
            const me = await authService.me();
            if (me?.fullName) localStorage.setItem('fullName', me.fullName);
            if (me?.avatarUrl) localStorage.setItem('avatarUrl', me.avatarUrl);
            if (me?.userId) localStorage.setItem('userId', me.userId);
            if (me?.roles?.[0]) localStorage.setItem('role', me.roles[0]);
            setUser(readStoredUser());
            return me;
        } catch {
            return null;
        }
    }, []);

    return (
        <AuthContext.Provider value={{ user, login, logout, refreshUser }}>
            {children}
        </AuthContext.Provider>
    );
}
