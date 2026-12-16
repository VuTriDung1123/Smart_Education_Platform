import { useState } from 'react';
import { FaCalendarAlt, FaLock, FaMagic, FaRobot, FaSearch, FaTrash } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import studentService from '../../services/studentService';

export default function StudentRegistrationTab({ regData, aiData, onChanged }) {
    const toast = useToast();
    const [search, setSearch] = useState('');
    const [busyClassId, setBusyClassId] = useState(null);

    const classes = regData?.classes || [];
    const isRegOpen = regData?.isRegistrationOpen ?? false;
    const aiEnabled = aiData?.enabled !== false;
    const recommendations = aiData?.recommendations || [];

    const handleEnroll = async (classId) => {
        setBusyClassId(classId);
        try {
            const res = await studentService.enrollNewClass(classId);
            toast.success(res.message || 'Đăng ký học phần thành công!');
            await onChanged();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể đăng ký lớp học phần!'));
        } finally {
            setBusyClassId(null);
        }
    };

    const handleDrop = async (classId, classCode) => {
        if (!window.confirm(`Bạn có chắc muốn hủy đăng ký lớp ${classCode}?`)) return;
        setBusyClassId(classId);
        try {
            const res = await studentService.dropClass(classId);
            toast.success(res.message || 'Đã hủy đăng ký lớp học phần!');
            await onChanged();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể hủy đăng ký!'));
        } finally {
            setBusyClassId(null);
        }
    };

    const filtered = classes.filter((c) =>
        (c.name || '').toLowerCase().includes(search.toLowerCase()) ||
        (c.code || '').toLowerCase().includes(search.toLowerCase()) ||
        (c.classCode || '').toLowerCase().includes(search.toLowerCase())
    );

    return (
        <div className="fade-in">
            {!isRegOpen && (
                <div style={{ backgroundColor: '#fef2f2', border: '1px solid #fecaca', color: '#991b1b', padding: '14px 18px', borderRadius: '10px', marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '10px', fontWeight: 600 }}>
                    <FaLock /> Cổng đăng ký học phần ({regData?.activeSemester || 'hiện tại'}) đang ĐÓNG. Bạn chỉ có thể xem danh sách lớp mở.
                </div>
            )}

            {/* AI ADVISOR SECTION */}
            <div style={{ background: 'linear-gradient(135deg, #006666 0%, #1A237E 100%)', borderRadius: '14px', padding: '24px', color: 'white', marginBottom: '26px', boxShadow: '0 6px 20px rgba(0, 102, 102, 0.25)' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '14px', marginBottom: '18px' }}>
                    <div style={{ backgroundColor: 'rgba(255,255,255,0.2)', padding: '14px', borderRadius: '50%' }}>
                        <FaRobot size={28} />
                    </div>
                    <div>
                        <h2 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '8px', fontSize: '21px' }}>
                            AI Academic Advisor <FaMagic color="#ffc107" size={18} />
                        </h2>
                        <p style={{ margin: '4px 0 0', opacity: 0.9, fontSize: '14px' }}>
                            Phân tích bảng điểm, đồ thị môn tiên quyết/học trước và gợi ý Top 4 học phần tối ưu nhất cho kỳ tới.
                        </p>
                    </div>
                </div>

                {!aiEnabled ? (
                    <p style={{ margin: 0, opacity: 0.85, fontStyle: 'italic' }}>Tính năng AI Advisor hiện đang tạm tắt bởi Quản trị viên.</p>
                ) : recommendations.length === 0 ? (
                    <p style={{ margin: 0, opacity: 0.9 }}>Bạn đã hoàn thành hoặc đang theo học tất cả các học phần đủ điều kiện!</p>
                ) : (
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: '16px' }}>
                        {recommendations.map((ai, idx) => (
                            <div key={idx} style={{ backgroundColor: 'rgba(255,255,255,0.12)', borderRadius: '10px', padding: '16px', borderLeft: `5px solid ${ai.type === 'BẮT BUỘC' ? '#ffc107' : '#4ade80'}`, display: 'flex', flexDirection: 'column', gap: '8px' }}>
                                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                                    <span style={{ backgroundColor: ai.type === 'BẮT BUỘC' ? '#ffc107' : '#22c55e', color: ai.type === 'BẮT BUỘC' ? '#1e293b' : 'white', padding: '2px 9px', borderRadius: '12px', fontSize: '11px', fontWeight: 700 }}>
                                        {ai.type} • {ai.credits} TC
                                    </span>
                                    <span style={{ fontWeight: 700, color: '#5eead4', fontSize: '13px' }}>Phù hợp: {ai.match}%</span>
                                </div>
                                <h4 style={{ margin: 0, fontSize: '16px' }}>{ai.name} ({ai.code})</h4>
                                <p style={{ margin: 0, fontSize: '13px', opacity: 0.9, fontStyle: 'italic' }}>"{ai.reason}"</p>
                                {ai.openClassId && isRegOpen && (
                                    <button
                                        onClick={() => handleEnroll(ai.openClassId)}
                                        disabled={busyClassId === ai.openClassId}
                                        className="sep-btn"
                                        style={{ marginTop: 'auto', backgroundColor: '#ffc107', color: '#0f172a', padding: '7px 12px', fontSize: '12px' }}
                                    >
                                        Đăng ký nhanh ({ai.openClassCode})
                                    </button>
                                )}
                            </div>
                        ))}
                    </div>
                )}
            </div>

            {/* AVAILABLE CLASSES TABLE */}
            <div className="sep-card">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px', flexWrap: 'wrap', gap: '12px' }}>
                    <h3 style={{ margin: 0, color: '#006666' }}>Các lớp học phần đang mở ({filtered.length})</h3>
                    <div style={{ position: 'relative' }}>
                        <FaSearch style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: '#94a3b8' }} />
                        <input
                            className="sep-input"
                            placeholder="Tìm mã môn, tên môn, mã lớp..."
                            value={search}
                            onChange={(e) => setSearch(e.target.value)}
                            style={{ paddingLeft: '36px', width: '270px', borderRadius: '20px' }}
                        />
                    </div>
                </div>

                <div className="sep-table-wrap">
                    <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                        <thead>
                            <tr style={{ backgroundColor: '#f8fafc', borderBottom: '2px solid #e2e8f0' }}>
                                <th style={{ padding: '13px' }}>Mã lớp &amp; Học phần</th>
                                <th style={{ padding: '13px', textAlign: 'center' }}>TC</th>
                                <th style={{ padding: '13px' }}>Giảng viên</th>
                                <th style={{ padding: '13px' }}>Lịch học &amp; Phòng</th>
                                <th style={{ padding: '13px' }}>Điều kiện (a / b)</th>
                                <th style={{ padding: '13px', textAlign: 'center' }}>Sĩ số</th>
                                <th style={{ padding: '13px', textAlign: 'center' }}>Thao tác</th>
                            </tr>
                        </thead>
                        <tbody>
                            {filtered.length === 0 ? (
                                <tr><td colSpan="7" style={{ padding: '24px', textAlign: 'center', color: '#94a3b8' }}>Không có lớp học phần đang mở.</td></tr>
                            ) : filtered.map((c) => {
                                const isFull = c.status === 'FULL';
                                return (
                                    <tr key={c.id} style={{ borderBottom: '1px solid #f1f5f9', backgroundColor: c.isEnrolledByMe ? '#f0fdfa' : 'white' }}>
                                        <td style={{ padding: '13px' }}>
                                            <div style={{ fontWeight: 700, color: '#0f766e' }}>{c.classCode} — {c.code}</div>
                                            <div style={{ fontWeight: 600, color: '#1e293b' }}>{c.name}</div>
                                        </td>
                                        <td style={{ padding: '13px', textAlign: 'center' }}>
                                            <span style={{ backgroundColor: '#e2e8f0', padding: '4px 9px', borderRadius: '6px', fontWeight: 700, fontSize: '13px' }}>{c.credits}</span>
                                        </td>
                                        <td style={{ padding: '13px', fontSize: '13px' }}>{c.lecturerName}</td>
                                        <td style={{ padding: '13px', color: '#0f766e', fontWeight: 600, fontSize: '13px' }}>
                                            <FaCalendarAlt /> {c.schedule}
                                        </td>
                                        <td style={{ padding: '13px', fontSize: '12px', color: c.prerequisite !== 'Không' ? '#dc2626' : '#16a34a', fontWeight: 600 }}>
                                            {c.prerequisite}
                                        </td>
                                        <td style={{ padding: '13px', textAlign: 'center', fontSize: '13px', fontWeight: 700, color: isFull ? '#dc2626' : '#334155' }}>
                                            {c.enrolledCount}/{c.maxCapacity}
                                            <div style={{ fontSize: '11px', fontWeight: 500, color: isFull ? '#dc2626' : '#64748b' }}>
                                                {isFull ? 'Đã đầy' : `Còn ${c.remaining} chỗ`}
                                            </div>
                                        </td>
                                        <td style={{ padding: '13px', textAlign: 'center' }}>
                                            {c.isEnrolledByMe ? (
                                                <button
                                                    onClick={() => handleDrop(c.id, c.classCode)}
                                                    disabled={!isRegOpen || c.isLocked || busyClassId === c.id}
                                                    className="sep-btn"
                                                    style={{ backgroundColor: '#dc2626', color: 'white', padding: '7px 12px', fontSize: '12px' }}
                                                >
                                                    <FaTrash /> Hủy ĐK
                                                </button>
                                            ) : (
                                                <button
                                                    onClick={() => handleEnroll(c.id)}
                                                    disabled={!isRegOpen || isFull || busyClassId === c.id}
                                                    className="sep-btn"
                                                    style={{ backgroundColor: isFull ? '#94a3b8' : '#006666', color: 'white', padding: '7px 14px', fontSize: '12px' }}
                                                >
                                                    {isFull ? 'Hết chỗ' : 'Đăng ký'}
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    );
}
