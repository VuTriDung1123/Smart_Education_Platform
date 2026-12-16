import { useEffect, useState } from 'react';
import { FaCopy, FaQrcode, FaRedo, FaUserCheck } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import lecturerService from '../../services/lecturerService';

export default function LecturerAttendanceTab({ selectedClass, sessions, onRefresh }) {
    const toast = useToast();
    const [qrSession, setQrSession] = useState(null);
    const [secondsLeft, setSecondsLeft] = useState(0);
    const [requireFace, setRequireFace] = useState(false);
    const [duration, setDuration] = useState(60);
    const [expandedSessionId, setExpandedSessionId] = useState(null);

    useEffect(() => {
        if (!qrSession || secondsLeft <= 0) return;
        const timer = setInterval(() => {
            setSecondsLeft((prev) => {
                if (prev <= 1) {
                    clearInterval(timer);
                    return 0;
                }
                return prev - 1;
            });
        }, 1000);
        return () => clearInterval(timer);
    }, [qrSession, secondsLeft]);

    const handleGenerateQR = async () => {
        try {
            const res = await lecturerService.generateQrAttendance(selectedClass.classId, requireFace, duration);
            setQrSession(res);
            setSecondsLeft(res.expiresIn || duration);
            toast.success('Đã kích hoạt phiên điểm danh mới!');
            onRefresh();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tạo mã QR điểm danh!'));
        }
    };

    const handleCopyQr = () => {
        if (!qrSession?.qrData) return;
        navigator.clipboard?.writeText(qrSession.qrData);
        toast.info('Đã sao chép chuỗi mã QR!');
    };

    const handleManualUpdate = async (sessionId, studentId, status) => {
        try {
            await lecturerService.updateAttendanceManually(sessionId, studentId, status);
            toast.success('Đã cập nhật trạng thái điểm danh!');
            onRefresh();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi cập nhật điểm danh!'));
        }
    };

    return (
        <div>
            <div style={{ textAlign: 'center', padding: '20px', backgroundColor: '#faf5ff', borderRadius: '12px', border: '1px solid #e9d5ff', marginBottom: '24px' }}>
                <h3 style={{ color: '#6b21a8', marginTop: 0, display: 'inline-flex', alignItems: 'center', gap: '8px' }}>
                    <FaQrcode size={24} /> Hệ thống Điểm danh Realtime (QR &amp; Face AI)
                </h3>
                <p style={{ color: '#64748b', marginTop: '4px', marginBottom: '18px', fontSize: '14px' }}>
                    Mã QR được ký bằng mã phiên duy nhất và tự động hết hạn phía Server sau thời gian quy định.
                </p>

                {!qrSession ? (
                    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: '14px' }}>
                        <div style={{ display: 'flex', gap: '16px', alignItems: 'center', flexWrap: 'wrap', justifyContent: 'center' }}>
                            <label style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', fontWeight: 600, fontSize: '14px', cursor: 'pointer' }}>
                                <input type="checkbox" checked={requireFace} onChange={(e) => setRequireFace(e.target.checked)} />
                                Bắt buộc xác thực Khuôn mặt AI
                            </label>
                            <div style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', fontSize: '14px' }}>
                                <span>Thời hạn:</span>
                                <select className="sep-select" style={{ width: '110px', padding: '6px' }} value={duration} onChange={(e) => setDuration(Number(e.target.value))}>
                                    <option value={60}>60 giây</option>
                                    <option value={120}>2 phút</option>
                                    <option value={300}>5 phút</option>
                                </select>
                            </div>
                        </div>
                        <button onClick={handleGenerateQR} className="sep-btn" style={{ backgroundColor: '#7c3aed', color: 'white', padding: '13px 34px', borderRadius: '30px', fontSize: '16px' }}>
                            Kích hoạt Phiên Điểm Danh
                        </button>
                    </div>
                ) : (
                    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: '14px' }}>
                        <div style={{ border: `4px solid ${secondsLeft > 0 ? '#7c3aed' : '#94a3b8'}`, padding: '14px', borderRadius: '16px', backgroundColor: 'white', opacity: secondsLeft > 0 ? 1 : 0.45 }}>
                            <img src={qrSession.qrUrl} alt="QR Điểm Danh" style={{ width: '260px', height: '260px', display: 'block' }} />
                        </div>

                        <div style={{ fontSize: '20px', fontWeight: 700, color: secondsLeft > 15 ? '#7c3aed' : '#dc2626' }}>
                            {secondsLeft > 0 ? `⏳ Thời gian còn lại: ${secondsLeft}s` : '⌛ Mã QR đã hết hạn!'}
                        </div>

                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', backgroundColor: 'white', padding: '8px 14px', borderRadius: '8px', border: '1px solid #e2e8f0', maxWidth: '100%', overflowX: 'auto' }}>
                            <code style={{ fontSize: '12px', color: '#334155' }}>{qrSession.qrData}</code>
                            <button onClick={handleCopyQr} className="sep-btn" style={{ padding: '4px 10px', fontSize: '12px', backgroundColor: '#e2e8f0', color: '#0f172a' }}>
                                <FaCopy /> Copy
                            </button>
                        </div>

                        <div style={{ display: 'flex', gap: '10px' }}>
                            <button onClick={handleGenerateQR} className="sep-btn" style={{ backgroundColor: '#7c3aed', color: 'white' }}>
                                <FaRedo /> Tạo mã QR mới
                            </button>
                            <button onClick={() => { setQrSession(null); setSecondsLeft(0); }} className="sep-btn" style={{ backgroundColor: '#dc2626', color: 'white' }}>
                                Đóng QR
                            </button>
                        </div>
                    </div>
                )}
            </div>

            <h4 style={{ color: '#1A237E', marginBottom: '12px', display: 'flex', alignItems: 'center', gap: '8px' }}>
                <FaUserCheck /> Lịch sử các buổi điểm danh ({sessions.length} buổi)
            </h4>
            {sessions.length === 0 ? (
                <p style={{ color: '#94a3b8' }}>Chưa có phiên điểm danh nào cho lớp này.</p>
            ) : sessions.map((s) => {
                const isExpanded = expandedSessionId === s.sessionId;
                return (
                    <div key={s.sessionId} style={{ border: '1px solid #e2e8f0', borderRadius: '10px', marginBottom: '12px', overflow: 'hidden' }}>
                        <div
                            onClick={() => setExpandedSessionId(isExpanded ? null : s.sessionId)}
                            style={{ padding: '14px 18px', backgroundColor: '#f8fafc', cursor: 'pointer', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px' }}
                        >
                            <div>
                                <strong>Ngày {s.sessionDate}</strong>
                                {s.isFaceRequired && <span style={{ marginLeft: '8px', backgroundColor: '#dbeafe', color: '#1d4ed8', padding: '2px 8px', borderRadius: '10px', fontSize: '11px', fontWeight: 700 }}>Face AI</span>}
                                <span style={{ marginLeft: '10px', fontSize: '12px', color: s.isExpired ? '#64748b' : '#16a34a', fontWeight: 600 }}>
                                    {s.isExpired ? 'Đã kết thúc' : 'Đang mở'}
                                </span>
                            </div>
                            <div style={{ display: 'flex', gap: '10px', fontSize: '13px', fontWeight: 600 }}>
                                <span style={{ color: '#16a34a' }}>Có mặt: {s.presentCount}</span>
                                <span style={{ color: '#d97706' }}>Trễ: {s.lateCount}</span>
                                <span style={{ color: '#dc2626' }}>Vắng: {s.absentCount}</span>
                            </div>
                        </div>

                        {isExpanded && (
                            <div style={{ padding: '14px' }}>
                                <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '13px' }}>
                                    <thead>
                                        <tr style={{ borderBottom: '1px solid #e2e8f0', textAlign: 'left' }}>
                                            <th style={{ padding: '8px' }}>MSSV</th>
                                            <th style={{ padding: '8px' }}>Họ tên</th>
                                            <th style={{ padding: '8px', textAlign: 'center' }}>Face AI</th>
                                            <th style={{ padding: '8px', textAlign: 'center' }}>Trạng thái (Chỉnh tay)</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {(s.records || []).map((r) => (
                                            <tr key={r.studentId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                                <td style={{ padding: '8px', fontWeight: 600 }}>{r.studentCode}</td>
                                                <td style={{ padding: '8px' }}>{r.fullName}</td>
                                                <td style={{ padding: '8px', textAlign: 'center' }}>{r.faceVerified ? '✅' : '—'}</td>
                                                <td style={{ padding: '8px', textAlign: 'center' }}>
                                                    <select
                                                        value={r.status}
                                                        onChange={(e) => handleManualUpdate(s.sessionId, r.studentId, e.target.value)}
                                                        className="sep-select"
                                                        style={{ width: '120px', padding: '4px 8px', fontSize: '12px' }}
                                                    >
                                                        <option value="PRESENT">Có mặt</option>
                                                        <option value="LATE">Đi trễ</option>
                                                        <option value="ABSENT">Vắng mặt</option>
                                                    </select>
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                    </div>
                );
            })}
        </div>
    );
}
