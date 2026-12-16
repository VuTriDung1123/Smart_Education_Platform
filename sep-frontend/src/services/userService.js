import axiosClient from '../api/axiosClient';

const userService = {
    getAllUsers: async () => (await axiosClient.get('/users')).data,
    createUser: async (userData) => (await axiosClient.post('/users/create-by-admin', userData)).data,
    updateUser: async (id, userData) => (await axiosClient.put(`/users/${id}`, userData)).data,
    resetPassword: async (id, newPassword) => (await axiosClient.put(`/users/${id}/reset-password`, { newPassword })).data,
    deleteUser: async (id) => (await axiosClient.delete(`/users/${id}`)).data,
    importUsersFromExcel: async (file) => {
        const formData = new FormData();
        formData.append('file', file);
        const response = await axiosClient.post('/users/import', formData, {
            headers: { 'Content-Type': 'multipart/form-data' }
        });
        return response.data;
    },
};

export default userService;
