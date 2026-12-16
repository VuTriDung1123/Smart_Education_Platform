import axiosClient from '../api/axiosClient';

const adminService = {
    getSemesters: async () => (await axiosClient.get('/admin/semesters')).data,
    createSemester: async (semesterData) => (await axiosClient.post('/admin/semesters', semesterData)).data,
    updateSemester: async (id, semesterData) => (await axiosClient.put(`/admin/semesters/${id}`, semesterData)).data,
    deleteSemester: async (id) => (await axiosClient.delete(`/admin/semesters/${id}`)).data,
    toggleSemesterStatus: async (id, type) => (await axiosClient.put(`/admin/semesters/${id}/toggle?type=${type}`)).data,
    getDashboardAnalytics: async () => (await axiosClient.get('/admin/dashboard/analytics')).data,
};

export default adminService;
