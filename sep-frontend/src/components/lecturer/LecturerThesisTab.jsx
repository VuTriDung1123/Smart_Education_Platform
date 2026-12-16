import { useState } from 'react';
import { FaCheck, FaGraduationCap, FaStar, FaTimes } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import lecturerService from '../../services/lecturerService';

export default function LecturerThesisTab({ theses, onRefresh }) {
    const toast = useToast();
    const [gradingSub, setGradingSub] = useState(null);
    const [score, setScore] = useState('');
    const [feedback, setFeedback] = useState('');

    const handleStatus = async (registrationId, status) => {
        try {
            const res = await lecturerService.updateThesisRegistrationStatus(registrationId, status, '');
            toast.success(res.message || 'Đã cập nhật trạng thái!');
            onRefresh();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể cập nhật trạng thái đăng ký!'));
        }
    };

    const handleSubmitGrade = async (e) => {
        e.preventDefault();
        try {
            const res = await lecturerService.gradeThesisSubmission(gradingSub.submissionId, {
                score: parseFloat(score),
                feedback
            });
            toast.success(res.message || 'Đã chấm điểm Đồ án!');
            setGradingSub(null);
            onRefresh();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi lưu điểm Đồ án!'));
        }
    };

    return (
        <div className="fade-in">
            <h2 style={{ color: '#1A237E', marginTop: 0, marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '10px' }}>
                <FaGraduationCap /> Hướng dẫn &amp; Đánh giá Đồ án / Khóa luận
            </h2>

            {theses.length === 0 ? (
                <div className="sep-card" style={{ textAlign: 'center', color: '#64748b' }}>
                    Bạn chưa được phân công hướng dẫn đề tài đồ án nào.
                </div>
            ) : theses.map((topic) => (
                <div key={topic.id} className="sep-card" style={{ marginBottom: '18px', borderLeft: '5px solid #1A237E' }}>
                    <h3 style={{ marginTop: 0, marginBottom: '12px', color: '#1A237E' }}>{topic.title}</h3>
                    {(!topic.registrations || topic.registrations.length === 0) ? (
                        <p style={{ color: '#94a3b8', margin: 0, fontSize: '14px' }}>Chưa có sinh viên nào đăng ký đề tài này.</p>
                    ) : (
                        <div className="sep-table-wrap">
                            <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '14px' }}>
                                <thead>
                                    <tr style={{ backgroundColor: '#f8fafc', borderBottom: '1px solid #e2e8f0', textAlign: 'left' }}>
                                        <th style={{ padding: '10px' }}>Sinh viên</th>
                                        <th style={{ padding: '10px', textAlign: 'center' }}>Trạng thái duyệt</th>
                                        <th style={{ padding: '10px', textAlign: 'center' }}>Báo cáo nộp</th>
                                        <th style={{ padding: '10px', textAlign: 'center' }}>Điểm / Nhận xét</th>
                                        <th style={{ padding: '10px', textAlign: 'center' }}>Thao tác</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {topic.registrations.map((reg) => (
                                        <tr key={reg.registrationId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                            <td style={{ padding: '10px' }}>
                                                <strong>{reg.studentName}</strong>
                                                <div style={{ fontSize: '12px', color: '#64748b' }}>{reg.studentCode} • {reg.studentEmail}</div>
                                            </td>
                                            <td style={{ padding: '10px', textAlign: 'center' }}>
                                                <StatusPill status={reg.status} />
                                            </td>
                                            <td style={{ padding: '10px', textAlign: 'center' }}>
                                                {reg.fileUrl ? (
                                                    <a href={reg.fileUrl} target="_blank" rel="noopener noreferrer" style={{ color: '#2563eb', fontWeight: 700, textDecoration: 'none' }}>
                                                        📄 Xem Báo cáo
                                                    </a>
                                                ) : <span style={{ color: '#94a3b8' }}>Chưa nộp</span>}
                                            </td>
                                            <td style={{ padding: '10px', textAlign: 'center' }}>
                                                {reg.score !== null && reg.score !== undefined ? (
                                                    <div>
                                                        <strong style={{ color: '#16a34a' }}>{reg.score} / 10</strong>
                                                        {reg.feedback && <div style={{ fontSize: '12px', color: '#475569' }}>{reg.feedback}</div>}
                                                    </div>
                                                ) : <span style={{ color: '#94a3b8' }}>Chưa chấm</span>}
                                            </td>
                                            <td style={{ padding: '10px', textAlign: 'center' }}>
                                                <div style={{ display: 'flex', justifyContent: 'center', gap: '6px' }}>
                                                    {reg.status === 'PENDING' && (
                                                        <>
                                                            <button onClick={() => handleStatus(reg.registrationId, 'APPROVED')} className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white', padding: '5px 10px', fontSize: '12px' }}>
                                                                <FaCheck /> Duyệt
                                                            </button>
                                                            <button onClick={() => handleStatus(reg.registrationId, 'REJECTED')} className="sep-btn" style={{ backgroundColor: '#dc2626', color: 'white', padding: '5px 10px', fontSize: '12px' }}>
                                                                <FaTimes /> Từ chối
                                                            </button>
                                                        </>
                                                    )}
                                                    {reg.submissionId && (
                                                        <button
                                                            onClick={() => {
                                                                setGradingSub(reg);
                                                                setScore(reg.score !== null && reg.score !== undefined ? String(reg.score) : '');
                                                                setFeedback(reg.feedback || '');
                                                            }}
                                                            className="sep-btn"
                                                            style={{ backgroundColor: '#FF6D00', color: 'white', padding: '5px 10px', fontSize: '12px' }}
                                                        >
                                                            <FaStar /> Chấm điểm
                                                        </button>
                                                    )}
                                                </div>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            ))}

            {gradingSub && (
                <div className="sep-modal-backdrop">
                    <div className="sep-modal" style={{ maxWidth: '460px' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '14px' }}>
                            <h3 style={{ margin: 0 }}>Chấm điểm Đồ án — {gradingSub.studentName}</h3>
                            <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setGradingSub(null)} />
                        </div>
                        <form onSubmit={handleSubmitGrade} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Điểm đánh giá (0 - 10) *</label>
                                <input type="number" min="0" max="10" step="0.1" required className="sep-input" value={score} onChange={(e) => setScore(e.target.value)} />
                            </div>
                            <div>
                                <label style={{ fontWeight: 600, fontSize: '13px' }}>Nhận xét của Giảng viên hướng dẫn</label>
                                <textarea rows="4" className="sep-textarea" value={feedback} onChange={(e) => setFeedback(e.target.value)} placeholder="Nhận xét về nội dung, sản phẩm và tiến độ..." />
                            </div>
                            <button type="submit" className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white', padding: '11px' }}>
                                Lưu Điểm &amp; Nhận Xét
                            </button>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}

const StatusPill = ({ status }) => {
    const styles = {
        APPROVED: { bg: '#dcfce7', color: '#166534', text: 'Đã duyệt' },
        REJECTED: { bg: '#fee2e2', color: '#991b1b', text: 'Từ chối' },
        PENDING: { bg: '#fef3c7', color: '#92400e', text: 'Chờ duyệt' }
    }[status] || { bg: '#e2e8f0', color: '#334155', text: status };

    return (
        <span style={{ backgroundColor: styles.bg, color: styles.color, padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700 }}>
            {styles.text}
        </span>
    );
};
