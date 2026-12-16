import axiosClient from '../api/axiosClient';

const adminAcademicService = {
    getDepartments: async () => (await axiosClient.get('/admin/academic/departments')).data,
    createDepartment: async (name) => (await axiosClient.post('/admin/academic/departments', { name })).data,
    updateDepartment: async (id, name) => (await axiosClient.put(`/admin/academic/departments/${id}`, { name })).data,
    deleteDepartment: async (id) => (await axiosClient.delete(`/admin/academic/departments/${id}`)).data,

    getTheses: async () => (await axiosClient.get('/admin/academic/theses')).data,
    createThesis: async (payload) => (await axiosClient.post('/admin/academic/theses', payload)).data,
    updateThesis: async (id, payload) => (await axiosClient.put(`/admin/academic/theses/${id}`, payload)).data,
    deleteThesis: async (id) => (await axiosClient.delete(`/admin/academic/theses/${id}`)).data,
};

export default adminAcademicService;
