import { useState } from 'react';
import {
    FaBars, FaBookOpen, FaBuilding, FaCalendarCheck, FaChalkboard,
    FaChartPie, FaClipboardList, FaCogs, FaGraduationCap, FaSignOutAlt,
    FaTimes, FaUsers, FaUserShield
} from 'react-icons/fa';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/authContext';

export default function AdminLayout({ children }) {
    const navigate = useNavigate();
    const location = useLocation();
    const { user, logout } = useAuth();
    const [sidebarOpen, setSidebarOpen] = useState(false);

    const displayName = user?.fullName || user?.username || 'Administrator';

    const handleLogout = async () => {
        await logout();
        navigate('/login', { replace: true });
    };

    const menuItems = [
        { path: '/admin', label: 'Dashboard & Thống kê', icon: <FaChartPie /> },
        { path: '/admin/users', label: 'Quản lý Người dùng', icon: <FaUsers /> },
        { path: '/admin/departments', label: 'Quản lý Khoa', icon: <FaBuilding /> },
        { path: '/admin/semesters', label: 'Quản lý Học kỳ', icon: <FaCalendarCheck /> },
        { path: '/admin/subjects', label: 'Quản lý Môn học', icon: <FaBookOpen /> },
        { path: '/admin/classrooms', label: 'Quản lý Lớp học phần', icon: <FaChalkboard /> },
        { path: '/admin/thesis', label: 'Quản lý Đồ án', icon: <FaGraduationCap /> },
        { path: '/admin/surveys', label: 'Quản lý Khảo sát', icon: <FaClipboardList /> },
        { path: '/admin/system', label: 'Cấu hình Hệ thống & AI', icon: <FaCogs /> },
    ];

    return (
        <div className="sep-shell" style={{ backgroundColor: '#f4f6f9' }}>
            <div
                className={`sep-sidebar ${sidebarOpen ? 'open' : ''}`}
                style={{
                    width: '275px', minWidth: '275px', backgroundColor: '#1a1d21', color: '#c2c7d0',
                    display: 'flex', flexDirection: 'column', boxShadow: '4px 0 12px rgba(0,0,0,0.12)', zIndex: 20
                }}
            >
                <div style={{ padding: '24px 20px', textAlign: 'center', borderBottom: '1px solid rgba(255,255,255,0.06)', position: 'relative' }}>
                    <button
                        className="sep-mobile-toggle"
                        onClick={() => setSidebarOpen(false)}
                        style={{ position: 'absolute', top: '12px', right: '12px', color: 'white', borderColor: 'rgba(255,255,255,0.2)' }}
                    >
                        <FaTimes />
                    </button>
                    <div style={{
                        width: '66px', height: '66px', backgroundColor: '#e5a823', borderRadius: '50%',
                        margin: '0 auto 12px', display: 'flex', alignItems: 'center', justifyContent: 'center',
                        boxShadow: '0 4px 15px rgba(229, 168, 35, 0.35)'
                    }}>
                        <FaUserShield size={32} color="#1a1d21" />
                    </div>
                    <h3 style={{ margin: '0 0 4px 0', fontSize: '17px', color: 'white' }}>{displayName}</h3>
                    <span style={{ fontSize: '11px', color: '#e5a823', letterSpacing: '1.5px', textTransform: 'uppercase', fontWeight: 'bold' }}>
                        Quản trị hệ thống
                    </span>
                </div>

                <div style={{ padding: '14px 0', flex: 1, overflowY: 'auto' }}>
                    {menuItems.map((item) => {
                        const isActive = location.pathname === item.path;
                        return (
                            <div
                                key={item.path}
                                onClick={() => { navigate(item.path); setSidebarOpen(false); }}
                                style={{
                                    padding: '13px 22px', cursor: 'pointer', display: 'flex', alignItems: 'center', gap: '14px',
                                    backgroundColor: isActive ? 'rgba(229, 168, 35, 0.14)' : 'transparent',
                                    borderLeft: isActive ? '4px solid #e5a823' : '4px solid transparent',
                                    color: isActive ? '#e5a823' : '#c2c7d0',
                                    transition: 'all 0.2s ease'
                                }}
                            >
                                <span style={{ fontSize: '17px', display: 'flex' }}>{item.icon}</span>
                                <span style={{ fontWeight: isActive ? 600 : 400, fontSize: '14px' }}>{item.label}</span>
                            </div>
                        );
                    })}
                </div>

                <div
                    onClick={handleLogout}
                    onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = 'rgba(220,53,69,0.14)'; }}
                    onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = 'transparent'; }}
                    style={{
                        padding: '18px 22px', cursor: 'pointer', display: 'flex', alignItems: 'center', gap: '12px',
                        borderTop: '1px solid rgba(255,255,255,0.06)', color: '#f87171', transition: 'background 0.2s'
                    }}
                >
                    <FaSignOutAlt size={17} /> <strong>Đăng xuất bảo mật</strong>
                </div>
            </div>

            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', height: '100vh', overflow: 'hidden', minWidth: 0 }}>
                <div style={{
                    backgroundColor: 'white', padding: '16px 28px', boxShadow: '0 2px 6px rgba(0,0,0,0.04)',
                    display: 'flex', justifyContent: 'space-between', alignItems: 'center', zIndex: 5, gap: '12px'
                }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                        <button className="sep-mobile-toggle" onClick={() => setSidebarOpen(true)}>
                            <FaBars />
                        </button>
                        <h2 style={{ margin: 0, color: '#1a1d21', fontWeight: 700, fontSize: '20px' }}>Cổng Quản Trị Trung Tâm</h2>
                    </div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        <span style={{ width: '9px', height: '9px', backgroundColor: '#22c55e', borderRadius: '50%', display: 'inline-block' }} />
                        <span style={{ color: '#64748b', fontSize: '13px', fontWeight: 500 }}>Hệ thống đang hoạt động</span>
                    </div>
                </div>
                <div style={{ flex: 1, padding: '26px', overflowY: 'auto' }}>
                    {children}
                </div>
            </div>
        </div>
    );
}
