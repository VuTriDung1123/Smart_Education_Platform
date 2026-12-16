import { useState } from 'react';
import { FaArrowLeft, FaPaperPlane, FaUpload } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import lecturerService from '../../services/lecturerService';

const isSafeHttpUrl = (url) => typeof url === 'string' && /^https?:\/\//i.test(url.trim());

export default function LecturerAssignmentsTab({ selectedClass, assignments, onRefresh }) {
    const toast = useToast();
    const [newAssignment, setNewAssignment] = useState({
        title: '', description: '', deadline: '', fileUrl: '',
        isLateSubmissionAllowed: true, latePenaltyPercentage: 0
    });
    const [uploading, setUploading] = useState(false);

    const [activeAssignmentId, setActiveAssignmentId] = useState(null);
    const [submissionDetails, setSubmissionDetails] = useState(null);
    const [gradeInputs, setGradeInputs] = useState({});
    const [feedbackInputs, setFeedbackInputs] = useState({});
    const [applyPenalty, setApplyPenalty] = useState({});

    const handleUploadAttachment = async (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        setUploading(true);
        try {
            const res = await lecturerService.uploadAssignmentAttachment(selectedClass.classId, file);
            setNewAssignment((prev) => ({ ...prev, fileUrl: res.fileUrl }));
            toast.success('Đã tải tài liệu đề bài lên Cloudinary!');
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải tệp đề bài!'));
        } finally {
            setUploading(false);
            e.target.value = '';
        }
    };

    const handleCreateAssignment = async (e) => {
        e.preventDefault();
        try {
            await lecturerService.createAssignment(selectedClass.classId, {
                ...newAssignment,
                latePenaltyPercentage: parseFloat(newAssignment.latePenaltyPercentage) || 0
            });
            toast.success('Đã giao bài tập thành công!');
            setNewAssignment({
                title: '', description: '', deadline: '', fileUrl: '',
                isLateSubmissionAllowed: true, latePenaltyPercentage: 0
            });
            onRefresh();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi giao bài tập!'));
        }
    };

    const handleViewSubmissions = async (assignmentId) => {
        try {
            const data = await lecturerService.getAssignmentSubmissions(assignmentId);
            setSubmissionDetails(data);
            setActiveAssignmentId(assignmentId);
            const gMap = {};
            const fMap = {};
            data.submissions.forEach((sub) => {
                if (sub.submissionId) {
                    if (sub.score !== null && sub.score !== undefined) gMap[sub.submissionId] = sub.score;
                    if (sub.feedback) fMap[sub.submissionId] = sub.feedback;
                }
            });
            setGradeInputs(gMap);
            setFeedbackInputs(fMap);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải danh sách bài nộp!'));
        }
    };

    const handleSaveGrade = async (submissionId) => {
        const raw = gradeInputs[submissionId];
        const score = parseFloat(raw);
        if (raw === undefined || raw === '' || Number.isNaN(score) || score < 0 || score > 10) {
            toast.warning('Vui lòng nhập điểm hợp lệ từ 0 đến 10!');
            return;
        }
        try {
            const res = await lecturerService.gradeSubmission(submissionId, {
                score,
                feedback: feedbackInputs[submissionId] || '',
                applyLatePenalty: Boolean(applyPenalty[submissionId])
            });
            toast.success(res.message || 'Đã lưu điểm & nhận xét!');
            handleViewSubmissions(activeAssignmentId);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi lưu điểm bài tập!'));
        }
    };

    if (activeAssignmentId && submissionDetails) {
        return (
            <div className="fade-in">
                <button
                    onClick={() => setActiveAssignmentId(null)}
                    style={{ background: 'none', border: 'none', color: '#1A237E', cursor: 'pointer', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '6px', marginBottom: '16px', padding: 0 }}
                >
                    <FaArrowLeft /> Trở về danh sách Bài tập
                </button>

                <div style={{ backgroundColor: '#f8fafc', padding: '18px', borderRadius: '10px', borderLeft: '5px solid #1A237E', marginBottom: '18px' }}>
                    <h3 style={{ margin: '0 0 6px 0' }}>{submissionDetails.assignmentTitle}</h3>
                    <div style={{ fontSize: '13px', color: '#dc2626', fontWeight: 600 }}>
                        Hạn chót: {submissionDetails.deadline ? new Date(submissionDetails.deadline).toLocaleString('vi-VN') : 'Không giới hạn'}
                        {submissionDetails.latePenaltyPercentage > 0 && ` • Trừ ${submissionDetails.latePenaltyPercentage}% nếu nộp trễ`}
                    </div>
                </div>

                <div className="sep-table-wrap">
                    <table style={{ width: '100%', borderCollapse: 'collapse', backgroundColor: 'white' }}>
                        <thead style={{ backgroundColor: '#1A237E', color: 'white' }}>
                            <tr>
                                <th style={{ padding: '12px', textAlign: 'left' }}>Sinh viên</th>
                                <th style={{ padding: '12px', textAlign: 'center' }}>Trạng thái</th>
                                <th style={{ padding: '12px', textAlign: 'center' }}>Bài làm</th>
                                <th style={{ padding: '12px', textAlign: 'left' }}>Điểm &amp; Nhận xét</th>
                            </tr>
                        </thead>
                        <tbody>
                            {submissionDetails.submissions.map((sub) => (
                                <tr key={sub.studentId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                    <td style={{ padding: '12px' }}>
                                        <strong>{sub.fullName}</strong>
                                        <div style={{ fontSize: '12px', color: '#64748b' }}>{sub.studentCode}</div>
                                    </td>
                                    <td style={{ padding: '12px', textAlign: 'center' }}>
                                        {sub.status === 'ON_TIME' && <span style={{ backgroundColor: '#dcfce7', color: '#166534', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700 }}>Đúng hạn (v{sub.version})</span>}
                                        {sub.status === 'LATE' && <span style={{ backgroundColor: '#fef3c7', color: '#92400e', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700 }}>Nộp trễ (v{sub.version})</span>}
                                        {sub.status === 'MISSING' && <span style={{ backgroundColor: '#fee2e2', color: '#991b1b', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700 }}>Chưa nộp</span>}
                                    </td>
                                    <td style={{ padding: '12px', textAlign: 'center' }}>
                                        {sub.fileUrl && isSafeHttpUrl(sub.fileUrl) ? (
                                            <a href={sub.fileUrl} target="_blank" rel="noopener noreferrer" style={{ color: '#2563eb', fontWeight: 700, textDecoration: 'none' }}>
                                                🔗 Xem bài làm
                                            </a>
                                        ) : <span style={{ color: '#94a3b8' }}>—</span>}
                                    </td>
                                    <td style={{ padding: '12px' }}>
                                        {sub.status !== 'MISSING' ? (
                                            <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
                                                <div style={{ display: 'flex', gap: '6px', alignItems: 'center', flexWrap: 'wrap' }}>
                                                    <input
                                                        type="number" min="0" max="10" step="0.5"
                                                        value={gradeInputs[sub.submissionId] ?? ''}
                                                        onChange={(e) => setGradeInputs((prev) => ({ ...prev, [sub.submissionId]: e.target.value }))}
                                                        className="sep-input"
                                                        style={{ width: '75px', padding: '6px', textAlign: 'center' }}
                                                        placeholder="0-10"
                                                    />
                                                    <input
                                                        type="text"
                                                        value={feedbackInputs[sub.submissionId] ?? ''}
                                                        onChange={(e) => setFeedbackInputs((prev) => ({ ...prev, [sub.submissionId]: e.target.value }))}
                                                        className="sep-input"
                                                        style={{ flex: 1, minWidth: '140px', padding: '6px' }}
                                                        placeholder="Lời phê của giảng viên..."
                                                    />
                                                    <button onClick={() => handleSaveGrade(sub.submissionId)} className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white', padding: '6px 12px', fontSize: '12px' }}>
                                                        Lưu
                                                    </button>
                                                </div>
                                                {sub.status === 'LATE' && submissionDetails.latePenaltyPercentage > 0 && (
                                                    <label style={{ fontSize: '12px', color: '#b45309', display: 'inline-flex', alignItems: 'center', gap: '5px' }}>
                                                        <input
                                                            type="checkbox"
                                                            checked={Boolean(applyPenalty[sub.submissionId])}
                                                            onChange={(e) => setApplyPenalty((prev) => ({ ...prev, [sub.submissionId]: e.target.checked }))}
                                                        />
                                                        Áp dụng trừ {submissionDetails.latePenaltyPercentage}% điểm nộp trễ
                                                    </label>
                                                )}
                                            </div>
                                        ) : <span style={{ color: '#94a3b8', fontStyle: 'italic', fontSize: '13px' }}>Chưa nộp bài</span>}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>
        );
    }

    return (
        <div className="sep-grid-2 fade-in" style={{ display: 'grid', gridTemplateColumns: '1fr 1.6fr', gap: '20px' }}>
            <div style={{ backgroundColor: '#f8fafc', padding: '18px', borderRadius: '10px', border: '1px solid #e2e8f0', height: 'fit-content' }}>
                <h4 style={{ marginTop: 0, marginBottom: '14px' }}>Giao Bài Tập Mới</h4>
                <form onSubmit={handleCreateAssignment} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                    <input className="sep-input" placeholder="Tên bài tập *" required value={newAssignment.title} onChange={(e) => setNewAssignment({ ...newAssignment, title: e.target.value })} />
                    <div>
                        <label style={{ fontSize: '12px', fontWeight: 600, color: '#475569' }}>Hạn chót nộp bài *</label>
                        <input type="datetime-local" className="sep-input" required value={newAssignment.deadline} onChange={(e) => setNewAssignment({ ...newAssignment, deadline: e.target.value })} />
                    </div>
                    <textarea rows="3" className="sep-textarea" placeholder="Mô tả yêu cầu bài tập *" required value={newAssignment.description} onChange={(e) => setNewAssignment({ ...newAssignment, description: e.target.value })} />
                    <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
                        <input className="sep-input" placeholder="Link đề bài (https://...) hoặc tải file" value={newAssignment.fileUrl} onChange={(e) => setNewAssignment({ ...newAssignment, fileUrl: e.target.value })} />
                        <label className="sep-btn" style={{ backgroundColor: '#e2e8f0', color: '#0f172a', whiteSpace: 'nowrap', fontSize: '12px' }}>
                            <FaUpload /> {uploading ? '...' : 'File'}
                            <input type="file" style={{ display: 'none' }} onChange={handleUploadAttachment} />
                        </label>
                    </div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
                        <label style={{ fontSize: '13px', display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                            <input type="checkbox" checked={newAssignment.isLateSubmissionAllowed} onChange={(e) => setNewAssignment({ ...newAssignment, isLateSubmissionAllowed: e.target.checked })} />
                            Cho phép nộp trễ
                        </label>
                        {newAssignment.isLateSubmissionAllowed && (
                            <div style={{ display: 'inline-flex', alignItems: 'center', gap: '6px', fontSize: '12px' }}>
                                <span>Trừ %:</span>
                                <input type="number" min="0" max="100" className="sep-input" style={{ width: '70px', padding: '5px' }} value={newAssignment.latePenaltyPercentage} onChange={(e) => setNewAssignment({ ...newAssignment, latePenaltyPercentage: e.target.value })} />
                            </div>
                        )}
                    </div>
                    <button type="submit" className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white', padding: '11px' }}>
                        <FaPaperPlane /> Giao Bài Tập
                    </button>
                </form>
            </div>

            <div>
                {assignments.length === 0 ? (
                    <p style={{ textAlign: 'center', color: '#94a3b8', padding: '30px' }}>Chưa có bài tập nào được giao trong lớp này.</p>
                ) : assignments.map((a) => (
                    <div key={a.id} style={{ backgroundColor: 'white', border: '1px solid #e2e8f0', padding: '18px', borderRadius: '10px', marginBottom: '12px', borderLeft: '5px solid #FF6D00', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '14px' }}>
                        <div>
                            <h4 style={{ margin: '0 0 6px 0', color: '#0f172a' }}>{a.title}</h4>
                            <p style={{ margin: '0 0 8px 0', color: '#475569', fontSize: '14px' }}>{a.description}</p>
                            <div style={{ fontSize: '12px', color: '#dc2626', fontWeight: 600 }}>
                                Hạn chót: {a.deadline ? new Date(a.deadline).toLocaleString('vi-VN') : 'Không giới hạn'}
                                {!a.isLateSubmissionAllowed && ' • Không nhận nộp trễ'}
                            </div>
                            {a.fileUrl && isSafeHttpUrl(a.fileUrl) && (
                                <a href={a.fileUrl} target="_blank" rel="noopener noreferrer" style={{ fontSize: '12px', color: '#2563eb', fontWeight: 600 }}>
                                    📎 Tài liệu đính kèm
                                </a>
                            )}
                        </div>
                        <div style={{ textAlign: 'right', flexShrink: 0 }}>
                            <div style={{ marginBottom: '8px', fontSize: '13px', color: '#0f766e', fontWeight: 700 }}>
                                Đã nộp: {a.submittedCount}/{a.totalStudents ?? '?'} SV
                            </div>
                            <button onClick={() => handleViewSubmissions(a.id)} className="sep-btn" style={{ backgroundColor: '#f1f5f9', border: '1px solid #1A237E', color: '#1A237E', padding: '7px 14px', fontSize: '13px' }}>
                                Xem &amp; Chấm Bài
                            </button>
                        </div>
                    </div>
                ))}
            </div>
        </div>
    );
}
