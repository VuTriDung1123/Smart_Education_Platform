import { useCallback, useEffect, useState } from 'react';
import { FaChartBar, FaClipboardList, FaPlay, FaPlus, FaStop, FaTimes, FaTrash } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import AdminLayout from '../components/AdminLayout';
import { useToast } from '../context/toastContext';
import adminSystemService from '../services/adminSystemService';
import classroomService from '../services/classroomService';

const DEFAULT_QUESTIONS = [
    { questionText: 'Mức độ hài lòng chung của bạn về chất lượng giảng dạy (1 - 5 sao)?', questionType: 'RATING', optionsText: '' },
    { questionText: 'Tài liệu học tập và bài giảng có rõ ràng, đầy đủ không?', questionType: 'MULTIPLE_CHOICE', optionsText: 'Rất đầy đủ, Khá đầy đủ, Bình thường, Cần bổ sung' },
    { questionText: 'Đóng góp ý kiến cải thiện cho môn học:', questionType: 'TEXT', optionsText: '' }
];

export default function AdminSurveys() {
    const toast = useToast();
    const [surveys, setSurveys] = useState([]);
    const [classrooms, setClassrooms] = useState([]);
    const [loading, setLoading] = useState(true);

    const [isCreateOpen, setIsCreateOpen] = useState(false);
    const [classId, setClassId] = useState('');
    const [title, setTitle] = useState('');
    const [questions, setQuestions] = useState(DEFAULT_QUESTIONS);

    const [resultModal, setResultModal] = useState(null);

    const fetchData = useCallback(async () => {
        try {
            const [sData, cData] = await Promise.all([
                adminSystemService.getSurveys(),
                classroomService.getAllClassrooms()
            ]);
            setSurveys(sData);
            setClassrooms(cData);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải danh sách khảo sát!'));
        } finally {
            setLoading(false);
        }
    }, [toast]);

    useEffect(() => {
        fetchData();
    }, [fetchData]);

    const handleCreateSurvey = async (e) => {
        e.preventDefault();
        try {
            const payload = {
                classId,
                title: title.trim(),
                isActive: true,
                questions: questions
                    .filter((q) => q.questionText.trim())
                    .map((q) => ({
                        questionText: q.questionText.trim(),
                        questionType: q.questionType,
                        options: q.questionType === 'MULTIPLE_CHOICE'
                            ? q.optionsText.split(',').map((s) => s.trim()).filter(Boolean)
                            : []
                    }))
            };
            await adminSystemService.createSurvey(payload);
            toast.success('Đã tạo form khảo sát mới!');
            setIsCreateOpen(false);
            setClassId('');
            setTitle('');
            setQuestions(DEFAULT_QUESTIONS);
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tạo khảo sát!'));
        }
    };

    const handleToggle = async (id) => {
        try {
            const res = await adminSystemService.toggleSurvey(id);
            toast.success(res.message || 'Đã cập nhật trạng thái khảo sát!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi cập nhật trạng thái!'));
        }
    };

    const handleViewResults = async (id) => {
        try {
            const data = await adminSystemService.getSurveyResults(id);
            setResultModal(data);
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể tải kết quả khảo sát!'));
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm('Xóa vĩnh viễn khảo sát này cùng toàn bộ câu trả lời?')) return;
        try {
            await adminSystemService.deleteSurvey(id);
            toast.success('Đã xóa khảo sát!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể xóa khảo sát!'));
        }
    };

    const updateQuestion = (index, field, val) => {
        setQuestions((prev) => prev.map((q, i) => (i === index ? { ...q, [field]: val } : q)));
    };

    return (
        <AdminLayout>
            <div className="fade-in">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '22px', flexWrap: 'wrap', gap: '12px' }}>
                    <h2 style={{ color: '#1a1d21', margin: 0, display: 'flex', alignItems: 'center', gap: '10px' }}>
                        <FaClipboardList /> Quản lý Khảo sát Chất lượng Giảng dạy
                    </h2>
                    <button onClick={() => setIsCreateOpen(true)} className="sep-btn" style={{ backgroundColor: '#2563eb', color: 'white' }}>
                        <FaPlus /> Tạo Form Khảo sát mới
                    </button>
                </div>

                <div className="sep-card">
                    {loading ? <p>Đang tải dữ liệu...</p> : (
                        <div className="sep-table-wrap">
                            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                                <thead>
                                    <tr style={{ backgroundColor: '#1a1d21', color: 'white' }}>
                                        <th style={{ padding: '14px' }}>Tiêu đề Khảo sát</th>
                                        <th style={{ padding: '14px' }}>Lớp học phần</th>
                                        <th style={{ padding: '14px', textAlign: 'center' }}>Câu hỏi / Phản hồi</th>
                                        <th style={{ padding: '14px' }}>Ngày tạo</th>
                                        <th style={{ padding: '14px', textAlign: 'center' }}>Trạng thái</th>
                                        <th style={{ padding: '14px', textAlign: 'center' }}>Hành động</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {surveys.length === 0 ? (
                                        <tr><td colSpan="6" style={{ padding: '22px', textAlign: 'center', color: '#94a3b8' }}>Chưa có phiếu khảo sát nào.</td></tr>
                                    ) : surveys.map((s) => (
                                        <tr key={s.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                            <td style={{ padding: '14px', fontWeight: 700, color: '#0f172a' }}>{s.title}</td>
                                            <td style={{ padding: '14px', fontSize: '13px' }}>
                                                <strong>{s.classCode}</strong>
                                                <div style={{ color: '#64748b' }}>{s.subjectName}</div>
                                            </td>
                                            <td style={{ padding: '14px', textAlign: 'center', fontSize: '13px' }}>
                                                {s.questionCount} câu • <strong>{s.responseCount}</strong> lượt
                                            </td>
                                            <td style={{ padding: '14px', color: '#64748b', fontSize: '13px' }}>
                                                {s.createdAt ? new Date(s.createdAt).toLocaleDateString('vi-VN') : '—'}
                                            </td>
                                            <td style={{ padding: '14px', textAlign: 'center' }}>
                                                <span style={{
                                                    backgroundColor: s.isActive ? '#dcfce7' : '#fee2e2',
                                                    color: s.isActive ? '#166534' : '#991b1b',
                                                    padding: '4px 12px', borderRadius: '20px', fontSize: '12px', fontWeight: 700
                                                }}>
                                                    {s.isActive ? 'Đang mở' : 'Đã đóng'}
                                                </span>
                                            </td>
                                            <td style={{ padding: '14px', textAlign: 'center' }}>
                                                <div style={{ display: 'flex', justifyContent: 'center', gap: '8px' }}>
                                                    <button onClick={() => handleViewResults(s.id)} className="sep-btn" style={{ padding: '6px 10px', fontSize: '12px', backgroundColor: '#0284c7', color: 'white' }}>
                                                        <FaChartBar /> Kết quả
                                                    </button>
                                                    <button onClick={() => handleToggle(s.id)} className="sep-btn" style={{ padding: '6px 10px', fontSize: '12px', backgroundColor: s.isActive ? '#f59e0b' : '#16a34a', color: 'white' }}>
                                                        {s.isActive ? <><FaStop /> Đóng</> : <><FaPlay /> Mở</>}
                                                    </button>
                                                    <button onClick={() => handleDelete(s.id)} style={{ background: 'transparent', border: '1px solid #dc2626', color: '#dc2626', padding: '6px 10px', borderRadius: '6px', cursor: 'pointer' }}>
                                                        <FaTrash />
                                                    </button>
                                                </div>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>

                {/* MODAL TẠO KHẢO SÁT */}
                {isCreateOpen && (
                    <div className="sep-modal-backdrop">
                        <div className="sep-modal" style={{ maxWidth: '680px' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
                                <h3 style={{ margin: 0 }}>Tạo Phiếu Khảo Sát Mới</h3>
                                <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setIsCreateOpen(false)} />
                            </div>
                            <form onSubmit={handleCreateSurvey} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Chọn Lớp học phần áp dụng *</label>
                                    <select className="sep-select" value={classId} onChange={(e) => setClassId(e.target.value)} required>
                                        <option value="">-- Chọn lớp học phần --</option>
                                        {classrooms.map((c) => <option key={c.id} value={c.id}>[{c.classCode}] {c.subject} — {c.lecturer}</option>)}
                                    </select>
                                </div>
                                <div>
                                    <label style={{ fontWeight: 600, fontSize: '13px' }}>Tiêu đề khảo sát *</label>
                                    <input className="sep-input" value={title} onChange={(e) => setTitle(e.target.value)} placeholder="VD: Khảo sát chất lượng giảng dạy HK1 2025-2026" required />
                                </div>

                                <div style={{ borderTop: '1px solid #e2e8f0', paddingTop: '12px' }}>
                                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '10px' }}>
                                        <strong>Danh sách Câu hỏi ({questions.length})</strong>
                                        <button
                                            type="button"
                                            className="sep-btn"
                                            onClick={() => setQuestions((prev) => [...prev, { questionText: '', questionType: 'RATING', optionsText: '' }])}
                                            style={{ padding: '5px 10px', fontSize: '12px', backgroundColor: '#e2e8f0', color: '#0f172a' }}
                                        >
                                            + Thêm câu hỏi
                                        </button>
                                    </div>
                                    {questions.map((q, idx) => (
                                        <div key={idx} style={{ backgroundColor: '#f8fafc', padding: '12px', borderRadius: '8px', marginBottom: '10px', border: '1px solid #e2e8f0' }}>
                                            <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr auto', gap: '8px', marginBottom: '6px' }}>
                                                <input
                                                    className="sep-input"
                                                    placeholder={`Nội dung câu hỏi ${idx + 1}...`}
                                                    value={q.questionText}
                                                    onChange={(e) => updateQuestion(idx, 'questionText', e.target.value)}
                                                    required
                                                />
                                                <select className="sep-select" value={q.questionType} onChange={(e) => updateQuestion(idx, 'questionType', e.target.value)}>
                                                    <option value="RATING">Đánh giá (1-5 sao)</option>
                                                    <option value="MULTIPLE_CHOICE">Trắc nghiệm</option>
                                                    <option value="TEXT">Tự luận</option>
                                                </select>
                                                <button
                                                    type="button"
                                                    onClick={() => setQuestions((prev) => prev.filter((_, i) => i !== idx))}
                                                    style={{ background: 'none', border: 'none', color: '#dc2626', cursor: 'pointer' }}
                                                >
                                                    <FaTrash />
                                                </button>
                                            </div>
                                            {q.questionType === 'MULTIPLE_CHOICE' && (
                                                <input
                                                    className="sep-input"
                                                    placeholder="Các lựa chọn, phân cách bằng dấu phẩy (VD: Rất tốt, Tốt, Khá, Chưa tốt)"
                                                    value={q.optionsText}
                                                    onChange={(e) => updateQuestion(idx, 'optionsText', e.target.value)}
                                                />
                                            )}
                                        </div>
                                    ))}
                                </div>

                                <button type="submit" className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white', padding: '12px' }}>
                                    Lưu &amp; Phát hành Khảo sát
                                </button>
                            </form>
                        </div>
                    </div>
                )}

                {/* MODAL THỐNG KÊ KẾT QUẢ KHẢO SÁT */}
                {resultModal && (
                    <div className="sep-modal-backdrop">
                        <div className="sep-modal" style={{ maxWidth: '680px' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
                                <div>
                                    <h3 style={{ margin: 0 }}>{resultModal.title}</h3>
                                    <span style={{ fontSize: '13px', color: '#64748b' }}>
                                        Lớp {resultModal.classCode} — {resultModal.subjectName} • Tổng phản hồi: <strong>{resultModal.totalResponses}</strong>
                                    </span>
                                </div>
                                <FaTimes style={{ cursor: 'pointer', color: '#dc2626' }} onClick={() => setResultModal(null)} />
                            </div>
                            <div style={{ display: 'flex', flexDirection: 'column', gap: '14px', marginTop: '14px' }}>
                                {resultModal.questions.map((q, idx) => (
                                    <div key={q.id} style={{ backgroundColor: '#f8fafc', padding: '14px', borderRadius: '8px', border: '1px solid #e2e8f0' }}>
                                        <div style={{ fontWeight: 700, marginBottom: '8px' }}>Câu {idx + 1}: {q.questionText}</div>
                                        {q.questionType === 'RATING' && (
                                            <div style={{ fontSize: '14px', color: '#d97706', fontWeight: 700 }}>
                                                ⭐ Điểm trung bình: {q.averageRating} / 5 ({q.totalAnswers} lượt)
                                            </div>
                                        )}
                                        {q.questionType === 'MULTIPLE_CHOICE' && (
                                            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
                                                {Object.entries(q.distribution || {}).map(([opt, cnt]) => (
                                                    <span key={opt} style={{ backgroundColor: '#e0f2fe', color: '#075985', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 600 }}>
                                                        {opt}: {cnt}
                                                    </span>
                                                ))}
                                                {Object.keys(q.distribution || {}).length === 0 && <span style={{ color: '#94a3b8', fontSize: '13px' }}>Chưa có phản hồi.</span>}
                                            </div>
                                        )}
                                        {q.questionType === 'TEXT' && (
                                            <ul style={{ margin: 0, paddingLeft: '18px', fontSize: '13px', color: '#334155' }}>
                                                {(q.textAnswers || []).length === 0
                                                    ? <li style={{ color: '#94a3b8' }}>Chưa có ý kiến.</li>
                                                    : q.textAnswers.map((txt, i) => <li key={i}>{txt}</li>)}
                                            </ul>
                                        )}
                                    </div>
                                ))}
                            </div>
                        </div>
                    </div>
                )}
            </div>
        </AdminLayout>
    );
}
