import axiosClient from '../api/axiosClient';

const studentService = {
    getMyClasses: async () => (await axiosClient.get('/students/my-classes')).data,
    getMyGrades: async (classId) => (await axiosClient.get(`/students/classes/${classId}/grades`)).data,
    getAnnouncements: async (classId) => (await axiosClient.get(`/students/classes/${classId}/announcements`)).data,
    getDashboard: async () => (await axiosClient.get('/students/dashboard')).data,

    getClassAssignments: async (classId) => (await axiosClient.get(`/students/actions/classes/${classId}/assignments`)).data,
    submitAssignment: async (assignmentId, fileUrl) => (await axiosClient.post(`/students/actions/assignments/${assignmentId}/submit`, { fileUrl })).data,
    submitAssignmentFile: async (assignmentId, file) => {
        const formData = new FormData();
        formData.append('file', file);
        return (await axiosClient.post(`/students/actions/assignments/${assignmentId}/submit-file`, formData, {
            headers: { 'Content-Type': 'multipart/form-data' }
        })).data;
    },
    submitAttendanceQR: async (qrData) => (await axiosClient.post('/students/actions/attendance/scan', { qrData })).data,
    getAttendanceHistory: async (classId) => (await axiosClient.get(`/students/actions/classes/${classId}/attendance-history`)).data,

    getAvailableClasses: async () => (await axiosClient.get('/students/registration/available-classes')).data,
    getAiRecommendations: async () => (await axiosClient.get('/students/registration/ai-recommendations')).data,
    enrollNewClass: async (classId) => (await axiosClient.post(`/students/registration/enroll/${classId}`)).data,
    dropClass: async (classId) => (await axiosClient.delete(`/students/registration/drop/${classId}`)).data,

    getTimetable: async () => (await axiosClient.get('/students/info/timetable')).data,
    getCurriculum: async () => (await axiosClient.get('/students/info/curriculum')).data,
    getProfile: async () => (await axiosClient.get('/students/info/profile')).data,
    updateProfile: async (profileData) => (await axiosClient.put('/students/info/profile', profileData)).data,
    uploadAvatar: async (file) => {
        const formData = new FormData();
        formData.append('file', file);
        return (await axiosClient.post('/students/info/avatar', formData, {
            headers: { 'Content-Type': 'multipart/form-data' }
        })).data;
    },

    getMyTranscript: async () => (await axiosClient.get('/grades/transcript/me')).data,
    registerFace: async (vectorArray) => (await axiosClient.post('/attendance/register-face', vectorArray)).data,
    checkInFace: async (sessionId, liveFaceVector) => (await axiosClient.post('/attendance/check-in', { sessionId, liveFaceVector })).data,
};

export default studentService;
