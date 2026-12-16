import axiosClient from '../api/axiosClient';

const classroomService = {
    getAllClassrooms: async () => (await axiosClient.get('/classrooms')).data,
    createClassroom: async (data) => (await axiosClient.post('/classrooms', data)).data,
    updateClassroom: async (id, data) => (await axiosClient.put(`/classrooms/${id}`, data)).data,
    unlockGrades: async (id) => (await axiosClient.put(`/classrooms/${id}/unlock`)).data,
    deleteClassroom: async (id) => (await axiosClient.delete(`/classrooms/${id}`)).data,
    getEnrolledStudents: async (classId) => (await axiosClient.get(`/classrooms/${classId}/students`)).data,
    addStudentToClass: async (classId, studentId) => (await axiosClient.post(`/classrooms/${classId}/students/${studentId}`)).data,
    removeStudentFromClass: async (classId, studentId) => (await axiosClient.delete(`/classrooms/${classId}/students/${studentId}`)).data,
};

export default classroomService;
