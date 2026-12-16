import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api';

const axiosClient = axios.create({
    baseURL: API_BASE_URL,
    headers: {
        'Content-Type': 'application/json',
    },
});

axiosClient.interceptors.request.use(
    (config) => {
        const url = config.url || '';
        const isPublicAuth = url.includes('/auth/login') || url.includes('/users/register');
        const token = localStorage.getItem('token');
        if (token && !isPublicAuth) {
            config.headers['Authorization'] = `Bearer ${token}`;
        }
        return config;
    },
    (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
    (response) => response,
    (error) => {
        const status = error.response?.status;
        const reqUrl = error.config?.url || '';
        const backendData = error.response?.data;

        let message = error.message || 'Đã xảy ra lỗi kết nối máy chủ!';
        if (typeof backendData === 'string' && backendData.trim()) {
            message = backendData;
        } else if (backendData && typeof backendData === 'object' && backendData.message) {
            message = backendData.message;
        }
        error.userMessage = message;

        if (status === 401 && !reqUrl.includes('/auth/login')) {
            localStorage.clear();
            if (window.location.pathname !== '/login') {
                window.location.replace('/login');
            }
        }
        return Promise.reject(error);
    }
);

export const getErrorMessage = (error, fallback = 'Có lỗi xảy ra!') => {
    return error?.userMessage || error?.response?.data?.message || (typeof error?.response?.data === 'string' ? error.response.data : null) || error?.message || fallback;
};

export default axiosClient;
