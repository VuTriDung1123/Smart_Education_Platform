import axiosClient from '../api/axiosClient';

const authService = {
    login: async (username, password) => {
        const response = await axiosClient.post('/auth/login', { username, password });
        const data = response.data;
        if (data.token) {
            localStorage.setItem('token', data.token);
            localStorage.setItem('userId', data.userId || '');
            localStorage.setItem('username', data.username || username);
            localStorage.setItem('fullName', data.fullName || username);
            localStorage.setItem('avatarUrl', data.avatarUrl || '');
            const primaryRole = Array.isArray(data.roles) && data.roles.length > 0 ? data.roles[0] : '';
            localStorage.setItem('role', primaryRole);
        }
        return data;
    },

    me: async () => (await axiosClient.get('/auth/me')).data,

    changePassword: async (currentPassword, newPassword) => {
        const res = (await axiosClient.put('/auth/change-password', { currentPassword, newPassword })).data;
        if (res.token) {
            localStorage.setItem('token', res.token);
        }
        return res;
    },

    logout: async () => {
        try {
            if (localStorage.getItem('token')) {
                await axiosClient.post('/auth/logout');
            }
        } catch {
            // Ignore errors during logout cleanup
        } finally {
            localStorage.clear();
        }
    },

    getActiveSemester: async () => (await axiosClient.get('/semesters/active')).data,
};

export default authService;
