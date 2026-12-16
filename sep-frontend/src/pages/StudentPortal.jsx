import { useEffect, useState } from 'react';
import { FaBookOpen, FaChalkboardTeacher, FaMapMarkerAlt } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import StudentLayout from '../components/StudentLayout';
import StudentClassSpaceTab from '../components/student/StudentClassSpaceTab';
import StudentCurriculumTab from '../components/student/StudentCurriculumTab';
import StudentDashboardTab from '../components/student/StudentDashboardTab';
import StudentProfileTab from '../components/student/StudentProfileTab';
import StudentRegistrationTab from '../components/student/StudentRegistrationTab';
import StudentSurveysTab from '../components/student/StudentSurveysTab';
import StudentThesisTab from '../components/student/StudentThesisTab';
import StudentTimetableTab from '../components/student/StudentTimetableTab';
import StudentTranscriptTab from '../components/student/StudentTranscriptTab';
import { useToast } from '../context/toastContext';
import studentService from '../services/studentService';
import surveyService from '../services/surveyService';
import thesisService from '../services/thesisService';

export default function StudentPortal() {
    const toast = useToast();
    const [activeTab, setActiveTab] = useState('DASHBOARD');

    const [profile, setProfile] = useState(null);
    const [dashboardData, setDashboardData] = useState(null);
    const [myClasses, setMyClasses] = useState([]);
    const [regData, setRegData] = useState(null);
    const [aiData, setAiData] = useState(null);
    const [timetable, setTimetable] = useState([]);
    const [transcriptData, setTranscriptData] = useState(null);
    const [curriculum, setCurriculum] = useState([]);
    const [myTheses, setMyTheses] = useState([]);
    const [topics, setTopics] = useState([]);
    const [surveys, setSurveys] = useState([]);

    const [selectedClass, setSelectedClass] = useState(null);
    const [classGrades, setClassGrades] = useState(null);
    const [classAnnouncements, setClassAnnouncements] = useState([]);
    const [classAssignments, setClassAssignments] = useState([]);
    const [attendanceHistory, setAttendanceHistory] = useState([]);

    const [reloadKey, setReloadKey] = useState(0);

    // Initial core bootstrap (Profile + Dashboard + My Classes)
    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const [prof, dash, classes] = await Promise.all([
                    studentService.getProfile(),
                    studentService.getDashboard(),
                    studentService.getMyClasses(),
                ]);
                if (!active) return;
                setProfile(prof);
                setDashboardData(dash);
                setMyClasses(classes || []);
            } catch (err) {
                if (active) toast.error(getErrorMessage(err, 'Lỗi tải dữ liệu Cổng Sinh viên!'));
            }
        })();
        return () => { active = false; };
    }, [reloadKey, toast]);

    // Load tab-specific data lazily on tab switch / refresh
    useEffect(() => {
        let active = true;
        (async () => {
            try {
                if (activeTab === 'REGISTRATION') {
                    const [reg, ai] = await Promise.all([
                        studentService.getAvailableClasses(),
                        studentService.getAiRecommendations(),
                    ]);
                    if (!active) return;
                    setRegData(reg);
                    setAiData(ai);
                } else if (activeTab === 'TIMETABLE') {
                    const tt = await studentService.getTimetable();
                    if (active) setTimetable(tt || []);
                } else if (activeTab === 'TRANSCRIPT') {
                    const tr = await studentService.getMyTranscript();
                    if (active) setTranscriptData(tr);
                } else if (activeTab === 'CURRICULUM') {
                    const cur = await studentService.getCurriculum();
                    if (active) setCurriculum(cur || []);
                } else if (activeTab === 'THESIS') {
                    const [mine, allTopics] = await Promise.all([
                        thesisService.getMyTheses(),
                        thesisService.getTopics(),
                    ]);
                    if (!active) return;
                    setMyTheses(mine || []);
                    setTopics(allTopics || []);
                } else if (activeTab === 'SURVEYS') {
                    const list = await surveyService.getMyAvailableSurveys();
                    if (active) setSurveys(list || []);
                }
            } catch (err) {
                if (active) toast.error(getErrorMessage(err, 'Không thể tải dữ liệu phân hệ!'));
            }
        })();
        return () => { active = false; };
    }, [activeTab, reloadKey, toast]);

    const openClassSpace = async (cls) => {
        const cid = cls.classId || cls.id;
        setSelectedClass(cls);
        setActiveTab('CLASSES');
        try {
            const [grades, anns, assigns, hist] = await Promise.all([
                studentService.getMyGrades(cid),
                studentService.getAnnouncements(cid),
                studentService.getClassAssignments(cid),
                studentService.getAttendanceHistory(cid),
            ]);
            setClassGrades(grades);
            setClassAnnouncements(anns || []);
            setClassAssignments(assigns || []);
            setAttendanceHistory(hist || []);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể tải không gian lớp học!'));
        }
    };

    const handleOpenClassById = (classId) => {
        const found = myClasses.find((c) => String(c.classId || c.id) === String(classId));
        if (found) {
            openClassSpace(found);
        } else {
            setActiveTab('CLASSES');
        }
    };

    const refreshClassAssignments = async () => {
        if (!selectedClass) return;
        try {
            const assigns = await studentService.getClassAssignments(selectedClass.classId || selectedClass.id);
            setClassAssignments(assigns || []);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi làm mới danh sách bài tập!'));
        }
    };

    const refreshClassAttendance = async () => {
        if (!selectedClass) return;
        try {
            const [hist, dash] = await Promise.all([
                studentService.getAttendanceHistory(selectedClass.classId || selectedClass.id),
                studentService.getDashboard(),
            ]);
            setAttendanceHistory(hist || []);
            setDashboardData(dash);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi làm mới lịch sử điểm danh!'));
        }
    };

    const triggerReload = () => setReloadKey((k) => k + 1);

    const handleChangeTab = (tab) => {
        if (tab !== 'CLASSES') setSelectedClass(null);
        setActiveTab(tab);
    };

    return (
        <StudentLayout activeTab={activeTab} setActiveTab={handleChangeTab} studentProfile={profile}>
            {activeTab === 'DASHBOARD' && <StudentDashboardTab dashboardData={dashboardData} />}

            {activeTab === 'PROFILE' && (
                <StudentProfileTab profile={profile} onProfileUpdated={triggerReload} />
            )}

            {activeTab === 'REGISTRATION' && (
                <StudentRegistrationTab regData={regData} aiData={aiData} onChanged={triggerReload} />
            )}

            {activeTab === 'TIMETABLE' && (
                <StudentTimetableTab timetable={timetable} onOpenClassById={handleOpenClassById} />
            )}

            {activeTab === 'CLASSES' && (
                selectedClass ? (
                    <StudentClassSpaceTab
                        selectedClass={selectedClass}
                        onBack={() => setSelectedClass(null)}
                        grades={classGrades}
                        announcements={classAnnouncements}
                        assignments={classAssignments}
                        attendanceHistory={attendanceHistory}
                        onRefreshAssignments={refreshClassAssignments}
                        onRefreshAttendance={refreshClassAttendance}
                    />
                ) : (
                    <div className="fade-in">
                        <h2 style={{ color: '#006666', marginTop: 0, marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '10px' }}>
                            <FaBookOpen /> Lớp học phần đang theo học ({myClasses.length})
                        </h2>
                        {myClasses.length === 0 ? (
                            <div className="sep-card" style={{ textAlign: 'center', padding: '44px 20px', color: '#64748b' }}>
                                Bạn chưa đăng ký lớp học phần nào. Hãy vào mục <strong>Đăng ký học phần</strong> để tham gia lớp học.
                            </div>
                        ) : (
                            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: '18px' }}>
                                {myClasses.map((cls) => {
                                    const scheduleLabel = cls.dayOfWeek
                                        ? `${cls.dayOfWeek === 8 ? 'Chủ nhật' : `Thứ ${cls.dayOfWeek}`}${cls.tiet ? ` • Tiết ${cls.tiet}` : ''} • P.${cls.room || 'Chưa xếp'}`
                                        : `Phòng ${cls.room || 'Chưa xếp'}`;
                                    return (
                                        <div
                                            key={cls.classId || cls.id}
                                            onClick={() => openClassSpace(cls)}
                                            className="sep-card"
                                            style={{ cursor: 'pointer', borderTop: '5px solid #006666', transition: 'transform 0.2s, box-shadow 0.2s' }}
                                        >
                                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
                                                <span style={{ backgroundColor: '#f0fdfa', color: '#0f766e', padding: '3px 10px', borderRadius: '12px', fontWeight: 700, fontSize: '12px' }}>
                                                    {cls.classCode}
                                                </span>
                                                <span style={{ fontSize: '12px', color: '#64748b', fontWeight: 600 }}>
                                                    {cls.credits} TC
                                                </span>
                                            </div>
                                            <h3 style={{ margin: '6px 0 10px', color: '#0f172a', fontSize: '17px' }}>{cls.subjectName}</h3>
                                            <div style={{ fontSize: '13px', color: '#475569', display: 'flex', flexDirection: 'column', gap: '5px' }}>
                                                <span style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                                    <FaChalkboardTeacher color="#006666" /> GV: <strong>{cls.lecturerName || 'Chưa phân công'}</strong>
                                                </span>
                                                <span style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                                    <FaMapMarkerAlt color="#006666" /> {scheduleLabel}
                                                </span>
                                            </div>
                                            <div style={{ marginTop: '14px', paddingTop: '10px', borderTop: '1px solid #f1f5f9', color: '#006666', fontWeight: 700, fontSize: '13px', textAlign: 'right' }}>
                                                Vào không gian lớp học →
                                            </div>
                                        </div>
                                    );
                                })}
                            </div>
                        )}
                    </div>
                )
            )}

            {activeTab === 'TRANSCRIPT' && <StudentTranscriptTab transcriptData={transcriptData} />}

            {activeTab === 'CURRICULUM' && <StudentCurriculumTab curriculum={curriculum} />}

            {activeTab === 'THESIS' && (
                <StudentThesisTab myTheses={myTheses} topics={topics} onChanged={triggerReload} />
            )}

            {activeTab === 'SURVEYS' && (
                <StudentSurveysTab surveys={surveys} onChanged={triggerReload} />
            )}
        </StudentLayout>
    );
}
