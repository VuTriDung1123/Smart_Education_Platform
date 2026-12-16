import { useEffect, useState } from 'react';
import {
    FaBars, FaCalendarAlt, FaChalkboardTeacher, FaGraduationCap,
    FaSignOutAlt, FaTimes, FaUsers, FaUserTie
} from 'react-icons/fa';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/authContext';
import authService from '../services/authService';

export default function LecturerLayout({ children, activeTab, setActiveTab }) {
    const navigate = useNavigate();
    const { user, logout } = useAuth();
    const [sidebarOpen, setSidebarOpen] = useState(false);
    const [activeSemesterName, setActiveSemesterName] = useState('Đang tải học kỳ...');

    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const sem = await authService.getActiveSemester();
                if (active) setActiveSemesterName(sem.name || 'Chưa kích hoạt học kỳ');
            } catch {
                if (active) setActiveSemesterName('Học kỳ hiện tại');
            }
        })();
        return () => { active = false; };
    }, []);

    const displayName = user?.fullName || user?.username || 'Giảng viên';

    const handleLogout = async () => {
        await logout();
        navigate('/login', { replace: true });
    };

    const menuItems = [
        { id: 'DASHBOARD', label: 'Tổng quan Giảng dạy', icon: <FaChalkboardTeacher /> },
        { id: 'MY_CLASSES', label: 'Lớp học & Giảng dạy', icon: <FaUsers /> },
        { id: 'THESIS', label: 'Hướng dẫn Đồ án', icon: <FaGraduationCap /> },
    ];

    return (
        <div className="sep-shell" style={{ backgroundColor: '#f0f2f5' }}>
            <div
                className={`sep-sidebar ${sidebarOpen ? 'open' : ''}`}
                style={{
                    width: '265px', minWidth: '265px', backgroundColor: '#1A237E', color: 'white',
                    display: 'flex', flexDirection: 'column', boxShadow: '4px 0 12px rgba(0,0,0,0.12)', zIndex: 20
                }}
            >
                <div style={{ padding: '22px 18px', textAlign: 'center', borderBottom: '1px solid rgba(255,255,255,0.1)', position: 'relative' }}>
                    <button
                        className="sep-mobile-toggle"
                        onClick={() => setSidebarOpen(false)}
                        style={{ position: 'absolute', top: '12px', right: '12px', color: 'white', borderColor: 'rgba(255,255,255,0.25)' }}
                    >
                        <FaTimes />
                    </button>
                    <div style={{ width: '72px', height: '72px', backgroundColor: 'rgba(255,255,255,0.16)', borderRadius: '50%', margin: '0 auto 10px', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                        <FaUserTie size={36} color="white" />
                    </div>
                    <h3 style={{ margin: '0 0 6px 0', fontSize: '17px' }}>{displayName}</h3>
                    <span style={{ fontSize: '12px', backgroundColor: '#FF6D00', padding: '3px 12px', borderRadius: '12px', fontWeight: 700 }}>
                        Giảng viên
                    </span>
                </div>

                <div style={{ padding: '16px 0', flex: 1 }}>
                    {menuItems.map((item) => {
                        const isActive = activeTab === item.id;
                        return (
                            <div
                                key={item.id}
                                onClick={() => { setActiveTab(item.id); setSidebarOpen(false); }}
                                style={{
                                    padding: '14px 22px', cursor: 'pointer', display: 'flex', alignItems: 'center', gap: '14px',
                                    backgroundColor: isActive ? 'rgba(255,255,255,0.12)' : 'transparent',
                                    borderLeft: isActive ? '4px solid #FF6D00' : '4px solid transparent',
                                    transition: 'all 0.2s'
                                }}
                            >
                                <span style={{ fontSize: '18px', color: isActive ? '#FF6D00' : 'white', display: 'flex' }}>{item.icon}</span>
                                <span style={{ fontWeight: isActive ? 700 : 400, fontSize: '14px' }}>{item.label}</span>
                            </div>
                        );
                    })}
                </div>

                <div
                    onClick={handleLogout}
                    onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = 'rgba(255,138,128,0.14)'; }}
                    onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = 'transparent'; }}
                    style={{ padding: '18px 22px', cursor: 'pointer', display: 'flex', alignItems: 'center', gap: '10px', borderTop: '1px solid rgba(255,255,255,0.1)', color: '#ff8a80' }}
                >
                    <FaSignOutAlt /> <strong>Đăng xuất</strong>
                </div>
            </div>

            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', height: '100vh', overflow: 'hidden', minWidth: 0 }}>
                <div style={{ backgroundColor: 'white', padding: '15px 28px', boxShadow: '0 2px 8px rgba(0,0,0,0.05)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', zIndex: 5, gap: '12px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                        <button className="sep-mobile-toggle" onClick={() => setSidebarOpen(true)}>
                            <FaBars />
                        </button>
                        <h2 style={{ margin: 0, color: '#1A237E', fontSize: '20px' }}>Cổng Thông Tin Giảng Viên</h2>
                    </div>
                    <span style={{ color: '#475569', fontSize: '13px', fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: '6px', backgroundColor: '#f1f5f9', padding: '6px 12px', borderRadius: '16px' }}>
                        <FaCalendarAlt color="#FF6D00" /> {activeSemesterName}
                    </span>
                </div>
                <div style={{ flex: 1, padding: '26px', overflowY: 'auto' }}>
                    {children}
                </div>
            </div>
        </div>
    );
}
