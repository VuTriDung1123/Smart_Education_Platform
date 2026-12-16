import { FaChalkboard, FaClipboardCheck, FaGraduationCap, FaLock, FaUsers } from 'react-icons/fa';

export default function LecturerDashboardTab({ dashboard, onOpenClass, onGoToThesis }) {
    if (!dashboard) {
        return <div className="sep-card" style={{ textAlign: 'center', color: '#64748b' }}>Đang tải tổng quan giảng dạy...</div>;
    }

    return (
        <div className="fade-in">
            <h2 style={{ marginTop: 0, color: '#1A237E', marginBottom: '20px' }}>Tổng quan Công tác Giảng dạy</h2>

            <div className="sep-grid-4" style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: '18px', marginBottom: '26px' }}>
                <KpiCard title="Lớp Phụ Trách" value={dashboard.totalClasses} subtitle={`${dashboard.lockedClasses} lớp đã khóa điểm`} color="#1A237E" icon={<FaChalkboard size={30} />} />
                <KpiCard title="Tổng Sinh Viên" value={dashboard.totalStudents} subtitle="Đang theo học" color="#0284c7" icon={<FaUsers size={30} />} />
                <KpiCard title="Bài Nộp Chờ Chấm" value={dashboard.pendingSubmissionsToGrade} subtitle={`Trên ${dashboard.totalAssignments} bài tập`} color="#FF6D00" icon={<FaClipboardCheck size={30} />} />
                <KpiCard title="Đồ Án Hướng Dẫn" value={dashboard.supervisedTheses} subtitle="Xem chi tiết" color="#16a34a" icon={<FaGraduationCap size={30} />} onClick={onGoToThesis} />
            </div>

            <div className="sep-card">
                <h3 style={{ marginTop: 0, color: '#1A237E', marginBottom: '16px' }}>Danh sách Lớp học phần của bạn</h3>
                {(!dashboard.classes || dashboard.classes.length === 0) ? (
                    <p style={{ color: '#64748b' }}>Hiện bạn chưa được phân công lớp học phần nào.</p>
                ) : (
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(290px, 1fr))', gap: '16px' }}>
                        {dashboard.classes.map((c) => (
                            <div key={c.classId} style={{ border: '1px solid #e2e8f0', borderRadius: '10px', padding: '18px', borderTop: '4px solid #1A237E', display: 'flex', flexDirection: 'column', gap: '8px' }}>
                                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                                    <strong style={{ color: '#1A237E', fontSize: '16px' }}>{c.classCode}</strong>
                                    {c.isLocked && <span style={{ fontSize: '11px', color: '#dc2626', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '4px' }}><FaLock /> Đã khóa</span>}
                                </div>
                                <div style={{ fontWeight: 600, color: '#334155' }}>{c.subjectName}</div>
                                <div style={{ fontSize: '13px', color: '#64748b' }}>
                                    Sĩ số: <strong>{c.studentCount}/{c.maxCapacity}</strong> SV • Phòng: <strong>{c.room || 'Chưa xếp'}</strong>
                                </div>
                                <button
                                    onClick={() => onOpenClass(c)}
                                    className="sep-btn"
                                    style={{ marginTop: 'auto', backgroundColor: '#1A237E', color: 'white' }}
                                >
                                    Vào Quản Lý Lớp
                                </button>
                            </div>
                        ))}
                    </div>
                )}
            </div>
        </div>
    );
}

const KpiCard = ({ title, value, subtitle, color, icon, onClick }) => (
    <div
        onClick={onClick}
        style={{
            backgroundColor: 'white', padding: '20px', borderRadius: '12px',
            borderLeft: `5px solid ${color}`, boxShadow: '0 2px 10px rgba(0,0,0,0.05)',
            display: 'flex', justifyContent: 'space-between', alignItems: 'center',
            cursor: onClick ? 'pointer' : 'default'
        }}
    >
        <div>
            <p style={{ margin: 0, color: '#64748b', fontSize: '13px', fontWeight: 600 }}>{title}</p>
            <h2 style={{ margin: '6px 0 2px', fontSize: '28px', color: '#0f172a' }}>{value}</h2>
            <span style={{ fontSize: '12px', color: '#64748b' }}>{subtitle}</span>
        </div>
        <div style={{ color, opacity: 0.85 }}>{icon}</div>
    </div>
);
