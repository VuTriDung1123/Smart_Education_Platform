import axiosClient from '../api/axiosClient';

const surveyService = {
    getMyAvailableSurveys: async () => (await axiosClient.get('/surveys/my-available')).data,
    submitFullSurvey: async (surveyId, answers) => (await axiosClient.post(`/surveys/${surveyId}/submit-full`, { answers })).data,
};

export default surveyService;
