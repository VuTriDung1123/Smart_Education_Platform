import { useState } from 'react';
import { FaCheckCircle, FaClipboardList, FaPaperPlane, FaStar } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import surveyService from '../../services/surveyService';

const RATING_LABELS = {
    1: '1 - Rất không hài lòng',
    2: '2 - Chưa hài lòng',
    3: '3 - Bình thường',
    4: '4 - Hài lòng',
    5: '5 - Rất hài lòng',
};

export default function StudentSurveysTab({ surveys, onChanged }) {
    const toast = useToast();
    const [openSurveyId, setOpenSurveyId] = useState(null);
    const [answersBySurvey, setAnswersBySurvey] = useState({});
    const [submittingId, setSubmittingId] = useState(null);

    const safeSurveys = surveys || [];
    const completedCount = safeSurveys.filter((s) => s.isCompleted).length;
    const pendingCount = safeSurveys.length - completedCount;

    const setAnswer = (surveyId, questionId, value) => {
        setAnswersBySurvey((prev) => ({
            ...prev,
            [surveyId]: {
                ...(prev[surveyId] || {}),
                [questionId]: value,
            },
        }));
    };

    const handleSubmit = async (survey) => {
        const map = answersBySurvey[survey.id] || {};
        const questions = survey.questions || [];
        const answers = questions
            .map((q) => ({ questionId: q.id, answerText: String(map[q.id] || '').trim() }))
            .filter((a) => a.answerText.length > 0);

        if (answers.length === 0) {
            toast.warning('Vui lòng trả lời ít nhất một câu hỏi trước khi gửi!');
            return;
        }
        if (answers.length < questions.length) {
            if (!window.confirm(`Bạn mới trả lời ${answers.length}/${questions.length} câu hỏi. Vẫn gửi phiếu khảo sát?`)) {
                return;
            }
        }

        setSubmittingId(survey.id);
        try {
            const res = await surveyService.submitFullSurvey(survey.id, answers);
            toast.success(res.message || 'Cảm ơn bạn đã hoàn thành khảo sát!');
            setOpenSurveyId(null);
            await onChanged();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể gửi phiếu khảo sát!'));
        } finally {
            setSubmittingId(null);
        }
    };

    return (
        <div className="fade-in">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', flexWrap: 'wrap', gap: '12px' }}>
                <h2 style={{ color: '#006666', margin: 0, display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <FaClipboardList /> Khảo sát chất lượng giảng dạy
                </h2>
                <div style={{ display: 'flex', gap: '10px' }}>
                    <span style={{ backgroundColor: '#fef3c7', color: '#92400e', padding: '6px 14px', borderRadius: '16px', fontSize: '13px', fontWeight: 700 }}>
                        Chưa làm: {pendingCount}
                    </span>
                    <span style={{ backgroundColor: '#dcfce7', color: '#15803d', padding: '6px 14px', borderRadius: '16px', fontSize: '13px', fontWeight: 700 }}>
                        Đã hoàn thành: {completedCount}
                    </span>
                </div>
            </div>

            {safeSurveys.length === 0 ? (
                <div className="sep-card" style={{ textAlign: 'center', padding: '44px 20px', color: '#64748b' }}>
                    Hiện không có phiếu khảo sát nào đang mở cho các lớp học phần của bạn.
                </div>
            ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '18px' }}>
                    {safeSurveys.map((survey) => {
                        const isOpen = openSurveyId === survey.id;
                        const currentAnswers = answersBySurvey[survey.id] || {};
                        const questions = survey.questions || [];

                        return (
                            <div key={survey.id} className="sep-card" style={{ borderLeft: `5px solid ${survey.isCompleted ? '#16a34a' : '#006666'}` }}>
                                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px' }}>
                                    <div>
                                        <h3 style={{ margin: '0 0 6px', color: '#0f172a', fontSize: '17px' }}>{survey.title}</h3>
                                        <div style={{ fontSize: '13px', color: '#475569' }}>
                                            Lớp: <strong>{survey.classCode}</strong> ({survey.subjectName}) • GV: <strong>{survey.lecturerName}</strong> • {questions.length} câu hỏi
                                        </div>
                                    </div>

                                    {survey.isCompleted ? (
                                        <span style={{ backgroundColor: '#dcfce7', color: '#15803d', padding: '6px 14px', borderRadius: '16px', fontWeight: 700, fontSize: '13px', display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                                            <FaCheckCircle /> Đã hoàn thành
                                        </span>
                                    ) : (
                                        <button
                                            onClick={() => setOpenSurveyId(isOpen ? null : survey.id)}
                                            className="sep-btn"
                                            style={{ backgroundColor: isOpen ? '#64748b' : '#006666', color: 'white' }}
                                        >
                                            {isOpen ? 'Thu gọn' : 'Thực hiện khảo sát'}
                                        </button>
                                    )}
                                </div>

                                {isOpen && !survey.isCompleted && (
                                    <div style={{ marginTop: '18px', paddingTop: '18px', borderTop: '1px solid #e2e8f0', display: 'flex', flexDirection: 'column', gap: '18px' }}>
                                        {questions.length === 0 ? (
                                            <p style={{ color: '#94a3b8', margin: 0 }}>Phiếu khảo sát này chưa có câu hỏi nào.</p>
                                        ) : (
                                            <>
                                                {questions.map((q, idx) => {
                                                    const val = currentAnswers[q.id] || '';
                                                    const choices = (q.options && q.options.length > 0)
                                                        ? q.options
                                                        : ['Rất đồng ý', 'Đồng ý', 'Trung lập', 'Không đồng ý'];

                                                    return (
                                                        <div key={q.id} style={{ backgroundColor: '#f8fafc', padding: '14px 16px', borderRadius: '10px', border: '1px solid #e2e8f0' }}>
                                                            <div style={{ fontWeight: 700, color: '#1e293b', marginBottom: '10px', fontSize: '14px' }}>
                                                                Câu {idx + 1}: {q.questionText}
                                                            </div>

                                                            {q.questionType === 'RATING' && (
                                                                <div>
                                                                    <div style={{ display: 'flex', gap: '8px', alignItems: 'center', flexWrap: 'wrap' }}>
                                                                        {[1, 2, 3, 4, 5].map((star) => {
                                                                            const selected = Number(val) >= star;
                                                                            return (
                                                                                <button
                                                                                    key={star}
                                                                                    type="button"
                                                                                    onClick={() => setAnswer(survey.id, q.id, String(star))}
                                                                                    style={{
                                                                                        border: '1px solid #cbd5e1',
                                                                                        backgroundColor: Number(val) === star ? '#fef3c7' : 'white',
                                                                                        borderColor: Number(val) === star ? '#f59e0b' : '#cbd5e1',
                                                                                        borderRadius: '8px', padding: '8px 12px', cursor: 'pointer',
                                                                                        display: 'inline-flex', alignItems: 'center', gap: '5px', fontWeight: 700,
                                                                                        color: selected ? '#d97706' : '#94a3b8'
                                                                                    }}
                                                                                >
                                                                                    <FaStar color={selected ? '#f59e0b' : '#cbd5e1'} /> {star}
                                                                                </button>
                                                                            );
                                                                        })}
                                                                    </div>
                                                                    {val && (
                                                                        <div style={{ fontSize: '12px', color: '#0f766e', fontWeight: 600, marginTop: '6px' }}>
                                                                            Đã chọn: {RATING_LABELS[Number(val)] || val}
                                                                        </div>
                                                                    )}
                                                                </div>
                                                            )}

                                                            {q.questionType === 'MULTIPLE_CHOICE' && (
                                                                <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                                                                    {choices.map((opt) => (
                                                                        <label key={opt} style={{ display: 'flex', alignItems: 'center', gap: '8px', cursor: 'pointer', fontSize: '14px', color: '#334155' }}>
                                                                            <input
                                                                                type="radio"
                                                                                name={`survey-${survey.id}-q-${q.id}`}
                                                                                checked={val === opt}
                                                                                onChange={() => setAnswer(survey.id, q.id, opt)}
                                                                            />
                                                                            {opt}
                                                                        </label>
                                                                    ))}
                                                                </div>
                                                            )}

                                                            {q.questionType !== 'RATING' && q.questionType !== 'MULTIPLE_CHOICE' && (
                                                                <textarea
                                                                    rows={3}
                                                                    className="sep-textarea"
                                                                    placeholder="Nhập ý kiến đóng góp của bạn..."
                                                                    value={val}
                                                                    onChange={(e) => setAnswer(survey.id, q.id, e.target.value)}
                                                                />
                                                            )}
                                                        </div>
                                                    );
                                                })}

                                                <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                                                    <button
                                                        type="button"
                                                        onClick={() => handleSubmit(survey)}
                                                        disabled={submittingId === survey.id}
                                                        className="sep-btn"
                                                        style={{ backgroundColor: '#16a34a', color: 'white', padding: '10px 22px' }}
                                                    >
                                                        <FaPaperPlane /> {submittingId === survey.id ? 'Đang gửi...' : 'Gửi phiếu khảo sát'}
                                                    </button>
                                                </div>
                                            </>
                                        )}
                                    </div>
                                )}
                            </div>
                        );
                    })}
                </div>
            )}
        </div>
    );
}
