import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import AuthProvider from './context/AuthProvider';
import ToastProvider from './context/ToastProvider';
import ProtectedRoute from './components/ProtectedRoute';

import Login from './pages/Login';
import AdminDashboard from './pages/AdminDashboard';
import AdminUsers from './pages/AdminUsers';
import AdminSubjects from './pages/AdminSubjects';
import AdminClassrooms from './pages/AdminClassrooms';
import AdminPortal from './pages/AdminPortal';
import StudentPortal from './pages/StudentPortal';
import LecturerPortal from './pages/LecturerPortal';
import AdminDepartments from './pages/AdminDepartments';
import AdminThesis from './pages/AdminThesis';
import AdminSurveys from './pages/AdminSurveys';
import AdminSystem from './pages/AdminSystem';

function App() {
    return (
        <AuthProvider>
            <ToastProvider>
                <BrowserRouter>
                    <Routes>
                        <Route path="/" element={<Navigate to="/login" replace />} />
                        <Route path="/login" element={<Login />} />

                        {/* ADMIN PORTAL (ROLE: ADMIN) */}
                        <Route path="/admin" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminDashboard /></ProtectedRoute>} />
                        <Route path="/admin/users" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminUsers /></ProtectedRoute>} />
                        <Route path="/admin/subjects" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminSubjects /></ProtectedRoute>} />
                        <Route path="/admin/classrooms" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminClassrooms /></ProtectedRoute>} />
                        <Route path="/admin/semesters" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminPortal /></ProtectedRoute>} />
                        <Route path="/admin/departments" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminDepartments /></ProtectedRoute>} />
                        <Route path="/admin/thesis" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminThesis /></ProtectedRoute>} />
                        <Route path="/admin/surveys" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminSurveys /></ProtectedRoute>} />
                        <Route path="/admin/system" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminSystem /></ProtectedRoute>} />

                        {/* LECTURER PORTAL (ROLE: LECTURER) */}
                        <Route path="/lecturer" element={<ProtectedRoute allowedRoles={['LECTURER']}><LecturerPortal /></ProtectedRoute>} />

                        {/* STUDENT PORTAL (ROLE: STUDENT) */}
                        <Route path="/student" element={<ProtectedRoute allowedRoles={['STUDENT']}><StudentPortal /></ProtectedRoute>} />

                        <Route path="*" element={<Navigate to="/login" replace />} />
                    </Routes>
                </BrowserRouter>
            </ToastProvider>
        </AuthProvider>
    );
}

export default App;
