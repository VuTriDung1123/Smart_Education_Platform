import axiosClient from '../api/axiosClient';

const lecturerService = {
    getDashboard: async () => (await axiosClient.get('/lecturer/dashboard')).data,
    getMyClasses: async () => (await axiosClient.get('/lecturer/my-classes')).data,
    getStudentsInClass: async (classId) => (await axiosClient.get(`/lecturer/classes/${classId}/students`)).data,
    saveGrades: async (classId, studentId, gradeData) => (await axiosClient.post(`/lecturer/classes/${classId}/students/${studentId}/grades`, gradeData)).data,
    saveBulkGrades: async (classId, items) => (await axiosClient.post(`/lecturer/classes/${classId}/grades/bulk`, items)).data,

    getAnnouncements: async (classId) => (await axiosClient.get(`/lecturer/actions/classes/${classId}/announcements`)).data,
    createAnnouncement: async (classId, data) => (await axiosClient.post(`/lecturer/actions/classes/${classId}/announcements`, data)).data,
    lockGrades: async (classId) => (await axiosClient.put(`/lecturer/actions/classes/${classId}/lock`)).data,
    exportGradesExcel: async (classId, classCode) => {
        const response = await axiosClient.get(`/lecturer/actions/classes/${classId}/export-grades`, { responseType: 'blob' });
        const blobUrl = window.URL.createObjectURL(new Blob([response.data]));
        const link = document.createElement('a');
        link.href = blobUrl;
        link.setAttribute('download', `BangDiem_${classCode || classId}.xlsx`);
        document.body.appendChild(link);
        link.click();
        link.remove();
        window.URL.revokeObjectURL(blobUrl);
    },
    importGradesExcel: async (classId, file) => {
        const formData = new FormData();
        formData.append('file', file);
        return (await axiosClient.post(`/lecturer/actions/classes/${classId}/import-grades`, formData, {
            headers: { 'Content-Type': 'multipart/form-data' }
        })).data;
    },

    getAssignments: async (classId) => (await axiosClient.get(`/lecturer/classes/${classId}/assignments`)).data,
    createAssignment: async (classId, data) => (await axiosClient.post(`/lecturer/classes/${classId}/assignments`, data)).data,
    uploadAssignmentAttachment: async (classId, file) => {
        const formData = new FormData();
        formData.append('file', file);
        return (await axiosClient.post(`/lecturer/classes/${classId}/assignments/upload-attachment`, formData, {
            headers: { 'Content-Type': 'multipart/form-data' }
        })).data;
    },
    getAssignmentSubmissions: async (assignmentId) => (await axiosClient.get(`/lecturer/assignments/${assignmentId}/submissions`)).data,
    gradeSubmission: async (submissionId, data) => (await axiosClient.put(`/lecturer/submissions/${submissionId}/grade`, data)).data,

    getMyTheses: async () => (await axiosClient.get('/lecturer/theses')).data,
    updateThesisRegistrationStatus: async (registrationId, status, note) =>
        (await axiosClient.put(`/lecturer/theses/registrations/${registrationId}/status`, { status, note })).data,
    gradeThesisSubmission: async (submissionId, data) =>
        (await axiosClient.put(`/lecturer/theses/submissions/${submissionId}/grade`, data)).data,

    generateQrAttendance: async (classId, requireFace = false, durationSeconds = 60) =>
        (await axiosClient.post(`/lecturer/advanced/classes/${classId}/qr-attendance?requireFace=${requireFace}&durationSeconds=${durationSeconds}`)).data,
    getAttendanceSessions: async (classId) =>
        (await axiosClient.get(`/lecturer/advanced/classes/${classId}/attendance-sessions`)).data,
    updateAttendanceManually: async (sessionId, studentId, status) =>
        (await axiosClient.put(`/lecturer/advanced/sessions/${sessionId}/records/${studentId}`, { status })).data,
    getClassAnalytics: async (classId) =>
        (await axiosClient.get(`/lecturer/advanced/classes/${classId}/analytics`)).data,
};

export default lecturerService;
