import axiosClient from '../api/axiosClient';

const thesisService = {
    getTopics: async () => (await axiosClient.get('/thesis/topics')).data,
    getMyTheses: async () => (await axiosClient.get('/thesis/my')).data,
    registerTopic: async (topicId) => (await axiosClient.post(`/thesis/register?topicId=${topicId}`)).data,
    submitThesis: async (topicId, file) => {
        const formData = new FormData();
        formData.append('file', file);
        return (await axiosClient.post(`/thesis/submit?topicId=${topicId}`, formData, {
            headers: { 'Content-Type': 'multipart/form-data' }
        })).data;
    },
};

export default thesisService;
