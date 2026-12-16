import { useState } from 'react';
import { FaArrowLeft, FaBullhorn, FaCamera, FaCloudUploadAlt, FaQrcode, FaTasks, FaUpload } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import studentService from '../../services/studentService';

const isSafeHttpUrl = (url) => typeof url === 'string' && /^https?:\/\//i.test(url.trim());

export default function StudentClassSpaceTab({
    selectedClass,
    onBack,
    grades,
    announcements,
    assignments,
    attendanceHistory,
    onRefreshAssignments,
    onRefreshAttendance
}) {
    const toast = useToast();
    const [classSubTab, setClassSubTab] = useState('GRADES');
    const [qrCodeData, setQrCodeData] = useState('');
    const [faceSessionId, setFaceSessionId] = useState('');
    const [submissionUrl, setSubmissionUrl] = useState({});
    const [uploadingId, setUploadingId] = useState(null);

    if (!selectedClass) return null;

    const handleScanQR = async (e) => {
        e.preventDefault();
        if (!qrCodeData.trim()) {
            toast.warning('Vui lòng nhập hoặc dán chuỗi mã QR!');
            return;
        }
        try {
            const res = await studentService.submitAttendanceQR(qrCodeData.trim());
            toast.success(res.message || 'Điểm danh thành công!');
            setQrCodeData('');
            onRefreshAttendance();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi điểm danh QR!'));
        }
    };

    const handleFaceCheckIn = async (sessionId) => {
        const stored = localStorage.getItem('sep_demo_face_vector');
        if (!stored) {
            toast.warning('Vui lòng vào mục Hồ sơ cá nhân để Đăng ký Khuôn mặt AI trước!');
            return;
        }
        try {
            const vector = JSON.parse(stored);
            const res = await studentService.checkInFace(sessionId, vector);
            toast.success(`${res.message}${res.similarity ? ` (Độ khớp: ${res.similarity}%)` : ''}`);
            setFaceSessionId('');
            onRefreshAttendance();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Điểm danh khuôn mặt thất bại!'));
        }
    };

    const handleSubmitLink = async (assignmentId) => {
        const url = submissionUrl[assignmentId];
        if (!url || !url.trim()) {
            toast.warning('Vui lòng dán đường dẫn bài làm (https://...)!');
            return;
        }
        try {
            const res = await studentService.submitAssignment(assignmentId, url.trim());
            toast.success(res.message || 'Đã nộp bài thành công!');
            setSubmissionUrl((prev) => ({ ...prev, [assignmentId]: '' }));
            onRefreshAssignments();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi nộp bài tập!'));
        }
    };

    const handleSubmitFile = async (assignmentId, file) => {
        if (!file) return;
        setUploadingId(assignmentId);
        try {
            const res = await studentService.submitAssignmentFile(assignmentId, file);
            toast.success(res.message || 'Đã tải tệp và nộp bài thành công!');
            onRefreshAssignments();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải tệp bài tập!'));
        } finally {
            setUploadingId(null);
        }
    };

    const totalScore = grades?.totalScore;
    const isPassed = totalScore !== null && totalScore !== undefined && totalScore >= 4.0;

    return (
        <div className="sep-card fade-in">
            <button onClick={onBack} style={{ background: 'none', border: 'none', color: '#006666', cursor: 'pointer', fontSize: '14px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '6px', padding: 0, marginBottom: '14px' }}>
                <FaArrowLeft /> Trở về danh sách lớp
            </button>
            <h2 style={{ margin: '0 0 4px 0', color: '#006666' }}>{selectedClass.subjectName}</h2>
            <p style={{ color: '#64748b', margin: '0 0 18px 0', fontSize: '14px' }}>
                Mã lớp: <strong>{selectedClass.classCode}</strong> • Giảng viên: <strong>{selectedClass.lecturerName}</strong> • Phòng: <strong>{selectedClass.room || 'Chưa xếp'}</strong>
            </p>

            <div style={{ display: 'flex', gap: '14px', borderBottom: '2px solid #f1f5f9', marginBottom: '20px', overflowX: 'auto' }}>
                {[
                    { id: 'GRADES', label: 'Bảng điểm', color: '#006666' },
                    { id: 'ATTENDANCE', label: 'Điểm danh QR / Face AI', color: '#7c3aed', icon: <FaQrcode /> },
                    { id: 'ASSIGNMENTS', label: `Bài tập (${assignments.length})`, color: '#16a34a', icon: <FaTasks /> },
                    { id: 'ANNOUNCEMENTS', label: `Thông báo (${announcements.length})`, color: '#d97706', icon: <FaBullhorn /> },
                ].map((t) => (
                    <div
                        key={t.id}
                        onClick={() => setClassSubTab(t.id)}
                        style={{
                            padding: '10px 14px', cursor: 'pointer', fontWeight: 700, fontSize: '14px', whiteSpace: 'nowrap',
                            display: 'inline-flex', alignItems: 'center', gap: '6px',
                            borderBottom: classSubTab === t.id ? `3px solid ${t.color}` : '3px solid transparent',
                            color: classSubTab === t.id ? t.color : '#64748b'
                        }}
                    >
                        {t.icon} {t.label}
                    </div>
                ))}
            </div>

            {classSubTab === 'GRADES' && (
                <div style={{ maxWidth: '680px' }}>
                    <table style={{ width: '100%', borderCollapse: 'collapse', border: '1px solid #e2e8f0' }}>
                        <tbody>
                            <tr style={{ borderBottom: '1px solid #e2e8f0' }}>
                                <th style={{ padding: '14px', backgroundColor: '#f8fafc', textAlign: 'left', width: '60%' }}>Điểm Quá trình (40%)</th>
                                <td style={{ padding: '14px', fontSize: '18px', fontWeight: 700, textAlign: 'center', color: '#006666' }}>{grades?.processScore ?? '—'}</td>
                            </tr>
                            <tr style={{ borderBottom: '1px solid #e2e8f0' }}>
                                <th style={{ padding: '14px', backgroundColor: '#f8fafc', textAlign: 'left' }}>Điểm Thi cuối kỳ (60%)</th>
                                <td style={{ padding: '14px', fontSize: '18px', fontWeight: 700, textAlign: 'center', color: '#006666' }}>{grades?.finalScore ?? '—'}</td>
                            </tr>
                            <tr style={{ backgroundColor: '#006666', color: 'white' }}>
                                <th style={{ padding: '15px', fontSize: '16px', textAlign: 'left' }}>TỔNG KẾT HỌC PHẦN</th>
                                <td style={{ padding: '15px', fontSize: '22px', fontWeight: 800, textAlign: 'center', color: totalScore === null || totalScore === undefined ? '#e2e8f0' : (isPassed ? '#86efac' : '#fca5a5') }}>
                                    {totalScore !== null && totalScore !== undefined
                                        ? `${Number(totalScore).toFixed(1)} (${grades.gradeLetter} — ${grades.status})`
                                        : 'Chưa tổng kết'}
                                </td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            )}

            {classSubTab === 'ATTENDANCE' && (
                <div>
                    <div className="sep-grid-2" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '18px', marginBottom: '22px' }}>
                        <div style={{ padding: '22px', backgroundColor: '#faf5ff', borderRadius: '12px', border: '1px dashed #c084fc', textAlign: 'center' }}>
                            <FaQrcode size={32} color="#7c3aed" style={{ marginBottom: '10px' }} />
                            <h4 style={{ margin: '0 0 12px 0' }}>Điểm danh bằng Mã QR</h4>
                            <form onSubmit={handleScanQR} style={{ display: 'flex', gap: '8px' }}>
                                <input className="sep-input" placeholder="Dán chuỗi SEP_ATTENDANCE_..." value={qrCodeData} onChange={(e) => setQrCodeData(e.target.value)} />
                                <button type="submit" className="sep-btn" style={{ backgroundColor: '#7c3aed', color: 'white', whiteSpace: 'nowrap' }}>Ghi nhận</button>
                            </form>
                        </div>

                        <div style={{ padding: '22px', backgroundColor: '#f0fdfa', borderRadius: '12px', border: '1px dashed #5eead4', textAlign: 'center' }}>
                            <FaCamera size={32} color="#0f766e" style={{ marginBottom: '10px' }} />
                            <h4 style={{ margin: '0 0 12px 0' }}>Điểm danh Khuôn mặt AI</h4>
                            <div style={{ display: 'flex', gap: '8px' }}>
                                <input className="sep-input" placeholder="Nhập mã Session ID điểm danh Face AI..." value={faceSessionId} onChange={(e) => setFaceSessionId(e.target.value)} />
                                <button type="button" onClick={() => faceSessionId.trim() && handleFaceCheckIn(faceSessionId.trim())} className="sep-btn" style={{ backgroundColor: '#0f766e', color: 'white', whiteSpace: 'nowrap' }}>
                                    Check-in
                                </button>
                            </div>
                        </div>
                    </div>

                    {attendanceHistory && (
                        <div>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '10px', flexWrap: 'wrap', gap: '8px' }}>
                                <h4 style={{ margin: 0, color: '#006666' }}>Lịch sử Điểm danh của bạn trong lớp</h4>
                                <span style={{ fontSize: '13px', fontWeight: 700, color: attendanceHistory.attendanceRate >= 80 ? '#16a34a' : '#dc2626' }}>
                                    Chuyên cần: {attendanceHistory.attendanceRate}% ({attendanceHistory.presentCount} có mặt / {attendanceHistory.lateCount} trễ / {attendanceHistory.absentCount} vắng)
                                </span>
                            </div>
                            <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '14px' }}>
                                <thead>
                                    <tr style={{ backgroundColor: '#f8fafc', borderBottom: '1px solid #e2e8f0', textAlign: 'left' }}>
                                        <th style={{ padding: '10px' }}>Ngày học</th>
                                        <th style={{ padding: '10px', textAlign: 'center' }}>Hình thức</th>
                                        <th style={{ padding: '10px', textAlign: 'center' }}>Trạng thái</th>
                                        <th style={{ padding: '10px', textAlign: 'center' }}>Hành động</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {(attendanceHistory.sessions || []).length === 0 ? (
                                        <tr><td colSpan="4" style={{ padding: '18px', textAlign: 'center', color: '#94a3b8' }}>Chưa có buổi điểm danh nào.</td></tr>
                                    ) : attendanceHistory.sessions.map((s) => (
                                        <tr key={s.sessionId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                            <td style={{ padding: '10px', fontWeight: 600 }}>{s.sessionDate}</td>
                                            <td style={{ padding: '10px', textAlign: 'center' }}>{s.isFaceRequired ? 'Face AI' : 'QR Code'}</td>
                                            <td style={{ padding: '10px', textAlign: 'center' }}>
                                                <span style={{
                                                    padding: '3px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700,
                                                    backgroundColor: s.status === 'PRESENT' ? '#dcfce7' : (s.status === 'LATE' ? '#fef3c7' : '#fee2e2'),
                                                    color: s.status === 'PRESENT' ? '#166534' : (s.status === 'LATE' ? '#92400e' : '#991b1b')
                                                }}>
                                                    {s.status === 'PRESENT' ? 'Có mặt' : (s.status === 'LATE' ? 'Đi trễ' : 'Vắng')}
                                                </span>
                                            </td>
                                            <td style={{ padding: '10px', textAlign: 'center' }}>
                                                {s.isActive && s.isFaceRequired && s.status === 'ABSENT' ? (
                                                    <button onClick={() => handleFaceCheckIn(s.sessionId)} className="sep-btn" style={{ padding: '4px 10px', fontSize: '12px', backgroundColor: '#0f766e', color: 'white' }}>
                                                        Face Check-in
                                                    </button>
                                                ) : <span style={{ color: '#94a3b8' }}>—</span>}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            )}

            {classSubTab === 'ASSIGNMENTS' && (
                <div>
                    {assignments.length === 0 ? (
                        <p style={{ textAlign: 'center', color: '#94a3b8', padding: '24px' }}>Chưa có bài tập nào được giao trong lớp này.</p>
                    ) : assignments.map((a) => (
                        <div key={a.id} style={{ backgroundColor: 'white', border: '1px solid #e2e8f0', padding: '18px', borderRadius: '10px', marginBottom: '14px', borderLeft: a.status === 'SUBMITTED' ? '5px solid #16a34a' : '5px solid #dc2626' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '12px', flexWrap: 'wrap' }}>
                                <div>
                                    <h4 style={{ margin: '0 0 6px 0' }}>{a.title}</h4>
                                    <p style={{ margin: '0 0 6px 0', color: '#475569', fontSize: '14px' }}>{a.description}</p>
                                    {a.fileUrl && isSafeHttpUrl(a.fileUrl) && (
                                        <a href={a.fileUrl} target="_blank" rel="noopener noreferrer" style={{ fontSize: '13px', color: '#2563eb', fontWeight: 600 }}>
                                            📎 Xem đề bài đính kèm
                                        </a>
                                    )}
                                </div>
                                <div style={{ textAlign: 'right' }}>
                                    <span style={{
                                        display: 'inline-block', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700, marginBottom: '4px',
                                        backgroundColor: a.submissionStatus === 'ON_TIME' ? '#dcfce7' : (a.submissionStatus === 'LATE' ? '#fef3c7' : '#fee2e2'),
                                        color: a.submissionStatus === 'ON_TIME' ? '#166534' : (a.submissionStatus === 'LATE' ? '#92400e' : '#991b1b')
                                    }}>
                                        {a.submissionStatus === 'ON_TIME' ? `Đã nộp đúng hạn (v${a.version})`
                                            : a.submissionStatus === 'LATE' ? `Đã nộp trễ (v${a.version})` : 'Chưa nộp'}
                                    </span>
                                    <div style={{ fontSize: '12px', color: '#dc2626', fontWeight: 600 }}>
                                        Hạn chót: {a.deadline ? new Date(a.deadline).toLocaleString('vi-VN') : 'Không giới hạn'}
                                    </div>
                                </div>
                            </div>

                            {a.status === 'SUBMITTED' && (
                                <div style={{ marginTop: '12px', padding: '10px 14px', backgroundColor: '#f8fafc', borderRadius: '8px', fontSize: '13px' }}>
                                    <div>
                                        Bài đã nộp: {a.submissionFileUrl && isSafeHttpUrl(a.submissionFileUrl)
                                            ? <a href={a.submissionFileUrl} target="_blank" rel="noopener noreferrer" style={{ color: '#2563eb', fontWeight: 600 }}>Xem bài đã nộp</a>
                                            : '—'}
                                    </div>
                                    <div style={{ marginTop: '4px' }}>
                                        Điểm GV chấm: <strong style={{ color: '#006666' }}>{a.score !== null && a.score !== undefined ? `${a.score} / 10` : 'Đang chờ chấm'}</strong>
                                        {a.feedback && <div style={{ color: '#334155', marginTop: '4px' }}>Nhận xét: <em>"{a.feedback}"</em></div>}
                                    </div>
                                </div>
                            )}

                            <div style={{ display: 'flex', gap: '8px', marginTop: '12px', paddingTop: '12px', borderTop: '1px dashed #e2e8f0', flexWrap: 'wrap' }}>
                                <input
                                    className="sep-input"
                                    style={{ flex: 1, minWidth: '220px' }}
                                    placeholder={a.status === 'SUBMITTED' ? 'Dán link mới để nộp lại (https://...)...' : 'Dán Link Google Drive / GitHub bài làm (https://...)...'}
                                    value={submissionUrl[a.id] || ''}
                                    onChange={(e) => setSubmissionUrl((prev) => ({ ...prev, [a.id]: e.target.value }))}
                                />
                                <button onClick={() => handleSubmitLink(a.id)} className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white' }}>
                                    <FaCloudUploadAlt /> {a.status === 'SUBMITTED' ? 'Nộp lại Link' : 'Nộp Link'}
                                </button>
                                <label className="sep-btn" style={{ backgroundColor: '#0284c7', color: 'white' }}>
                                    <FaUpload /> {uploadingId === a.id ? 'Đang tải...' : 'Tải File'}
                                    <input type="file" style={{ display: 'none' }} onChange={(e) => { handleSubmitFile(a.id, e.target.files?.[0]); e.target.value = ''; }} />
                                </label>
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {classSubTab === 'ANNOUNCEMENTS' && (
                <div>
                    {announcements.length === 0 ? (
                        <p style={{ textAlign: 'center', color: '#94a3b8', padding: '24px' }}>Chưa có thông báo nào từ giảng viên.</p>
                    ) : announcements.map((a) => (
                        <div key={a.id} style={{ backgroundColor: '#f8fafc', border: '1px solid #e2e8f0', padding: '16px', borderRadius: '10px', marginBottom: '12px', borderLeft: '4px solid #f59e0b' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                                <h4 style={{ margin: 0 }}>{a.title}</h4>
                                <span style={{ fontSize: '12px', color: '#64748b' }}>
                                    {a.senderName} • {a.createdAt ? new Date(a.createdAt).toLocaleString('vi-VN') : ''}
                                </span>
                            </div>
                            <p style={{ margin: 0, color: '#334155', fontSize: '14px', whiteSpace: 'pre-wrap', lineHeight: 1.5 }}>{a.content}</p>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
}
