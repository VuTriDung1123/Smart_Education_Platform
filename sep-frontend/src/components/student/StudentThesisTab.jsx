import { useState } from 'react';
import { FaCheckCircle, FaClock, FaCloudUploadAlt, FaExternalLinkAlt, FaGraduationCap, FaSearch, FaTimesCircle } from 'react-icons/fa';
import { getErrorMessage } from '../../api/axiosClient';
import { useToast } from '../../context/toastContext';
import thesisService from '../../services/thesisService';

const isSafeHttpUrl = (url) => typeof url === 'string' && /^https?:\/\//i.test(url.trim());

export default function StudentThesisTab({ myTheses, topics, onChanged }) {
    const toast = useToast();
    const [search, setSearch] = useState('');
    const [busyId, setBusyId] = useState(null);
    const [uploadingTopicId, setUploadingTopicId] = useState(null);

    const safeMyTheses = myTheses || [];
    const safeTopics = topics || [];
    const hasApprovedThesis = safeMyTheses.some((t) => t.status === 'APPROVED');

    const handleRegister = async (topicId) => {
        setBusyId(topicId);
        try {
            const res = await thesisService.registerTopic(topicId);
            toast.success(res.message || 'Đăng ký đề tài thành công!');
            await onChanged();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể đăng ký đề tài!'));
        } finally {
            setBusyId(null);
        }
    };

    const handleUploadReport = async (topicId, file) => {
        if (!file) return;
        setUploadingTopicId(topicId);
        try {
            const res = await thesisService.submitThesis(topicId, file);
            toast.success(res.message || 'Đã nộp báo cáo đồ án lên Cloudinary thành công!');
            await onChanged();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải lên tệp báo cáo!'));
        } finally {
            setUploadingTopicId(null);
        }
    };

    const renderStatusBadge = (status) => {
        if (status === 'APPROVED') {
            return (
                <span style={{ backgroundColor: '#dcfce7', color: '#15803d', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                    <FaCheckCircle /> Đã duyệt
                </span>
            );
        }
        if (status === 'REJECTED') {
            return (
                <span style={{ backgroundColor: '#fee2e2', color: '#b91c1c', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                    <FaTimesCircle /> Bị từ chối
                </span>
            );
        }
        return (
            <span style={{ backgroundColor: '#fef3c7', color: '#b45309', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                <FaClock /> Chờ duyệt
            </span>
        );
    };

    const filteredTopics = safeTopics.filter((t) =>
        (t.title || '').toLowerCase().includes(search.toLowerCase()) ||
        (t.supervisorName || '').toLowerCase().includes(search.toLowerCase())
    );

    return (
        <div className="fade-in">
            <h2 style={{ color: '#006666', marginTop: 0, marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '10px' }}>
                <FaGraduationCap /> Đồ án &amp; Khóa luận tốt nghiệp
            </h2>

            {/* MY THESES SECTION */}
            <div className="sep-card" style={{ marginBottom: '24px' }}>
                <h3 style={{ margin: '0 0 16px', color: '#0f766e' }}>Đề tài đã đăng ký của tôi ({safeMyTheses.length})</h3>

                {safeMyTheses.length === 0 ? (
                    <div style={{ padding: '24px', textAlign: 'center', color: '#64748b', backgroundColor: '#f8fafc', borderRadius: '10px' }}>
                        Bạn chưa đăng ký đề tài đồ án nào. Hãy chọn một đề tài phù hợp từ danh sách bên dưới.
                    </div>
                ) : (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
                        {safeMyTheses.map((item) => {
                            const isApproved = item.status === 'APPROVED';
                            const isGraded = item.gradedAt != null || item.score != null;
                            return (
                                <div key={item.registrationId} style={{ border: '1px solid #cbd5e1', borderLeft: `5px solid ${isApproved ? '#16a34a' : item.status === 'REJECTED' ? '#dc2626' : '#f59e0b'}`, borderRadius: '10px', padding: '18px', backgroundColor: 'white' }}>
                                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '12px', flexWrap: 'wrap' }}>
                                        <div>
                                            <h4 style={{ margin: '0 0 6px', fontSize: '16px', color: '#0f172a' }}>{item.title}</h4>
                                            <div style={{ fontSize: '13px', color: '#475569' }}>
                                                GVHD: <strong>{item.supervisorName}</strong>
                                                {item.registeredAt && (
                                                    <span> • Đăng ký lúc: {new Date(item.registeredAt).toLocaleString('vi-VN')}</span>
                                                )}
                                            </div>
                                        </div>
                                        {renderStatusBadge(item.status)}
                                    </div>

                                    {item.note && (
                                        <div style={{ marginTop: '10px', padding: '8px 12px', backgroundColor: '#fefce8', borderRadius: '6px', fontSize: '13px', color: '#854d0e' }}>
                                            <strong>Ghi chú từ GVHD:</strong> {item.note}
                                        </div>
                                    )}

                                    {isApproved && (
                                        <div style={{ marginTop: '14px', paddingTop: '14px', borderTop: '1px dashed #cbd5e1', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px' }}>
                                            <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
                                                {isSafeHttpUrl(item.fileUrl) ? (
                                                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
                                                        <a href={item.fileUrl} target="_blank" rel="noopener noreferrer" style={{ color: '#0284c7', fontWeight: 700, fontSize: '14px', display: 'inline-flex', alignItems: 'center', gap: '5px' }}>
                                                            <FaExternalLinkAlt size={12} /> Xem tệp báo cáo đã nộp
                                                        </a>
                                                        {item.submittedAt && (
                                                            <span style={{ fontSize: '12px', color: '#64748b' }}>
                                                                (Nộp lúc: {new Date(item.submittedAt).toLocaleString('vi-VN')})
                                                            </span>
                                                        )}
                                                    </div>
                                                ) : (
                                                    <span style={{ fontSize: '13px', color: '#d97706', fontWeight: 600 }}>
                                                        Chưa nộp tệp báo cáo. Vui lòng tải lên file PDF/DOCX/ZIP.
                                                    </span>
                                                )}

                                                {isGraded && (
                                                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px', flexWrap: 'wrap', marginTop: '4px' }}>
                                                        <span style={{ backgroundColor: '#dcfce7', color: '#15803d', padding: '5px 12px', borderRadius: '8px', fontWeight: 800, fontSize: '15px' }}>
                                                            Điểm đồ án: {item.score}/10
                                                        </span>
                                                        {item.feedback && (
                                                            <span style={{ fontSize: '13px', color: '#334155' }}>
                                                                Nhận xét: <em>"{item.feedback}"</em>
                                                            </span>
                                                        )}
                                                    </div>
                                                )}
                                            </div>

                                            {!isGraded && (
                                                <label
                                                    className="sep-btn"
                                                    style={{
                                                        backgroundColor: '#006666', color: 'white', cursor: uploadingTopicId === item.topicId ? 'wait' : 'pointer',
                                                        opacity: uploadingTopicId === item.topicId ? 0.7 : 1
                                                    }}
                                                >
                                                    <FaCloudUploadAlt /> {uploadingTopicId === item.topicId ? 'Đang tải lên...' : (item.fileUrl ? 'Nộp lại báo cáo' : 'Nộp báo cáo (PDF/DOCX)')}
                                                    <input
                                                        type="file"
                                                        accept=".pdf,.doc,.docx,.zip,.png,.jpg,.jpeg"
                                                        style={{ display: 'none' }}
                                                        disabled={uploadingTopicId === item.topicId}
                                                        onChange={(e) => {
                                                            const f = e.target.files?.[0];
                                                            if (f) handleUploadReport(item.topicId, f);
                                                            e.target.value = '';
                                                        }}
                                                    />
                                                </label>
                                            )}
                                        </div>
                                    )}
                                </div>
                            );
                        })}
                    </div>
                )}
            </div>

            {/* AVAILABLE TOPICS SECTION */}
            <div className="sep-card">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px', flexWrap: 'wrap', gap: '12px' }}>
                    <h3 style={{ margin: 0, color: '#006666' }}>Danh sách Đề tài Khả dụng ({filteredTopics.length})</h3>
                    <div style={{ position: 'relative' }}>
                        <FaSearch style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: '#94a3b8' }} />
                        <input
                            className="sep-input"
                            placeholder="Tìm tên đề tài hoặc GVHD..."
                            value={search}
                            onChange={(e) => setSearch(e.target.value)}
                            style={{ paddingLeft: '34px', width: '260px', borderRadius: '20px' }}
                        />
                    </div>
                </div>

                <div className="sep-table-wrap">
                    <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                        <thead>
                            <tr style={{ backgroundColor: '#f8fafc', borderBottom: '2px solid #e2e8f0', fontSize: '13px' }}>
                                <th style={{ padding: '12px' }}>Tên đề tài đồ án / khóa luận</th>
                                <th style={{ padding: '12px' }}>Giảng viên hướng dẫn</th>
                                <th style={{ padding: '12px', textAlign: 'center' }}>Trạng thái</th>
                                <th style={{ padding: '12px', textAlign: 'center' }}>Thao tác</th>
                            </tr>
                        </thead>
                        <tbody>
                            {filteredTopics.length === 0 ? (
                                <tr><td colSpan="4" style={{ padding: '24px', textAlign: 'center', color: '#94a3b8' }}>Chưa có đề tài nào phù hợp.</td></tr>
                            ) : filteredTopics.map((topic) => {
                                const alreadyReg = Boolean(topic.myStatus);
                                const disabled = topic.isTaken || alreadyReg || hasApprovedThesis || busyId === topic.id;
                                return (
                                    <tr key={topic.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                        <td style={{ padding: '12px', fontWeight: 600, color: '#0f172a' }}>{topic.title}</td>
                                        <td style={{ padding: '12px', fontSize: '13px', color: '#334155' }}>
                                            {topic.supervisorDegree ? `${topic.supervisorDegree} ` : ''}{topic.supervisorName}
                                        </td>
                                        <td style={{ padding: '12px', textAlign: 'center' }}>
                                            {alreadyReg ? (
                                                renderStatusBadge(topic.myStatus)
                                            ) : topic.isTaken ? (
                                                <span style={{ backgroundColor: '#f1f5f9', color: '#64748b', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700 }}>
                                                    Đã có SV nhận
                                                </span>
                                            ) : (
                                                <span style={{ backgroundColor: '#ecfeff', color: '#0e7490', padding: '4px 10px', borderRadius: '14px', fontSize: '12px', fontWeight: 700 }}>
                                                    Đang mở
                                                </span>
                                            )}
                                        </td>
                                        <td style={{ padding: '12px', textAlign: 'center' }}>
                                            <button
                                                onClick={() => handleRegister(topic.id)}
                                                disabled={disabled}
                                                className="sep-btn"
                                                style={{
                                                    backgroundColor: disabled ? '#cbd5e1' : '#006666',
                                                    color: disabled ? '#64748b' : 'white',
                                                    padding: '7px 14px', fontSize: '12px'
                                                }}
                                            >
                                                {alreadyReg ? 'Đã đăng ký' : topic.isTaken ? 'Đã đóng' : (busyId === topic.id ? 'Đang gửi...' : 'Đăng ký đề tài')}
                                            </button>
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
