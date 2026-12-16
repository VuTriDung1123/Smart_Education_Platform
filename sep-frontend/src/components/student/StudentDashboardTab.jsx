import { PolarAngleAxis, PolarGrid, PolarRadiusAxis, Radar, RadarChart, ResponsiveContainer, Tooltip } from 'recharts';

export default function StudentDashboardTab({ dashboardData }) {
    if (!dashboardData) {
        return <div className="sep-card" style={{ textAlign: 'center', color: '#64748b' }}>Đang tải dữ liệu năng lực học tập...</div>;
    }

    const required = dashboardData.requiredCredits || 120;
    const progressPct = Math.min(100, Math.round(((dashboardData.credits || 0) * 100) / required));

    return (
        <div className="fade-in">
            <h2 style={{ color: '#006666', marginTop: 0, marginBottom: '20px' }}>Tổng quan Năng lực Học tập</h2>

            <div className="sep-grid-4" style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: '16px', marginBottom: '24px' }}>
                <div className="sep-card" style={{ borderBottom: '4px solid #006666', textAlign: 'center' }}>
                    <div style={{ fontSize: '13px', color: '#64748b', fontWeight: 600 }}>GPA Tích lũy (Hệ 4)</div>
                    <div style={{ fontSize: '36px', fontWeight: 800, color: '#006666', margin: '6px 0' }}>{Number(dashboardData.gpa || 0).toFixed(2)}</div>
                    <div style={{ fontSize: '13px', fontWeight: 700, color: '#16a34a' }}>Xếp loại: {dashboardData.classification || 'Chưa xếp loại'}</div>
                </div>

                <div className="sep-card" style={{ borderBottom: '4px solid #0284c7', textAlign: 'center' }}>
                    <div style={{ fontSize: '13px', color: '#64748b', fontWeight: 600 }}>GPA Tích lũy (Hệ 10)</div>
                    <div style={{ fontSize: '36px', fontWeight: 800, color: '#0284c7', margin: '6px 0' }}>{Number(dashboardData.gpa10 || 0).toFixed(2)}</div>
                    <div style={{ fontSize: '12px', color: '#64748b' }}>Chỉ tính các môn có tính GPA</div>
                </div>

                <div className="sep-card" style={{ borderBottom: '4px solid #f59e0b', textAlign: 'center' }}>
                    <div style={{ fontSize: '13px', color: '#64748b', fontWeight: 600 }}>Tín chỉ tích lũy</div>
                    <div style={{ fontSize: '36px', fontWeight: 800, color: '#d97706', margin: '6px 0' }}>{dashboardData.credits || 0}</div>
                    <div style={{ width: '100%', height: '7px', backgroundColor: '#e2e8f0', borderRadius: '6px', overflow: 'hidden', marginBottom: '4px' }}>
                        <div style={{ width: `${progressPct}%`, height: '100%', backgroundColor: '#f59e0b' }} />
                    </div>
                    <div style={{ fontSize: '12px', color: '#64748b' }}>{progressPct}% / {required} TC tốt nghiệp</div>
                </div>

                <div className="sep-card" style={{ borderBottom: '4px solid #16a34a', textAlign: 'center' }}>
                    <div style={{ fontSize: '13px', color: '#64748b', fontWeight: 600 }}>Tỷ lệ Chuyên cần</div>
                    <div style={{ fontSize: '36px', fontWeight: 800, color: '#16a34a', margin: '6px 0' }}>{dashboardData.attendanceRate ?? 100}%</div>
                    <div style={{ fontSize: '12px', color: '#64748b' }}>Đang học {dashboardData.enrolledClassCount || 0} lớp</div>
                </div>
            </div>

            <div className="sep-card">
                <h3 style={{ textAlign: 'center', color: '#006666', marginTop: 0, marginBottom: '16px' }}>
                    Biểu đồ Mạng nhện Năng lực theo Khối kiến thức (Thang 100)
                </h3>
                <div style={{ height: '360px' }}>
                    <ResponsiveContainer width="100%" height="100%">
                        <RadarChart cx="50%" cy="50%" outerRadius="78%" data={dashboardData.radarData || []}>
                            <PolarGrid />
                            <PolarAngleAxis dataKey="subject" />
                            <PolarRadiusAxis angle={30} domain={[0, 100]} />
                            <Tooltip />
                            <Radar name="Năng lực" dataKey="A" stroke="#006666" fill="#006666" fillOpacity={0.55} />
                        </RadarChart>
                    </ResponsiveContainer>
                </div>
            </div>
        </div>
    );
}
