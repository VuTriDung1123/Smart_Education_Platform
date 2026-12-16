import { useCallback, useEffect, useState } from 'react';
import { FaGraduationCap, FaTrash } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import AdminLayout from '../components/AdminLayout';
import { useToast } from '../context/toastContext';
import adminAcademicService from '../services/adminAcademicService';
import userService from '../services/userService';

export default function AdminThesis() {
    const toast = useToast();
    const [theses, setTheses] = useState([]);
    const [lecturers, setLecturers] = useState([]);
    const [title, setTitle] = useState('');
    const [supervisorId, setSupervisorId] = useState('');

    const fetchData = useCallback(async () => {
        try {
            const [tData, uData] = await Promise.all([
                adminAcademicService.getTheses(),
                userService.getAllUsers()
            ]);
            setTheses(tData);
            setLecturers(uData.filter((u) => (u.roles || []).some((r) => r.name === 'LECTURER')));
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể tải danh sách đề tài!'));
        }
    }, [toast]);

    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const [tData, uData] = await Promise.all([
                    adminAcademicService.getTheses(),
                    userService.getAllUsers()
                ]);
                if (active) {
                    setTheses(tData);
                    setLecturers(uData.filter((u) => (u.roles || []).some((r) => r.name === 'LECTURER')));
                }
            } catch (err) {
                if (active) toast.error(getErrorMessage(err, 'Không thể tải danh sách đề tài!'));
            }
        })();
        return () => { active = false; };
    }, [toast]);

    const handleCreate = async (e) => {
        e.preventDefault();
        try {
            await adminAcademicService.createThesis({ title: title.trim(), supervisorId: supervisorId || '' });
            setTitle('');
            setSupervisorId('');
            toast.success('Đã mở đề tài đồ án mới!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tạo đề tài!'));
        }
    };

    const handleAssignSupervisor = async (topicId, newSupId) => {
        try {
            await adminAcademicService.updateThesis(topicId, { supervisorId: newSupId });
            toast.success('Đã cập nhật giảng viên hướng dẫn!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi phân công giảng viên!'));
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm('Bạn có chắc muốn xóa đề tài này?')) return;
        try {
            await adminAcademicService.deleteThesis(id);
            toast.success('Đã xóa đề tài!');
            fetchData();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể xóa đề tài!'));
        }
    };

    return (
        <AdminLayout>
            <div className="fade-in">
                <h2 style={{ color: '#1a1d21', marginTop: 0, marginBottom: '22px', display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <FaGraduationCap /> Quản lý Đồ án &amp; Khóa luận Tốt nghiệp
                </h2>

                <div className="sep-card" style={{ marginBottom: '22px' }}>
                    <h4 style={{ marginTop: 0 }}>Mở Đề tài Khóa luận mới</h4>
                    <form onSubmit={handleCreate} style={{ display: 'grid', gridTemplateColumns: '2fr 1fr auto', gap: '12px' }}>
                        <input
                            className="sep-input"
                            placeholder="Nhập tên đề tài khóa luận / đồ án..."
                            value={title}
                            onChange={(e) => setTitle(e.target.value)}
                            required
                        />
                        <select className="sep-select" value={supervisorId} onChange={(e) => setSupervisorId(e.target.value)}>
                            <option value="">-- Phân công GVHD (tùy chọn) --</option>
                            {lecturers.map((l) => <option key={l.id} value={l.id}>{l.fullName} ({l.username})</option>)}
                        </select>
                        <button type="submit" className="sep-btn" style={{ backgroundColor: '#1a1d21', color: '#e5a823' }}>
                            + Thêm Đề tài
                        </button>
                    </form>
                </div>

                <div className="sep-card">
                    <div className="sep-table-wrap">
                        <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
                            <thead>
                                <tr style={{ backgroundColor: '#1a1d21', color: 'white' }}>
                                    <th style={{ padding: '14px' }}>Tên Đề tài (Topic)</th>
                                    <th style={{ padding: '14px', width: '250px' }}>Giảng viên Hướng dẫn</th>
                                    <th style={{ padding: '14px' }}>SV Thực hiện</th>
                                    <th style={{ padding: '14px', textAlign: 'center' }}>Nộp bài / Điểm</th>
                                    <th style={{ padding: '14px', textAlign: 'center' }}>Thao tác</th>
                                </tr>
                            </thead>
                            <tbody>
                                {theses.length === 0 ? (
                                    <tr><td colSpan="5" style={{ padding: '22px', textAlign: 'center', color: '#94a3b8' }}>Chưa có đề tài nào.</td></tr>
                                ) : theses.map((t) => (
                                    <tr key={t.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                                        <td style={{ padding: '14px', fontWeight: 700, color: '#1d4ed8' }}>{t.title}</td>
                                        <td style={{ padding: '14px' }}>
                                            <select
                                                className="sep-select"
                                                value={t.supervisorId || ''}
                                                onChange={(e) => handleAssignSupervisor(t.id, e.target.value)}
                                                style={{ fontSize: '13px', padding: '7px 10px' }}
                                            >
                                                <option value="">Chưa phân công</option>
                                                {lecturers.map((l) => <option key={l.id} value={l.id}>{l.fullName}</option>)}
                                            </select>
                                        </td>
                                        <td style={{ padding: '14px', fontSize: '13px' }}>
                                            {t.approvedStudentName ? (
                                                <span style={{ color: '#16a34a', fontWeight: 600 }}>{t.approvedStudentName}</span>
                                            ) : (
                                                <span style={{ color: '#64748b' }}>{t.registrationCount > 0 ? `${t.registrationCount} SV đang chờ duyệt` : 'Chưa có SV'}</span>
                                            )}
                                        </td>
                                        <td style={{ padding: '14px', textAlign: 'center', fontSize: '13px' }}>
                                            {t.score !== null && t.score !== undefined ? (
                                                <strong style={{ color: '#16a34a' }}>{t.score} / 10</strong>
                                            ) : t.hasSubmission ? (
                                                <span style={{ color: '#0284c7', fontWeight: 600 }}>Đã nộp báo cáo</span>
                                            ) : (
                                                <span style={{ color: '#94a3b8' }}>—</span>
                                            )}
                                        </td>
                                        <td style={{ padding: '14px', textAlign: 'center' }}>
                                            <button onClick={() => handleDelete(t.id)} style={{ background: 'none', border: 'none', color: '#dc2626', cursor: 'pointer' }}><FaTrash size={16} /></button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </AdminLayout>
    );
}
