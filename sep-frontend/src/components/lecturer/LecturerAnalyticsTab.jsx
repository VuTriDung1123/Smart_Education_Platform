import { FaExclamationTriangle } from 'react-icons/fa';
import { Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';

export default function LecturerAnalyticsTab({ analytics }) {
    if (!analytics) {
        return <p style={{ textAlign: 'center', color: '#94a3b8' }}>Đang tải dữ liệu phân tích lớp học...</p>;
    }

    return (
        <div className="fade-in">
            <div className="sep-grid-3" style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: '14px', marginBottom: '20px' }}>
                <div style={{ backgroundColor: '#f8fafc', padding: '16px', borderRadius: '10px', borderLeft: '4px solid #1A237E' }}>
                    <div style={{ fontSize: '12px', color: '#64748b', fontWeight: 600 }}>Điểm trung bình lớp</div>
                    <div style={{ fontSize: '26px', fontWeight: 800, color: '#1A237E' }}>{analytics.averageScore} / 10</div>
                    <div style={{ fontSize: '12px', color: '#64748b' }}>Đã chấm: {analytics.gradedStudents}/{analytics.totalStudents} SV</div>
                </div>
                <div style={{ backgroundColor: '#f8fafc', padding: '16px', borderRadius: '10px', borderLeft: '4px solid #0284c7' }}>
                    <div style={{ fontSize: '12px', color: '#64748b', fontWeight: 600 }}>Số buổi điểm danh</div>
                    <div style={{ fontSize: '26px', fontWeight: 800, color: '#0284c7' }}>{analytics.totalSessions}</div>
                    <div style={{ fontSize: '12px', color: '#64748b' }}>Tổng SV lớp: {analytics.totalStudents}</div>
                </div>
                <div style={{ backgroundColor: '#fffbeb', padding: '16px', borderRadius: '10px', borderLeft: '4px solid #f59e0b' }}>
                    <div style={{ fontSize: '12px', color: '#92400e', fontWeight: 700, display: 'flex', alignItems: 'center', gap: '5px' }}>
                        <FaExclamationTriangle /> Sinh viên nguy cơ rớt
                    </div>
                    <div style={{ fontSize: '26px', fontWeight: 800, color: '#b45309' }}>{analytics.riskStudents} SV</div>
                    <div style={{ fontSize: '12px', color: '#92400e' }}>Điểm &lt; 4.0 hoặc vắng &gt; 20%</div>
                </div>
            </div>

            <div className="sep-grid-2" style={{ display: 'grid', gridTemplateColumns: '1.6fr 1fr', gap: '20px', marginBottom: '22px' }}>
                <div style={{ backgroundColor: '#f8fafc', padding: '18px', borderRadius: '12px', border: '1px solid #e2e8f0' }}>
                    <h4 style={{ textAlign: 'center', marginTop: 0 }}>Phổ điểm Sinh viên (Score Distribution)</h4>
                    <div style={{ height: '270px' }}>
                        <ResponsiveContainer width="100%" height="100%">
                            <BarChart data={analytics.scoreDistribution}>
                                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                                <XAxis dataKey="name" />
                                <YAxis allowDecimals={false} />
                                <Tooltip />
                                <Bar dataKey="count" fill="#0284c7" radius={[6, 6, 0, 0]} name="Số SV" />
                            </BarChart>
                        </ResponsiveContainer>
                    </div>
                </div>

                <div style={{ backgroundColor: '#f8fafc', padding: '18px', borderRadius: '12px', border: '1px solid #e2e8f0' }}>
                    <h4 style={{ textAlign: 'center', marginTop: 0 }}>Tỷ lệ Chuyên cần (%)</h4>
                    <div style={{ height: '270px' }}>
                        <ResponsiveContainer width="100%" height="100%">
                            <PieChart>
                                <Pie data={analytics.attendanceRate} cx="50%" cy="50%" innerRadius={50} outerRadius={80} dataKey="value" stroke="none">
                                    {(analytics.attendanceRate || []).map((entry, idx) => (
                                        <Cell key={idx} fill={entry.fill} />
                                    ))}
                                </Pie>
                                <Tooltip formatter={(v) => `${v}%`} />
                                <Legend verticalAlign="bottom" height={36} />
                            </PieChart>
                        </ResponsiveContainer>
                    </div>
                </div>
            </div>

            {analytics.riskStudentList?.length > 0 && (
                <div style={{ backgroundColor: '#fef2f2', border: '1px solid #fecaca', borderRadius: '10px', padding: '16px' }}>
                    <h4 style={{ marginTop: 0, color: '#991b1b', display: 'flex', alignItems: 'center', gap: '8px' }}>
                        <FaExclamationTriangle /> Danh sách Sinh viên cần Cảnh báo Học vụ
                    </h4>
                    <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '13px', backgroundColor: 'white', borderRadius: '6px', overflow: 'hidden' }}>
                        <thead>
                            <tr style={{ backgroundColor: '#fee2e2', textAlign: 'left', color: '#991b1b' }}>
                                <th style={{ padding: '10px' }}>MSSV</th>
                                <th style={{ padding: '10px' }}>Họ tên</th>
                                <th style={{ padding: '10px', textAlign: 'center' }}>Điểm hiện tại</th>
                                <th style={{ padding: '10px', textAlign: 'center' }}>Tỷ lệ vắng</th>
                                <th style={{ padding: '10px' }}>Lý do cảnh báo</th>
                            </tr>
                        </thead>
                        <tbody>
                            {analytics.riskStudentList.map((r) => (
                                <tr key={r.studentId} style={{ borderBottom: '1px solid #fee2e2' }}>
                                    <td style={{ padding: '10px', fontWeight: 700 }}>{r.studentCode}</td>
                                    <td style={{ padding: '10px' }}>{r.fullName}</td>
                                    <td style={{ padding: '10px', textAlign: 'center', fontWeight: 700 }}>{r.currentScore ?? '—'}</td>
                                    <td style={{ padding: '10px', textAlign: 'center' }}>{r.absenceRate}%</td>
                                    <td style={{ padding: '10px', color: '#b91c1c', fontWeight: 600 }}>{r.reason}</td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
}
