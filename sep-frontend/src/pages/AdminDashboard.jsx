import { useEffect, useState } from 'react';
import AdminLayout from '../components/AdminLayout';
import adminService from '../services/adminService';
import {
    FaBook, FaCalendarAlt, FaChalkboardTeacher, FaCheckCircle,
    FaExclamationTriangle, FaGraduationCap, FaUserGraduate
} from 'react-icons/fa';
import { Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';

export default function AdminDashboard() {
    const [analytics, setAnalytics] = useState(null);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const data = await adminService.getDashboardAnalytics();
                if (active) setAnalytics(data);
            } catch (err) {
                console.error('Lỗi tải Dashboard:', err);
            } finally {
                if (active) setLoading(false);
            }
        })();
        return () => { active = false; };
    }, []);

    const classStatusData = analytics ? [
        { name: 'Lớp đã đầy', value: analytics.fullClasses, color: '#dc3545' },
        { name: 'Lớp còn chỗ', value: analytics.availableClasses, color: '#17a2b8' }
    ] : [];

    return (
        <AdminLayout>
            <div className="fade-in">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px', marginBottom: '24px' }}>
                    <h2 style={{ color: '#1a1d21', margin: 0 }}>Phân Tích Dữ Liệu Hệ Thống (Analytics)</h2>
                    {analytics && (
                        <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
                            <span style={{ backgroundColor: '#1a1d21', color: '#e5a823', padding: '6px 14px', borderRadius: '20px', fontSize: '13px', fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                                <FaCalendarAlt /> {analytics.activeSemester}
                            </span>
                            <span style={{
                                backgroundColor: analytics.isRegistrationOpen ? '#dcfce7' : '#fee2e2',
                                color: analytics.isRegistrationOpen ? '#166534' : '#991b1b',
                                padding: '6px 14px', borderRadius: '20px', fontSize: '13px', fontWeight: 600
                            }}>
                                Cổng ĐKHP: {analytics.isRegistrationOpen ? 'Đang mở' : 'Đã đóng'}
                            </span>
                        </div>
                    )}
                </div>

                {loading || !analytics ? (
                    <div className="sep-card" style={{ textAlign: 'center', color: '#64748b' }}>Đang tải dữ liệu thống kê...</div>
                ) : (
                    <>
                        <div className="sep-grid-4" style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: '18px', marginBottom: '20px' }}>
                            <StatCard title="Sinh Viên" value={analytics.totalStudents} icon={<FaUserGraduate size={34} />} color="#16a34a" />
                            <StatCard title="Giảng Viên" value={analytics.totalLecturers} icon={<FaChalkboardTeacher size={34} />} color="#ea580c" />
                            <StatCard title="Học Phần" value={analytics.totalSubjects} icon={<FaBook size={34} />} color="#7c3aed" />
                            <StatCard title="Lớp Học Phần" value={analytics.totalClasses} subtitle={`${analytics.totalEnrolledSeats}/${analytics.totalCapacity} chỗ`} icon={<FaCheckCircle size={34} />} color="#0284c7" />
                        </div>

                        <div className="sep-grid-2" style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: '18px', marginBottom: '24px' }}>
                            <StatCard title="GPA Trung Bình Toàn Trường (Hệ 4)" value={analytics.averageGpa4.toFixed(2)} icon={<FaGraduationCap size={34} />} color="#0d9488" />
                            <StatCard title="Tỷ Lệ Rớt Môn Toàn Trường" value={`${analytics.failRate}%`} icon={<FaExclamationTriangle size={34} />} color="#dc2626" />
                        </div>

                        <div className="sep-grid-2" style={{ display: 'grid', gridTemplateColumns: '2fr 1fr', gap: '20px', marginBottom: '24px' }}>
                            <div className="sep-card">
                                <h4 style={{ color: '#1e293b', marginTop: 0, marginBottom: '18px' }}>Phân bố tài khoản người dùng</h4>
                                <div style={{ width: '100%', height: '290px' }}>
                                    <ResponsiveContainer>
                                        <BarChart data={analytics.roleDistribution} margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
                                            <CartesianGrid strokeDasharray="3 3" vertical={false} />
                                            <XAxis dataKey="name" />
                                            <YAxis allowDecimals={false} />
                                            <Tooltip cursor={{ fill: '#f4f6f9' }} />
                                            <Bar dataKey="quantity" name="Số lượng" radius={[6, 6, 0, 0]}>
                                                {analytics.roleDistribution.map((entry, idx) => (
                                                    <Cell key={idx} fill={entry.fill} />
                                                ))}
                                            </Bar>
                                        </BarChart>
                                    </ResponsiveContainer>
                                </div>
                            </div>

                            <div className="sep-card">
                                <h4 style={{ color: '#1e293b', marginTop: 0, marginBottom: '18px', textAlign: 'center' }}>Tình trạng sĩ số Lớp học</h4>
                                <div style={{ width: '100%', height: '260px' }}>
                                    <ResponsiveContainer>
                                        <PieChart>
                                            <Pie data={classStatusData} cx="50%" cy="50%" innerRadius={55} outerRadius={80} paddingAngle={5} dataKey="value">
                                                {classStatusData.map((entry, idx) => (
                                                    <Cell key={idx} fill={entry.color} />
                                                ))}
                                            </Pie>
                                            <Tooltip />
                                            <Legend verticalAlign="bottom" height={36} />
                                        </PieChart>
                                    </ResponsiveContainer>
                                </div>
                            </div>
                        </div>

                        <div className="sep-card">
                            <h4 style={{ marginTop: 0, marginBottom: '14px', color: '#1e293b' }}>Top 5 Học phần có tỷ lệ chưa đạt cao nhất</h4>
                            {analytics.hardestSubjects.length === 0 ? (
                                <p style={{ color: '#64748b', margin: 0 }}>Chưa có dữ liệu điểm tổng kết để thống kê.</p>
                            ) : (
                                <div className="sep-table-wrap">
                                    <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                                        <thead>
                                            <tr style={{ backgroundColor: '#f8fafc', borderBottom: '2px solid #e2e8f0' }}>
                                                <th style={{ padding: '12px' }}>Học phần</th>
                                                <th style={{ padding: '12px', textAlign: 'center' }}>Tổng SV có điểm</th>
                                                <th style={{ padding: '12px', textAlign: 'center' }}>SV chưa đạt</th>
                                                <th style={{ padding: '12px', textAlign: 'center' }}>Tỷ lệ rớt</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {analytics.hardestSubjects.map((item, idx) => (
                                                <tr key={idx} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                                    <td style={{ padding: '12px', fontWeight: 600 }}>{item.subject}</td>
                                                    <td style={{ padding: '12px', textAlign: 'center' }}>{item.totalStudents}</td>
                                                    <td style={{ padding: '12px', textAlign: 'center', color: '#dc2626', fontWeight: 600 }}>{item.failedStudents}</td>
                                                    <td style={{ padding: '12px', textAlign: 'center' }}>
                                                        <span style={{ backgroundColor: '#fee2e2', color: '#991b1b', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700 }}>
                                                            {item.failRate}%
                                                        </span>
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                </div>
                            )}
                        </div>
                    </>
                )}
            </div>
        </AdminLayout>
    );
}

const StatCard = ({ title, value, subtitle, icon, color }) => (
    <div style={{
        backgroundColor: 'white', padding: '20px', borderRadius: '12px', display: 'flex',
        justifyContent: 'space-between', alignItems: 'center', borderLeft: `5px solid ${color}`,
        boxShadow: '0 2px 10px rgba(0,0,0,0.05)'
    }}>
        <div>
            <p style={{ margin: 0, color: '#64748b', fontSize: '13px', fontWeight: 600 }}>{title}</p>
            <h2 style={{ margin: '6px 0 0 0', fontSize: '28px', color: '#0f172a' }}>{value}</h2>
            {subtitle && <span style={{ fontSize: '12px', color: '#64748b' }}>{subtitle}</span>}
        </div>
        <div style={{ color, opacity: 0.85 }}>{icon}</div>
    </div>
);
