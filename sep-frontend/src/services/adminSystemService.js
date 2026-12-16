import axiosClient from '../api/axiosClient';

const adminSystemService = {
    getSurveys: async () => (await axiosClient.get('/admin/system/surveys')).data,
    createSurvey: async (payload) => (await axiosClient.post('/admin/system/surveys', payload)).data,
    getSurveyResults: async (id) => (await axiosClient.get(`/admin/system/surveys/${id}/results`)).data,
    toggleSurvey: async (id) => (await axiosClient.put(`/admin/system/surveys/${id}/toggle`)).data,
    deleteSurvey: async (id) => (await axiosClient.delete(`/admin/system/surveys/${id}`)).data,

    getAiLogs: async () => (await axiosClient.get('/admin/system/ai-logs')).data,
    getConfigs: async () => (await axiosClient.get('/admin/system/configs')).data,
    updateConfigs: async (configs) => (await axiosClient.put('/admin/system/configs', configs)).data,
    downloadBackup: async () => {
        const response = await axiosClient.get('/admin/system/backup', { responseType: 'blob' });
        const blobUrl = window.URL.createObjectURL(new Blob([response.data], { type: 'application/json' }));
        const link = document.createElement('a');
        link.href = blobUrl;
        const disposition = response.headers['content-disposition'] || '';
        const match = disposition.match(/filename=([^;]+)/);
        link.setAttribute('download', match ? match[1] : `sep_backup_${Date.now()}.json`);
        document.body.appendChild(link);
        link.click();
        link.remove();
        window.URL.revokeObjectURL(blobUrl);
    },
};

export default adminSystemService;
