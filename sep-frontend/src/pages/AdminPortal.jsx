import { useCallback, useEffect, useState } from 'react';
import { FaEdit, FaLock, FaPlus, FaPowerOff, FaTrash, FaUnlockAlt } from 'react-icons/fa';
import { getErrorMessage } from '../api/axiosClient';
import AdminLayout from '../components/AdminLayout';
import { useToast } from '../context/toastContext';
import adminService from '../services/adminService';

export default function AdminPortal() {
    const toast = useToast();
    const [semesters, setSemesters] = useState([]);
    const [showForm, setShowForm] = useState(false);
    const [editId, setEditId] = useState(null);
    const [form, setForm] = useState({ name: '', startDate: '', endDate: '' });

    const fetchSemesters = useCallback(async () => {
        try {
            setSemesters(await adminService.getSemesters());
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi tải danh sách học kỳ!'));
        }
    }, [toast]);

    useEffect(() => {
        let active = true;
        (async () => {
            try {
                const data = await adminService.getSemesters();
                if (active) setSemesters(data);
            } catch (err) {
                if (active) toast.error(getErrorMessage(err, 'Lỗi tải danh sách học kỳ!'));
            }
        })();
        return () => { active = false; };
    }, [toast]);

    const handleSave = async (e) => {
        e.preventDefault();
        if (form.startDate && form.endDate && form.endDate < form.startDate) {
            toast.warning('Ngày kết thúc phải sau ngày bắt đầu!');
            return;
        }
        try {
            if (editId) {
                await adminService.updateSemester(editId, form);
                toast.success('Đã cập nhật Học kỳ!');
            } else {
                await adminService.createSemester(form);
                toast.success('Tạo Học kỳ mới thành công!');
            }
            setShowForm(false);
            setEditId(null);
            setForm({ name: '', startDate: '', endDate: '' });
            fetchSemesters();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi lưu Học kỳ!'));
        }
    };

    const handleToggleStatus = async (id, type) => {
        const msg = type === 'active'
            ? 'Thay đổi trạng thái Học kỳ hiện tại?'
            : 'Đóng/Mở cổng đăng ký học phần cho học kỳ này?';
        if (!window.confirm(msg)) return;
        try {
            await adminService.toggleSemesterStatus(id, type);
            toast.success('Đã cập nhật trạng thái Học kỳ!');
            fetchSemesters();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Lỗi cập nhật trạng thái!'));
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm('Bạn có chắc muốn xóa Học kỳ này?')) return;
        try {
            await adminService.deleteSemester(id);
            toast.success('Đã xóa Học kỳ!');
            fetchSemesters();
        } catch (err) {
            toast.error(getErrorMessage(err, 'Không thể xóa Học kỳ!'));
        }
    };

    return (
        <AdminLayout>
            <div className="fade-in sep-card">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '22px', borderBottom: '2px solid #f1f5f9', paddingBottom: '14px', flexWrap: 'wrap', gap: '10px' }}>
                    <h3 style={{ margin: 0, color: '#1a1d21', fontSize: '21px' }}>Quản lý Học kỳ &amp; Cổng Đăng Ký Tín Chỉ</h3>
                    <button
                        className="sep-btn"
                        onClick={() => {
                            setEditId(null);
                            setForm({ name: '', startDate: '', endDate: '' });
                            setShowForm((s) => !s);
                        }}
                        style={{ backgroundColor: '#1a1d21', color: '#e5a823' }}
                    >
                        <FaPlus /> Mở Học Kỳ Mới
                    </button>
                </div>

                {showForm && (
                    <div style={{ backgroundColor: '#f8fafc', padding: '18px', borderRadius: '8px', marginBottom: '22px', borderLeft: '4px solid #e5a823' }}>
                        <h4 style={{ marginTop: 0 }}>{editId ? 'Chỉnh sửa Học kỳ' : 'Tạo Học kỳ mới'}</h4>
                        <form onSubmit={handleSave} style={{ display: 'grid', gridTemplateColumns: '2fr 1fr 1fr auto', gap: '12px', alignItems: 'end' }}>
                            <div>
                                <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600, fontSize: '13px' }}>Tên Học kỳ (VD: HK2 2025-2026) *</label>
                                <input className="sep-input" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
                            </div>
                            <div>
                                <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600, fontSize: '13px' }}>Ngày bắt đầu *</label>
                                <input type="date" className="sep-input" required value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} />
                            </div>
                            <div>
                                <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600, fontSize: '13px' }}>Ngày kết thúc *</label>
                                <input type="date" className="sep-input" required value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} />
                            </div>
                            <button type="submit" className="sep-btn" style={{ backgroundColor: '#16a34a', color: 'white', height: '40px' }}>
                                Lưu cấu hình
                            </button>
                        </form>
                    </div>
                )}

                <div className="sep-table-wrap">
                    <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'center' }}>
                        <thead>
                            <tr style={{ backgroundColor: '#1a1d21', color: 'white' }}>
                                <th style={{ padding: '14px' }}>Tên Học Kỳ</th>
                                <th style={{ padding: '14px' }}>Thời gian</th>
                                <th style={{ padding: '14px' }}>Cổng Đăng Ký</th>
                                <th style={{ padding: '14px' }}>Trạng thái Học kỳ</th>
                                <th style={{ padding: '14px' }}>Hành động</th>
                            </tr>
                        </thead>
                        <tbody>
                            {semesters.length === 0 ? (
                                <tr><td colSpan="5" style={{ padding: '26px', color: '#94a3b8' }}>Chưa có học kỳ nào được cấu hình.</td></tr>
                            ) : semesters.map((sem) => (
                                <tr key={sem.id} style={{ borderBottom: '1px solid #f1f5f9', backgroundColor: sem.isActive ? '#fffbeb' : 'white' }}>
                                    <td style={{ padding: '14px', fontWeight: 700, color: sem.isActive ? '#b45309' : '#1e293b' }}>{sem.name}</td>
                                    <td style={{ padding: '14px', color: '#475569', fontSize: '14px' }}>{sem.startDate || '—'} → {sem.endDate || '—'}</td>
                                    <td style={{ padding: '14px' }}>
                                        {sem.isRegistrationOpen ? (
                                            <span style={{ backgroundColor: '#dcfce7', color: '#166534', padding: '5px 12px', borderRadius: '20px', fontSize: '12px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '5px' }}>
                                                <FaUnlockAlt /> Đang mở
                                            </span>
                                        ) : (
                                            <span style={{ backgroundColor: '#fee2e2', color: '#991b1b', padding: '5px 12px', borderRadius: '20px', fontSize: '12px', fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: '5px' }}>
                                                <FaLock /> Đã đóng
                                            </span>
                                        )}
                                    </td>
                                    <td style={{ padding: '14px' }}>
                                        {sem.isActive
                                            ? <span style={{ color: '#d97706', fontWeight: 700 }}>⭐ Đang diễn ra</span>
                                            : <span style={{ color: '#94a3b8' }}>Chờ / Kết thúc</span>}
                                    </td>
                                    <td style={{ padding: '14px' }}>
                                        <div style={{ display: 'flex', gap: '8px', justifyContent: 'center', flexWrap: 'wrap' }}>
                                            <button
                                                onClick={() => handleToggleStatus(sem.id, 'registration')}
                                                className="sep-btn"
                                                style={{ padding: '6px 12px', fontSize: '12px', backgroundColor: sem.isRegistrationOpen ? '#f59e0b' : '#0284c7', color: 'white' }}
                                            >
                                                {sem.isRegistrationOpen ? 'Khóa ĐK' : 'Mở ĐK'}
                                            </button>
                                            <button
                                                onClick={() => handleToggleStatus(sem.id, 'active')}
                                                className="sep-btn"
                                                style={{ padding: '6px 12px', fontSize: '12px', backgroundColor: sem.isActive ? '#64748b' : '#1a1d21', color: sem.isActive ? 'white' : '#e5a823' }}
                                            >
                                                <FaPowerOff /> {sem.isActive ? 'Tắt Active' : 'Kích hoạt'}
                                            </button>
                                            <button
                                                onClick={() => {
                                                    setEditId(sem.id);
                                                    setForm({ name: sem.name, startDate: sem.startDate || '', endDate: sem.endDate || '' });
                                                    setShowForm(true);
                                                }}
                                                style={{ background: 'transparent', border: '1px solid #2563eb', color: '#2563eb', padding: '5px 9px', borderRadius: '5px', cursor: 'pointer' }}
                                            >
                                                <FaEdit />
                                            </button>
                                            {!sem.isActive && (
                                                <button
                                                    onClick={() => handleDelete(sem.id)}
                                                    style={{ background: 'transparent', border: '1px solid #dc2626', color: '#dc2626', padding: '5px 9px', borderRadius: '5px', cursor: 'pointer' }}
                                                >
                                                    <FaTrash />
                                                </button>
                                            )}
                                        </div>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>
        </AdminLayout>
    );
}
