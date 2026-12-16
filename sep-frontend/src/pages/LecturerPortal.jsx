import { useCallback, useEffect, useState } from 'react';
import { FaArrowLeft, FaBullhorn, FaChartLine, FaEdit, FaLock, FaQrcode, FaTasks, FaUsers } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import LecturerLayout from '../components/LecturerLayout';
import LecturerAnalyticsTab from '../components/lecturer/LecturerAnalyticsTab';
import LecturerAnnouncementsTab from '../components/lecturer/LecturerAnnouncementsTab';
import LecturerAssignmentsTab from '../components/lecturer/LecturerAssignmentsTab';
import LecturerAttendanceTab from '../components/lecturer/LecturerAttendanceTab';
import LecturerDashboardTab from '../components/lecturer/LecturerDashboardTab';
import LecturerGradesTab from '../components/lecturer/LecturerGradesTab';
import LecturerThesisTab from '../components/lecturer/LecturerThesisTab';
import { useToast } from '../context/toastContext';
import lecturerService from '../services/lecturerService';

export default function LecturerPortal() {
    const toast = useToast();
    const [activeTab, setActiveTab] = useState('DASHBOARD');
    const [dashboard, setDashboard] = useState(null);
    const [classes, setClasses] = useState([]);
    const [theses, setTheses] = useState([]);

    const [selectedClass, setSelectedClass] = useState(null);
    const [classSubTab, setClassSubTab] = useState('GRADES');
    const [isGradesLocked, setIsGradesLocked] = useState(false);

    const [students, setStudents] = useState([]);
    const [editGrades, setEditGrades] = useState({});
    const [announcements, setAnnouncements] = useState([]);
    const [assignments, setAssignments] = useState([]);
    const [attendanceSessions, setAttendanceSessions] = useState([]);
    const [analytics, setAnalytics] = useState(null);

    const loadOverview = useCallback(async () => {
        try {
            const [dashData, classData, thesesData] = await Promise.all([
                lecturerService.getDashboard(),
                lecturerService.getMyClasses(),
                lecturerService.getMyTheses()
            ]);
            setDashboard(dashData);
            setClasses(classData);
            setTheses(thesesData);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải dữ liệu Giảng viên!'));
        }
    }, [toast]);

    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const [dashData, classData, thesesData] = await Promise.all([
                    lecturerService.getDashboard(),
                    lecturerService.getMyClasses(),
                    lecturerService.getMyTheses()
                ]);
                if (active) {
                    setDashboard(dashData);
                    setClasses(classData);
                    setTheses(thesesData);
                }
            } catch (err) {
                if (active) toast.error(getErrorMessage(err, 'Lỗi tải dữ liệu Giảng viên!'));
            }
        })();
        return () => { active = false; };
    }, [toast]);

    const loadStudentsAndAnalytics = useCallback(async (classId) => {
        try {
            const [studentData, analyticsData] = await Promise.all([
                lecturerService.getStudentsInClass(classId),
                lecturerService.getClassAnalytics(classId)
            ]);
            setStudents(studentData);
            setAnalytics(analyticsData);
            const initialEdits = {};
            studentData.forEach((s) => {
                initialEdits[`${s.studentId}_process`] = s.processScore !== null && s.processScore !== undefined ? s.processScore : '';
                initialEdits[`${s.studentId}_final`] = s.finalScore !== null && s.finalScore !== undefined ? s.finalScore : '';
            });
            setEditGrades(initialEdits);
            if (studentData.length > 0 && studentData[0].isLocked) {
                setIsGradesLocked(true);
            }
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải danh sách sinh viên!'));
        }
    }, [toast]);

    const loadClassDetails = useCallback(async (cls) => {
        setSelectedClass(cls);
        setActiveTab('MY_CLASSES');
        setClassSubTab('GRADES');
        setIsGradesLocked(Boolean(cls.isLocked));
        await Promise.all([
            loadStudentsAndAnalytics(cls.classId),
            lecturerService.getAnnouncements(cls.classId).then(setAnnouncements).catch(() => {}),
            lecturerService.getAssignments(cls.classId).then(setAssignments).catch(() => {}),
            lecturerService.getAttendanceSessions(cls.classId).then(setAttendanceSessions).catch(() => {})
        ]);
    }, [loadStudentsAndAnalytics]);

    const refreshAttendance = async () => {
        if (!selectedClass) return;
        try {
            const [sess, ana] = await Promise.all([
                lecturerService.getAttendanceSessions(selectedClass.classId),
                lecturerService.getClassAnalytics(selectedClass.classId)
            ]);
            setAttendanceSessions(sess);
            setAnalytics(ana);
        } catch {
            // ignore
        }
    };

    const handleLocked = () => {
        setIsGradesLocked(true);
        if (selectedClass) {
            setSelectedClass((prev) => ({ ...prev, isLocked: true }));
            loadStudentsAndAnalytics(selectedClass.classId);
        }
        loadOverview();
    };

    const renderClassDetail = () => {
        if (!selectedClass) return null;
        const subTabs = [
            { id: 'GRADES', label: 'Bảng điểm', color: '#FF6D00', icon: <FaEdit /> },
            { id: 'ATTENDANCE', label: `Điểm danh (${attendanceSessions.length})`, color: '#7c3aed', icon: <FaQrcode /> },
            { id: 'ASSIGNMENTS', label: `Bài tập (${assignments.length})`, color: '#16a34a', icon: <FaTasks /> },
            { id: 'ANALYTICS', label: 'Thống kê lớp', color: '#0284c7', icon: <FaChartLine /> },
            { id: 'ANNOUNCEMENTS', label: `Thông báo (${announcements.length})`, color: '#1A237E', icon: <FaBullhorn /> }
        ];

        return (
            <div className="sep-card fade-in">
                <button
                    onClick={() => setSelectedClass(null)}
                    style={{ background: 'none', border: 'none', color: '#1A237E', cursor: 'pointer', fontSize: '14px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '6px', padding: 0, marginBottom: '12px' }}
                >
                    <FaArrowLeft /> Trở về danh sách lớp
                </button>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px', marginBottom: '16px' }}>
                    <div>
                        <h3 style={{ margin: '0 0 4px 0', color: '#1A237E', fontSize: '22px' }}>{selectedClass.subjectName}</h3>
                        <span style={{ backgroundColor: '#f1f5f9', padding: '4px 10px', borderRadius: '10px', fontSize: '13px', fontWeight: 700, marginRight: '8px' }}>
                            {selectedClass.classCode}
                        </span>
                        <span style={{ fontSize: '13px', color: '#64748b' }}>
                            {selectedClass.semester} {selectedClass.academicYear} • Phòng {selectedClass.room || 'Chưa xếp'}
                        </span>
                    </div>
                    {isGradesLocked && (
                        <span style={{ backgroundColor: '#fee2e2', color: '#991b1b', padding: '6px 14px', borderRadius: '20px', fontSize: '13px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                            <FaLock /> Bảng điểm đã khóa
                        </span>
                    )}
                </div>

                <div style={{ display: 'flex', gap: '14px', borderBottom: '2px solid #f1f5f9', marginBottom: '20px', overflowX: 'auto' }}>
                    {subTabs.map((t) => (
                        <div
                            key={t.id}
                            onClick={() => setClassSubTab(t.id)}
                            style={{
                                padding: '10px 14px', cursor: 'pointer', fontWeight: 700, fontSize: '14px', whiteSpace: 'nowrap',
                                display: 'inline-flex', alignItems: 'center', gap: '7px',
                                borderBottom: classSubTab === t.id ? `3px solid ${t.color}` : '3px solid transparent',
                                color: classSubTab === t.id ? t.color : '#64748b'
                            }}
                        >
                            {t.icon} {t.label}
                        </div>
                    ))}
                </div>

                {classSubTab === 'GRADES' && (
                    <LecturerGradesTab
                        selectedClass={selectedClass}
                        students={students}
                        editGrades={editGrades}
                        setEditGrades={setEditGrades}
                        isGradesLocked={isGradesLocked}
                        onGradesUpdated={() => loadStudentsAndAnalytics(selectedClass.classId)}
                        onLocked={handleLocked}
                    />
                )}
                {classSubTab === 'ATTENDANCE' && (
                    <LecturerAttendanceTab
                        selectedClass={selectedClass}
                        sessions={attendanceSessions}
                        onRefresh={refreshAttendance}
                    />
                )}
                {classSubTab === 'ASSIGNMENTS' && (
                    <LecturerAssignmentsTab
                        selectedClass={selectedClass}
                        assignments={assignments}
                        onRefresh={() => lecturerService.getAssignments(selectedClass.classId).then(setAssignments)}
                    />
                )}
                {classSubTab === 'ANALYTICS' && <LecturerAnalyticsTab analytics={analytics} />}
                {classSubTab === 'ANNOUNCEMENTS' && (
                    <LecturerAnnouncementsTab
                        selectedClass={selectedClass}
                        announcements={announcements}
                        onRefresh={() => lecturerService.getAnnouncements(selectedClass.classId).then(setAnnouncements)}
                    />
                )}
            </div>
        );
    };

    return (
        <LecturerLayout activeTab={activeTab} setActiveTab={(tab) => { setActiveTab(tab); if (tab !== 'MY_CLASSES') setSelectedClass(null); }}>
            {activeTab === 'DASHBOARD' && (
                <LecturerDashboardTab
                    dashboard={dashboard}
                    onOpenClass={loadClassDetails}
                    onGoToThesis={() => setActiveTab('THESIS')}
                />
            )}

            {activeTab === 'MY_CLASSES' && (selectedClass ? renderClassDetail() : (
                <div className="fade-in">
                    <h2 style={{ color: '#1A237E', marginTop: 0, marginBottom: '20px' }}>Danh sách Lớp Học Phần Giảng Dạy</h2>
                    {classes.length === 0 ? (
                        <div className="sep-card" style={{ textAlign: 'center', color: '#64748b' }}>Chưa được phân công lớp học phần nào.</div>
                    ) : (
                        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: '18px' }}>
                            {classes.map((c) => (
                                <div key={c.classId} className="sep-card" style={{ display: 'flex', flexDirection: 'column', borderTop: '4px solid #1A237E' }}>
                                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
                                        <h3 style={{ margin: 0, color: '#1A237E' }}>{c.classCode}</h3>
                                        <span style={{ backgroundColor: '#e0f2fe', color: '#075985', padding: '3px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '5px' }}>
                                            <FaUsers /> {c.studentCount}/{c.maxCapacity}
                                        </span>
                                    </div>
                                    <h4 style={{ margin: '0 0 8px 0', color: '#334155' }}>{c.subjectName}</h4>
                                    <p style={{ margin: '0 0 18px 0', fontSize: '13px', color: '#64748b' }}>
                                        {c.semester} {c.academicYear} • Phòng {c.room || 'Chưa xếp'} {c.isLocked ? ' • 🔒 Đã khóa điểm' : ''}
                                    </p>
                                    <button onClick={() => loadClassDetails(c)} className="sep-btn" style={{ marginTop: 'auto', backgroundColor: '#1A237E', color: 'white' }}>
                                        <FaEdit /> Quản lý Lớp học
                                    </button>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            ))}

            {activeTab === 'THESIS' && (
                <LecturerThesisTab theses={theses} onRefresh={loadOverview} />
            )}
        </LecturerLayout>
    );
}
