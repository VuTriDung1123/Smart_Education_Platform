import { useEffect, useState } from 'react';
import {
    FaBars, FaBookOpen, FaCalendarAlt, FaChartBar, FaClipboardList, FaFileAlt,
    FaGraduationCap, FaSignOutAlt, FaSitemap, FaTasks, FaTimes, FaUserCircle
} from 'react-icons/fa';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/authContext';
import authService from '../services/authService';

export default function StudentLayout({ children, activeTab, setActiveTab, studentProfile }) {
    const navigate = useNavigate();
    const { user, logout } = useAuth();
    const [sidebarOpen, setSidebarOpen] = useState(false);
    const [activeSemesterName, setActiveSemesterName] = useState('');

    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const sem = await authService.getActiveSemester();
                if (active) setActiveSemesterName(sem.name || '');
            } catch {
                // ignore
            }
        })();
        return () => { active = false; };
    }, []);

    const displayName = studentProfile?.fullName || user?.fullName || user?.username || 'Sinh Viên';
    const major = studentProfile?.major || 'Sinh viên đại học';
    const avatarUrl = studentProfile?.avatarUrl || user?.avatarUrl;

    const handleLogout = async () => {
        await logout();
        navigate('/login', { replace: true });
    };

    const menuItems = [
        { id: 'DASHBOARD', name: 'Tổng quan năng lực', icon: <FaChartBar size={17} /> },
        { id: 'PROFILE', name: 'Hồ sơ cá nhân', icon: <FaUserCircle size={17} /> },
        { id: 'REGISTRATION', name: 'Đăng ký học phần', icon: <FaBookOpen size={17} /> },
        { id: 'TIMETABLE', name: 'Thời khóa biểu', icon: <FaCalendarAlt size={17} /> },
        { id: 'CLASSES', name: 'Không gian Lớp học', icon: <FaTasks size={17} /> },
        { id: 'TRANSCRIPT', name: 'Bảng điểm tổng hợp', icon: <FaFileAlt size={17} /> },
        { id: 'CURRICULUM', name: 'Chương trình khung', icon: <FaSitemap size={17} /> },
        { id: 'THESIS', name: 'Đồ án / Khóa luận', icon: <FaGraduationCap size={17} /> },
        { id: 'SURVEYS', name: 'Khảo sát giảng dạy', icon: <FaClipboardList size={17} /> },
    ];

    return (
        <div className="sep-shell" style={{ backgroundColor: '#f0f4f8' }}>
            <div
                className={`sep-sidebar ${sidebarOpen ? 'open' : ''}`}
                style={{
                    width: '260px', minWidth: '260px', backgroundColor: '#006666', color: 'white',
                    display: 'flex', flexDirection: 'column', boxShadow: '2px 0 12px rgba(0,0,0,0.12)', zIndex: 20
                }}
            >
                <div style={{ padding: '22px 20px', fontSize: '20px', fontWeight: 700, borderBottom: '1px solid rgba(255,255,255,0.12)', display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                        <FaGraduationCap size={28} color="#ffc107" />
                        <span>SEP Student</span>
                    </div>
                    <button
                        className="sep-mobile-toggle"
                        onClick={() => setSidebarOpen(false)}
                        style={{ color: 'white', borderColor: 'rgba(255,255,255,0.3)' }}
                    >
                        <FaTimes />
                    </button>
                </div>

                <div style={{ flex: 1, padding: '12px 0', overflowY: 'auto' }}>
                    {menuItems.map((item) => {
                        const isActive = activeTab === item.id;
                        return (
                            <div
                                key={item.id}
                                onClick={() => { setActiveTab(item.id); setSidebarOpen(false); }}
                                style={{
                                    display: 'flex', alignItems: 'center', padding: '13px 22px', gap: '14px',
                                    fontWeight: isActive ? 700 : 500, fontSize: '14px', cursor: 'pointer', transition: 'all 0.2s',
                                    backgroundColor: isActive ? 'rgba(255,255,255,0.15)' : 'transparent',
                                    borderLeft: isActive ? '5px solid #ffc107' : '5px solid transparent',
                                    color: isActive ? '#ffc107' : '#e2e8f0'
                                }}
                            >
                                {item.icon} {item.name}
                            </div>
                        );
                    })}
                </div>
            </div>

            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', height: '100vh', overflow: 'hidden', minWidth: 0 }}>
                <div className="no-print" style={{ height: '68px', backgroundColor: 'white', display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '0 26px', boxShadow: '0 2px 6px rgba(0,0,0,0.05)', zIndex: 10, gap: '12px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                        <button className="sep-mobile-toggle" onClick={() => setSidebarOpen(true)}>
                            <FaBars />
                        </button>
                        {activeSemesterName && (
                            <span style={{ backgroundColor: '#f0fdfa', color: '#0f766e', border: '1px solid #99f6e4', padding: '5px 12px', borderRadius: '16px', fontSize: '13px', fontWeight: 700 }}>
                                📅 {activeSemesterName}
                            </span>
                        )}
                    </div>

                    <div style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
                        <div style={{ textAlign: 'right' }}>
                            <div style={{ fontWeight: 700, color: '#0f172a', fontSize: '14px' }}>{displayName}</div>
                            <div style={{ fontSize: '12px', color: '#64748b' }}>{major}</div>
                        </div>
                        {avatarUrl ? (
                            <img src={avatarUrl} alt="Avatar" style={{ width: '40px', height: '40px', borderRadius: '50%', objectFit: 'cover', border: '2px solid #006666' }} />
                        ) : (
                            <div style={{ width: '40px', height: '40px', borderRadius: '50%', backgroundColor: '#006666', color: 'white', display: 'flex', alignItems: 'center', justifyContent: 'center', fontWeight: 700, fontSize: '17px' }}>
                                {displayName.charAt(0).toUpperCase()}
                            </div>
                        )}
                        <button onClick={handleLogout} title="Đăng xuất" className="sep-btn" style={{ backgroundColor: '#dc2626', color: 'white', padding: '8px 12px' }}>
                            <FaSignOutAlt />
                        </button>
                    </div>
                </div>

                <div style={{ flex: 1, padding: '26px', overflowY: 'auto' }}>
                    {children}
                </div>
            </div>
        </div>
    );
}
